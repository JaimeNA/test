<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<c:choose>
    <c:when test="${not empty tutor.profileImageId}">
        <c:set var="photoUrl" value="/imagenes/${tutor.profileImageId}" />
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

    <%-- Flash from /nuevo-tutor: the just-published tutor lands on their own page. --%>
    <c:if test="${tutorPublished}">
        <spring:message var="publishedSuccessText" code="tutor.detail.publishedSuccess" arguments="${tutor.user.name}" htmlEscape="false" />
        <div class="paw-form-success" role="status"><c:out value="${publishedSuccessText}" /></div>
    </c:if>

    <c:if test="${reservationSuccess}">
        <spring:message var="resSuccessTitle" code="reservation.success.title" htmlEscape="false" />
        <spring:message var="resSuccessText" code="reservation.success.text" htmlEscape="false" />
        <ui:alert id="alert-reservation-success" title="${resSuccessTitle}"
                  text="${resSuccessText}" show="${true}"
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
            <span class="paw-eyebrow"><spring:message code="tutor.detail.eyebrow" /></span>
            <ui:heading level="1" text="${tutor.user.name}" />
        </header>

        <section class="paw-detail-hero">
            <div class="paw-detail-photo">
                <img src="<c:url value='${photoUrl}'/>" alt="<c:out value='${tutor.user.name}'/>">
            </div>
            <div class="paw-detail-info">
                <div class="paw-detail-langs">
                    <c:forEach var="lang" items="${tutor.languages}">
                        <ui:languageChip language="${lang.language}" minLevel="${lang.minLevel}" maxLevel="${lang.maxLevel}" />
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

        <%-- data-tutor-panel is what tutor-detail.js attaches to: it (and the
             data the script reads) is left out on the tutor's own page, so
             the grid stays a plain drawing. --%>
        <div class="paw-tutor-panel paw-detail-panel${isOwnProfile ? ' paw-tutor-panel-readonly' : ''}"
             <c:if test="${!isOwnProfile}">
             data-tutor-panel="${tutor.id}"
             data-tutor-name="<c:out value='${tutor.user.name}'/>"
             data-hourly-rate="${tutor.hourlyRate}" data-place="<c:out value='${placeLabel}'/>"
             data-text-no-selection="<c:out value='${noSelectionText}'/>"
             data-text-selection="<c:out value='${selectionText}'/>"
             data-text-summary="<c:out value='${summaryText}'/>"
             </c:if>>
            <div class="paw-tutor-panel-head">
                <h4 class="paw-slotgrid-title">
                    <c:choose>
                        <c:when test="${isOwnProfile}"><spring:message code="tutor.detail.ownGridTitle" /></c:when>
                        <c:otherwise><spring:message code="tutor.detail.gridTitle" /></c:otherwise>
                    </c:choose>
                </h4>
                <div class="paw-slotgrid-legend">
                    <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-free"></span><spring:message code="tutor.detail.legendFree" /></span>
                    <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-busy"></span><spring:message code="tutor.detail.legendBusy" /></span>
                    <c:if test="${!isOwnProfile}">
                        <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-sel"></span><spring:message code="tutor.detail.legendSelection" /></span>
                    </c:if>
                </div>
            </div>
            <%-- The grid is on the viewer's clock, not the tutor's: say which, and
                 where to change it, or a 13:00 class the tutor announced as 15:00
                 reads like a bug. --%>
            <spring:message var="zoneLabelText" code="tutor.detail.zoneLabel" arguments="${availability.zone}" htmlEscape="false" />
            <p class="paw-slotgrid-zone">
                <c:out value="${zoneLabelText}" />
                <sec:authorize access="isAuthenticated()">
                    <a href="<c:url value='/profile'/>"><spring:message code="tutor.detail.zoneChange" /></a>
                </sec:authorize>
            </p>
            <ui:calendarGrid gridId="detail-grid" mode="view" availability="${availability}"
                             booked="${booked}" startHour="${availability.startHour}"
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
                           action="${pageContext.request.contextPath}/tutors/${tutor.id}/reservar">
                    <c:if test="${not empty _csrf}">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                    </c:if>
                    <%-- The run as drawn: the date of its column and its block
                         boundaries. tutor-detail.js fills them from the
                         selection and reads them back after a rejected submit. --%>
                    <form:hidden path="date" id="enroll-date" />
                    <form:hidden path="fromSlot" id="enroll-from" />
                    <form:hidden path="toSlot" id="enroll-to" />
                    <div class="modal-header">
                        <h3 class="modal-title paw-modal-title" id="modal-enroll-label">
                            <spring:message code="tutor.detail.modalTitle" />
                        </h3>
                        <spring:message var="closeText" code="tutor.detail.close" htmlEscape="false" />
                        <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="${closeText}"></button>
                    </div>
                    <div class="modal-body paw-modal-body">
                        <p class="paw-modal-summary" id="enroll-summary"></p>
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