<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- Las clases del usuario, de los dos lados de la reserva. Cada vista
     (?tab=STUDENT o ?tab=TUTOR) es una pagina independiente: el usuario
     cambia de vista desde la navbar. Cada lado pagina por separado
     (studentPage/tutorPage): pasar de pagina de un lado no resetea el otro. --%>
<sec:authorize access="hasRole('ROLE_TUTOR')" var="isTutor" />
<c:set var="activeTab" value="${isTutor and tab == 'TUTOR' ? 'TUTOR' : 'STUDENT'}" />
<c:set var="titleKey" value="${activeTab == 'TUTOR' ? 'classes.pageTitle.tutor' : 'classes.pageTitle.student'}" />
<c:set var="activePage" value="${activeTab == 'TUTOR' ? tutorClasses : studentClasses}" />

<spring:message var="pageTitle" code="${titleKey}" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">

    <a class="paw-back-link" href="<c:url value='/'/>"><spring:message code="classes.back" /></a>

    <header class="paw-header">
        <div class="paw-header-row">
            <div class="paw-header-title">
                <span class="paw-eyebrow"><spring:message code="${titleKey}" /></span>
                <spring:message var="classesHeadingText" code="${titleKey}" htmlEscape="false" />
                <ui:heading level="1" text="${classesHeadingText}" />
            </div>
            <c:if test="${activeTab == 'TUTOR' and isTutor}">
                <div class="paw-header-action">
                    <spring:message var="editAnnouncementText" code="classes.tutor.editAnnouncement" htmlEscape="false" />
                    <c:url var="editTutorUrl" value="/tutor/profile/edit" />
                    <ui:button text="${editAnnouncementText}" type="primary" size="md" href="${editTutorUrl}" />
                </div>
            </c:if>
        </div>
    </header>

    <c:if test="${not empty classActionMessageKey}">
        <div class="paw-form-success" role="status"><spring:message code="${classActionMessageKey}" /></div>
    </c:if>

    <c:choose>
        <c:when test="${activeTab == 'TUTOR' and isTutor}">
            <ui:classesList rows="${tutorClasses.items}" totalItems="${tutorClasses.totalItems}"
                            form="${pageForm}" tab="${activeTab}" tutorSide="true" />
        </c:when>
        <c:otherwise>
            <ui:classesList rows="${studentClasses.items}" totalItems="${studentClasses.totalItems}"
                            form="${pageForm}" tab="${activeTab}" />
        </c:otherwise>
    </c:choose>

    <c:if test="${activePage.totalPages > 1}">
        <spring:message var="paginationAria" code="myclasses.paginationAria" htmlEscape="false" />
        <nav class="paw-pagination" aria-label="${paginationAria}">
            <c:choose>
                <c:when test="${activePage.hasPrevious}">
                    <a class="paw-btn paw-btn-ghost paw-btn-sm" href="<ui:classesLink form='${pageForm}' tab='${activeTab}' page='${activePage.page - 1}'/>">&#8592; <spring:message code="myclasses.paginationPrev" /></a>
                </c:when>
                <c:otherwise>
                    <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true">&#8592; <spring:message code="myclasses.paginationPrev" /></span>
                </c:otherwise>
            </c:choose>

            <span class="paw-pagination-status"><spring:message code="myclasses.paginationStatus" arguments="${activePage.page},${activePage.totalPages}" /></span>

            <c:choose>
                <c:when test="${activePage.hasNext}">
                    <a class="paw-btn paw-btn-ghost paw-btn-sm" href="<ui:classesLink form='${pageForm}' tab='${activeTab}' page='${activePage.page + 1}'/>"><spring:message code="myclasses.paginationNext" /> &#8594;</a>
                </c:when>
                <c:otherwise>
                    <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true"><spring:message code="myclasses.paginationNext" /> &#8594;</span>
                </c:otherwise>
            </c:choose>

            <span class="paw-pagination-sizes">
                <spring:message code="myclasses.paginationPerPage" />
                <c:forEach var="size" items="${pageForm.pageSizeOptions}">
                    <c:choose>
                        <c:when test="${size == activePage.pageSize}">
                            <span class="paw-pagination-size paw-pagination-size-active">${size}</span>
                        </c:when>
                        <c:otherwise>
                            <a class="paw-pagination-size" href="<ui:classesLink form='${pageForm}' tab='${activeTab}' page='1' pageSize='${size}'/>">${size}</a>
                        </c:otherwise>
                    </c:choose>
                </c:forEach>
            </span>
        </nav>
    </c:if>

    <%-- One dialog for every destructive action on the page: the JS fills
         its body with the submitting form's data-confirm-message. --%>
    <spring:message var="confirmTitle" code="myclasses.actions.confirmTitle" htmlEscape="false" />
    <spring:message var="confirmYes" code="myclasses.actions.confirmYes" htmlEscape="false" />
    <spring:message var="confirmNo" code="myclasses.actions.confirmNo" htmlEscape="false" />
    <ui:alert id="confirm-dialog" title="${confirmTitle}" text="" type="info"
              confirmText="${confirmYes}" cancelText="${confirmNo}" />

</div>

<script src="<c:url value='/assets/js/confirm-submit.js'/>"></script>
<ui:footer/>
