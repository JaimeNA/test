<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<!doctype html>
<html>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Tutores de idiomas</title>

    <link rel="icon" type="image/x-icon" href="<c:url value="/assets/images/logo.png"/>">

    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Archivo:wght@400;500;600;700&family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="<c:url value='/assets/bootstrap/css/bootstrap.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/components.css'/>">
</head>
<body class="paw-page">
<div class="paw-container paw-container-wide">

    <header class="paw-header paw-header-split">
        <div class="paw-header-titles">
            <span class="paw-eyebrow">MVP · reserva de clases</span>
            <ui:heading level="1" text="Tutores de idiomas." />
        </div>
        <ui:button text="Publicar mi perfil de tutor" type="primary" modalTarget="modal-new-tutor" />
    </header>

    <section class="paw-filters">
        <div class="paw-filters-bar">
            <span class="paw-eyebrow">Búsqueda y filtros</span>
            <button type="button" class="paw-btn paw-btn-outline" id="toggle-filters" aria-expanded="true" aria-controls="filters-panel">
                <span id="toggle-filters-label">Ocultar filtros</span><span class="paw-chevron" id="toggle-filters-chevron">▲</span>
            </button>
        </div>
        <div class="paw-filters-panel" id="filters-panel">
            <input type="search" id="filter-query" class="paw-input paw-filters-search" placeholder="Buscar por nombre o palabra clave">

            <div class="paw-filters-grid">
                <div class="paw-field">
                    <span class="paw-field-label">Idioma</span>
                    <select id="filter-language" class="paw-input">
                        <option value="">Todos</option>
                        <option value="Inglés">Inglés</option>
                        <option value="Portugués">Portugués</option>
                        <option value="Italiano">Italiano</option>
                        <option value="Francés">Francés</option>
                        <option value="Alemán">Alemán</option>
                    </select>
                </div>
                <div class="paw-field">
                    <span class="paw-field-label">Nivel</span>
                    <select id="filter-level" class="paw-input">
                        <option value="">Todos</option>
                        <option value="A1">A1</option>
                        <option value="A2">A2</option>
                        <option value="B1">B1</option>
                        <option value="B2">B2</option>
                        <option value="C1">C1</option>
                        <option value="C2">C2</option>
                    </select>
                </div>
                <div class="paw-field">
                    <span class="paw-field-label">Modalidad</span>
                    <select id="filter-modality" class="paw-input">
                        <option value="">Todas</option>
                        <option value="Virtual">Virtual</option>
                        <option value="Presencial">Presencial</option>
                    </select>
                </div>
                <div class="paw-field">
                    <span class="paw-field-label">Disponible</span>
                    <div class="paw-filters-day-band">
                        <select id="filter-day" class="paw-input">
                            <option value="">Cualquier día</option>
                            <option value="0">Lunes</option>
                            <option value="1">Martes</option>
                            <option value="2">Miércoles</option>
                            <option value="3">Jueves</option>
                            <option value="4">Viernes</option>
                            <option value="5">Sábado</option>
                            <option value="6">Domingo</option>
                        </select>
                        <select id="filter-band" class="paw-input">
                            <option value="">Toda hora</option>
                            <option value="am">Mañana</option>
                            <option value="pm">Tarde</option>
                            <option value="nt">Noche</option>
                        </select>
                    </div>
                </div>
                <div class="paw-field">
                    <span class="paw-field-label">Precio máximo por hora</span>
                    <input type="range" id="filter-price" min="2000" max="16000" step="500" value="16000" class="paw-range">
                    <span class="paw-filters-price-label" id="filter-price-label">Hasta $ 16.000</span>
                </div>
            </div>

            <div class="paw-filters-footer">
                <span id="filters-results-label">5 tutores encontrados</span>
                <button type="button" class="paw-btn paw-btn-link" id="clear-filters">Limpiar filtros</button>
            </div>
        </div>
    </section>

    <div class="paw-tutor-list" id="tutor-list">
        <c:forEach var="t" items="${tutors}">
            <ui:tutorCard tutor="${t}" />
        </c:forEach>
    </div>
    <div class="paw-tutor-empty" id="tutor-list-empty" hidden>Ningún tutor coincide con los filtros.</div>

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

    <%-- ===================== Modal: publicar perfil de tutor ===================== --%>
    <div class="modal fade" id="modal-new-tutor" tabindex="-1" aria-labelledby="modal-new-tutor-label" aria-hidden="true">
        <div class="modal-dialog modal-lg">
            <div class="modal-content paw-modal-content">
                <div class="modal-header paw-modal-dark-header">
                    <h2 class="paw-modal-title-lg" id="modal-new-tutor-label">Publicar perfil de tutor</h2>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Cerrar"></button>
                </div>
                <div class="modal-body paw-modal-body">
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
                            <label class="paw-field-label">Idiomas que enseño — y qué niveles doy de cada uno</label>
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
                            <textarea id="nt-description" class="paw-input" rows="2" placeholder="Contá cómo son tus clases"></textarea>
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
                            <button type="button" class="paw-btn paw-btn-ghost paw-btn-md" data-bs-dismiss="modal">Cancelar</button>
                            <button type="button" class="paw-btn paw-btn-primary paw-btn-md" id="nt-save">Publicar perfil</button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    </div>

    <%-- template para clonar una card nueva al publicar un perfil (sin recargar la página) --%>
    <template id="tutor-card-template">
        <ui:tutorCard tutor="${emptyTutor}" />
    </template>
</div>

<script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
<script id="tutors-seed" type="application/json"><c:out value="${tutorsJson}" escapeXml="false" /></script>
<script src="<c:url value='/assets/js/reserva.js'/>"></script>
</body>
</html>
