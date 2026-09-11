<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- The account being edited is always the principal (CLAUDE.md: no id in
     the URL, ever). Which tab opens first: the "password" tab when the
     controller sends it back that way (bean-validation errors on the
     password form, or GlobalExceptionHandler after a wrong current
     password) — "account" otherwise, so a plain GET always lands there. --%>
<c:set var="tab" value="${not empty activeTab ? activeTab : 'account'}" />

<spring:message var="pageTitle" code="profile.pageTitle" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container paw-auth-page">

    <a class="paw-detail-back" href="<c:url value='/'/>"><spring:message code="profile.back" /></a>

    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="profile.eyebrow" /></span>
        <spring:message var="profileHeadingText" code="profile.heading" htmlEscape="false" />
        <ui:heading level="1" text="${profileHeadingText}" />
    </header>

    <div class="paw-tabs" data-tabs role="tablist">
        <spring:message var="accountTabText" code="profile.tabs.account" htmlEscape="false" />
        <spring:message var="passwordTabText" code="profile.tabs.password" htmlEscape="false" />
        <button type="button" class="paw-tab" id="profile-tab-account" data-tab="account" role="tab"
                aria-selected="${tab == 'account'}" aria-controls="profile-panel-account"><c:out value="${accountTabText}" /></button>
        <button type="button" class="paw-tab" id="profile-tab-password" data-tab="password" role="tab"
                aria-selected="${tab == 'password'}" aria-controls="profile-panel-password"><c:out value="${passwordTabText}" /></button>
    </div>

    <div class="paw-tab-panel" id="profile-panel-account" data-tab-panel="account" role="tabpanel"
         aria-labelledby="profile-tab-account" <c:if test="${tab != 'account'}">hidden</c:if>>

        <form:form method="post" modelAttribute="editProfileForm"
                    action="${pageContext.request.contextPath}/profile"
                    id="profile-account-form" cssClass="paw-auth-form">

            <c:if test="${not empty _csrf}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
            </c:if>

            <div class="paw-field">
                <label class="paw-field-label" for="profile-name"><spring:message code="profile.account.nameLabel" /></label>
                <spring:message var="namePlaceholder" code="profile.account.namePlaceholder" htmlEscape="false" />
                <form:input path="name" id="profile-name" cssClass="paw-input"
                            cssErrorClass="paw-input paw-input-error" placeholder="${namePlaceholder}"
                            autocomplete="name" />
                <form:errors path="name" element="span" cssClass="paw-field-error" />
            </div>

            <div class="paw-field">
                <label class="paw-field-label" for="profile-description"><spring:message code="profile.account.descriptionLabel" /></label>
                <spring:message var="descriptionPlaceholder" code="profile.account.descriptionPlaceholder" htmlEscape="false" />
                <form:textarea path="description" id="profile-description" rows="3" cssClass="paw-input"
                               cssErrorClass="paw-input paw-input-error" placeholder="${descriptionPlaceholder}" />
                <form:errors path="description" element="span" cssClass="paw-field-error" />
            </div>

            <%-- locale/timezone round-trip as hidden fields: no editable widget
                 yet (H5.2 adds a real IANA picker), so nothing dead shows here. --%>
            <form:hidden path="locale" />
            <form:hidden path="timezone" />

            <div class="paw-newtutor-footer">
                <spring:message var="cancelBtnText" code="profile.account.cancelBtn" htmlEscape="false" />
                <ui:button text="${cancelBtnText}" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
                <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="profile-account-save">
                    <spring:message code="profile.account.saveBtn" />
                </button>
            </div>
        </form:form>
    </div>

    <div class="paw-tab-panel" id="profile-panel-password" data-tab-panel="password" role="tabpanel"
         aria-labelledby="profile-tab-password" <c:if test="${tab != 'password'}">hidden</c:if>>

        <c:if test="${not empty passwordError}">
            <div class="paw-form-error"><spring:message code="profile.password.incorrect" /></div>
        </c:if>

        <form:form method="post" modelAttribute="changePasswordForm"
                    action="${pageContext.request.contextPath}/profile/password"
                    id="profile-password-form" cssClass="paw-auth-form">

            <c:if test="${not empty _csrf}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
            </c:if>

            <spring:message var="showPasswordAria" code="login.password.show.ariaLabel" htmlEscape="false" />
            <spring:message var="hidePasswordAria" code="login.password.hide.ariaLabel" htmlEscape="false" />

            <div class="paw-field">
                <label class="paw-field-label" for="profile-current-password"><spring:message code="profile.password.currentLabel" /></label>
                <div class="paw-password-wrap">
                    <form:password path="currentPassword" id="profile-current-password" cssClass="paw-input"
                                    cssErrorClass="paw-input paw-input-error" autocomplete="current-password" />
                    <button type="button" class="paw-password-toggle" data-toggle-target="profile-current-password"
                            data-show-label="${showPasswordAria}" data-hide-label="${hidePasswordAria}"
                            aria-label="${showPasswordAria}">
                        <span class="paw-icon paw-icon-eye" aria-hidden="true"></span>
                    </button>
                </div>
                <form:errors path="currentPassword" element="span" cssClass="paw-field-error" />
            </div>

            <div class="paw-field">
                <label class="paw-field-label" for="profile-new-password"><spring:message code="profile.password.newLabel" /></label>
                <div class="paw-password-wrap">
                    <form:password path="newPassword" id="profile-new-password" cssClass="paw-input"
                                    cssErrorClass="paw-input paw-input-error" autocomplete="new-password" />
                    <button type="button" class="paw-password-toggle" data-toggle-target="profile-new-password"
                            data-show-label="${showPasswordAria}" data-hide-label="${hidePasswordAria}"
                            aria-label="${showPasswordAria}">
                        <span class="paw-icon paw-icon-eye" aria-hidden="true"></span>
                    </button>
                </div>
                <span class="paw-field-hint"><spring:message code="profile.password.newHint" /></span>
                <form:errors path="newPassword" element="span" cssClass="paw-field-error" />
            </div>

            <div class="paw-field">
                <label class="paw-field-label" for="profile-confirm-password"><spring:message code="profile.password.confirmLabel" /></label>
                <div class="paw-password-wrap">
                    <form:password path="confirmNewPassword" id="profile-confirm-password" cssClass="paw-input"
                                    cssErrorClass="paw-input paw-input-error" autocomplete="new-password" />
                    <button type="button" class="paw-password-toggle" data-toggle-target="profile-confirm-password"
                            data-show-label="${showPasswordAria}" data-hide-label="${hidePasswordAria}"
                            aria-label="${showPasswordAria}">
                        <span class="paw-icon paw-icon-eye" aria-hidden="true"></span>
                    </button>
                </div>
                <form:errors path="confirmNewPassword" element="span" cssClass="paw-field-error" />
            </div>

            <div class="paw-newtutor-footer">
                <spring:message var="passwordCancelBtnText" code="profile.password.cancelBtn" htmlEscape="false" />
                <ui:button text="${passwordCancelBtnText}" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
                <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="profile-password-save">
                    <spring:message code="profile.password.saveBtn" />
                </button>
            </div>
        </form:form>
    </div>
</div>

<script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
<script src="<c:url value='/assets/js/parla.js'/>"></script>
<script src="<c:url value='/assets/js/auth.js'/>"></script>
<script src="<c:url value='/assets/js/profile.js'/>"></script>
<ui:footer/>
</body>
</html>
