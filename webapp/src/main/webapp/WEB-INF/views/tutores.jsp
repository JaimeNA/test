<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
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
<body class="paw-page" data-ctx="${pageContext.request.contextPath}">
<div class="paw-container paw-container-wide">

    <header class="paw-header paw-header-split">
        <div class="paw-header-titles">
            <span class="paw-eyebrow">Reserva de clases</span>
            <ui:heading level="1" text="Parla - Encontra tu tutor." />
        </div>
        <ui:button text="Publicar mi perfil de tutor" type="primary" href="${pageContext.request.contextPath}/nuevo-tutor" />
    </header>

    <c:if test="${not empty publishedTutorName}">
        <div class="paw-form-success" role="status">
            ¡Listo, <c:out value="${publishedTutorName}"/>! Tu perfil de tutor quedó publicado.
        </div>
    </c:if>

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
                <ui:filterSelect id="filter-language" label="Idioma">
                    <option value="">Todos</option>
                    <option value="Inglés" data-flag="gb">Inglés</option>
                    <option value="Portugués" data-flag="br">Portugués</option>
                    <option value="Italiano" data-flag="it">Italiano</option>
                    <option value="Francés" data-flag="fr">Francés</option>
                    <option value="Alemán" data-flag="de">Alemán</option>
                </ui:filterSelect>
                <ui:filterSelect id="filter-level" label="Nivel">
                    <option value="">Todos</option>
                    <option value="A1">A1</option>
                    <option value="A2">A2</option>
                    <option value="B1">B1</option>
                    <option value="B2">B2</option>
                    <option value="C1">C1</option>
                    <option value="C2">C2</option>
                </ui:filterSelect>
                <ui:filterSelect id="filter-modality" label="Modalidad">
                    <option value="">Todas</option>
                    <option value="Virtual">Virtual</option>
                    <option value="Presencial">Presencial</option>
                </ui:filterSelect>
                <div class="paw-field">
                    <span class="paw-field-label">Disponible</span>
                    <div class="paw-filters-day-band">
                        <ui:filterSelect id="filter-day" bare="true">
                            <option value="">Cualquier día</option>
                            <option value="0">Lunes</option>
                            <option value="1">Martes</option>
                            <option value="2">Miércoles</option>
                            <option value="3">Jueves</option>
                            <option value="4">Viernes</option>
                            <option value="5">Sábado</option>
                            <option value="6">Domingo</option>
                        </ui:filterSelect>
                        <ui:filterSelect id="filter-band" bare="true">
                            <option value="">Toda hora</option>
                            <option value="am">Mañana</option>
                            <option value="pm">Tarde</option>
                            <option value="nt">Noche</option>
                        </ui:filterSelect>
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

    <%-- template para clonar cards de perfiles publicados en esta sesión (viven en sessionStorage) --%>
    <template id="tutor-card-template">
        <ui:tutorCard tutor="${emptyTutor}" />
    </template>

</div>

<script id="tutors-seed" type="application/json"><c:out value="${tutorsJson}" escapeXml="false" /></script>
<script src="<c:url value='/assets/js/parla-store.js'/>"></script>
<script src="<c:url value='/assets/js/filtros.js'/>"></script>
</body>
</html>
