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
        <span class="paw-eyebrow"><spring:message code="${titleKey}" /></span>
        <spring:message var="classesHeadingText" code="${titleKey}" htmlEscape="false" />
        <ui:heading level="1" text="${classesHeadingText}" />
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

</div>

<script src="<c:url value='/assets/js/confirm-submit.js'/>"></script>
<ui:footer/>
