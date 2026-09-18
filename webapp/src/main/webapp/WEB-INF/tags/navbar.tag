<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>

<%-- Site-wide navbar: every screen includes this, once, right after <body>.
     Auth-aware links render via <sec:authorize>, never a Java-computed
     boolean, per CLAUDE.md. Active section: a plain path comparison against
     servletPath, which is the path the dispatcher matched (web.xml maps it
     at "/"), so no controller has to tell the navbar where it is.

     The account dropdown (H7.9) opens/closes via Bootstrap's own
     data-bs-toggle="dropdown" (bootstrap.bundle.min.js is already loaded on
     every page): no new JS, only a re-skin of .dropdown-menu/.dropdown-item
     in components.css. currentUser comes from CurrentUserAdvice, a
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
            <div class="paw-navbar-sections">
                <a class="paw-navbar-link <c:if test="${section == '/'}">paw-navbar-link-active</c:if>"
                   <c:if test="${section == '/'}">aria-current="page"</c:if>
                   href="<c:url value='/'/>"><spring:message code="nav.tutors" /></a>
                <sec:authorize access="isAuthenticated()">
                    <a class="paw-navbar-link <c:if test="${section == '/classes'}">paw-navbar-link-active</c:if>"
                       <c:if test="${section == '/classes'}">aria-current="page"</c:if>
                       href="<c:url value='/classes'/>"><spring:message code="nav.classes" /></a>
                </sec:authorize>
            </div>
        </div>
        <div class="paw-navbar-links">
            <sec:authorize access="isAnonymous()">
                <a class="paw-navbar-link" href="<c:url value='/login'/>"><spring:message code="nav.login" /></a>
                <a class="paw-navbar-link" href="<c:url value='/register'/>"><spring:message code="nav.register" /></a>
            </sec:authorize>
            <sec:authorize access="isAuthenticated()">
                <spring:message var="accountMenuAria" code="nav.accountMenuAria" htmlEscape="false" />
                <div class="dropdown">
                    <button type="button" class="paw-navbar-avatar-toggle" data-bs-toggle="dropdown"
                            aria-expanded="false" aria-label="${accountMenuAria}">
                        <c:if test="${not empty currentUser.profileImageId}">
                            <c:set var="avatarUrl" value="/imagenes/${currentUser.profileImageId}" />
                        </c:if>
                        <c:choose>
                            <c:when test="${not empty avatarUrl}">
                                <img src="<c:url value='${avatarUrl}'/>" alt="">
                            </c:when>
                            <c:otherwise>
                                <span class="paw-navbar-avatar-initial"><c:out value="${fn:toUpperCase(fn:substring(currentUser.name, 0, 1))}" /></span>
                            </c:otherwise>
                        </c:choose>
                    </button>
                    <ul class="dropdown-menu dropdown-menu-end paw-navbar-dropdown">
                        <li>
                            <a class="dropdown-item" href="<c:url value='/profile'/>"><spring:message code="nav.myProfile" /></a>
                        </li>
                        <li>
                            <sec:authorize access="hasRole('ROLE_TUTOR')">
                                <a class="dropdown-item" href="<c:url value='/tutor/profile/edit'/>"><spring:message code="nav.myTutorProfile" /></a>
                            </sec:authorize>
                            <sec:authorize access="!hasRole('ROLE_TUTOR')">
                                <a class="dropdown-item" href="<c:url value='/nuevo-tutor'/>"><spring:message code="tutors.publishBtn" /></a>
                            </sec:authorize>
                        </li>
                        <li>
                            <form method="post" action="<c:url value='/logout'/>" class="paw-navbar-logout-form">
                                <%-- CSRF is off today (T2.2 pending); _csrf won't be in the
                                     request, so this stays empty and harmless until then. --%>
                                <c:if test="${not empty _csrf}">
                                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                                </c:if>
                                <button type="submit" class="dropdown-item">
                                    <spring:message code="nav.logout" />
                                </button>
                            </form>
                        </li>
                    </ul>
                </div>
            </sec:authorize>
        </div>
    </div>
</nav>
