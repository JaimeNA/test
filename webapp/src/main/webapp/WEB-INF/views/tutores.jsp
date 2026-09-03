<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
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
<body class="paw-page">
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
            <a href="<c:url value='/${publishedTutorId}'/>">Ver mi perfil</a>
        </div>
    </c:if>

    <%-- Búsqueda y filtros en un único form GET: la URL queda compartible y el
         browser hace el encoding. Sin la página, para que cambiar un filtro
         vuelva a la primera. La barra de búsqueda queda arriba, filtros y
         resultados en dos columnas debajo (una sola columna en mobile). --%>
    <form method="get" action="<c:url value='/'/>" id="filters-panel">
        <input type="hidden" name="pageSize" value="${searchForm.pageSize}">
        <input type="hidden" name="priceCeiling" id="filter-price-ceiling" value="${searchForm.priceCeiling}">

        <input type="search" id="filter-query" name="q" class="paw-input paw-filters-search"
               value="<c:out value='${searchForm.q}'/>" placeholder="Buscar por nombre, palabra clave o idioma">

        <div class="paw-layout">
            <aside class="paw-filters">
                <div class="paw-filters-bar">
                    <span class="paw-eyebrow">Filtros</span>
                    <button type="button" class="paw-btn paw-btn-outline" id="toggle-filters" aria-expanded="true" aria-controls="filters-body">
                        <span id="toggle-filters-label">Ocultar filtros</span><span class="paw-chevron" id="toggle-filters-chevron">▲</span>
                    </button>
                </div>
                <div class="paw-filters-body" id="filters-body">
                    <div class="paw-filters-grid">
                        <ui:filterSelect id="filter-language" name="language" label="Idioma">
                            <option value="">Todos</option>
                            <c:forEach var="lang" items="${allLanguages}">
                                <option value="${lang}" data-flag="<spring:message code='language.${lang}.flag'/>"
                                        <c:if test="${searchForm.language == lang}">selected</c:if>><spring:message code="language.${lang}" /></option>
                            </c:forEach>
                        </ui:filterSelect>
                        <ui:filterSelect id="filter-level" name="level" label="Nivel">
                            <option value="">Todos</option>
                            <c:forEach var="lvl" items="${allLevels}">
                                <option value="${lvl}" <c:if test="${searchForm.level == lvl}">selected</c:if>>${lvl}</option>
                            </c:forEach>
                        </ui:filterSelect>
                        <div class="paw-field">
                            <span class="paw-field-label">Modalidad</span>
                            <div class="paw-filters-modality">
                                <%-- "mod" no se puede usar como variable: es el operador modulo de EL. --%>
                                <c:forEach var="modalityOption" items="${allModalities}">
                                    <label class="paw-checkbox-pill">
                                        <input type="checkbox" name="modalities" value="${modalityOption}"
                                               <c:if test="${searchForm.modalities.contains(modalityOption)}">checked</c:if>>
                                        <span><spring:message code="modality.${modalityOption}" /></span>
                                    </label>
                                </c:forEach>
                            </div>
                        </div>
                        <div class="paw-field">
                            <span class="paw-field-label">Disponible</span>
                            <div class="paw-filters-day-band">
                                <ui:filterSelect id="filter-day" name="day" bare="true">
                                    <option value="">Cualquier día</option>
                                    <c:forEach var="day" begin="0" end="6">
                                        <option value="${day}" <c:if test="${searchForm.day == day}">selected</c:if>><spring:message code="weekday.${day}" /></option>
                                    </c:forEach>
                                </ui:filterSelect>
                                <ui:filterSelect id="filter-band" name="band" bare="true">
                                    <option value="">Toda hora</option>
                                    <c:forEach var="timeBand" items="${allBands}">
                                        <option value="${timeBand}" <c:if test="${searchForm.band == timeBand}">selected</c:if>><spring:message code="band.${timeBand}" /></option>
                                    </c:forEach>
                                </ui:filterSelect>
                            </div>
                        </div>
                        <div class="paw-field">
                            <label class="paw-field-label" for="filter-price">Precio máximo por hora</label>
                            <input type="range" id="filter-price" name="maxPrice" class="paw-range"
                                   min="${searchForm.priceFloor}" max="${searchForm.priceCeiling}"
                                   step="${searchForm.priceStep}" value="${searchForm.maxPrice}">
                            <button type="button" class="paw-filters-price-label" id="filter-price-label">Hasta <ui:price amount="${searchForm.maxPrice}" /></button>
                            <input type="number" id="filter-price-input" class="paw-input paw-input-sm" hidden
                                   min="${searchForm.priceFloor}" step="${searchForm.priceStep}" value="${searchForm.maxPrice}"
                                   aria-label="Precio máximo por hora, valor exacto">
                        </div>
                        <ui:filterSelect id="filter-sort" name="sort" label="Ordenar por">
                            <c:forEach var="sortField" items="${allSortFields}">
                                <option value="${sortField}" <c:if test="${searchForm.sort == sortField}">selected</c:if>><spring:message code="sort.${sortField}" /></option>
                            </c:forEach>
                        </ui:filterSelect>
                    </div>

                    <div class="paw-filters-footer">
                        <span id="filters-results-label">
                            <c:choose>
                                <c:when test="${tutors.totalItems == 1}">1 tutor encontrado</c:when>
                                <c:otherwise>${tutors.totalItems} tutores encontrados</c:otherwise>
                            </c:choose>
                        </span>
                        <button type="submit" class="paw-btn paw-btn-primary" id="apply-filters">Buscar</button>
                        <a class="paw-btn paw-btn-link" id="clear-filters" href="<c:url value='/'/>">Limpiar filtros</a>
                    </div>
                </div>
            </aside>

            <div class="paw-results">
                <div class="paw-tutor-list" id="tutor-list">
                    <c:forEach var="tutor" items="${tutors.items}">
                        <ui:tutorCard tutor="${tutor}" />
                    </c:forEach>
                </div>

                <c:if test="${empty tutors.items}">
                    <div class="paw-tutor-empty" id="tutor-list-empty">
                        <c:choose>
                            <%-- Hay resultados, pero no en la página pedida (una URL a mano). --%>
                            <c:when test="${tutors.totalItems > 0}">
                                <p>Esta página quedó vacía: la búsqueda tiene ${tutors.totalItems} resultados.</p>
                                <ui:button text="Ir a la primera página" type="ghost" size="md"
                                           href="<ui:searchLink form='${searchForm}' page='1'/>" />
                            </c:when>
                            <c:when test="${searchForm.filtered}">
                                <p>Ningún tutor coincide con los filtros.</p>
                                <ui:button text="Limpiar filtros" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
                            </c:when>
                            <c:otherwise>
                                <p>Todavía no hay tutores publicados. Podés ser el primero.</p>
                                <ui:button text="Publicar mi perfil de tutor" type="primary" size="md"
                                           href="${pageContext.request.contextPath}/nuevo-tutor" />
                            </c:otherwise>
                        </c:choose>
                    </div>
                </c:if>

                <c:if test="${tutors.totalPages > 1}">
                    <nav class="paw-pagination" aria-label="Paginación de tutores">
                        <c:choose>
                            <c:when test="${tutors.hasPrevious}">
                                <a class="paw-btn paw-btn-ghost paw-btn-sm" href="<ui:searchLink form='${searchForm}' page='${tutors.page - 1}'/>">&#8592; Anterior</a>
                            </c:when>
                            <c:otherwise>
                                <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true">&#8592; Anterior</span>
                            </c:otherwise>
                        </c:choose>

                        <span class="paw-pagination-status">Página ${tutors.page} de ${tutors.totalPages}</span>

                        <c:choose>
                            <c:when test="${tutors.hasNext}">
                                <a class="paw-btn paw-btn-ghost paw-btn-sm" href="<ui:searchLink form='${searchForm}' page='${tutors.page + 1}'/>">Siguiente &#8594;</a>
                            </c:when>
                            <c:otherwise>
                                <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true">Siguiente &#8594;</span>
                            </c:otherwise>
                        </c:choose>

                        <span class="paw-pagination-sizes">
                            Por página:
                            <c:forEach var="size" items="${searchForm.pageSizeOptions}">
                                <c:choose>
                                    <c:when test="${size == tutors.pageSize}">
                                        <span class="paw-pagination-size paw-pagination-size-active">${size}</span>
                                    </c:when>
                                    <c:otherwise>
                                        <a class="paw-pagination-size" href="<ui:searchLink form='${searchForm}' page='1' pageSize='${size}'/>">${size}</a>
                                    </c:otherwise>
                                </c:choose>
                            </c:forEach>
                        </span>
                    </nav>
                </c:if>
            </div>
        </div>
    </form>
</div>

<script src="<c:url value='/assets/js/filtros.js'/>"></script>
</body>
</html>
