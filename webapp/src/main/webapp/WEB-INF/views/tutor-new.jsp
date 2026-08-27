<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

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

    <form id="new-tutor-form" class="paw-newtutor-form">
        <div class="paw-field">
            <label class="paw-field-label">Foto de perfil</label>
            <div class="paw-photo-upload">
                <div class="paw-photo-preview" id="nt-photo-preview">
                    <span class="paw-photo-placeholder">Foto</span>
                    <img id="nt-photo-preview-img" alt="" hidden>
                </div>
                <div class="paw-photo-upload-actions">
                    <input type="file" id="nt-photo-input" accept="image/png,image/jpeg,image/webp" hidden>
                    <ui:button text="Elegir imagen" type="ghost" size="sm" htmlType="button" />
                    <span class="paw-field-hint">JPG, PNG o WEBP. Se muestra recortada al cuadrado.</span>
                </div>
            </div>
        </div>

        <div class="paw-newtutor-basics">
            <div class="paw-field">
                <label class="paw-field-label" for="nt-name">Nombre y apellido</label>
                <input id="nt-name" class="paw-input" placeholder="Ana Pérez">
            </div>
            <div class="paw-field">
                <label class="paw-field-label" for="nt-email">Email de contacto</label>
                <input id="nt-email" class="paw-input" placeholder="ana@mail.com">
            </div>
            <div class="paw-field">
                <label class="paw-field-label" for="nt-price">Precio por hora</label>
                <input id="nt-price" type="number" min="0" step="100" value="7000" class="paw-input">
            </div>
        </div>

        <div class="paw-field">
            <label class="paw-field-label">Idiomas que enseño — marcá el nivel más bajo y el más alto de cada uno</label>
            <div class="paw-lang-toggles">
                <button type="button" class="paw-lang-toggle" data-lang="Inglés" data-flag="gb"><span class="paw-lang-flag"></span>Inglés</button>
                <button type="button" class="paw-lang-toggle" data-lang="Portugués" data-flag="br"><span class="paw-lang-flag"></span>Portugués</button>
                <button type="button" class="paw-lang-toggle" data-lang="Italiano" data-flag="it"><span class="paw-lang-flag"></span>Italiano</button>
                <button type="button" class="paw-lang-toggle" data-lang="Francés" data-flag="fr"><span class="paw-lang-flag"></span>Francés</button>
                <button type="button" class="paw-lang-toggle" data-lang="Alemán" data-flag="de"><span class="paw-lang-flag"></span>Alemán</button>
            </div>
            <div class="paw-lang-rows" id="nt-lang-rows">
                <c:forEach var="langName" items="${fn:split('Inglés,Portugués,Italiano,Francés,Alemán', ',')}"
                           varStatus="langStatus">
                    <c:set var="flagCode" value="${fn:split('gb,br,it,fr,de', ',')[langStatus.index]}" />
                    <div class="paw-lang-row" data-lang-row="${langName}" hidden>
                        <span class="paw-lang-row-name"><span class="paw-lang-flag" style="background-image:url('https://flagcdn.com/w40/${flagCode}.png');"></span><c:out value="${langName}"/></span>
                        <div class="paw-level-toggles">
                            <c:forEach var="lvl" items="${fn:split('A1,A2,B1,B2,C1,C2', ',')}">
                                <button type="button" class="paw-level-toggle" data-lang="${langName}" data-level="${lvl}"><c:out value="${lvl}"/></button>
                            </c:forEach>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </div>

        <div class="paw-newtutor-modality-row">
            <div class="paw-field">
                <span class="paw-field-label">Modalidad</span>
                <div class="paw-modality-toggles">
                    <button type="button" class="paw-mode-toggle paw-mode-toggle-active" id="nt-mode-virtual" data-modality="Virtual">Virtual</button>
                    <button type="button" class="paw-mode-toggle" id="nt-mode-presencial" data-modality="Presencial">Presencial</button>
                </div>
            </div>
            <div class="paw-field" id="nt-address-field" hidden>
                <label class="paw-field-label" for="nt-address">Dirección donde doy clase</label>
                <input id="nt-address" class="paw-input" placeholder="Av. Corrientes 1234, CABA">
            </div>
        </div>

        <div class="paw-field">
            <label class="paw-field-label" for="nt-description">Descripción</label>
            <textarea id="nt-description" class="paw-input" rows="3" placeholder="Contá cómo son tus clases"></textarea>
        </div>

        <div class="paw-field">
            <div class="paw-newtutor-avail-head">
                <label class="paw-field-label">Mis horarios — arrastrá para marcar, volvé a arrastrar para borrar</label>
                <div class="paw-newtutor-hours">
                    <span class="paw-eyebrow">Mi agenda va de</span>
                    <select id="nt-start-hour" class="paw-input paw-input-sm"></select>
                    <span>a</span>
                    <select id="nt-end-hour" class="paw-input paw-input-sm"></select>
                    <span class="paw-newtutor-avail-count" id="nt-avail-count">0 h marcadas</span>
                </div>
            </div>
            <ui:calendarGrid gridId="edit-new" mode="edit" startHour="0" endHour="24" />
        </div>

        <div class="paw-form-error" id="nt-error" hidden></div>

        <div class="paw-newtutor-footer">
            <ui:button text="Cancelar" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
            <button type="button" class="paw-btn paw-btn-primary paw-btn-md" id="nt-save">Publicar perfil</button>
        </div>
    </form>
</div>

<script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
<script src="<c:url value='/assets/js/parla-store.js'/>"></script>
<script src="<c:url value='/assets/js/tutor-new.js'/>"></script>
</body>
</html>
