<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>

<spring:message var="pageTitle" code="reviewReports.title" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">

    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="reviewReports.eyebrow" /></span>
        <ui:heading level="1" text="${pageTitle}" />
    </header>

    <c:if test="${reportDismissed}">
        <div class="paw-form-success" role="status"><spring:message code="reviewReports.dismissedSuccess" /></div>
    </c:if>
    <c:if test="${reviewDeleted}">
        <div class="paw-form-success" role="status"><spring:message code="reviewReports.reviewDeletedSuccess" /></div>
    </c:if>

    <c:choose>
        <c:when test="${empty reports.items}">
            <div class="paw-tutor-empty">
                <p><spring:message code="reviewReports.empty" /></p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="paw-report-list">
                <c:forEach var="report" items="${reports.items}" varStatus="status">
                    <fmt:formatDate var="reportDateText" value="${paw:asDate(report.createdAt)}" dateStyle="medium" type="date" />
                    <spring:message var="reportedByText" code="reviewReports.reportedBy"
                                    arguments="${report.reporterUser.name}" htmlEscape="false" />
                    <c:url var="tutorUrl" value="/tutors/${report.review.tutor.id}" />

                    <article class="paw-report-card">
                        <div class="paw-report-main">
                            <span class="paw-eyebrow"><c:out value="${reportedByText}" /> · <c:out value="${reportDateText}" /></span>

                            <div class="paw-report-review-head">
                                <span class="paw-report-author"><c:out value="${report.review.student.name}" /></span>
                                <ui:stars filled="${report.review.rating}" />
                            </div>

                            <c:if test="${not empty report.review.comment}">
                                <p class="paw-report-text"><c:out value="${report.review.comment}" /></p>
                            </c:if>

                            <span class="paw-report-tutor">
                                <spring:message code="reviewReports.tutor" />:
                                <a class="paw-cert-link" href="${tutorUrl}#reviews"><c:out value="${report.review.tutor.user.name}" /></a>
                            </span>
                        </div>

                        <div class="paw-report-actions">
                            <form method="post"
                                  action="${pageContext.request.contextPath}/review-reports/${report.review.reviewId}/dismiss">
                                <c:if test="${not empty _csrf}">
                                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                </c:if>
                                <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm">
                                    <spring:message code="reviewReports.dismiss" />
                                </button>
                            </form>
                            <button type="button" class="paw-btn paw-btn-primary paw-btn-sm"
                                    data-bs-toggle="modal" data-bs-target="#modal-delete-report-${status.index}">
                                <spring:message code="reviewReports.deleteReview" />
                            </button>
                        </div>
                    </article>
                </c:forEach>
            </div>

            <c:if test="${reports.totalPages > 1}">
                <spring:message var="paginationAria" code="tutors.paginationAria" htmlEscape="false" />
                <nav class="paw-pagination" aria-label="${paginationAria}">
                    <c:choose>
                        <c:when test="${reports.hasPrevious}">
                            <c:url var="prevUrl" value="/review-reports"><c:param name="page" value="${reports.page - 1}" /></c:url>
                            <a class="paw-btn paw-btn-ghost paw-btn-sm" href="${prevUrl}">&#8592; <spring:message code="tutors.paginationPrev" /></a>
                        </c:when>
                        <c:otherwise>
                            <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true">&#8592; <spring:message code="tutors.paginationPrev" /></span>
                        </c:otherwise>
                    </c:choose>
                    <span class="paw-pagination-status"><spring:message code="tutors.paginationStatus" arguments="${reports.page},${reports.totalPages}" /></span>
                    <c:choose>
                        <c:when test="${reports.hasNext}">
                            <c:url var="nextUrl" value="/review-reports"><c:param name="page" value="${reports.page + 1}" /></c:url>
                            <a class="paw-btn paw-btn-ghost paw-btn-sm" href="${nextUrl}"><spring:message code="tutors.paginationNext" /> &#8594;</a>
                        </c:when>
                        <c:otherwise>
                            <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true"><spring:message code="tutors.paginationNext" /> &#8594;</span>
                        </c:otherwise>
                    </c:choose>
                </nav>
            </c:if>

            <%-- One confirm modal per card with a fixed action, so no JS has to fill in the id.
                 A custom tag is not evaluated inside another tag's attribute, hence the c:url vars. --%>
            <spring:message var="deleteTitleText" code="reviewReports.deleteReviewTitle" htmlEscape="false" />
            <spring:message var="deleteText" code="reviewReports.deleteReview" htmlEscape="false" />
            <spring:message var="cancelText" code="tutor.detail.deleteCancel" htmlEscape="false" />
            <c:forEach var="report" items="${reports.items}" varStatus="status">
                <c:url var="deleteReviewUrl" value="/reviews/${report.review.reviewId}/delete" />
                <ui:confirmModal id="modal-delete-report-${status.index}" title="${deleteTitleText}"
                                 action="${deleteReviewUrl}" confirmText="${deleteText}" cancelText="${cancelText}">
                    <p><spring:message code="reviewReports.deleteReviewConfirm" /></p>
                </ui:confirmModal>
            </c:forEach>
        </c:otherwise>
    </c:choose>
</div>

<script src="<c:url value='/assets/js/parla.js'/>"></script>
<ui:footer/>
</body>
</html>