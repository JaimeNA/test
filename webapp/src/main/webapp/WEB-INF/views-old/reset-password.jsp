<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<spring:message var="pageTitle" code="resetPassword.title" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />

<body class="paw-page">
    <ui:navbar />

    <div class="paw-container">
        <div class="paw-auth-wrap">

            <div class="paw-auth-card">

                <a class="paw-auth-back" href="<c:url value='/'/>">
                    <spring:message code="resetPassword.back" />
                </a>

                <header class="paw-header">
                    <span class="paw-eyebrow">
                        <spring:message code="resetPassword.eyebrow" />
                    </span>

                    <spring:message var="resetPasswordHeadingText"
                        code="resetPassword.heading"
                        htmlEscape="false" />

                    <ui:heading level="1" text="${resetPasswordHeadingText}" />

                    <p class="paw-subtitle">
                        <spring:message code="resetPassword.subtitle" />
                    </p>
                </header>

                <form:form method="post"
                    modelAttribute="resetPasswordForm"
                    action="${pageContext.request.contextPath}/reset-password"
                    id="reset-password-form"
                    cssClass="paw-auth-form">

                    <input type="hidden"
                        name="${_csrf.parameterName}"
                        value="${_csrf.token}" />

                    <form:hidden path="token" />

                    <div class="paw-form-grid">

                        <div class="paw-field paw-form-span">
                            <label class="paw-field-label" for="reset-newPassword">
                                <spring:message code="resetPassword.newPassword.label" />
                            </label>

                            <div class="paw-password-wrap">
                                <spring:message var="newPasswordPlaceholder"
                                    code="resetPassword.newPassword.placeholder"
                                    htmlEscape="false" />

                                <form:password
                                    path="newPassword"
                                    id="reset-newPassword"
                                    cssClass="paw-input"
                                    cssErrorClass="paw-input paw-input-error"
                                    placeholder="${newPasswordPlaceholder}"
                                    autocomplete="new-password" />

                                <spring:message var="showPasswordAria"
                                    code="login.password.show.ariaLabel" />

                                <spring:message var="hidePasswordAria"
                                    code="login.password.hide.ariaLabel" />

                                <button type="button"
                                    class="paw-password-toggle"
                                    data-toggle-target="reset-newPassword"
                                    data-show-label="${showPasswordAria}"
                                    data-hide-label="${hidePasswordAria}"
                                    aria-label="${showPasswordAria}">
                                    <span class="paw-icon paw-icon-eye"
                                        aria-hidden="true"></span>
                                </button>
                            </div>

                            <span class="paw-field-hint">
                                <spring:message code="resetPassword.newPassword.help" />
                            </span>

                            <form:errors
                                path="newPassword"
                                element="span"
                                cssClass="paw-field-error" />
                        </div>

                        <div class="paw-field paw-form-span">
                            <label class="paw-field-label" for="reset-confirmNewPassword">
                                <spring:message code="resetPassword.confirmNewPassword.label" />
                            </label>

                            <div class="paw-password-wrap">
                                <spring:message var="confirmPasswordPlaceholder"
                                    code="resetPassword.confirmNewPassword.placeholder"
                                    htmlEscape="false" />

                                <form:password
                                    path="confirmNewPassword"
                                    id="reset-confirmNewPassword"
                                    cssClass="paw-input"
                                    cssErrorClass="paw-input paw-input-error"
                                    placeholder="${confirmPasswordPlaceholder}"
                                    autocomplete="new-password" />

                                <button type="button"
                                    class="paw-password-toggle"
                                    data-toggle-target="reset-confirmNewPassword"
                                    data-show-label="${showPasswordAria}"
                                    data-hide-label="${hidePasswordAria}"
                                    aria-label="${showPasswordAria}">
                                    <span class="paw-icon paw-icon-eye"
                                        aria-hidden="true"></span>
                                </button>
                            </div>

                            <form:errors
                                path="confirmNewPassword"
                                element="span"
                                cssClass="paw-field-error" />
                        </div>

                    </div>

                    <div class="paw-newtutor-footer">

                        <spring:message var="cancelBtnText"
                            code="resetPassword.cancelBtn"
                            htmlEscape="false" />

                        <ui:button
                            text="${cancelBtnText}"
                            type="ghost"
                            size="md"
                            href="${pageContext.request.contextPath}/" />

                        <button type="submit"
                            class="paw-btn paw-btn-primary paw-btn-md"
                            id="reset-password-submit">
                            <spring:message code="resetPassword.submitBtn" />
                        </button>

                    </div>

                </form:form>

            </div>
        </div>
    </div>

    <script src="<c:url value='/assets/js/parla.js'/>"></script>
    <script src="<c:url value='/assets/js/auth.js'/>"></script>

    <ui:footer />
</body>

</html>
