<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- Las clases del usuario, de los dos lados de la reserva. Que exista o no la
     pestaña de tutor lo decide la taglib de seguridad, no un booleano
     calculado en Java (CLAUDE.md). Y como /classes?tab=TUTOR se puede escribir
     a mano, un alumno que la pida igual cae en su propia pestaña en vez de
     quedarse mirando una página vacía. --%>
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

    <c:if test="${isTutor}">
        <div class="paw-tabs" data-tabs role="tablist">
            <spring:message var="studentTabText" code="classes.tabs.student" htmlEscape="false" />
            <spring:message var="tutorTabText" code="classes.tabs.tutor" htmlEscape="false" />
            <button type="button" class="paw-tab" id="classes-tab-student" data-tab="STUDENT" role="tab"
                    data-tab-title="${studentTabText}"
                    aria-selected="${activeTab == 'STUDENT'}" aria-controls="classes-panel-student"><c:out value="${studentTabText}" /></button>
            <button type="button" class="paw-tab" id="classes-tab-tutor" data-tab="TUTOR" role="tab"
                    data-tab-title="${tutorTabText}"
                    aria-selected="${activeTab == 'TUTOR'}" aria-controls="classes-panel-tutor"><c:out value="${tutorTabText}" /></button>
        </div>
    </c:if>

    <div class="paw-tab-panel" id="classes-panel-student" data-tab-panel="STUDENT" role="tabpanel"
         aria-labelledby="classes-tab-student" <c:if test="${activeTab != 'STUDENT'}">hidden</c:if>>
        <ui:classesList rows="${studentClasses}" />
    </div>

    <c:if test="${isTutor}">
        <div class="paw-tab-panel" id="classes-panel-tutor" data-tab-panel="TUTOR" role="tabpanel"
             aria-labelledby="classes-tab-tutor" <c:if test="${activeTab != 'TUTOR'}">hidden</c:if>>
            <ui:classesList rows="${tutorClasses}" tutorSide="true" />
        </div>
    </c:if>
</div>

<script src="<c:url value='/assets/js/tabs.js'/>"></script>
<script src="<c:url value='/assets/js/confirm-submit.js'/>"></script>
<ui:footer/>
