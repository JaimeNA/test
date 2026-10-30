<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<ui:pageHead />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container paw-container-wide">

    <!-- Tell user to change its password -->
    <c:if test="${changePsswdModal}">
        <spring:message code="tutors.changePassword.title" var="psswdTitle" htmlEscape="false" />
        <spring:message code="tutors.changePassword.text" var="psswdText" htmlEscape="false" />
        <ui:alert 
            id="psswd" 
            title="${psswdTitle}" 
            text="${psswdText}" 
            show="true"/>
    </c:if>

    <%-- No "publish my tutor profile" CTA here: the only entry point into
         /new-tutor is the account dropdown (H7.9), so a tutor cannot be
         invited to publish a second profile from this page too. --%>
    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="tutors.eyebrow" /></span>
        <spring:message var="tutorsHeadingText" code="tutors.title" htmlEscape="false" />
        <ui:heading level="1" text="${tutorsHeadingText}" />
    </header>

    <form method="get" action="<c:url value='/'/>" id="filters-panel">
        <%-- Disabled (so not submitted) while the ceiling is the default; filters.js
             enables it when the user types a new one. --%>
        <input type="hidden" name="priceCeiling" id="filter-price-ceiling" value="${searchForm.priceCeiling}"
               <c:if test="${!searchForm.priceCeilingCustom}">disabled</c:if>>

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
            <%-- After the search button in the DOM on purpose: pressing Enter in the
                 query field submits through the first submit button of the form. --%>
            <c:if test="${not empty userLanguages}">
                <button type="submit" name="forYou" value="true"
                        class="paw-btn paw-search-btn ${searchForm.forYou ? 'paw-btn-primary' : 'paw-btn-outline'}"
                        aria-pressed="${searchForm.forYou}">
                    <spring:message code="tutors.forYouBtn" />
                </button>
            </c:if>
        </div>

        <div class="paw-layout">
            <aside class="paw-filters">
                <div class="paw-filters-bar">
                    <span class="paw-eyebrow"><spring:message code="tutors.filtersEyebrow" /></span>
                    <spring:message var="showFiltersText" code="tutors.toggleShowFilters" htmlEscape="false" />
                    <spring:message var="hideFiltersText" code="tutors.toggleHideFilters" htmlEscape="false" />
                    <button type="button" class="paw-btn paw-btn-outline" id="toggle-filters" aria-expanded="true" aria-controls="filters-body"
                            data-show-label="<c:out value='${showFiltersText}'/>" data-hide-label="<c:out value='${hideFiltersText}'/>">
                        <span id="toggle-filters-label"><c:out value="${hideFiltersText}" /></span><span class="paw-chevron" id="toggle-filters-chevron">▲</span>
                    </button>
                </div>
                <div class="paw-filters-body" id="filters-body">
                    <div class="paw-filters-grid">
                        <sec:authorize access="isAuthenticated()">
                            <label class="paw-checkbox-pill">
                                <input type="checkbox" name="favorites" value="true"
                                       <c:if test="${searchForm.favorites}">checked</c:if>>
                                <span><spring:message code="tutors.filterFavorites" /></span>
                            </label>
                        </sec:authorize>
                        <div class="paw-filters-pair paw-filters-pair-lang">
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
                        </div>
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
                        <%-- Opens over the rest of the panel instead of pushing it down: the
                             panel has no scroll of its own, so growing it would leave its
                             footer out of reach. The count says how many are checked while
                             it is closed (filters.js keeps it current). --%>
                        <details class="paw-popover" id="filter-categories">
                            <summary class="paw-select-btn">
                                <span class="paw-select-value">
                                    <spring:message code="tutors.filterCategories" />
                                    <span class="paw-popover-count" id="filter-categories-count"
                                          <c:if test="${empty searchForm.categories}">hidden</c:if>>${fn:length(searchForm.categories)}</span>
                                </span>
                                <span class="paw-select-caret">&#9662;</span>
                            </summary>
                            <div class="paw-select-panel paw-popover-panel">
                                <div class="paw-filters-modality">
                                    <c:forEach var="categoryOption" items="${allCategories}">
                                        <label class="paw-checkbox-pill">
                                            <input type="checkbox" name="categories" value="<c:out value='${categoryOption}'/>"
                                                   <c:if test="${searchForm.categories.contains(categoryOption)}">checked</c:if>>
                                            <span><spring:message code="category.${categoryOption}" /></span>
                                        </label>
                                    </c:forEach>
                                </div>
                            </div>
                        </details>
                        <div class="paw-field">
                            <span class="paw-field-label"><spring:message code="tutors.filterAvailable" /></span>
                            <div class="paw-filters-pair">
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
                                   min="${searchForm.priceFloor}" max="${searchForm.priceCeilingMax}"
                                   step="${searchForm.priceStep}" value="${searchForm.maxPrice}"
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
                        <div class="paw-filters-actions">
                            <button type="submit" class="paw-btn paw-btn-primary" id="apply-filters"><spring:message code="tutors.btnSearch" /></button>
                            <a class="paw-btn paw-btn-link" id="clear-filters" href="<c:url value='/'/>"><spring:message code="tutors.btnClearFilters" /></a>
                        </div>
                    </div>
                </div>
            </aside>

            <div class="paw-results">
                <section class="paw-quiz-banner" id="quiz-banner" aria-labelledby="quiz-title">
                    <div class="paw-quiz-banner-header">
                        <div class="paw-quiz-banner-title-group">
                            <span class="paw-quiz-badge" aria-hidden="true">
                                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                                    <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
                                </svg>
                            </span>
                            <h2 class="paw-quiz-title" id="quiz-title"><spring:message code="tutors.quiz.title" /></h2>
                        </div>
                        <spring:message var="quizDismissLabel" code="tutors.quiz.dismiss" htmlEscape="false" />
                        <button type="button" class="paw-quiz-close" id="quiz-dismiss" aria-label="${quizDismissLabel}" title="${quizDismissLabel}">
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                                <line x1="18" y1="6" x2="6" y2="18"></line>
                                <line x1="6" y1="6" x2="18" y2="18"></line>
                            </svg>
                        </button>
                    </div>
                    <p class="paw-quiz-desc"><spring:message code="tutors.quiz.desc" /></p>
                    <div class="paw-quiz-actions">
                        <a href="<c:url value='/assistant'/>" class="paw-btn paw-btn-primary paw-btn-sm paw-quiz-cta" id="quiz-cta">
                            <span><spring:message code="tutors.quiz.cta" /></span>
                            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                                <line x1="5" y1="12" x2="19" y2="12"></line>
                                <polyline points="12 5 19 12 12 19"></polyline>
                            </svg>
                        </a>
                    </div>
                </section>

                <button type="button" class="paw-quiz-pill" id="quiz-pill" hidden>
                    <span class="paw-quiz-pill-icon" aria-hidden="true">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                            <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
                        </svg>
                    </span>
                    <span><spring:message code="tutors.quiz.reopen" /></span>
                </button>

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
                                <%-- A custom tag is not evaluated inside another custom tag's
                                     attribute, so the URL is captured first. --%>
                                <c:set var="firstPageUrl"><ui:searchLink form="${searchForm}" page="1" /></c:set>
                                <ui:button text="${goToFirstPageText}" type="ghost" size="md" href="${firstPageUrl}" />
                            </c:when>
                            <c:when test="${searchForm.filtered}">
                                <p>
                                    <sec:authorize access="isAuthenticated()">
                                        <c:if test="${searchForm.favorites}"><spring:message code="tutors.noFavoritesMatching" /></c:if>
                                        <c:if test="${not searchForm.favorites}"><spring:message code="tutors.noMatchingFilters" /></c:if>
                                    </sec:authorize>
                                    <sec:authorize access="isAnonymous()"><spring:message code="tutors.noMatchingFilters" /></sec:authorize>
                                </p>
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
                    </nav>
                </c:if>
            </div>
        </div>
    </form>
</div>

<script src="<c:url value='/assets/js/select.js'/>"></script>
<script src="<c:url value='/assets/js/combobox.js'/>"></script>
<script src="<c:url value='/assets/js/parla.js'/>"></script>
<script src="<c:url value='/assets/js/filters.js'/>"></script>
<ui:footer/>
</body>
</html>
