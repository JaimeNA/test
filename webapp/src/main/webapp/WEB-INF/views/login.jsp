<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<spring:message var="pageTitle" code="login.pageTitle" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">
<div class="paw-auth-wrap">

    <div class="paw-auth-card">
    <a class="paw-auth-back" href="<c:url value='/'/>"><spring:message code="login.to.home" /></a>
    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="login.eyebrow" /></span>
        <spring:message var="loginHeadingText" code="login.heading" htmlEscape="false" />
        <ui:heading level="1" text="${loginHeadingText}" />
        <p class="paw-subtitle"><spring:message code="login.subtitle" /></p>
    </header>

    <%-- Spring Security's default failure URL is "/login?error" with no
         value, so the "error" request parameter is present but an empty
         string: JSTL's empty operator treats "" as empty too, so
         "not empty param.error" was always false and this alert never
         rendered. Check presence (!= null), not emptiness. --%>
    <c:if test="${param.error != null}">
        <div class="paw-alert paw-alert-error" role="alert">
            <spring:message code="login.error" />
        </div>
    </c:if>
    <c:if test="${param.logout != null}">
        <div class="paw-alert paw-alert-success" role="status">
            <spring:message code="login.logoutSuccess" />
        </div>
    </c:if>

    <form:form method="post" modelAttribute="loginForm"
               action="${pageContext.request.contextPath}/login"
               id="login-form" cssClass="paw-auth-form">

        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />

        <div class="paw-field">
            <label class="paw-field-label" for="login-email"><spring:message code="login.emailLabel" /></label>
            <spring:message var="emailPlaceholder" code="login.emailPlaceholder" />
            <form:input path="email" id="login-email" cssClass="paw-input"
                        cssErrorClass="paw-input paw-input-error" placeholder="${emailPlaceholder}"
                        autocomplete="email" />
            <form:errors path="email" element="span" cssClass="paw-field-error" />
        </div>

        <div class="paw-field">
            <label class="paw-field-label" for="login-password"><spring:message code="login.passwordLabel" /></label>
            <div class="paw-password-wrap">
                <spring:message var="passwordPlaceholder" code="login.passwordPlaceholder" />
                <form:password path="password" id="login-password" cssClass="paw-input"
                               cssErrorClass="paw-input paw-input-error" placeholder="${passwordPlaceholder}"
                               autocomplete="current-password" />
                <spring:message var="showPasswordAria" code="login.password.show.ariaLabel" />
                <button type="button" class="paw-password-toggle" id="login-password-toggle"
                        data-toggle-target="login-password"
                        aria-label="${showPasswordAria}">
                    <span class="paw-icon paw-icon-eye" aria-hidden="true"></span>
                </button>
            </div>
            <form:errors path="password" element="span" cssClass="paw-field-error" />
        </div>

        <div class="paw-field paw-field-inline">
            <label class="paw-checkbox-label" for="login-remember">
                <form:checkbox path="rememberMe" id="login-remember" cssClass="paw-checkbox" />
                <spring:message code="login.rememberMe" />
            </label>
            <!--
            <a class="paw-inline-link" href="<c:url value='/forgot-password'/>">
                <spring:message code="login.forgotPassword" />
            </a>
            -->
        </div>

        <div class="paw-newtutor-footer">
            <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="login-submit">
                <spring:message code="login.submitBtn" />
            </button>
        </div>
    </form:form>

    <p class="paw-auth-footer">
        <spring:message code="login.noAccount" />
        <a href="<c:url value='/register'/>"><spring:message code="login.registerLink" /></a>
    </p>
    </div>
</div>
</div>

<script src="<c:url value='/assets/js/parla.js'/>"></script>
<script src="<c:url value='/assets/js/auth.js'/>"></script>
<ui:footer/>
</body>
</html>
