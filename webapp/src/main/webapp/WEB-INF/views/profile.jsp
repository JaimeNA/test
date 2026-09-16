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
<div class="paw-container">

    <a class="paw-detail-back" href="<c:url value='/'/>"><spring:message code="profile.back" /></a>

    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="profile.eyebrow" /></span>
        <spring:message var="profileHeadingText" code="profile.heading" htmlEscape="false" />
        <ui:heading level="1" text="${profileHeadingText}" />
    </header>

    <div class="paw-tabs" data-tabs role="tablist">
        <spring:message var="accountTabText" code="profile.tabs.account" htmlEscape="false" />
        <spring:message var="passwordTabText" code="profile.tabs.password" htmlEscape="false" />
        <spring:message var="classesTabText" code="myclasses.tabLabel" htmlEscape="false" />
        <button type="button" class="paw-tab" id="profile-tab-account" data-tab="account" role="tab"
                aria-selected="${tab == 'account'}" aria-controls="profile-panel-account"><c:out value="${accountTabText}" /></button>
        <button type="button" class="paw-tab" id="profile-tab-password" data-tab="password" role="tab"
                aria-selected="${tab == 'password'}" aria-controls="profile-panel-password"><c:out value="${passwordTabText}" /></button>
        <button type="button" class="paw-tab" id="profile-tab-classes" data-tab="classes" role="tab"
                aria-selected="${tab == 'classes'}" aria-controls="profile-panel-classes"><c:out value="${classesTabText}" /></button>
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
                        <c:set var="currentPhotoUrl" value="/imagenes/${currentUser.profileImageId}" />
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
                <label class="paw-field-label" for="profile-description"><spring:message code="profile.account.descriptionLabel" /></label>
                <spring:message var="descriptionPlaceholder" code="profile.account.descriptionPlaceholder" htmlEscape="false" />
                <form:textarea path="description" id="profile-description" rows="3" cssClass="paw-input"
                               cssErrorClass="paw-input paw-input-error" placeholder="${descriptionPlaceholder}" />
                <form:errors path="description" element="span" cssClass="paw-field-error" />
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
                                   placeholder="${goalPlaceholder}" maxlength="500">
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
                        <option value="<c:out value='${zone}'/>" <c:if test="${editProfileForm.timezone == zone}">selected</c:if>><c:out value="${zone}" /></option>
                    </c:forEach>
                </ui:comboBoxField>
                <span class="paw-field-hint"><spring:message code="profile.account.timezoneHint" /></span>
                <form:errors path="timezone" element="span" cssClass="paw-field-error" />
            </div>

            <%-- locale round-trips as a hidden field: no editable widget yet,
                 so nothing dead shows here. --%>
            <form:hidden path="locale" />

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

    <div class="paw-tab-panel" id="profile-panel-classes" data-tab-panel="classes" role="tabpanel"
         aria-labelledby="profile-tab-classes" <c:if test="${tab != 'classes'}">hidden</c:if>>

        <c:if test="${not empty classActionMessageKey}">
            <div class="paw-form-success" role="status"><spring:message code="${classActionMessageKey}" /></div>
        </c:if>

        <c:choose>
            <c:when test="${empty myClasses}">
                <div class="paw-tutor-empty">
                    <p><spring:message code="myclasses.empty.student" /></p>
                    <spring:message var="findTutorsText" code="myclasses.empty.student.cta" htmlEscape="false" />
                    <ui:button text="${findTutorsText}" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
                </div>
            </c:when>
            <c:otherwise>
                <spring:message var="classesZoneText" code="myclasses.zoneLabel" arguments="${currentUser.timezone}" htmlEscape="false" />
                <p class="paw-field-hint"><c:out value="${classesZoneText}" /></p>
                <div class="paw-myclasses-list">
                    <c:forEach var="row" items="${myClasses}">
                        <div class="paw-myclasses-row">
                            <div class="paw-myclasses-main">
                                <span class="paw-myclasses-with">
                                    <spring:message code="myclasses.withLabel" />
                                    <a href="<c:url value='/tutors/${row.counterpartId}'/>"><c:out value="${row.counterpartName}" /></a>
                                </span>
                                <span class="paw-myclasses-when"><c:out value="${row.whenText}" /></span>
                                <span class="paw-myclasses-lang"><spring:message code="language.${row.language}" /></span>
                                <ui:price amount="${row.price}" />
                                <span class="paw-badge paw-badge-${row.state}"><spring:message code="myclasses.state.${row.state}" /></span>
                            </div>
                            <form method="post" action="<c:url value='/reservations/${row.reservationId}/cancel-student'/>"
                                  class="paw-myclasses-actions" data-confirm-message="<spring:message code='myclasses.actions.confirmCancel' />">
                                <c:if test="${not empty _csrf}">
                                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                </c:if>
                                <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><spring:message code="myclasses.actions.cancel" /></button>
                            </form>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<script src="<c:url value='/assets/js/select.js'/>"></script>
<script src="<c:url value='/assets/js/combobox.js'/>"></script>
<script src="<c:url value='/assets/js/parla.js'/>"></script>
<script src="<c:url value='/assets/js/auth.js'/>"></script>
<script src="<c:url value='/assets/js/tabs.js'/>"></script>
<script src="<c:url value='/assets/js/confirm-submit.js'/>"></script>
<script src="<c:url value='/assets/js/profile.js'/>"></script>
<ui:footer/>
</body>
</html>
