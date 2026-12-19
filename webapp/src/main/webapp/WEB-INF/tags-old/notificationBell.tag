<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- The navbar's notification bell. The data comes from the model
     (notifications, unreadNotificationCount), put there by
     NotificationsInterceptor on every page of a signed-in user. The dropdown
     is Bootstrap's (loaded by footer.tag), which already closes it on an
     outside click or Escape and keeps aria-expanded in sync: no script of
     our own. auto-close="outside" so pressing "mark all as read" or reading
     the list does not close it from under the cursor. --%>

<c:set var="unread" value="${empty unreadNotificationCount ? 0 : unreadNotificationCount}" />
<spring:message var="bellText" code="notification.bell.aria" htmlEscape="false">
    <spring:argument value="${unread}" />
</spring:message>

<div class="dropdown">
    <button type="button" class="paw-navbar-avatar-toggle paw-notification-toggle"
            data-bs-toggle="dropdown" data-bs-auto-close="outside" aria-expanded="false"
            aria-label="<c:out value='${bellText}'/>">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
             stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">
            <path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"></path>
            <path d="M13.73 21a2 2 0 0 1-3.46 0"></path>
        </svg>
        <c:if test="${unread > 0}">
            <span class="paw-badge paw-badge-unread"><c:out value="${unread}" /></span>
        </c:if>
    </button>
    <div class="dropdown-menu dropdown-menu-end paw-notification-menu">
        <div class="paw-notification-header">
            <strong><spring:message code="notification.title" /></strong>
            <div class="paw-notification-header-actions">
                <c:if test="${unread > 0}">
                    <spring:message var="markAllReadText" code="notification.markAllRead" htmlEscape="false" />
                    <form method="post" action="<c:url value='/notifications/read-all'/>">
                        <input type="hidden" name="returnTo" value="<c:out value='${pageContext.request.servletPath}'/>" />
                        <ui:button text="${markAllReadText}" type="ghost" size="sm" htmlType="submit" />
                    </form>
                </c:if>
                <spring:message var="notificationSettingsText" code="notification.settings" htmlEscape="false" />
                <a class="paw-notification-settings" href="<c:url value='/profile/notifications'/>"
                   aria-label="<c:out value='${notificationSettingsText}'/>" title="<c:out value='${notificationSettingsText}'/>">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">
                        <circle cx="12" cy="12" r="3"></circle>
                        <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h0a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51h0a1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v0a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"></path>
                    </svg>
                </a>
            </div>
        </div>
        <c:choose>
            <c:when test="${empty notifications}">
                <div class="paw-tutor-empty paw-tutor-empty-compact">
                    <p><spring:message code="notification.empty" /></p>
                    <spring:message var="findTutorsText" code="myclasses.empty.student.cta" htmlEscape="false" />
                    <ui:button text="${findTutorsText}" type="ghost" size="sm" href="${pageContext.request.contextPath}/" />
                </div>
            </c:when>
            <c:otherwise>
                <c:forEach var="notification" items="${notifications}">
                    <ui:notificationCard notification="${notification}" />
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>
</div>
