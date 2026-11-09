<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>

<c:choose>
    <c:when test="${not empty tutor.profileImageId}">
        <c:set var="photoUrl" value="/images/${tutor.profileImageId}" />
    </c:when>
    <c:otherwise>
        <c:set var="photoUrl" value="/assets/images/tutors/placeholder.svg" />
    </c:otherwise>
</c:choose>

<%-- htmlEscape="false" here so the bundle text is not entity-encoded twice:
     the only sink, data-place below, escapes ${placeLabel} (neighborhood name
     included) once via <c:out>, and the script reads it with textContent. --%>
<c:choose>
    <c:when test="${tutor.virtual and tutor.presencial}">
        <spring:message var="placeLabel" code="tutor.place.both" arguments="${tutor.neighborhood.name}" htmlEscape="false" />
    </c:when>
    <c:when test="${tutor.presencial}">
        <spring:message var="placeLabel" code="tutor.place.presencial" arguments="${tutor.neighborhood.name}" htmlEscape="false" />
    </c:when>
    <c:otherwise>
        <spring:message var="placeLabel" code="tutor.place.virtual" htmlEscape="false" />
    </c:otherwise>
</c:choose>

<%-- Text the booking script writes into the page. It cannot hold literals of
     its own, so the bundles resolve here and travel as data attributes. --%>
<spring:message var="noSelectionText" code="tutor.detail.noSelection" htmlEscape="false" />
<spring:message var="selectionText" code="tutor.detail.selectionLabel" htmlEscape="false" />
<spring:message var="summaryText" code="tutor.detail.summary" htmlEscape="false" />
<spring:message var="selectionRecurringText" code="tutor.detail.selectionRecurring" htmlEscape="false" />
<spring:message var="summaryRecurringText" code="tutor.detail.summaryRecurring" htmlEscape="false" />
<spring:message var="firstClassText" code="tutor.detail.firstClass" htmlEscape="false" />
<spring:message var="pricePerClassText" code="tutor.detail.pricePerClass" htmlEscape="false" />
<spring:message var="enrollBtnSingleText" code="tutor.detail.enrollBtn" htmlEscape="false" />
<spring:message var="enrollBtnRecurringText" code="tutor.detail.enrollBtnRecurring" htmlEscape="false" />
<spring:message var="modeLabelText" code="tutor.detail.mode.label" htmlEscape="false" />

<%-- A tutor never books a class with themselves: the server enforces this
     too (ReservationSelfBookingException). On their own page the agenda is
     still drawn, so they see the week as students do, but without the
     selection hook, the booking bar or the modal: the grid is read-only and
     a notice says why. --%>
<c:set var="isOwnProfile" value="${not empty currentUser and currentUser.userId == tutor.id}" />

<ui:pageHead title="${tutor.user.name}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">

    <a class="paw-detail-back" href="<c:url value='/'/>"><spring:message code="tutor.detail.back" /></a>

    <%-- Flash from /new-tutor: the just-published tutor lands on their own page. --%>
    <c:if test="${tutorPublished}">
        <spring:message var="publishedSuccessText" code="tutor.detail.publishedSuccess" arguments="${tutor.user.name}" htmlEscape="false" />
        <div class="paw-form-success" role="status"><c:out value="${publishedSuccessText}" /></div>
    </c:if>
    <c:if test="${publicationPaused}">
        <div class="paw-form-success" role="status"><spring:message code="tutor.pause.pausedSuccess" /></div>
    </c:if>
    <c:if test="${publicationResumed}">
        <div class="paw-form-success" role="status"><spring:message code="tutor.pause.resumedSuccess" /></div>
    </c:if>

    <c:if test="${reviewReported}">
        <div class="paw-form-success" role="status"><spring:message code="tutor.reviewReported" /></div>
    </c:if>
    
    <%-- Only the tutor ever sees a paused profile (TutorService#getVisibleById):
         say why students do not, what it keeps, and how to undo it. --%>
    <c:if test="${isOwnProfile and not tutor.published}">
        <ui:publicationToggle published="${false}" />
    </c:if>

    <c:if test="${reservationSuccess}">
        <spring:message var="resSuccessTitle" code="reservation.success.title" htmlEscape="false" />
        <spring:message var="resSuccessText" code="reservation.success.text" htmlEscape="false" />
        <ui:alert id="alert-reservation-success" title="${resSuccessTitle}"
                  text="${resSuccessText}" show="${true}"
                  type="info" />
    </c:if>
    <c:if test="${recurringSuccess}">
        <spring:message var="recSuccessTitle" code="reservation.success.recurring.title" htmlEscape="false" />
        <fmt:formatDate var="firstClassDateFormatted" value="${paw:asDate(recurringFirstClassDate)}" timeZone="${viewerZone.id}" dateStyle="long" type="date" />
        <spring:message var="recSuccessText" code="reservation.success.recurring.text" arguments="${firstClassDateFormatted}" htmlEscape="false" />
        <ui:alert id="alert-recurring-success" title="${recSuccessTitle}"
                  text="${recSuccessText}" show="${true}"
                  type="info" />
    </c:if>
    <c:if test="${not empty reservationRejection}">
        <spring:message var="resErrorTitle" code="reservation.error.title" htmlEscape="false" />
        <spring:message var="resErrorText" code="reservation.error.${reservationRejection}" htmlEscape="false" />
        <ui:alert id="alert-reservation-error" title="${resErrorTitle}"
                  text="${resErrorText}"
                  show="${true}" type="error" />
    </c:if>

    <div id="detail-view">
        <header class="paw-header">
            <div class="paw-header-row">
                <div class="paw-header-title">
                    <span class="paw-eyebrow"><spring:message code="tutor.detail.eyebrow" /></span>
                    <ui:heading level="1" text="${tutor.user.name}" />
                </div>
                <c:if test="${!isOwnProfile}">
                    <div class="paw-header-action">
                        <ui:favoriteButton tutorId="${tutor.id}" favorite="${favorite}" />
                    </div>
                </c:if>
                <c:if test="${isOwnProfile and tutor.published}">
                    <div class="paw-header-action">
                        <ui:publicationToggle published="${true}" />
                    </div>
                </c:if>
                <sec:authorize access="hasRole('ROLE_ADMIN')">
                    <spring:message var="deleteTutorText" code="tutor.detail.delete" htmlEscape="false" />
                    <div class="paw-header-action">
                        <button type="button" class="paw-btn paw-btn-ghost paw-btn-md"
                                data-bs-toggle="modal" data-bs-target="#modal-delete-tutor">
                            <c:out value="${deleteTutorText}" />
                        </button>
                    </div>
                </sec:authorize>
            </div>
        </header>

        <section class="paw-detail-hero">
            <div class="paw-detail-photo">
                <img src="<c:url value='${photoUrl}'/>" alt="<c:out value='${tutor.user.name}'/>">
            </div>
            <div class="paw-detail-info">
                <div class="paw-detail-langs">
                    <c:forEach var="lang" items="${tutor.languages}">
                        <span class="paw-detail-lang">
                            <ui:languageChip
                                language="${lang.language}"
                                minLevel="${lang.minLevel}"
                                maxLevel="${lang.maxLevel}" />

                            <c:if test="${not empty lang.certificateId}">

                                <a class="paw-cert-link"
                                target="_blank"
                                rel="noopener"
                                href="<c:url value='/tutors/${tutor.id}/certificates/${lang.language}'/>">
                                    <spring:message code="tutor.certificate.view" />
                                </a>

                                <c:choose>
                                    <c:when test="${lang.certificateVerified}">
                                        <span class="paw-lang-chip">
                                            <spring:message code="tutor.detail.cetificate.verified" />
                                        </span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="paw-lang-chip">
                                            <spring:message code="tutor.detail.cetificate.unverified" />
                                        </span>
                                    </c:otherwise>
                                </c:choose>
                            </c:if>
                        </span>

                        <c:if test="${not empty lang.certificateId}">

                            <!-- Allow admins to verify/unverify certificates -->
                            <sec:authorize access="hasRole('ROLE_ADMIN')">

                                <c:choose>
                                    <c:when test="${lang.certificateVerified}">
                                        <c:set var="verificationUrl"
                                            value="/tutors/${tutor.id}/unverify/${lang.id}" />
                                        <spring:message
                                            var="verificationButtonAction"
                                            code="tutor.detail.cetificate.unverify" />
                                    </c:when>
                                    <c:otherwise>
                                        <c:set var="verificationUrl"
                                            value="/tutors/${tutor.id}/verify/${lang.id}" />
                                        <spring:message
                                            var="verificationButtonAction"
                                            code="tutor.detail.cetificate.verify" />
                                    </c:otherwise>
                                </c:choose>

                                <form method="POST"
                                    action="<c:url value='${verificationUrl}'/>"
                                    style="display:inline;">

                                    <input type="hidden"
                                        name="${_csrf.parameterName}"
                                        value="${_csrf.token}" />

                                    <button type="submit" class="paw-btn paw-btn-oncolor paw-btn-sm">
                                        <c:out value="${verificationButtonAction}" />
                                    </button>
                                </form>

                            </sec:authorize>

                        </c:if>
                    </c:forEach>
                </div>
                <div class="paw-detail-meta">
                    <div class="paw-detail-meta-row">
                        <span class="paw-detail-meta-k"><spring:message code="tutor.detail.modality" /></span>
                        <span>
                            <c:if test="${tutor.virtual}">
                                <spring:message code="modality.VIRTUAL" />
                            </c:if>
                            <c:if test="${tutor.virtual and tutor.presencial}"> · </c:if>
                            <c:if test="${tutor.presencial}">
                                <spring:message code="modality.PRESENCIAL" />
                            </c:if>
                        </span>
                    </div>
                    <c:if test="${tutor.presencial and not empty tutor.neighborhood}">
                        <div class="paw-detail-meta-row">
                            <span class="paw-detail-meta-k"><spring:message code="tutor.detail.place" /></span>
                            <span><c:out value="${tutor.neighborhood.name}" /></span>
                        </div>
                    </c:if>
                    <c:if test="${not empty tutor.categories}">
                        <div class="paw-detail-meta-row">
                            <span class="paw-detail-meta-k"><spring:message code="tutor.detail.categories" /></span>
                            <span class="paw-detail-langs">
                                <c:forEach var="category" items="${tutor.categories}">
                                    <span class="paw-lang-chip"><span class="paw-lang-name"><spring:message code="category.${category}" /></span></span>
                                </c:forEach>
                            </span>
                        </div>
                    </c:if>
                    <div class="paw-detail-meta-row">
                        <span class="paw-detail-meta-k"><spring:message code="tutor.detail.agenda" /></span>
                        <span>
                            <c:if test="${availability.startHour < 10}">0</c:if>${availability.startHour}:00–<c:if test="${availability.endHour < 10}">0</c:if>${availability.endHour}:00
                        </span>
                    </div>
                </div>
                <div class="paw-detail-priceline">
                    <spring:message var="hourlySuffix" code="tutor.detail.hourlySuffix" htmlEscape="false" />
                    <ui:price amount="${tutor.hourlyRate}" suffix="${hourlySuffix}" />
                </div>
            </div>
        </section>

        <section class="paw-detail-section">
            <h2 class="paw-detail-section-title"><spring:message code="tutor.detail.aboutTitle" /></h2>
            <p class="paw-detail-description">
                <c:out value="${tutor.presentation}" />
            </p>
        </section>

        <%-- id: target of "Leave a review" in the student's class list. --%>
        <c:if test="${canReview or tutor.rating.count > 0}">
        <section class="paw-detail-section" id="reviews">
            <h2 class="paw-detail-section-title"><spring:message code="tutor.detail.reviewsTitle" /></h2>

            <c:if test="${tutor.rating.count > 0}">
                <div class="paw-reviews-summary">
                    <fmt:formatNumber var="reviewsAvgText" value="${tutor.rating.average}" pattern="0.0" />
                    <span class="paw-reviews-avg"><c:out value="${reviewsAvgText}" /></span>
                    <ui:stars filled="${tutor.rating.roundedStars}" />
                    <c:choose>
                        <c:when test="${tutor.rating.count == 1}">
                            <span><spring:message code="tutor.detail.reviewsSummarySingular" /></span>
                        </c:when>
                        <c:otherwise>
                            <spring:message var="reviewsSummaryText" code="tutor.detail.reviewsSummaryPlural"
                                            arguments="${tutor.rating.count}" htmlEscape="false" />
                            <span><c:out value="${reviewsSummaryText}" /></span>
                        </c:otherwise>
                    </c:choose>
                </div>
            </c:if>

            <c:if test="${canReview and tutor.rating.count == 0}">
                <p><spring:message code="tutor.detail.reviewsBeFirst" /></p>
            </c:if>

            <c:if test="${canReview}">
                <form:form modelAttribute="reviewForm" method="post" cssClass="paw-review-form"
                           action="${pageContext.request.contextPath}/tutors/${tutor.id}/review">
                    <c:if test="${not empty _csrf}">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                    </c:if>
                    <span class="paw-review-form-title">
                        <c:choose>
                            <c:when test="${not empty reviewForm.rating}">
                                <spring:message code="tutor.detail.reviewFormTitleEdit" />
                            </c:when>
                            <c:otherwise>
                                <spring:message code="tutor.detail.reviewFormTitleNew" />
                            </c:otherwise>
                        </c:choose>
                    </span>

                    <spring:message var="reviewRatingLabel" code="tutor.detail.reviewRatingLabel" htmlEscape="false" />
                    <span class="paw-field-label"><c:out value="${reviewRatingLabel}" /></span>
                    <div class="paw-review-star-picker" role="radiogroup" aria-label="<c:out value='${reviewRatingLabel}' />">
                        <form:radiobutton path="rating" id="review-rating-5" value="5" />
                        <label for="review-rating-5">★</label>
                        <form:radiobutton path="rating" id="review-rating-4" value="4" />
                        <label for="review-rating-4">★</label>
                        <form:radiobutton path="rating" id="review-rating-3" value="3" />
                        <label for="review-rating-3">★</label>
                        <form:radiobutton path="rating" id="review-rating-2" value="2" />
                        <label for="review-rating-2">★</label>
                        <form:radiobutton path="rating" id="review-rating-1" value="1" />
                        <label for="review-rating-1">★</label>
                    </div>
                    <form:errors path="rating" element="span" cssClass="paw-field-error" />

                    <spring:message var="reviewCommentLabel" code="tutor.detail.reviewCommentLabel" htmlEscape="false" />
                    <spring:message var="reviewCommentHint" code="tutor.detail.reviewCommentHint" htmlEscape="false" />
                    <ui:input path="comment" label="${reviewCommentLabel}" type="textarea" rows="3" hint="${reviewCommentHint}" />

                    <spring:message var="reviewSubmitText" code="tutor.detail.reviewSubmit" htmlEscape="false" />
                    <ui:button text="${reviewSubmitText}" type="oncolor" htmlType="submit" />
                </form:form>
            </c:if>

            <c:if test="${tutor.rating.count > 0}">
                <div class="paw-review-list">
                    <c:forEach var="review" items="${reviews.items}">
                        <div class="paw-review-card">
                            <div class="paw-review-head">
                                <span class="paw-review-author"><c:out value="${review.authorName}" /></span>
                                <fmt:formatDate var="reviewDateText" value="${paw:asDate(review.updatedAt)}" dateStyle="medium" type="date" />
                                <span class="paw-review-date"><c:out value="${reviewDateText}" /></span>
                            </div>
                            <ui:stars filled="${review.rating}" />
                            <c:if test="${not empty review.comment}">
                                <p class="paw-review-text"><c:out value="${review.comment}" /></p>
                            </c:if>
                            <c:if test="${currentUser.userId != review.student.userId}">
                                <form method="post" class="paw-review-report-form"
                                    action="${pageContext.request.contextPath}/tutors/${tutor.id}/reviews/${review.reviewId}/report">
                                    <c:if test="${not empty _csrf}">
                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                    </c:if>
                                    <button type="submit" class="paw-btn paw-btn-link paw-btn-link-oncolor paw-btn-sm">
                                        <spring:message code="tutor.detail.reviewReport" />
                                    </button>
                                </form>
                            </c:if>
                            <br/>
                            <sec:authorize access="hasRole('ROLE_ADMIN')">
                                <button type="button" class="paw-btn paw-btn-oncolor paw-btn-sm"
                                        data-bs-toggle="modal" data-bs-target="#modal-delete-review"
                                        data-review-id="${review.reviewId}"
                                        data-review-author="<c:out value='${review.authorName}'/>">
                                    <spring:message code="tutor.detail.reviewDelete" />
                                </button>
                            </sec:authorize>
                        </div>
                    </c:forEach>

                    <c:if test="${reviews.totalPages > 1}">
                        <spring:message var="reviewsPaginationAria" code="tutors.paginationAria" htmlEscape="false" />
                        <nav class="paw-pagination" aria-label="${reviewsPaginationAria}">
                            <c:choose>
                                <c:when test="${reviews.hasPrevious}">
                                    <c:url var="reviewPrevUrl" value="/tutors/${tutor.id}"><c:param name="page" value="${reviews.page - 1}" /></c:url>
                                    <a class="paw-btn paw-btn-ghost paw-btn-sm" href="${reviewPrevUrl}">&#8592; <spring:message code="tutors.paginationPrev" /></a>
                                </c:when>
                                <c:otherwise>
                                    <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true">&#8592; <spring:message code="tutors.paginationPrev" /></span>
                                </c:otherwise>
                            </c:choose>
                            <span class="paw-pagination-status"><spring:message code="tutors.paginationStatus" arguments="${reviews.page},${reviews.totalPages}" /></span>
                            <c:choose>
                                <c:when test="${reviews.hasNext}">
                                    <c:url var="reviewNextUrl" value="/tutors/${tutor.id}"><c:param name="page" value="${reviews.page + 1}" /></c:url>
                                    <a class="paw-btn paw-btn-ghost paw-btn-sm" href="${reviewNextUrl}"><spring:message code="tutors.paginationNext" /> &#8594;</a>
                                </c:when>
                                <c:otherwise>
                                    <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true"><spring:message code="tutors.paginationNext" /> &#8594;</span>
                                </c:otherwise>
                            </c:choose>
                        </nav>
                    </c:if>
                </div>
            </c:if>
        </section>
        </c:if>

        <%-- data-tutor-panel is what tutor-detail.js attaches to: it (and the
             data the script reads) is left out on the tutor's own page, so
             the grid stays a plain drawing. --%>
        <div class="paw-tutor-panel paw-detail-panel${isOwnProfile ? ' paw-tutor-panel-readonly' : ''}"
             id="schedule"
             <c:if test="${!isOwnProfile}">
             data-tutor-panel="${tutor.id}"
             data-tutor-name="<c:out value='${tutor.user.name}'/>"
             data-hourly-rate="${tutor.hourlyRate}" data-place="<c:out value='${placeLabel}'/>"
             data-text-no-selection="<c:out value='${noSelectionText}'/>"
             data-text-selection="<c:out value='${selectionText}'/>"
             data-text-summary="<c:out value='${summaryText}'/>"
             data-text-selection-recurring="<c:out value='${selectionRecurringText}'/>"
             data-text-summary-recurring="<c:out value='${summaryRecurringText}'/>"
             data-text-first-class="<c:out value='${firstClassText}'/>"
             data-text-price-per-class="<c:out value='${pricePerClassText}'/>"
             data-text-enroll-btn="<c:out value='${enrollBtnSingleText}'/>"
             data-text-enroll-btn-recurring="<c:out value='${enrollBtnRecurringText}'/>"
             </c:if>>
            <div class="paw-tutor-panel-head">
                <div class="paw-tutor-panel-title-group">
                    <h4 class="paw-slotgrid-title">
                        <c:choose>
                            <c:when test="${isOwnProfile}"><spring:message code="tutor.detail.ownGridTitle" /></c:when>
                            <c:otherwise><spring:message code="tutor.detail.gridTitle" /></c:otherwise>
                        </c:choose>
                    </h4>
                    <c:if test="${!isOwnProfile}">
                        <div class="paw-mode-switch" role="radiogroup" aria-label="<c:out value='${modeLabelText}'/>">
                            <button type="button" class="paw-mode-switch-btn is-active" data-booking-mode="single" role="radio" aria-checked="true">
                                <spring:message code="tutor.detail.mode.single" />
                            </button>
                            <button type="button" class="paw-mode-switch-btn" data-booking-mode="recurring" role="radio" aria-checked="false">
                                <spring:message code="tutor.detail.mode.recurring" />
                            </button>
                        </div>
                    </c:if>
                </div>
                <div class="paw-slotgrid-legend">
                    <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-free"></span><spring:message code="tutor.detail.legendFree" /></span>
                    <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-busy"></span><spring:message code="tutor.detail.legendBusy" /></span>
                    <c:if test="${!isOwnProfile}">
                        <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-sel"></span><spring:message code="tutor.detail.legendSelection" /></span>
                    </c:if>
                    <%-- Wrapped days always start on Monday: when the first column is not next week, none is. --%>
                    <c:if test="${availability.nextWeek[0]}">
                        <span class="paw-legend-item paw-legend-item-nextweek"><span class="paw-slotgrid-nextweek-mark" aria-hidden="true"></span><spring:message code="calendar.nextWeek" /></span>
                    </c:if>
                </div>
            </div>
            <%-- The grid is on the viewer's clock, not the tutor's: say which, and
                 where to change it, or a 13:00 class the tutor announced as 15:00
                 reads like a bug. --%>
            <spring:message var="zoneLabelText" code="tutor.detail.zoneLabel" htmlEscape="false">
                <spring:argument value="${paw:zoneName(availability.zone, pageContext.response.locale)}" />
            </spring:message>
            <p class="paw-slotgrid-zone">
                <c:out value="${zoneLabelText}" />
                <sec:authorize access="isAuthenticated()">
                    <a href="<c:url value='/profile'/>"><spring:message code="tutor.detail.zoneChange" /></a>
                </sec:authorize>
            </p>
            <c:if test="${!isOwnProfile}">
                <div class="paw-calendar-week-nav" aria-label="<spring:message code='calendar.weekNavigation' />">
                    <div class="paw-calendar-nav-col paw-calendar-nav-left">
                        <c:if test="${hasPrevWeek}">
                            <c:url var="prevWeekUrl" value="/tutors/${tutor.id}">
                                <c:param name="week" value="${prevWeek}" />
                            </c:url>
                            <a href="${prevWeekUrl}#schedule" class="paw-calendar-arrow-btn paw-calendar-arrow-prev" data-week-nav data-week="${prevWeek}" title="<spring:message code='calendar.prevWeek' />" aria-label="<spring:message code='calendar.prevWeek' />">
                                <span class="paw-calendar-arrow-icon" aria-hidden="true">&larr;</span>
                                <span class="paw-calendar-arrow-label"><spring:message code="calendar.prevWeek" /></span>
                            </a>
                        </c:if>
                    </div>
                    <div class="paw-calendar-nav-col paw-calendar-nav-center">
                        <span class="paw-calendar-week-range">
                            <fmt:formatDate value="${paw:asDateFromLocalDate(availability.dates[0])}" pattern="d MMM" /> – <fmt:formatDate value="${paw:asDateFromLocalDate(availability.dates[6])}" pattern="d MMM yyyy" />
                        </span>
                    </div>
                    <div class="paw-calendar-nav-col paw-calendar-nav-right">
                        <c:if test="${hasNextWeek}">
                            <c:url var="nextWeekUrl" value="/tutors/${tutor.id}">
                                <c:param name="week" value="${nextWeek}" />
                            </c:url>
                            <a href="${nextWeekUrl}#schedule" class="paw-calendar-arrow-btn paw-calendar-arrow-next" data-week-nav data-week="${nextWeek}" title="<spring:message code='calendar.nextWeek' />" aria-label="<spring:message code='calendar.nextWeek' />">
                                <span class="paw-calendar-arrow-label"><spring:message code="calendar.nextWeek" /></span>
                                <span class="paw-calendar-arrow-icon" aria-hidden="true">&rarr;</span>
                            </a>
                        </c:if>
                    </div>
                </div>
            </c:if>
            <ui:calendarGrid gridId="detail-grid" mode="view" availability="${availability}"
                             booked="${booked}" recurringBooked="${recurringBooked}"
                             effectiveRecurringBooked="${effectiveRecurringBooked}"
                             recurringDates="${calendar.recurringDates}"
                             startHour="${availability.startHour}"
                             endHour="${availability.endHour}" />
            <c:choose>
                <c:when test="${isOwnProfile}">
                    <div class="paw-tutor-selection-bar" role="note">
                        <div class="paw-tutor-selection-label">
                            <span class="paw-eyebrow"><spring:message code="tutor.detail.ownProfileEyebrow" /></span>
                            <span><spring:message code="tutor.detail.ownProfileNotice" /></span>
                        </div>
                        <spring:message var="ownProfileEditText" code="tutor.detail.ownProfileEdit" htmlEscape="false" />
                        <c:url var="editProfileUrl" value="/tutor/profile/edit" />
                        <ui:button text="${ownProfileEditText}" type="oncolor" href="${editProfileUrl}" />
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="paw-tutor-selection-bar">
                        <div class="paw-tutor-selection-label">
                            <span class="paw-eyebrow"><spring:message code="tutor.detail.selectionEyebrow" /></span>
                            <span data-selection-label><c:out value="${noSelectionText}" /></span>
                        </div>
                        <spring:message var="enrollBtnText" code="tutor.detail.enrollBtn" htmlEscape="false" />
                        <ui:button text="${enrollBtnText}" type="oncolor" htmlType="button" disabled="${true}" />
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <c:if test="${!isOwnProfile}">
    <%-- Modal: confirm the enrollment --%>
    <div class="modal fade" id="modal-enroll" tabindex="-1" aria-labelledby="modal-enroll-label" aria-hidden="true">
        <div class="modal-dialog">
            <div class="modal-content paw-modal-content">
                <%-- Bound to the form the controller validates: when a booking
                     is turned down the page is drawn again with these same
                     values, so nothing the student typed or picked is lost. --%>
                <form:form id="enroll-form" modelAttribute="reservationForm" method="post"
                           action="${pageContext.request.contextPath}/tutors/${tutor.id}/reserve">
                    <c:if test="${not empty _csrf}">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                    </c:if>
                    <%-- The run as drawn: the date of its column and its block
                         boundaries. tutor-detail.js fills them from the
                         selection and reads them back after a rejected submit. --%>
                    <form:hidden path="date" id="enroll-date" />
                    <form:hidden path="fromSlot" id="enroll-from" />
                    <form:hidden path="toSlot" id="enroll-to" />
                    <form:hidden path="recurring" id="enroll-recurring" />
                    <div class="modal-header">
                        <h3 class="modal-title paw-modal-title" id="modal-enroll-label">
                            <spring:message code="tutor.detail.modalTitle" />
                        </h3>
                        <spring:message var="closeText" code="tutor.detail.close" htmlEscape="false" />
                        <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="<c:out value='${closeText}'/>"></button>
                    </div>
                    <div class="modal-body paw-modal-body">
                        <p class="paw-modal-summary" id="enroll-summary"></p>
                        <div class="paw-modal-details" id="enroll-recurring-details" style="display: none;">
                            <div class="paw-modal-detail-item">
                                <span class="paw-modal-detail-icon" aria-hidden="true">📅</span>
                                <span id="enroll-first-class"></span>
                            </div>
                            <div class="paw-modal-detail-item">
                                <span class="paw-modal-detail-icon" aria-hidden="true">💳</span>
                                <span id="enroll-price"></span>
                            </div>
                        </div>
                        <div class="paw-modal-notice" id="enroll-recurring-notice" style="display: none;">
                            <span class="paw-modal-notice-icon" aria-hidden="true">ℹ️</span>
                            <div class="paw-modal-notice-text">
                                <spring:message code="tutor.detail.modalNoticeRecurring" />
                            </div>
                        </div>
                        <form:errors path="date" element="span" cssClass="paw-field-error" />
                        <form:errors path="fromSlot" element="span" cssClass="paw-field-error" />
                        <form:errors path="toSlot" element="span" cssClass="paw-field-error" />
                        <spring:message var="enrollLangLabel" code="tutor.detail.languageLabel" htmlEscape="false" />
                        <ui:selectField id="enroll-language" name="language" label="${enrollLangLabel}">
                            <c:forEach var="lang" items="${tutor.languages}">
                                <spring:message var="langName" code="language.${lang.language}" htmlEscape="false" />
                                <spring:message var="langFlag" code="language.${lang.language}.flag" htmlEscape="false" />
                                <spring:message var="levelsText" code="tutor.detail.levels" htmlEscape="false" />
                                <option value="${lang.language}" data-flag="<c:out value='${langFlag}'/>"
                                        ${reservationForm.language eq lang.language ? 'selected' : ''}>
                                    <c:out value="${langName}" /> — <c:out value="${levelsText}" /> <c:out value="${lang.minLevel}" />–<c:out value="${lang.maxLevel}" />
                                </option>
                            </c:forEach>
                        </ui:selectField>
                        <form:errors path="language" element="span" cssClass="paw-field-error" />
                    </div>
                    <div class="modal-footer">
                        <button type="button" class="paw-btn paw-btn-ghost paw-btn-md" data-bs-dismiss="modal">
                            <spring:message code="tutor.detail.modalBack" />
                        </button>
                        <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="enroll-confirm" disabled>
                            <spring:message code="tutor.detail.modalConfirm" />
                        </button>
                    </div>
                </form:form>
            </div>
        </div>
    </div>
    </c:if>
    <sec:authorize access="hasRole('ROLE_ADMIN')">
        <spring:message var="deleteCancelText" code="tutor.detail.deleteCancel" htmlEscape="false" />

        <spring:message var="deleteTutorTitleText" code="tutor.detail.deleteTitle" htmlEscape="false" />
        <c:url var="deleteTutorUrl" value="/tutors/${tutor.id}/delete" />
        <ui:confirmModal id="modal-delete-tutor" title="${deleteTutorTitleText}" action="${deleteTutorUrl}"
                         confirmText="${deleteTutorText}" cancelText="${deleteCancelText}">
            <p><spring:message code="tutor.detail.deleteConfirm" arguments="${tutor.user.name}" /></p>
        </ui:confirmModal>

        <%-- No fixed action: tutor-detail.js completes data-action-base with the
             id of the review whose button opened it. Not c:url: on a session
             without its cookie yet it appends ;jsessionid=..., and the id would
             land after it. --%>
        <spring:message var="deleteReviewTitleText" code="tutor.detail.reviewDeleteTitle" htmlEscape="false" />
        <spring:message var="deleteReviewText" code="tutor.detail.reviewDelete" htmlEscape="false" />
        <ui:confirmModal id="modal-delete-review" formId="delete-review-form"
                         actionBase="${pageContext.request.contextPath}/tutors/${tutor.id}/reviews/"
                         title="${deleteReviewTitleText}" confirmText="${deleteReviewText}"
                         cancelText="${deleteCancelText}">
            <p><spring:message code="tutor.detail.reviewDeleteConfirm" /></p>
        </ui:confirmModal>
    </sec:authorize>
</div>

<script src="<c:url value='/assets/js/select.js'/>"></script>
<script src="<c:url value='/assets/js/parla.js'/>"></script>
<%-- tutor-detail.js constructs a bootstrap.Modal at load time (not deferred
     to DOMContentLoaded like alert.tag's own bootstrap usage), so it has to
     run after footer.tag has loaded bootstrap.bundle.min.js — the single
     place every page loads it from (H7.9's navbar dropdown). --%>
<ui:footer/>
<script src="<c:url value='/assets/js/tutor-detail.js'/>"></script>
</body>
</html>