<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="notification" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.Notification"
             description="the notification to show" %>

<%-- One notification of the bell. Opening it is a POST (it marks it as read),
     so the card is a form with a single button, the same shape as the actions
     of classesList.tag. The text is not stored: it is written here, from the
     type, with the actor and the class time in the viewer's language and zone.
     The actor is user-written text, so it only ever goes through c:out. --%>

<c:set var="messageCode" value="notification.type.${notification.type}${notification.recurring ? '.recurring' : ''}" />
<c:set var="classTime" value="" />
<c:if test="${not empty notification.classTime}">
    <c:set var="classTime"><ui:dateTimeRange from="${notification.classTime}" zone="${currentUser.timezone}" /></c:set>
</c:if>
<spring:message var="text" code="${messageCode}" htmlEscape="false">
    <spring:argument value="${notification.actor.name}" />
    <spring:argument value="${fn:trim(classTime)}" />
</spring:message>

<form method="post" action="<c:url value='/notifications/${notification.notificationId}/open'/>" class="paw-notification-form">
    <button type="submit" class="paw-notification-card <c:if test="${not notification.read}">paw-notification-card-unread</c:if>">
        <c:if test="${not notification.read}">
            <span class="paw-sr-only"><spring:message code="notification.unread" /></span>
        </c:if>
        <span class="paw-notification-text"><c:out value="${text}" /></span>
        <span class="paw-notification-time"><ui:dateTimeRange from="${notification.createdAt}" zone="${currentUser.timezone}" /></span>
    </button>
</form>
