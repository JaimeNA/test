<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>

<%-- The user's classes from both sides, a month at a time. The month itself
     is the same tag calendar-month.jsp renders on its own. --%>
<spring:message var="pageTitle" code="calendar.pageTitle" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">

    <header class="paw-header">
        <div class="paw-header-row">
            <div class="paw-header-title">
                <span class="paw-eyebrow"><spring:message code="calendar.eyebrow" /></span>
                <ui:heading level="1" text="${pageTitle}" />
            </div>
        </div>
        <spring:message var="zoneText" code="myclasses.zoneLabel" htmlEscape="false">
            <spring:argument value="${paw:zoneName(currentUser.timezone, pageContext.response.locale)}" />
        </spring:message>
        <p class="paw-field-hint"><c:out value="${zoneText}" /></p>
    </header>

    <c:if test="${not empty classActionMessageKey}">
        <div class="paw-form-success" role="status"><spring:message code="${classActionMessageKey}" /></div>
    </c:if>

    <ui:calendarMonth month="${calendarMonth.month}" entriesByDay="${calendarMonth.entriesByDay}"
                      conflicts="${calendarMonth.conflicts}" state="${state}" role="${role}" />

    <%-- One dialog for every destructive action on the page: confirm-submit.js
         fills its body with the submitting form's data-confirm-message. --%>
    <spring:message var="confirmTitle" code="myclasses.actions.confirmTitle" htmlEscape="false" />
    <spring:message var="confirmYes" code="myclasses.actions.confirmYes" htmlEscape="false" />
    <spring:message var="confirmNo" code="myclasses.actions.confirmNo" htmlEscape="false" />
    <ui:alert id="confirm-dialog" title="${confirmTitle}" text="" type="info"
              confirmText="${confirmYes}" cancelText="${confirmNo}" />

</div>

<script src="<c:url value='/assets/js/confirm-submit.js'/>"></script>
<script src="<c:url value='/assets/js/calendar.js'/>"></script>
<ui:footer/>
