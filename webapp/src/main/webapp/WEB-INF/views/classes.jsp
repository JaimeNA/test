<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- Las clases del usuario, de los dos lados de la reserva. Cada vista
     (?tab=STUDENT o ?tab=TUTOR) es una pagina independiente sin controles
     de navegacion interna: el usuario cambia de vista desde la navbar. --%>
<sec:authorize access="hasRole('ROLE_TUTOR')" var="isTutor" />
<c:set var="activeTab" value="${isTutor and tab == 'TUTOR' ? 'TUTOR' : 'STUDENT'}" />
<c:set var="titleKey" value="${activeTab == 'TUTOR' ? 'classes.pageTitle.tutor' : 'classes.pageTitle.student'}" />

<spring:message var="pageTitle" code="${titleKey}" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">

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
            <ui:classesList rows="${tutorClasses}" tutorSide="true" />
        </c:when>
        <c:otherwise>
            <ui:classesList rows="${studentClasses}" />
        </c:otherwise>
    </c:choose>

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
