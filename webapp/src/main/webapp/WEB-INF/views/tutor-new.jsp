<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<!doctype html>
<html>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><spring:message code="tutor.new.pageTitle" /> · Parla</title>

    <link rel="icon" type="image/x-icon" href="<c:url value='/assets/images/logo.png'/>">

    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Archivo:wght@400;500;600;700&family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="<c:url value='/assets/bootstrap/css/bootstrap.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/components.css'/>">
</head>
<body class="paw-page">
<div class="paw-container paw-newtutor-page">

    <a class="paw-detail-back" href="<c:url value='/'/>"><spring:message code="tutor.new.back" /></a>

    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="tutor.new.eyebrow" /></span>
        <spring:message var="newTutorHeadingText" code="tutor.new.heading" />
        <ui:heading level="1" text="${newTutorHeadingText}" />
    </header>

    <form:form method="post" modelAttribute="tutorPublishForm" enctype="multipart/form-data"
               id="new-tutor-form" cssClass="paw-newtutor-form">

        <div class="paw-field">
            <label class="paw-field-label" for="nt-photo-input"><spring:message code="tutor.new.photoLabel" /></label>
            <div class="paw-photo-upload">
                <div class="paw-photo-preview" id="nt-photo-preview">
                    <span class="paw-photo-placeholder"><spring:message code="tutor.new.photoPlaceholder" /></span>
                    <img id="nt-photo-preview-img" alt="" hidden>
                </div>
                <div class="paw-photo-upload-actions">
                    <input type="file" id="nt-photo-input" name="profilePhoto"
                           accept="image/png,image/jpeg,image/webp" data-max-bytes="${maxPhotoBytes}" hidden>
                    <spring:message var="chooseImageText" code="tutor.new.chooseImage" />
                    <ui:button text="${chooseImageText}" type="ghost" size="sm" htmlType="button" />
                    <span class="paw-field-hint"><spring:message code="tutor.new.photoHint" /></span>
                    <form:errors path="profilePhoto" element="span" cssClass="paw-field-error" />
                </div>
            </div>
        </div>

        <div class="paw-newtutor-basics">
            <div class="paw-field">
                <label class="paw-field-label" for="nt-name"><spring:message code="tutor.new.nameLabel" /></label>
                <spring:message var="namePlaceholder" code="tutor.new.namePlaceholder" />
                <form:input path="name" id="nt-name" cssClass="paw-input"
                            cssErrorClass="paw-input paw-input-error" placeholder="${namePlaceholder}" />
                <form:errors path="name" element="span" cssClass="paw-field-error" />
            </div>
            <div class="paw-field">
                <label class="paw-field-label" for="nt-email"><spring:message code="tutor.new.emailLabel" /></label>
                <spring:message var="emailPlaceholder" code="tutor.new.emailPlaceholder" />
                <form:input path="email" id="nt-email" type="email" cssClass="paw-input"
                            cssErrorClass="paw-input paw-input-error" placeholder="${emailPlaceholder}" />
                <form:errors path="email" element="span" cssClass="paw-field-error" />
            </div>
            <div class="paw-field">
                <label class="paw-field-label" for="nt-price"><spring:message code="tutor.new.priceLabel" /></label>
                <form:input path="hourlyRate" id="nt-price" type="number" min="0" step="0.01"
                            cssClass="paw-input" cssErrorClass="paw-input paw-input-error" />
                <form:errors path="hourlyRate" element="span" cssClass="paw-field-error" />
            </div>
        </div>

        <div class="paw-field">
            <label class="paw-field-label"><spring:message code="tutor.new.languagesLabel" /></label>
            <div class="paw-lang-toggles">
                <c:forEach var="lang" items="${allLanguages}">
                    <button type="button" class="paw-lang-toggle"
                            data-lang="${lang}"
                            data-flag="<spring:message code='language.${lang}.flag'/>"><span class="paw-lang-flag"></span><spring:message code="language.${lang}" /></button>
                </c:forEach>
            </div>
            <div class="paw-lang-rows" id="nt-lang-rows">
                <c:forEach var="lang" items="${allLanguages}">
                    <spring:message var="langFlag" code="language.${lang}.flag" />
                    <div class="paw-lang-row" data-lang-row="${lang}" hidden>
                        <span class="paw-lang-row-name"><span class="paw-lang-flag" style="background-image:url('https://flagcdn.com/w40/<c:out value='${langFlag}'/>.png');"></span><spring:message code="language.${lang}" /></span>
                        <div class="paw-level-toggles">
                            <c:forEach var="lvl" items="${allLevels}">
                                <button type="button" class="paw-level-toggle"
                                        data-lang="${lang}"
                                        data-level="${lvl}">${lvl}</button>
                            </c:forEach>
                        </div>
                    </div>
                </c:forEach>
            </div>
            <form:errors path="languages*" element="span" cssClass="paw-field-error" />
        </div>

        <div class="paw-newtutor-modality-row">
            <div class="paw-field">
                <span class="paw-field-label"><spring:message code="tutor.new.modalityLabel" /></span>
                <div class="paw-modality-toggles">
                    <button type="button" class="paw-mode-toggle" id="nt-mode-virtual" data-modality="VIRTUAL"><spring:message code="modality.VIRTUAL" /></button>
                    <button type="button" class="paw-mode-toggle" id="nt-mode-presencial" data-modality="PRESENCIAL"><spring:message code="modality.PRESENCIAL" /></button>
                </div>
                <form:errors path="modalities" element="span" cssClass="paw-field-error" />
            </div>
            <div class="paw-field" id="nt-address-field" <c:if test="${!tutorPublishForm.modalities.contains('PRESENCIAL')}">hidden</c:if>>
                <label class="paw-field-label" for="nt-address"><spring:message code="tutor.new.addressLabel" /></label>
                <spring:message var="addressPlaceholder" code="tutor.new.addressPlaceholder" />
                <form:input path="address" id="nt-address" cssClass="paw-input"
                            cssErrorClass="paw-input paw-input-error" placeholder="${addressPlaceholder}" />
                <form:errors path="address" element="span" cssClass="paw-field-error" />
            </div>
        </div>

        <div class="paw-field">
            <label class="paw-field-label" for="nt-description"><spring:message code="tutor.new.descriptionLabel" /></label>
            <spring:message var="descPlaceholder" code="tutor.new.descriptionPlaceholder" />
            <form:textarea path="presentation" id="nt-description" rows="3" cssClass="paw-input"
                           cssErrorClass="paw-input paw-input-error" placeholder="${descPlaceholder}" />
            <form:errors path="presentation" element="span" cssClass="paw-field-error" />
        </div>

        <div class="paw-field">
            <div class="paw-newtutor-avail-head">
                <label class="paw-field-label"><spring:message code="tutor.new.hoursLabel" /></label>
                <div class="paw-newtutor-hours">
                    <span class="paw-eyebrow"><spring:message code="tutor.new.agendaRange" /></span>
                    <spring:message var="startAria" code="tutor.new.agendaStartAria" />
                    <select id="nt-start-hour" class="paw-input paw-input-sm" aria-label="${startAria}"></select>
                    <span><spring:message code="tutor.new.agendaTo" /></span>
                    <spring:message var="endAria" code="tutor.new.agendaEndAria" />
                    <select id="nt-end-hour" class="paw-input paw-input-sm" aria-label="${endAria}"></select>
                    <span class="paw-newtutor-avail-count" id="nt-avail-count"><spring:message code="tutor.new.hoursSelected" arguments="0" /></span>
                </div>
            </div>
            <ui:calendarGrid gridId="edit-new" mode="edit" startHour="0" endHour="24" />
            <form:errors path="availability" element="span" cssClass="paw-field-error" />
        </div>

        <div id="nt-dynamic-fields" hidden>
            <c:forEach var="m" items="${tutorPublishForm.modalities}">
                <input type="hidden" name="modalities" value="<c:out value='${m}'/>">
            </c:forEach>
            <c:forEach var="slot" items="${tutorPublishForm.availability}">
                <input type="hidden" name="availability" value="<c:out value='${slot}'/>">
            </c:forEach>
            <c:forEach var="lang" items="${tutorPublishForm.languages}" varStatus="s">
                <input type="hidden" name="languages[${s.index}].language" value="<c:out value='${lang.language}'/>">
                <input type="hidden" name="languages[${s.index}].minLevel" value="<c:out value='${lang.minLevel}'/>">
                <input type="hidden" name="languages[${s.index}].maxLevel" value="<c:out value='${lang.maxLevel}'/>">
            </c:forEach>
        </div>

        <div class="paw-newtutor-footer">
            <spring:message var="cancelBtnText" code="tutor.new.cancelBtn" />
            <ui:button text="${cancelBtnText}" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
            <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="nt-save"><spring:message code="tutor.new.saveBtn" /></button>
        </div>
    </form:form>
</div>

<script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
<script src="<c:url value='/assets/js/parla.js'/>"></script>
<script src="<c:url value='/assets/js/tutor-new.js'/>"></script>
</body>
</html>
