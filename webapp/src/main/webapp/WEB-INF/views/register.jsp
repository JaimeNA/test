<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
        <%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
            <%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
                <%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

                    <spring:message var="pageTitle" code="register.pageTitle" htmlEscape="false" />
                    <ui:pageHead title="${pageTitle}" />

                    <body class="paw-page">
                        <ui:navbar />
                        <div class="paw-container">
                            <div class="paw-auth-wrap">

                                <div class="paw-auth-card">
                                    <a class="paw-auth-back" href="<c:url value='/'/>">
                                        <spring:message code="register.to.home" />
                                    </a>
                                    <header class="paw-header">
                                        <span class="paw-eyebrow">
                                            <spring:message code="register.eyebrow" />
                                        </span>
                                        <spring:message var="registerHeadingText" code="register.heading" htmlEscape="false" />
                                        <ui:heading level="1" text="${registerHeadingText}" />
                                        <p class="paw-subtitle">
                                            <spring:message code="register.subtitle" />
                                        </p>
                                    </header>

                                    <form:form method="post" modelAttribute="registerForm" enctype="multipart/form-data"
                                        action="${pageContext.request.contextPath}/register" id="register-form"
                                        cssClass="paw-auth-form">

                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />

                                        <div class="paw-form-grid">
                                            <div class="paw-field">
                                                <label class="paw-field-label" for="reg-name">
                                                    <spring:message code="register.name.label" />
                                                </label>
                                                <spring:message var="namePlaceholder"
                                                    code="register.name.placeholder" />
                                                <form:input path="name" id="reg-name" cssClass="paw-input"
                                                    cssErrorClass="paw-input paw-input-error"
                                                    placeholder="${namePlaceholder}" autocomplete="name" />
                                                <form:errors path="name" element="span" cssClass="paw-field-error" />
                                            </div>

                                            <div class="paw-field">
                                                <label class="paw-field-label" for="reg-email">
                                                    <spring:message code="register.email.label" />
                                                </label>
                                                <spring:message var="emailPlaceholder"
                                                    code="register.email.placeholder" />
                                                <form:input path="email" id="reg-email" type="email"
                                                    cssClass="paw-input" cssErrorClass="paw-input paw-input-error"
                                                    placeholder="${emailPlaceholder}" autocomplete="email" />
                                                <form:errors path="email" element="span" cssClass="paw-field-error" />
                                            </div>

                                            <div class="paw-field">
                                                <label class="paw-field-label" for="reg-password">
                                                    <spring:message code="register.password.label" />
                                                </label>
                                                <div class="paw-password-wrap">
                                                    <spring:message var="passwordPlaceholder"
                                                        code="register.password.placeholder" />
                                                    <form:password path="password" id="reg-password"
                                                        cssClass="paw-input" cssErrorClass="paw-input paw-input-error"
                                                        placeholder="${passwordPlaceholder}"
                                                        autocomplete="new-password" />
                                                    <spring:message var="showPasswordAria"
                                                        code="login.password.show.ariaLabel" />
                                                    <spring:message var="hidePasswordAria"
                                                        code="login.password.hide.ariaLabel" />
                                                    <button type="button" class="paw-password-toggle"
                                                        data-toggle-target="reg-password"
                                                        data-show-label="${showPasswordAria}"
                                                        data-hide-label="${hidePasswordAria}"
                                                        aria-label="${showPasswordAria}">
                                                        <span class="paw-icon paw-icon-eye" aria-hidden="true"></span>
                                                    </button>
                                                </div>
                                                <span class="paw-field-hint">
                                                    <spring:message code="register.password.help" />
                                                </span>
                                                <form:errors path="password" element="span"
                                                    cssClass="paw-field-error" />
                                            </div>
                                            <div class="paw-field">
                                                <label class="paw-field-label" for="reg-confirmPassword">
                                                    <spring:message code="register.confirmPassword.label" />
                                                </label>
                                                <div class="paw-password-wrap">
                                                    <spring:message var="confirmPasswordPlaceholder"
                                                        code="register.confirmPassword.placeholder" />
                                                    <form:password path="confirmPassword" id="reg-confirmPassword"
                                                        cssClass="paw-input" cssErrorClass="paw-input paw-input-error"
                                                        placeholder="${confirmPasswordPlaceholder}"
                                                        autocomplete="new-password" />
                                                    <button type="button" class="paw-password-toggle"
                                                        data-toggle-target="reg-confirmPassword"
                                                        data-show-label="${showPasswordAria}"
                                                        data-hide-label="${hidePasswordAria}"
                                                        aria-label="${showPasswordAria}">
                                                        <span class="paw-icon paw-icon-eye" aria-hidden="true"></span>
                                                    </button>
                                                </div>
                                                <form:errors path="confirmPassword" element="span"
                                                    cssClass="paw-field-error" />
                                            </div>

                                            <hr class="paw-divider paw-form-span" />
                                            <p class="paw-field-hint paw-extra-heading paw-form-span">
                                                <spring:message code="register.extraData.heading" />
                                            </p>

                                            <div class="paw-field paw-form-span">
                                                <label class="paw-field-label" for="reg-photo-input">
                                                    <spring:message code="register.photo.label" />
                                                </label>
                                                <div class="paw-photo-upload">
                                                    <div class="paw-photo-preview" id="reg-photo-preview">
                                                        <span class="paw-photo-placeholder">
                                                            <spring:message code="register.photo.placeholder" />
                                                        </span>
                                                        <img id="reg-photo-preview-img" alt="" hidden>
                                                    </div>
                                                    <div class="paw-photo-upload-actions">
                                                        <spring:message var="regPhotoTooLargeText"
                                                            code="register.photo.photoTooLarge" htmlEscape="false" />
                                                        <input type="file" id="reg-photo-input" name="profilePhoto"
                                                            accept="image/png,image/jpeg,image/webp"
                                                            data-max-bytes="${maxPhotoBytes}"
                                                            data-oversize-message="<c:out value='${regPhotoTooLargeText}'/>"
                                                            hidden>
                                                        <spring:message var="regChooseImageText"
                                                            code="register.photo.chooseImage" htmlEscape="false" />
                                                        <ui:button text="${regChooseImageText}" type="ghost" size="sm"
                                                            htmlType="button" />
                                                        <span class="paw-field-hint">
                                                            <spring:message code="register.photo.photoHint" />
                                                        </span>
                                                        <form:errors path="profilePhoto" element="span"
                                                            cssClass="paw-field-error" />
                                                    </div>
                                                </div>
                                            </div>

                                            <div class="paw-field paw-form-span">
                                                <label class="paw-field-label" for="reg-description">
                                                    <spring:message code="register.description.label" />
                                                </label>
                                                <spring:message var="descriptionPlaceholder"
                                                    code="register.description.placeholder" />
                                                <form:input path="description" id="reg-description" cssClass="paw-input"
                                                    cssErrorClass="paw-input paw-input-error"
                                                    placeholder="${descriptionPlaceholder}" />
                                                <form:errors path="description" element="span"
                                                    cssClass="paw-field-error" />
                                            </div>
                                        </div>

                                        <div class="paw-newtutor-footer">
                                            <spring:message var="cancelBtnText" code="register.cancelBtn" />
                                            <ui:button text="${cancelBtnText}" type="ghost" size="md"
                                                href="${pageContext.request.contextPath}/" />
                                            <button type="submit" class="paw-btn paw-btn-primary paw-btn-md"
                                                id="register-submit">
                                                <spring:message code="register.submitBtn" />
                                            </button>
                                        </div>
                                    </form:form>

                                    <p class="paw-auth-footer">
                                        <spring:message code="register.alreadyHasAccount" />
                                        <a href="<c:url value='/login'/>">
                                            <spring:message code="register.loginLink" />
                                        </a>
                                    </p>
                                </div>
                            </div>
                        </div>

                        <script src="<c:url value='/assets/js/parla.js'/>"></script>
                        <script src="<c:url value='/assets/js/auth.js'/>"></script>
                        <script src="<c:url value='/assets/js/register.js'/>"></script>
                        <ui:footer />
                    </body>

                    </html>