<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>

<%-- The account being edited is always the principal (AGENTS.md: no id in
     the URL, ever). Which tab opens first: the "password" tab when the
     controller sends it back that way (bean-validation errors on the
     password form, or GlobalExceptionHandler after a wrong current
     password), or the "notifications" tab when the controller opens it
     (GET and POST of /profile/notifications, which the bell and the mails link
     to) — "account" otherwise, so a plain GET always lands there. --%>
<c:set var="tab" value="${not empty activeTab ? activeTab : 'account'}" />

<spring:message var="pageTitle" code="profile.pageTitle" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">

    <a class="paw-back-link" href="<c:url value='/'/>"><spring:message code="profile.back" /></a>

    <header class="paw-header">
        <div class="paw-header-row">
            <div class="paw-header-title">
                <span class="paw-eyebrow"><spring:message code="profile.eyebrow" /></span>
                <spring:message var="profileHeadingText" code="profile.heading" htmlEscape="false" />
                <ui:heading level="1" text="${profileHeadingText}" />
            </div>
            <div class="paw-header-action">
                <form method="post" action="<c:url value='/logout'/>" class="paw-profile-logout-form">
                    <c:if test="${not empty _csrf}">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                    </c:if>
                    <spring:message var="logoutText" code="nav.logout" htmlEscape="false" />
                    <ui:button text="${logoutText}" type="outline" size="sm" htmlType="submit" />
                </form>
            </div>
        </div>
    </header>

    <div class="paw-tabs" data-tabs role="tablist">
        <spring:message var="accountTabText" code="profile.tabs.account" htmlEscape="false" />
        <spring:message var="passwordTabText" code="profile.tabs.password" htmlEscape="false" />
        <spring:message var="notificationsTabText" code="profile.tabs.notifications" htmlEscape="false" />
        <button type="button" class="paw-tab" id="profile-tab-account" data-tab="account" role="tab"
                aria-selected="${tab == 'account'}" aria-controls="profile-panel-account"><c:out value="${accountTabText}" /></button>
        <button type="button" class="paw-tab" id="profile-tab-password" data-tab="password" role="tab"
                aria-selected="${tab == 'password'}" aria-controls="profile-panel-password"><c:out value="${passwordTabText}" /></button>
        <button type="button" class="paw-tab" id="profile-tab-notifications" data-tab="notifications" role="tab"
                aria-selected="${tab == 'notifications'}" aria-controls="profile-panel-notifications"><c:out value="${notificationsTabText}" /></button>
    </div>

    <div class="paw-tab-panel" id="profile-panel-account" data-tab-panel="account" role="tabpanel"
         aria-labelledby="profile-tab-account" <c:if test="${tab != 'account'}">hidden</c:if>>

        <form:form method="post" modelAttribute="editProfileForm" enctype="multipart/form-data"
                    action="${pageContext.request.contextPath}/profile"
                    id="profile-account-form" cssClass="paw-auth-form">

            <c:if test="${not empty _csrf}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
            </c:if>

            <div class="paw-form-grid">
            <div class="paw-field paw-form-span">
                <label class="paw-field-label" for="profile-photo-input"><spring:message code="profile.account.photoLabel" /></label>
                <div class="paw-photo-upload">
                    <c:if test="${not empty currentUser.profileImageId}">
                        <c:set var="currentPhotoUrl" value="/images/${currentUser.profileImageId}" />
                    </c:if>
                    <div class="paw-photo-preview" id="profile-photo-preview">
                        <span class="paw-photo-placeholder" <c:if test="${not empty currentPhotoUrl}">hidden</c:if>>
                            <spring:message code="profile.account.photoPlaceholder" />
                        </span>
                        <img id="profile-photo-preview-img" alt=""
                             <c:if test="${not empty currentPhotoUrl}">src="<c:url value='${currentPhotoUrl}'/>"</c:if>
                             <c:if test="${empty currentPhotoUrl}">hidden</c:if>>
                    </div>
                    <div class="paw-photo-upload-actions">
                        <spring:message var="photoTooLargeText" code="profile.account.photoTooLarge" htmlEscape="false" />
                        <input type="file" id="profile-photo-input" name="profilePhoto"
                               accept="image/png,image/jpeg,image/webp" data-max-bytes="${maxPhotoBytes}"
                               data-oversize-message="<c:out value='${photoTooLargeText}'/>" hidden>
                        <spring:message var="chooseImageText" code="profile.account.chooseImage" htmlEscape="false" />
                        <ui:button text="${chooseImageText}" type="ghost" size="sm" htmlType="button" />
                        <span class="paw-field-hint"><spring:message code="profile.account.photoHint" /></span>
                        <form:errors path="profilePhoto" element="span" cssClass="paw-field-error" />
                    </div>
                </div>
            </div>

            <div class="paw-field">
                <label class="paw-field-label" for="profile-name"><spring:message code="profile.account.nameLabel" /></label>
                <spring:message var="namePlaceholder" code="profile.account.namePlaceholder" htmlEscape="false" />
                <form:input path="name" id="profile-name" cssClass="paw-input"
                            cssErrorClass="paw-input paw-input-error" placeholder="${namePlaceholder}"
                            autocomplete="name" />
                <form:errors path="name" element="span" cssClass="paw-field-error" />
            </div>

            <div>
                <spring:message var="nativeLanguageLabel" code="profile.account.nativeLanguageLabel" htmlEscape="false" />
                <ui:selectField id="profile-native-language" name="nativeLanguage" label="${nativeLanguageLabel}">
                    <spring:message var="emptyOptionText" code="profile.account.nativeLanguageEmptyOption" htmlEscape="false" />
                    <option value=""><c:out value="${emptyOptionText}" /></option>
                    <c:forEach var="lang" items="${allLanguages}">
                        <spring:message var="langName" code="language.${lang}" htmlEscape="false" />
                        <spring:message var="langFlag" code="language.${lang}.flag" htmlEscape="false" />
                        <option value="${lang}" data-flag="<c:out value='${langFlag}'/>"
                                ${editProfileForm.nativeLanguage eq lang ? 'selected' : ''}><c:out value="${langName}" /></option>
                    </c:forEach>
                </ui:selectField>
                <form:errors path="nativeLanguage" element="span" cssClass="paw-field-error" />
            </div>

            <div class="paw-field paw-form-span">
                <label class="paw-field-label"><spring:message code="profile.account.languagesLabel" /></label>
                <div class="paw-lang-toggles">
                    <c:forEach var="lang" items="${allLanguages}">
                        <button type="button" class="paw-lang-toggle"
                                data-lang="${lang}"
                                data-flag="<spring:message code='language.${lang}.flag'/>"><span class="paw-lang-flag"></span><spring:message code="language.${lang}" /></button>
                    </c:forEach>
                </div>
                <div class="paw-lang-rows" id="profile-lang-rows">
                    <c:forEach var="lang" items="${allLanguages}">
                        <spring:message var="langFlag" code="language.${lang}.flag" htmlEscape="false" />
                        <div class="paw-lang-row" data-lang-row="${lang}" hidden>
                            <span class="paw-lang-row-name"><span class="paw-lang-flag" style="background-image:url('https://flagcdn.com/w40/<c:out value='${langFlag}'/>.png');"></span><spring:message code="language.${lang}" /></span>
                            <div class="paw-level-toggles">
                                <c:forEach var="lvl" items="${allLevels}">
                                    <button type="button" class="paw-level-toggle"
                                            data-lang="${lang}"
                                            data-level="${lvl}">${lvl}</button>
                                </c:forEach>
                            </div>
                            <spring:message var="goalPlaceholder" code="profile.account.goalPlaceholder" htmlEscape="false" />
                            <input type="text" class="paw-input" data-goal-input data-lang="${lang}"
                                   placeholder="<c:out value='${goalPlaceholder}'/>" maxlength="500">
                        </div>
                    </c:forEach>
                </div>
                <form:errors path="languages*" element="span" cssClass="paw-field-error" />
            </div>

            <div id="profile-lang-dynamic-fields" hidden>
                <c:forEach var="lang" items="${editProfileForm.languages}" varStatus="s">
                    <input type="hidden" name="languages[${s.index}].language" value="<c:out value='${lang.language}'/>">
                    <input type="hidden" name="languages[${s.index}].level" value="<c:out value='${lang.level}'/>">
                    <input type="hidden" name="languages[${s.index}].goal" value="<c:out value='${lang.goal}'/>">
                </c:forEach>
            </div>

            <%-- The clock every hour on the site is shown in, and the one a
                 tutor's agenda is written in. A typeable list: there are some
                 four hundred regions and nobody scrolls to Pacific/Auckland. --%>
            <div>
                <spring:message var="timezoneLabel" code="profile.account.timezoneLabel" htmlEscape="false" />
                <spring:message var="timezonePlaceholder" code="profile.account.timezonePlaceholder" htmlEscape="false" />
                <spring:message var="timezoneNoResults" code="profile.account.timezoneNoResults" htmlEscape="false" />
                <ui:comboBoxField id="profile-timezone" name="timezone" label="${timezoneLabel}"
                                  placeholder="${timezonePlaceholder}" noResultsText="${timezoneNoResults}">
                    <c:forEach var="zone" items="${allTimezones}">
                        <option value="<c:out value='${zone}'/>" <c:if test="${editProfileForm.timezone == zone}">selected</c:if>><c:out value="${paw:zoneName(zone, pageContext.response.locale)}" /></option>
                    </c:forEach>
                </ui:comboBoxField>
                <span class="paw-field-hint"><spring:message code="profile.account.timezoneHint" /></span>
                <form:errors path="timezone" element="span" cssClass="paw-field-error" />
            </div>

            <%-- The language the whole site (and every mail) is shown in for
                 this account: it overrides whatever the browser asks for. --%>
            <div>
                <spring:message var="siteLanguageLabel" code="profile.account.siteLanguageLabel" htmlEscape="false" />
                <ui:selectField id="profile-locale" name="locale" label="${siteLanguageLabel}">
                    <c:forEach var="appLocale" items="${allLocales}">
                        <spring:message var="appLocaleName" code="appLocale.${appLocale}" htmlEscape="false" />
                        <option value="${appLocale}" ${editProfileForm.locale eq appLocale ? 'selected' : ''}><c:out value="${appLocaleName}" /></option>
                    </c:forEach>
                </ui:selectField>
                <span class="paw-field-hint"><spring:message code="profile.account.siteLanguageHint" /></span>
                <form:errors path="locale" element="span" cssClass="paw-field-error" />
            </div>

            <div class="paw-newtutor-footer paw-form-span">
                <spring:message var="cancelBtnText" code="profile.account.cancelBtn" htmlEscape="false" />
                <ui:button text="${cancelBtnText}" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
                <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="profile-account-save">
                    <spring:message code="profile.account.saveBtn" />
                </button>
            </div>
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

            <div class="paw-form-grid paw-form-grid-narrow">
            <div class="paw-field paw-form-span">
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
            
            <div class="paw-newtutor-footer paw-form-span">
                <spring:message var="passwordCancelBtnText" code="profile.password.cancelBtn" htmlEscape="false" />
                <ui:button text="${passwordCancelBtnText}" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
                <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="profile-password-save">
                    <spring:message code="profile.password.saveBtn" />
                </button>
            </div>
            </div>
        </form:form>
    </div>

    <div class="paw-tab-panel" id="profile-panel-notifications" data-tab-panel="notifications" role="tabpanel"
         aria-labelledby="profile-tab-notifications" <c:if test="${tab != 'notifications'}">hidden</c:if>>

        <c:url var="notificationsAction" value="/profile/notifications" />
        <form:form method="post" modelAttribute="notificationPreferencesForm"
                    action="${notificationsAction}"
                    id="profile-notifications-form" cssClass="paw-auth-form">

            <c:if test="${not empty _csrf}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
            </c:if>

            <div class="paw-notif-panel">
            <p class="paw-notif-intro"><spring:message code="profile.notifications.intro" /></p>

            <div class="paw-notif-list">
                <label class="paw-category-card" for="profile-notify-reservations">
                    <form:checkbox path="reservations" id="profile-notify-reservations" cssClass="paw-sr-only" />
                    <div class="paw-category-card-body">
                        <div class="paw-category-icon" aria-hidden="true">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line></svg>
                        </div>
                        <div class="paw-notif-text">
                            <span class="paw-category-title"><spring:message code="profile.notifications.reservations.label" /></span>
                            <span class="paw-notif-hint"><spring:message code="profile.notifications.reservations.hint" /></span>
                        </div>
                    <div class="paw-category-check" aria-hidden="true">
                        <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
                            <polyline points="20 6 9 17 4 12"></polyline>
                        </svg>
                    </div>
                    </div>
                </label>
                <label class="paw-category-card" for="profile-notify-cancellations">
                    <form:checkbox path="cancellations" id="profile-notify-cancellations" cssClass="paw-sr-only" />
                    <div class="paw-category-card-body">
                        <div class="paw-category-icon" aria-hidden="true">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><line x1="15" y1="9" x2="9" y2="15"></line><line x1="9" y1="9" x2="15" y2="15"></line></svg>
                        </div>
                        <div class="paw-notif-text">
                            <span class="paw-category-title"><spring:message code="profile.notifications.cancellations.label" /></span>
                            <span class="paw-notif-hint"><spring:message code="profile.notifications.cancellations.hint" /></span>
                        </div>
                    <div class="paw-category-check" aria-hidden="true">
                        <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
                            <polyline points="20 6 9 17 4 12"></polyline>
                        </svg>
                    </div>
                    </div>
                </label>
                <label class="paw-category-card" for="profile-notify-reminders">
                    <form:checkbox path="reminders" id="profile-notify-reminders" cssClass="paw-sr-only" />
                    <div class="paw-category-card-body">
                        <div class="paw-category-icon" aria-hidden="true">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>
                        </div>
                        <div class="paw-notif-text">
                            <span class="paw-category-title"><spring:message code="profile.notifications.reminders.label" /></span>
                            <span class="paw-notif-hint"><spring:message code="profile.notifications.reminders.hint" /></span>
                        </div>
                    <div class="paw-category-check" aria-hidden="true">
                        <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
                            <polyline points="20 6 9 17 4 12"></polyline>
                        </svg>
                    </div>
                    </div>
                </label>
                <label class="paw-category-card" for="profile-notify-reviews">
                    <form:checkbox path="reviews" id="profile-notify-reviews" cssClass="paw-sr-only" />
                    <div class="paw-category-card-body">
                        <div class="paw-category-icon" aria-hidden="true">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon></svg>
                        </div>
                        <div class="paw-notif-text">
                            <span class="paw-category-title"><spring:message code="profile.notifications.reviews.label" /></span>
                            <span class="paw-notif-hint"><spring:message code="profile.notifications.reviews.hint" /></span>
                        </div>
                    <div class="paw-category-check" aria-hidden="true">
                        <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
                            <polyline points="20 6 9 17 4 12"></polyline>
                        </svg>
                    </div>
                    </div>
                </label>
            </div>

            <p class="paw-notif-always">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">
                    <rect x="3" y="11" width="18" height="11" rx="2" ry="2"></rect><path d="M7 11V7a5 5 0 0 1 10 0v4"></path>
                </svg>
                <spring:message code="profile.notifications.alwaysSent" />
            </p>

            <div class="paw-newtutor-footer paw-form-span">
                <spring:message var="notificationsCancelBtnText" code="profile.notifications.cancelBtn" htmlEscape="false" />
                <ui:button text="${notificationsCancelBtnText}" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
                <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="profile-notifications-save">
                    <spring:message code="profile.notifications.saveBtn" />
                </button>
            </div>
            </div>
        </form:form>
    </div>
</div>

<script src="<c:url value='/assets/js/select.js'/>"></script>
<script src="<c:url value='/assets/js/combobox.js'/>"></script>
<script src="<c:url value='/assets/js/parla.js'/>"></script>
<script src="<c:url value='/assets/js/auth.js'/>"></script>
<script src="<c:url value='/assets/js/tabs.js'/>"></script>
<script src="<c:url value='/assets/js/profile.js'/>"></script>
<ui:footer/>
</body>
</html>
