<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<!doctype html>
<html>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Parla</title>

    <link rel="icon" type="image/x-icon" href="<c:url value="/assets/images/logo.png"/>">

    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Archivo:wght@400;500;600;700&family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="<c:url value='/assets/bootstrap/css/bootstrap.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/components.css'/>">
</head>
<body class="paw-page" data-tutor-id="${tutorId}">
<div class="paw-container paw-container-wide">

    <a class="paw-detail-back" href="<c:url value='/'/>">&#8592; Volver a los tutores</a>

    <div id="detail-view" hidden>
        <header class="paw-header">
            <span class="paw-eyebrow">Perfil de tutor</span>
            <ui:heading level="1" text="" />
        </header>

        <section class="paw-detail-hero">
            <div class="paw-detail-photo">
                <img data-detail-photo src="" alt="">
            </div>
            <div class="paw-detail-info">
                <div class="paw-detail-langs" data-detail-langs></div>
                <div class="paw-detail-meta" data-detail-meta></div>
                <div class="paw-detail-priceline">
                    <span class="paw-price" data-detail-price></span>
                </div>
            </div>
        </section>

        <section class="paw-detail-section">
            <h2 class="paw-detail-section-title">Sobre las clases</h2>
            <p class="paw-detail-description" data-detail-description></p>
        </section>

        <div class="paw-tutor-panel paw-detail-panel" data-tutor-panel="">
            <div class="paw-tutor-panel-head">
                <h4 class="paw-slotgrid-title">Arrastrá sobre los bloques libres para elegir tu horario</h4>
                <div class="paw-slotgrid-legend">
                    <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-free"></span>libre</span>
                    <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-busy"></span>ocupado</span>
                    <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-sel"></span>tu selección</span>
                </div>
            </div>
            <div data-detail-grid-slot></div>
            <div class="paw-tutor-selection-bar">
                <div class="paw-tutor-selection-label">
                    <span class="paw-eyebrow">Selección</span>
                    <span data-selection-label>Todavía no elegiste un horario</span>
                </div>
                <ui:button text="Inscribirme a esta clase" type="oncolor" htmlType="button" disabled="${true}" />
            </div>
        </div>
    </div>

    <div id="detail-notfound" class="paw-detail-notfound" hidden>
        <ui:heading level="3" text="No encontramos este tutor" />
        <p>Puede que el perfil se haya publicado en otra sesión del navegador.</p>
        <ui:button text="Ver todos los tutores" type="primary" href="${pageContext.request.contextPath}/" />
    </div>

    <%-- ===================== Modal: confirmar inscripción ===================== --%>
    <div class="modal fade" id="modal-enroll" tabindex="-1" aria-labelledby="modal-enroll-label" aria-hidden="true">
        <div class="modal-dialog">
            <div class="modal-content paw-modal-content">
                <div class="modal-header">
                    <h3 class="modal-title paw-modal-title" id="modal-enroll-label">Confirmar inscripción</h3>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button>
                </div>
                <div class="modal-body paw-modal-body">
                    <p class="paw-modal-summary" id="enroll-summary"></p>
                    <div class="paw-field">
                        <label class="paw-field-label" for="enroll-language">Idioma de la clase</label>
                        <select id="enroll-language" class="paw-input"></select>
                    </div>
                    <div class="paw-field">
                        <label class="paw-field-label" for="enroll-email">Tu email</label>
                        <input id="enroll-email" class="paw-input" placeholder="vos@mail.com">
                        <span class="paw-field-hint" id="enroll-email-hint">Te mandamos la confirmación acá</span>
                    </div>
                    <div class="paw-field">
                        <label class="paw-field-label" for="enroll-name">Tu nombre</label>
                        <input id="enroll-name" class="paw-input" placeholder="Ana Pérez">
                    </div>
                </div>
                <div class="modal-footer">
                    <button type="button" class="paw-btn paw-btn-ghost paw-btn-md" data-bs-dismiss="modal">Volver</button>
                    <button type="button" class="paw-btn paw-btn-primary paw-btn-md" id="enroll-confirm" disabled>Confirmar y avisar por mail</button>
                </div>
            </div>
        </div>
    </div>

    <%-- ===================== Modal: mails enviados ===================== --%>
    <div class="modal fade" id="modal-sent" tabindex="-1" aria-labelledby="modal-sent-label" aria-hidden="true">
        <div class="modal-dialog">
            <div class="modal-content paw-modal-content paw-modal-sent">
                <div class="modal-header paw-modal-sent-header">
                    <h3 class="modal-title" id="modal-sent-label">Inscripción registrada · 2 mails enviados</h3>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Cerrar"></button>
                </div>
                <div class="modal-body paw-modal-body" id="sent-mails-body"></div>
            </div>
        </div>
    </div>

    <%-- grilla 0-24 para clonar; tutor-detail.js la acota a la agenda del tutor --%>
    <template id="calendar-grid-template">
        <ui:calendarGrid gridId="detail-grid" mode="view" startHour="0" endHour="24" />
    </template>
</div>

<script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
<script id="tutors-seed" type="application/json"><c:out value="${tutorsJson}" escapeXml="false" /></script>
<script src="<c:url value='/assets/js/parla-store.js'/>"></script>
<script src="<c:url value='/assets/js/tutor-detail.js'/>"></script>
</body>
</html>
