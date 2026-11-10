<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- Site-wide navbar: every screen includes this, once, right after <body>.
     Auth-aware links render via <sec:authorize>, never a Java-computed
     boolean, per AGENTS.md. Active section: a plain path comparison against
     servletPath, which is the path the dispatcher matched (web.xml maps it
     at "/"), so no controller has to tell the navbar where it is.

     The avatar is a plain link to /profile (H7.9): clicking the profile
     photo takes the user straight to their profile page, where the logout
     action lives instead. currentUser comes from CurrentUserAdvice, a
     @ControllerAdvice model attribute on every request, so it is always
     available here regardless of which controller rendered the page. --%>

<c:set var="section" value="${pageContext.request.servletPath}" />

<nav class="paw-navbar">
    <div class="paw-navbar-inner">
        <div class="paw-navbar-start">
            <a class="paw-navbar-brand" href="<c:url value='/'/>">
                <img src="<c:url value='/assets/images/logo.svg'/>" alt="" width="32" height="32">
                <span>Parla</span>
            </a>
        </div>
        <div class="paw-navbar-links">
            <div class="paw-navbar-sections">
                <sec:authorize access="isAuthenticated()">
                    <a class="paw-navbar-link <c:if test="${section == '/classes' and param.tab != 'TUTOR'}">paw-navbar-link-active</c:if>"
                       <c:if test="${section == '/classes' and param.tab != 'TUTOR'}">aria-current="page"</c:if>
                       href="<c:url value='/classes?tab=STUDENT'/>"><spring:message code="nav.myTutors" /></a>
                    <sec:authorize access="hasRole('ROLE_TUTOR')">
                        <a class="paw-navbar-link <c:if test="${section == '/classes' and param.tab == 'TUTOR'}">paw-navbar-link-active</c:if>"
                           <c:if test="${section == '/classes' and param.tab == 'TUTOR'}">aria-current="page"</c:if>
                           href="<c:url value='/classes?tab=TUTOR'/>"><spring:message code="nav.myStudents" /></a>
                    </sec:authorize>
                    <sec:authorize access="!hasRole('ROLE_TUTOR')">
                        <a class="paw-navbar-link <c:if test="${section == '/new-tutor'}">paw-navbar-link-active</c:if>"
                           <c:if test="${section == '/new-tutor'}">aria-current="page"</c:if>
                           href="<c:url value='/new-tutor'/>"><spring:message code="nav.becomeTutor" /></a>
                    </sec:authorize>
                    <sec:authorize access="hasRole('ROLE_ADMIN')">
                        <a class="paw-navbar-link <c:if test="${section == '/review-reports'}">paw-navbar-link-active</c:if>"
                        <c:if test="${section == '/review-reports'}">aria-current="page"</c:if>
                        href="<c:url value='/review-reports'/>"><spring:message code="nav.adminReviewReports" /></a>
                        <a class="paw-navbar-link <c:if test="${section == '/admin'}">paw-navbar-link-active</c:if>"
                        <c:if test="${section == '/admin'}">aria-current="page"</c:if>
                        href="<c:url value='/admin'/>"><spring:message code="nav.adminPanel" /></a>
                    </sec:authorize>
                </sec:authorize>
            </div>
            <sec:authorize access="isAnonymous()">
                <a class="paw-navbar-link" href="<c:url value='/login'/>"><spring:message code="nav.login" /></a>
                <a class="paw-navbar-link" href="<c:url value='/register'/>"><spring:message code="nav.register" /></a>
            </sec:authorize>
            <sec:authorize access="isAuthenticated()">
                <ui:notificationBell />
                <sec:authorize access="!hasRole('ROLE_UNVERIFIED')">
                    <spring:message var="calendarText" code="calendar.navbar.aria" htmlEscape="false" />
                    <a class="paw-navbar-avatar-toggle <c:if test="${section == '/calendar' or section == '/calendar/month'}">paw-navbar-link-active</c:if>"
                       <c:if test="${section == '/calendar' or section == '/calendar/month'}">aria-current="page"</c:if>
                       href="<c:url value='/calendar'/>" aria-label="<c:out value='${calendarText}'/>">
                        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                             stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">
                            <rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect>
                            <line x1="16" y1="2" x2="16" y2="6"></line>
                            <line x1="8" y1="2" x2="8" y2="6"></line>
                            <line x1="3" y1="10" x2="21" y2="10"></line>
                        </svg>
                    </a>
                </sec:authorize>
                <spring:message var="myProfileText" code="nav.myProfile" htmlEscape="false" />
                <a class="paw-navbar-avatar-toggle" href="<c:url value='/profile'/>" aria-label="<c:out value='${myProfileText}'/>">
                    <c:if test="${not empty currentUser.profileImageId}">
                        <c:set var="avatarUrl" value="/images/${currentUser.profileImageId}" />
                    </c:if>
                    <c:choose>
                        <c:when test="${not empty avatarUrl}">
                            <img src="<c:url value='${avatarUrl}'/>" alt="">
                        </c:when>
                        <c:otherwise>
                            <span class="paw-navbar-avatar-initial"><c:out value="${fn:toUpperCase(fn:substring(currentUser.name, 0, 1))}" /></span>
                        </c:otherwise>
                    </c:choose>
                </a>
            </sec:authorize>
        </div>
    </div>
</nav>
