<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<spring:message var="pageTitle" code="forgotPassword.title" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />

<body class="paw-page">
    <ui:navbar />

    <div class="paw-container">
        <div class="paw-auth-wrap">

            <div class="paw-auth-card">

                <c:if test="${not empty tokenError}">
                    <div class="paw-alert paw-alert-error" role="alert">
                        <spring:message code="forgotPassword.invalidToken" />
                    </div>
                </c:if>

                <a class="paw-auth-back" href="<c:url value='/'/>">
                    <spring:message code="forgotPassword.back" />
                </a>

                <header class="paw-header">
                    <span class="paw-eyebrow">
                        <spring:message code="forgotPassword.eyebrow" />
                    </span>

                    <spring:message var="forgotPasswordHeading"
                        code="forgotPassword.heading"
                        htmlEscape="false" />
                    <ui:heading level="1" text="${forgotPasswordHeading}" />

                    <p class="paw-subtitle">
                        <spring:message code="forgotPassword.message" />
                    </p>
                </header>

                <c:url var="resetPasswordUrl" value="/forgot-password" />
                <form modelAttribute="forgotPasswordForm" action="${resetPasswordUrl}" method="post" class="paw-auth-form">

                    <input type="hidden"
                        name="${_csrf.parameterName}"
                        value="${_csrf.token}" />

                    <div class="paw-field">
                        <label class="paw-field-label" for="forgot-email">
                            <spring:message code="forgotPassword.email.label" />
                        </label>

                        <spring:message var="forgotEmailPlaceholder"
                            code="forgotPassword.email.placeholder" />

                        <input type="email"
                            id="forgot-email"
                            name="email"
                            value="<c:out value='${userEmail}'/>"
                            class="paw-input"
                            placeholder="${forgotEmailPlaceholder}"
                            autocomplete="email"
                            required />
                    </div>

                    <c:if test="${not empty error}">
                        <div class="paw-field-error" role="alert">
                            <spring:message code="UserNotFound.authForm.email" />
                        </div>
                    </c:if>

                    <div class="paw-newtutor-footer">
                        <spring:message var="cancelBtnText"
                            code="forgotPassword.back" />
                        <ui:button
                            text="${cancelBtnText}"
                            type="ghost"
                            size="md"
                            href="${pageContext.request.contextPath}/" />

                        <button type="submit"
                            class="paw-btn paw-btn-primary paw-btn-md">
                            <spring:message code="forgotPassword.submit" />
                        </button>
                    </div>
                </form>
            </div>
        </div>
    </div>

    <script src="<c:url value='/assets/js/parla.js'/>"></script>
    <script src="<c:url value='/assets/js/auth.js'/>"></script>

    <ui:footer />
</body>

</html>
