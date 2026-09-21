<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<ui:pageHead />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container paw-container-wide">

    <!-- Tell user to change its password -->
    <c:if test="${changePsswdModal}">
        <spring:message code="tutors.changePassword.title" var="psswdTitle" />
        <spring:message code="tutors.changePassword.text" var="psswdText" />
        <ui:alert 
            id="psswd" 
            title="${psswdTitle}" 
            text="${psswdText}" 
            show="true"/>
    </c:if>

    <%-- No "publish my tutor profile" CTA here: the only entry point into
         /nuevo-tutor is the account dropdown (H7.9), so a tutor cannot be
         invited to publish a second profile from this page too. --%>
    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="tutors.eyebrow" /></span>
        <spring:message var="tutorsHeadingText" code="tutors.title" htmlEscape="false" />
        <ui:heading level="1" text="${tutorsHeadingText}" />
    </header>

    <c:if test="${not empty publishedTutorName}">
        <div class="paw-form-success" role="status">
            <spring:message code="tutors.publishedSuccess" arguments="${publishedTutorName}" />
            <a href="<c:url value='/tutors/${publishedTutorId}'/>"><spring:message code="tutors.viewMyProfile" /></a>
        </div>
    </c:if>

    <form method="get" action="<c:url value='/'/>" id="filters-panel">
        <input type="hidden" name="pageSize" value="${searchForm.pageSize}">
        <input type="hidden" name="priceCeiling" id="filter-price-ceiling" value="${searchForm.priceCeiling}">

        <div class="paw-search-bar">
            <spring:message var="searchPlaceholder" code="tutors.searchPlaceholder" htmlEscape="false" />
            <input type="search" id="filter-query" name="q" class="paw-input paw-filters-search"
                   value="<c:out value='${searchForm.q}'/>" placeholder="${searchPlaceholder}"
                   aria-label="${searchPlaceholder}">
            <button type="submit" class="paw-btn paw-btn-primary paw-search-btn" id="search-submit">
                <svg class="paw-search-icon" xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <circle cx="11" cy="11" r="8"></circle>
                    <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                </svg>
                <span><spring:message code="tutors.btnSearch" /></span>
            </button>
        </div>

        <div class="paw-layout">
            <aside class="paw-filters">
                <div class="paw-filters-bar">
                    <span class="paw-eyebrow"><spring:message code="tutors.filtersEyebrow" /></span>
                    <button type="button" class="paw-btn paw-btn-outline" id="toggle-filters" aria-expanded="true" aria-controls="filters-body">
                        <span id="toggle-filters-label"><spring:message code="tutors.toggleHideFilters" /></span><span class="paw-chevron" id="toggle-filters-chevron">▲</span>
                    </button>
                </div>
                <div class="paw-filters-body" id="filters-body">
                    <div class="paw-filters-grid">
                        <spring:message var="filterLangLabel" code="tutors.filterLanguage" htmlEscape="false" />
                        <ui:selectField id="filter-language" name="language" label="${filterLangLabel}">
                            <option value=""><spring:message code="tutors.filterAll" /></option>
                            <c:forEach var="lang" items="${allLanguages}">
                                <option value="${lang}" data-flag="<spring:message code='language.${lang}.flag'/>"
                                        <c:if test="${searchForm.language == lang}">selected</c:if>><spring:message code="language.${lang}" /></option>
                            </c:forEach>
                        </ui:selectField>
                        <spring:message var="filterLevelLabel" code="tutors.filterLevel" htmlEscape="false" />
                        <ui:selectField id="filter-level" name="level" label="${filterLevelLabel}">
                            <option value=""><spring:message code="tutors.filterAll" /></option>
                            <c:forEach var="lvl" items="${allLevels}">
                                <option value="${lvl}" <c:if test="${searchForm.level == lvl}">selected</c:if>>${lvl}</option>
                            </c:forEach>
                        </ui:selectField>
                        <spring:message var="filterNeighborhoodLabel" code="tutors.filterNeighborhood" htmlEscape="false" />
                        <spring:message var="filterNeighborhoodPlaceholder" code="tutors.filterNeighborhoodPlaceholder" htmlEscape="false" />
                        <spring:message var="comboNoResults" code="combo.noResults" htmlEscape="false" />
                        <ui:comboBoxField id="filter-neighborhood" name="neighborhood" label="${filterNeighborhoodLabel}"
                                          placeholder="${filterNeighborhoodPlaceholder}" noResultsText="${comboNoResults}">
                            <option value=""><spring:message code="tutors.filterAll" /></option>
                            <c:forEach var="n" items="${allNeighborhoods}">
                                <option value="${n.id}" <c:if test="${searchForm.neighborhood == n.id}">selected</c:if>><c:out value="${n.name}" /></option>
                            </c:forEach>
                        </ui:comboBoxField>
                        <div class="paw-field">
                            <span class="paw-field-label"><spring:message code="tutors.filterModality" /></span>
                            <div class="paw-filters-modality">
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
                            <span class="paw-field-label"><spring:message code="tutors.filterAvailable" /></span>
                            <div class="paw-filters-day-band">
                                <ui:selectField id="filter-day" name="day" bare="true">
                                    <option value=""><spring:message code="tutors.filterAnyDay" /></option>
                                    <c:forEach var="day" begin="0" end="6">
                                        <option value="${day}" <c:if test="${searchForm.day == day}">selected</c:if>><spring:message code="weekday.${day}" /></option>
                                    </c:forEach>
                                </ui:selectField>
                                <ui:selectField id="filter-band" name="band" bare="true">
                                    <option value=""><spring:message code="tutors.filterAnyTime" /></option>
                                    <c:forEach var="timeBand" items="${allBands}">
                                        <option value="${timeBand}" <c:if test="${searchForm.band == timeBand}">selected</c:if>><spring:message code="band.${timeBand}" /></option>
                                    </c:forEach>
                                </ui:selectField>
                            </div>
                        </div>
                        <div class="paw-field">
                            <label class="paw-field-label" for="filter-price"><spring:message code="tutors.filterMaxPrice" /></label>
                            <input type="range" id="filter-price" name="maxPrice" class="paw-range"
                                   min="${searchForm.priceFloor}" max="${searchForm.priceCeiling}"
                                   step="${searchForm.priceStep}" value="${searchForm.maxPrice}">
                            <%-- Clicking this button turns the amount into an input that raises the
                                 slider ceiling, so it is drawn as a field (border + pencil) instead
                                 of plain text. The script rewrites only the inner span while the
                                 slider moves, so the wording travels with it and the pencil stays. --%>
                            <spring:message var="upToText" code="tutors.filterUpTo" htmlEscape="false" />
                            <spring:message var="editPriceHint" code="tutors.filterEditPrice" htmlEscape="false" />
                            <button type="button" class="paw-price-edit" id="filter-price-label"
                                    data-up-to="<c:out value='${upToText}'/>"
                                    title="<c:out value='${editPriceHint}'/>">
                                <%-- "+" means the slider is at its ceiling: any price above it also matches. --%>
                                <span id="filter-price-label-value"><c:out value="${upToText}" /> <ui:price amount="${searchForm.maxPrice}" /><c:if test="${!searchForm.priceCapped}">+</c:if></span>
                                <svg class="paw-price-edit-icon" width="13" height="13" viewBox="0 0 16 16"
                                     fill="none" stroke="currentColor" stroke-width="1.6"
                                     stroke-linecap="round" stroke-linejoin="round"
                                     aria-hidden="true" focusable="false">
                                    <path d="M11.3 2.2l2.5 2.5-8 8-3.1.6.6-3.1z" />
                                    <path d="M2.5 14.5h11" />
                                </svg>
                            </button>
                            <spring:message var="maxPriceAria" code="tutors.filterMaxPriceAria" htmlEscape="false" />
                            <input type="number" id="filter-price-input" class="paw-input paw-input-sm" hidden
                                   min="${searchForm.priceFloor}" step="${searchForm.priceStep}" value="${searchForm.maxPrice}"
                                   aria-label="<c:out value='${maxPriceAria}'/>">
                        </div>
                        <spring:message var="filterSortLabel" code="tutors.filterSort" htmlEscape="false" />
                        <ui:selectField id="filter-sort" name="sort" label="${filterSortLabel}">
                            <c:forEach var="sortField" items="${allSortFields}">
                                <option value="${sortField}" <c:if test="${searchForm.sort == sortField}">selected</c:if>><spring:message code="sort.${sortField}" /></option>
                            </c:forEach>
                        </ui:selectField>
                    </div>

                    <div class="paw-filters-footer">
                        <span id="filters-results-label">
                            <c:choose>
                                <c:when test="${tutors.totalItems == 1}"><spring:message code="tutors.foundSingle" /></c:when>
                                <c:otherwise><spring:message code="tutors.foundMultiple" arguments="${tutors.totalItems}" /></c:otherwise>
                            </c:choose>
                        </span>
                        <button type="submit" class="paw-btn paw-btn-primary" id="apply-filters"><spring:message code="tutors.btnSearch" /></button>
                        <a class="paw-btn paw-btn-link" id="clear-filters" href="<c:url value='/'/>"><spring:message code="tutors.btnClearFilters" /></a>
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
                            <c:when test="${tutors.totalItems > 0}">
                                <p><spring:message code="tutors.emptyPage" arguments="${tutors.totalItems}" /></p>
                                <spring:message var="goToFirstPageText" code="tutors.goToFirstPage" htmlEscape="false" />
                                <ui:button text="${goToFirstPageText}" type="ghost" size="md"
                                           href="<ui:searchLink form='${searchForm}' page='1'/>" />
                            </c:when>
                            <c:when test="${searchForm.filtered}">
                                <p><spring:message code="tutors.noMatchingFilters" /></p>
                                <spring:message var="clearFiltersText" code="tutors.btnClearFilters" htmlEscape="false" />
                                <ui:button text="${clearFiltersText}" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
                            </c:when>
                            <c:otherwise>
                                <p><spring:message code="tutors.noTutorsYet" /></p>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </c:if>

                <c:if test="${tutors.totalPages > 1}">
                    <spring:message var="paginationAria" code="tutors.paginationAria" htmlEscape="false" />
                    <nav class="paw-pagination" aria-label="${paginationAria}">
                        <c:choose>
                            <c:when test="${tutors.hasPrevious}">
                                <a class="paw-btn paw-btn-ghost paw-btn-sm" href="<ui:searchLink form='${searchForm}' page='${tutors.page - 1}'/>">&#8592; <spring:message code="tutors.paginationPrev" /></a>
                            </c:when>
                            <c:otherwise>
                                <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true">&#8592; <spring:message code="tutors.paginationPrev" /></span>
                            </c:otherwise>
                        </c:choose>

                        <span class="paw-pagination-status"><spring:message code="tutors.paginationStatus" arguments="${tutors.page},${tutors.totalPages}" /></span>

                        <c:choose>
                            <c:when test="${tutors.hasNext}">
                                <a class="paw-btn paw-btn-ghost paw-btn-sm" href="<ui:searchLink form='${searchForm}' page='${tutors.page + 1}'/>"><spring:message code="tutors.paginationNext" /> &#8594;</a>
                            </c:when>
                            <c:otherwise>
                                <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true"><spring:message code="tutors.paginationNext" /> &#8594;</span>
                            </c:otherwise>
                        </c:choose>

                        <span class="paw-pagination-sizes">
                            <spring:message code="tutors.paginationPerPage" />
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

<script src="<c:url value='/assets/js/select.js'/>"></script>
<script src="<c:url value='/assets/js/combobox.js'/>"></script>
<script src="<c:url value='/assets/js/parla.js'/>"></script>
<script src="<c:url value='/assets/js/filtros.js'/>"></script>
<ui:footer/>
</body>
</html>
