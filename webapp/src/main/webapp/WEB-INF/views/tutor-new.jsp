<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- Idiomas ofrecidos: codigo (lo que viaja al server, = enum Language),
     etiqueta visible y bandera, en el mismo orden. --%>
<c:set var="langCodes" value="${fn:split('EN,PT,IT,FR,DE', ',')}" />
<c:set var="langLabels" value="${fn:split('Inglés,Portugués,Italiano,Francés,Alemán', ',')}" />
<c:set var="langFlags" value="${fn:split('gb,br,it,fr,de', ',')}" />
<c:set var="levels" value="${fn:split('A1,A2,B1,B2,C1,C2', ',')}" />

<!doctype html>
<html>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Publicá tu perfil · Parla</title>

    <link rel="icon" type="image/x-icon" href="<c:url value="/assets/images/logo.png"/>">

    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Archivo:wght@400;500;600;700&family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="<c:url value='/assets/bootstrap/css/bootstrap.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/components.css'/>">
</head>
<body class="paw-page" data-ctx="${pageContext.request.contextPath}">
<div class="paw-container paw-newtutor-page">

    <a class="paw-detail-back" href="<c:url value='/'/>">&#8592; Volver a los tutores</a>

    <header class="paw-header">
        <span class="paw-eyebrow">Reserva de clases</span>
        <ui:heading level="1" text="Publicá tu perfil de tutor" />
    </header>

    <form:form method="post" modelAttribute="tutorPublishForm" enctype="multipart/form-data"
               id="new-tutor-form" cssClass="paw-newtutor-form">

        <div class="paw-field">
            <label class="paw-field-label" for="nt-photo-input">Foto de perfil</label>
            <div class="paw-photo-upload">
                <div class="paw-photo-preview" id="nt-photo-preview">
                    <span class="paw-photo-placeholder">Foto</span>
                    <img id="nt-photo-preview-img" alt="" hidden>
                </div>
                <div class="paw-photo-upload-actions">
                    <input type="file" id="nt-photo-input" name="profilePhoto"
                           accept="image/png,image/jpeg,image/webp" data-max-bytes="${maxPhotoBytes}" hidden>
                    <ui:button text="Elegir imagen" type="ghost" size="sm" htmlType="button" />
                    <span class="paw-field-hint">JPG, PNG o WEBP, hasta 5 MB. Se muestra recortada al cuadrado.</span>
                    <form:errors path="profilePhoto" element="span" cssClass="paw-field-error" />
                </div>
            </div>
        </div>

        <div class="paw-newtutor-basics">
            <div class="paw-field">
                <label class="paw-field-label" for="nt-name">Nombre y apellido *</label>
                <form:input path="name" id="nt-name" cssClass="paw-input"
                            cssErrorClass="paw-input paw-input-error" placeholder="Ana Pérez" />
                <form:errors path="name" element="span" cssClass="paw-field-error" />
            </div>
            <div class="paw-field">
                <label class="paw-field-label" for="nt-email">Email de contacto *</label>
                <form:input path="email" id="nt-email" type="email" cssClass="paw-input"
                            cssErrorClass="paw-input paw-input-error" placeholder="ana@mail.com" />
                <form:errors path="email" element="span" cssClass="paw-field-error" />
            </div>
            <div class="paw-field">
                <label class="paw-field-label" for="nt-price">Precio por hora *</label>
                <form:input path="hourlyRate" id="nt-price" type="number" min="0" step="100"
                            cssClass="paw-input" cssErrorClass="paw-input paw-input-error" />
                <form:errors path="hourlyRate" element="span" cssClass="paw-field-error" />
            </div>
        </div>

        <div class="paw-field">
            <label class="paw-field-label">Idiomas que enseño — marcá el nivel más bajo y el más alto de cada uno *</label>
            <div class="paw-lang-toggles">
                <c:forEach var="i" begin="0" end="${fn:length(langCodes) - 1}">
                    <button type="button" class="paw-lang-toggle"
                            data-lang="<c:out value='${langCodes[i]}'/>"
                            data-flag="<c:out value='${langFlags[i]}'/>"><span class="paw-lang-flag"></span><c:out value="${langLabels[i]}"/></button>
                </c:forEach>
            </div>
            <div class="paw-lang-rows" id="nt-lang-rows">
                <c:forEach var="i" begin="0" end="${fn:length(langCodes) - 1}">
                    <div class="paw-lang-row" data-lang-row="<c:out value='${langCodes[i]}'/>" hidden>
                        <span class="paw-lang-row-name"><span class="paw-lang-flag" style="background-image:url('https://flagcdn.com/w40/<c:out value='${langFlags[i]}'/>.png');"></span><c:out value="${langLabels[i]}"/></span>
                        <div class="paw-level-toggles">
                            <c:forEach var="lvl" items="${levels}">
                                <button type="button" class="paw-level-toggle"
                                        data-lang="<c:out value='${langCodes[i]}'/>"
                                        data-level="<c:out value='${lvl}'/>"><c:out value="${lvl}"/></button>
                            </c:forEach>
                        </div>
                    </div>
                </c:forEach>
            </div>
            <form:errors path="languages*" element="span" cssClass="paw-field-error" />
        </div>

        <div class="paw-newtutor-modality-row">
            <div class="paw-field">
                <span class="paw-field-label">Modalidad *</span>
                <div class="paw-modality-toggles">
                    <button type="button" class="paw-mode-toggle" id="nt-mode-virtual" data-modality="VIRTUAL">Virtual</button>
                    <button type="button" class="paw-mode-toggle" id="nt-mode-presencial" data-modality="PRESENCIAL">Presencial</button>
                </div>
                <form:hidden path="modality" id="nt-modality" />
                <form:errors path="modality" element="span" cssClass="paw-field-error" />
            </div>
            <div class="paw-field" id="nt-address-field" <c:if test="${tutorPublishForm.modality != 'PRESENCIAL'}">hidden</c:if>>
                <label class="paw-field-label" for="nt-address">Dirección donde doy clase</label>
                <form:input path="address" id="nt-address" cssClass="paw-input"
                            cssErrorClass="paw-input paw-input-error" placeholder="Av. Corrientes 1234, CABA" />
                <form:errors path="address" element="span" cssClass="paw-field-error" />
            </div>
        </div>

        <div class="paw-field">
            <label class="paw-field-label" for="nt-description">Descripción *</label>
            <form:textarea path="presentation" id="nt-description" rows="3" cssClass="paw-input"
                           cssErrorClass="paw-input paw-input-error" placeholder="Contá cómo son tus clases" />
            <form:errors path="presentation" element="span" cssClass="paw-field-error" />
        </div>

        <div class="paw-field">
            <div class="paw-newtutor-avail-head">
                <label class="paw-field-label">Mis horarios — arrastrá para marcar, volvé a arrastrar para borrar *</label>
                <div class="paw-newtutor-hours">
                    <span class="paw-eyebrow">Mi agenda va de</span>
                    <select id="nt-start-hour" class="paw-input paw-input-sm" aria-label="Hora de inicio de la agenda"></select>
                    <span>a</span>
                    <select id="nt-end-hour" class="paw-input paw-input-sm" aria-label="Hora de fin de la agenda"></select>
                    <span class="paw-newtutor-avail-count" id="nt-avail-count">0 h marcadas</span>
                </div>
            </div>
            <ui:calendarGrid gridId="edit-new" mode="edit" startHour="0" endHour="24" />
            <form:errors path="availability" element="span" cssClass="paw-field-error" />
        </div>

        <%-- Idiomas y horarios elegidos: los reescribe tutor-new.js antes de
             enviar, y el server los vuelve a pintar acá si el alta falla, para
             no perder lo ya cargado. --%>
        <div id="nt-dynamic-fields" hidden>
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
            <ui:button text="Cancelar" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
            <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="nt-save">Publicar perfil</button>
        </div>
    </form:form>
</div>

<script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
<script src="<c:url value='/assets/js/parla-store.js'/>"></script>
<script src="<c:url value='/assets/js/tutor-new.js'/>"></script>
</body>
</html>
