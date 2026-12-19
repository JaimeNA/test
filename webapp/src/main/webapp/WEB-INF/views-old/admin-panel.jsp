<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>

<spring:message var="pageTitle" code="adminPanel.title" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">

    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="adminPanel.eyebrow" /></span>
        <ui:heading level="1" text="${pageTitle}" />
    </header>

    <c:if test="${not empty adminMessage}">
        <c:choose>
            <c:when test="${adminMessage == 'stale'}">
                <div class="paw-form-error" role="alert"><spring:message code="adminPanel.message.stale" /></div>
            </c:when>
            <c:otherwise>
                <div class="paw-form-success" role="status"><spring:message code="adminPanel.message.${adminMessage}" /></div>
            </c:otherwise>
        </c:choose>
    </c:if>

    <ui:adminTabs active="${tab}" reportsCount="${reportsCount}" certificatesCount="${certificatesCount}" />

    <spring:message var="cancelText" code="tutor.detail.deleteCancel" htmlEscape="false" />

    <c:choose>
        <%-- ===== Reported reviews ===== --%>
        <c:when test="${tab == 'REPORTS'}">
            <c:set var="items" value="${reports}" />
            <c:choose>
                <c:when test="${empty reports.items}">
                    <div class="paw-tutor-empty"><p><spring:message code="adminPanel.reports.empty" /></p></div>
                </c:when>
                <c:otherwise>
                    <spring:message var="dismissText" code="adminPanel.reports.dismiss" htmlEscape="false" />
                    <spring:message var="deleteText" code="adminPanel.reports.deleteReview" htmlEscape="false" />
                    <spring:message var="deleteTitleText" code="adminPanel.reports.deleteReviewTitle" htmlEscape="false" />
                    <div class="paw-admin-row-list">
                        <c:forEach var="report" items="${reports.items}" varStatus="status">
                            <fmt:formatDate var="reportDateText" value="${paw:asDate(report.lastReportedAt)}" dateStyle="medium" type="date" />
                            <c:url var="tutorUrl" value="/tutors/${report.review.tutor.id}" />
                            <c:url var="dismissUrl" value="/admin/reports/${report.review.reviewId}/dismiss" />
                            <ui:adminRow title="${report.review.student.name}" meta="${reportDateText}">
                                <jsp:attribute name="badges">
                                    <ui:stars filled="${report.review.rating}" />
                                    <c:if test="${report.reporterCount > 1}">
                                        <span class="paw-badge paw-badge-PENDING"><spring:message code="adminPanel.reports.count" arguments="${report.reporterCount}" /></span>
                                    </c:if>
                                </jsp:attribute>
                                <jsp:attribute name="secondary">
                                    <c:if test="${not empty report.review.comment}">
                                        <p class="paw-admin-row-secondary"><c:out value="${report.review.comment}" /></p>
                                    </c:if>
                                    <span class="paw-admin-row-secondary">
                                        <spring:message code="adminPanel.reports.tutor" />:
                                        <a class="paw-cert-link" href="<c:out value='${tutorUrl}'/>#reviews"><c:out value="${report.review.tutor.user.name}" /></a>
                                    </span>
                                </jsp:attribute>
                                <jsp:attribute name="actions">
                                    <form method="post" action="<c:out value='${dismissUrl}'/>">
                                        <c:if test="${not empty _csrf}">
                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                        </c:if>
                                        <input type="hidden" name="page" value="${reports.page}" />
                                        <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><c:out value="${dismissText}" /></button>
                                    </form>
                                    <button type="button" class="paw-btn paw-btn-primary paw-btn-sm"
                                            data-bs-toggle="modal" data-bs-target="#modal-delete-report-${status.index}">
                                        <c:out value="${deleteText}" />
                                    </button>
                                </jsp:attribute>
                            </ui:adminRow>
                        </c:forEach>
                    </div>

                    <%-- One confirm modal per row with a fixed action, so no JS has to fill in the id.
                         A custom tag is not evaluated inside another tag's attribute, hence the c:url vars. --%>
                    <c:forEach var="report" items="${reports.items}" varStatus="status">
                        <c:url var="deleteReviewUrl" value="/admin/reviews/${report.review.reviewId}/delete" />
                        <ui:confirmModal id="modal-delete-report-${status.index}" title="${deleteTitleText}"
                                         action="${deleteReviewUrl}" confirmText="${deleteText}" cancelText="${cancelText}">
                            <input type="hidden" name="page" value="${reports.page}" />
                            <p><spring:message code="adminPanel.reports.deleteReviewConfirm" /></p>
                        </ui:confirmModal>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </c:when>

        <%-- ===== Certificates waiting for review ===== --%>
        <c:when test="${tab == 'CERTIFICATES'}">
            <c:set var="items" value="${certificates}" />
            <c:choose>
                <c:when test="${empty certificates.items}">
                    <div class="paw-tutor-empty"><p><spring:message code="adminPanel.certificates.empty" /></p></div>
                </c:when>
                <c:otherwise>
                    <spring:message var="viewText" code="adminPanel.certificates.view" htmlEscape="false" />
                    <spring:message var="verifyText" code="adminPanel.certificates.verify" htmlEscape="false" />
                    <spring:message var="rejectText" code="adminPanel.certificates.reject" htmlEscape="false" />
                    <spring:message var="rejectTitleText" code="adminPanel.certificates.rejectTitle" htmlEscape="false" />
                    <div class="paw-admin-row-list">
                        <c:forEach var="cert" items="${certificates.items}" varStatus="status">
                            <c:url var="tutorUrl" value="/tutors/${cert.tutor.id}" />
                            <c:url var="certificateUrl" value="/tutors/${cert.tutor.id}/certificates/${cert.language.language}" />
                            <c:url var="verifyUrl" value="/admin/certificates/${cert.language.id}/verify" />
                            <ui:adminRow title="${cert.tutor.user.name}" titleUrl="${tutorUrl}">
                                <jsp:attribute name="badges">
                                    <ui:languageChip language="${cert.language.language}"
                                                     minLevel="${cert.language.minLevel}"
                                                     maxLevel="${cert.language.maxLevel}" />
                                </jsp:attribute>
                                <jsp:attribute name="actions">
                                    <a class="paw-btn paw-btn-ghost paw-btn-sm" target="_blank" rel="noopener"
                                       href="<c:out value='${certificateUrl}'/>"><c:out value="${viewText}" /></a>
                                    <form method="post" action="<c:out value='${verifyUrl}'/>">
                                        <c:if test="${not empty _csrf}">
                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                        </c:if>
                                        <input type="hidden" name="certificateId" value="${cert.language.certificateId}" />
                                        <input type="hidden" name="page" value="${certificates.page}" />
                                        <button type="submit" class="paw-btn paw-btn-primary paw-btn-sm"><c:out value="${verifyText}" /></button>
                                    </form>
                                    <button type="button" class="paw-btn paw-btn-ghost paw-btn-sm"
                                            data-bs-toggle="modal" data-bs-target="#modal-reject-certificate-${status.index}">
                                        <c:out value="${rejectText}" />
                                    </button>
                                </jsp:attribute>
                            </ui:adminRow>
                        </c:forEach>
                    </div>

                    <c:forEach var="cert" items="${certificates.items}" varStatus="status">
                        <c:url var="rejectUrl" value="/admin/certificates/${cert.language.id}/reject" />
                        <ui:confirmModal id="modal-reject-certificate-${status.index}" title="${rejectTitleText}"
                                         action="${rejectUrl}" confirmText="${rejectText}" cancelText="${cancelText}">
                            <input type="hidden" name="certificateId" value="${cert.language.certificateId}" />
                            <input type="hidden" name="page" value="${certificates.page}" />
                            <p><spring:message code="adminPanel.certificates.rejectConfirm" /></p>
                        </ui:confirmModal>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </c:when>

        <%-- ===== Administrators ===== --%>
        <c:otherwise>
            <c:set var="items" value="${admins}" />

            <%-- Global (non-field) errors, e.g. admin.assign.error.unableToAssign --%>
            <spring:hasBindErrors name="assignAdminForm">
                <c:forEach var="err" items="${errors.globalErrors}">
                    <div class="paw-form-error" role="alert"><spring:message message="${err}" /></div>
                </c:forEach>
            </spring:hasBindErrors>

            <section class="paw-admin-section">
                <spring:message var="makeAdminHeading" code="adminPanel.makeAdmin.title" htmlEscape="false" />
                <ui:heading level="2" text="${makeAdminHeading}" />

                <c:url var="makeAdminUrl" value="/admin/admins" />
                <form:form modelAttribute="assignAdminForm" action="${makeAdminUrl}" method="post" cssClass="paw-form">

                    <c:if test="${not empty _csrf}">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                    </c:if>

                    <p class="paw-form-hint"><spring:message code="adminPanel.makeAdmin.description" /></p>

                    <div class="paw-field">
                        <label class="paw-field-label" for="make-admin-email">
                            <spring:message code="adminPanel.makeAdmin.email.label" />
                        </label>

                        <spring:message var="makeAdminEmailPlaceholder"
                                        code="adminPanel.makeAdmin.email.placeholder"
                                        htmlEscape="false" />

                        <form:input path="email" id="make-admin-email" type="email"
                                    cssClass="paw-input" cssErrorClass="paw-input paw-input-error"
                                    placeholder="${makeAdminEmailPlaceholder}"
                                    autocomplete="off"
                                    maxlength="254"
                                    required="required" />
                        <form:errors path="email" element="span" cssClass="paw-field-error" />
                    </div>

                    <div class="paw-newtutor-footer">
                        <button type="submit" class="paw-btn paw-btn-primary paw-btn-md">
                            <spring:message code="adminPanel.makeAdmin.submit" />
                        </button>
                    </div>
                </form:form>
            </section>

            <c:choose>
                <c:when test="${empty admins.items}">
                    <div class="paw-tutor-empty"><p><spring:message code="adminPanel.admins.empty" /></p></div>
                </c:when>
                <c:otherwise>
                    <div class="paw-admin-row-list">
                        <c:forEach var="admin" items="${admins.items}">
                            <fmt:formatDate var="joinedText" value="${paw:asDate(admin.createdAt)}" dateStyle="medium" type="date" />
                            <ui:adminRow title="${admin.name}" meta="${joinedText}">
                                <jsp:attribute name="secondary">
                                    <span class="paw-admin-row-secondary"><c:out value="${admin.email}" /></span>
                                </jsp:attribute>
                            </ui:adminRow>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </c:otherwise>
    </c:choose>

    <spring:message var="paginationAria" code="adminPanel.paginationAria" htmlEscape="false" />
    <c:url var="prevUrl" value="/admin"><c:param name="tab" value="${tab.param}" /><c:param name="page" value="${items.page - 1}" /></c:url>
    <c:url var="nextUrl" value="/admin"><c:param name="tab" value="${tab.param}" /><c:param name="page" value="${items.page + 1}" /></c:url>
    <ui:pagination page="${items}" ariaLabel="${paginationAria}" prevUrl="${prevUrl}" nextUrl="${nextUrl}" />
</div>

<script src="<c:url value='/assets/js/parla.js'/>"></script>
<ui:footer/>
</body>
</html>
