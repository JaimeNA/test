<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="action" required="true" rtexprvalue="true"
             description="the POST endpoint, without the context path (e.g. /reservations/5/confirm)" %>
<%@ attribute name="text" required="true" rtexprvalue="true" description="the button's text, already resolved" %>
<%@ attribute name="primary" required="false" rtexprvalue="true" type="java.lang.Boolean"
             description="true for the main action of the window, false/absent for a secondary one" %>
<%@ attribute name="confirmMessage" required="false" rtexprvalue="true"
             description="when present, confirm-submit.js asks this before submitting" %>
<%@ attribute name="month" required="true" rtexprvalue="true" type="java.time.YearMonth" %>
<%@ attribute name="state" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.ReservationState" %>
<%@ attribute name="role" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.CalendarRole" %>

<%-- A class action from the calendar: the same POST as on the classes screen,
     plus the month and filters on display, so the controller sends the user
     back to them (CalendarReturnForm). Only the filters that are set travel. --%>
<form method="post" action="<c:url value='${action}'/>" class="paw-cal-pop-form"
      <c:if test="${not empty confirmMessage}">data-confirm-message="<c:out value='${confirmMessage}' />"</c:if>>
    <c:if test="${not empty _csrf}">
        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
    </c:if>
    <input type="hidden" name="month" value="<c:out value='${month}' />" />
    <c:if test="${not empty state}">
        <input type="hidden" name="state" value="<c:out value='${state}' />" />
    </c:if>
    <c:if test="${not empty role}">
        <input type="hidden" name="role" value="<c:out value='${role}' />" />
    </c:if>
    <button type="submit" class="paw-btn paw-btn-${primary ? 'primary' : 'ghost'} paw-btn-sm"><c:out value="${text}" /></button>
</form>
