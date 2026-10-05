<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<ui:pageHead />

<body class="paw-page">
    <ui:navbar />

    <div class="paw-container paw-container-wide paw-assistant-container">
        <div class="paw-assistant-top">
            <a href="<c:url value='/'/>" class="paw-btn paw-btn-ghost paw-btn-sm paw-assistant-back">
                <span aria-hidden="true">&larr;</span>
                <span><spring:message code="assistant.back" /></span>
            </a>
        </div>

        <header class="paw-header paw-assistant-header">
            <span class="paw-eyebrow"><spring:message code="assistant.eyebrow" /></span>
            <spring:message var="assistantHeading" code="assistant.title" htmlEscape="false" />
            <ui:heading level="1" text="${assistantHeading}" />
            <p class="paw-assistant-subtitle"><spring:message code="assistant.subtitle" /></p>
        </header>

        <%-- With recommendations the wizard starts hidden; "edit answers" brings it back with the same answers checked. --%>
        <div id="assistant-wizard" <c:if test="${matches ne null}">hidden</c:if>>
            <div class="paw-wizard-progress">
                <div class="paw-wizard-progress-info">
                    <span class="paw-wizard-step-label">
                        <spring:message code="assistant.step" /> <strong id="step-number"></strong>
                        <spring:message code="assistant.stepOf" /> <span id="step-total"></span>
                    </span>
                    <span class="paw-wizard-percent" id="step-percent"></span>
                </div>
                <div class="paw-wizard-track" id="wizard-track" role="progressbar" aria-valuemin="0" aria-valuemax="100">
                    <div class="paw-wizard-fill" id="wizard-fill"></div>
                </div>
            </div>

            <form method="get" action="<c:url value='/assistant'/>" id="wizard-form">
                <div class="paw-wizard-body">

                    <!-- STEP 1: Language -->
                    <ui:wizardStep titleCode="assistant.step1.title" descCode="assistant.step1.desc">
                        <ui:optionGroup columns="4" labelCode="assistant.step1.title">
                            <c:forEach var="lang" items="${allLanguages}">
                                <spring:message var="flagCode" code="language.${lang}.flag" htmlEscape="false" />
                                <label class="paw-selection-card paw-lang-card">
                                    <input type="radio" name="language" value="<c:out value='${lang}'/>" class="paw-sr-only"
                                           <c:if test="${assistantForm.language eq lang}">checked</c:if>>
                                    <div class="paw-selection-card-inner">
                                        <span class="paw-lang-flag-lg"
                                              style="background-image:url('https://flagcdn.com/w40/<c:out value='${flagCode}'/>.png');"
                                              aria-hidden="true"></span>
                                        <span class="paw-selection-card-title"><spring:message code="language.${lang}" /></span>
                                    </div>
                                </label>
                            </c:forEach>
                        </ui:optionGroup>
                    </ui:wizardStep>

                    <!-- STEP 2: Categories. Optional and multiple: a tutor meets it having any of them, as in the listing. -->
                    <ui:wizardStep titleCode="assistant.step2.title" descCode="assistant.step2.desc" hidden="true">
                        <spring:message var="categoriesLabel" code="assistant.step2.title" htmlEscape="false" />
                        <spring:message var="counterEmpty" code="assistant.step2.counter.empty" htmlEscape="false" />
                        <spring:message var="counterSingle" code="assistant.step2.counter.single" htmlEscape="false" />
                        <spring:message var="counterPlural" code="assistant.step2.counter.plural" htmlEscape="false" />
                        <div class="paw-categories-container">
                            <div class="paw-categories-header">
                                <span class="paw-categories-hint">
                                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                                        <circle cx="12" cy="12" r="10"></circle>
                                        <line x1="12" y1="16" x2="12" y2="12"></line>
                                        <line x1="12" y1="8" x2="12.01" y2="8"></line>
                                    </svg>
                                    <spring:message code="assistant.step2.hint" />
                                </span>
                                <div class="paw-categories-actions">
                                    <span class="paw-categories-counter" id="categories-counter"
                                          data-empty="<c:out value='${counterEmpty}'/>"
                                          data-single="<c:out value='${counterSingle}'/>"
                                          data-plural="<c:out value='${counterPlural}'/>">
                                        <c:out value="${counterEmpty}" />
                                    </span>
                                    <button type="button" class="paw-categories-clear" id="categories-clear-btn" style="display: none;">
                                        <spring:message code="assistant.step2.clear" />
                                    </button>
                                </div>
                            </div>

                            <div class="paw-categories-grid" role="group" aria-label="<c:out value='${categoriesLabel}'/>">
                                <c:forEach var="category" items="${allCategories}">
                                    <label class="paw-category-card">
                                        <input type="checkbox" name="categories" value="<c:out value='${category}'/>" class="paw-sr-only"
                                               <c:if test="${assistantForm.categories.contains(category)}">checked</c:if>>
                                        <div class="paw-category-card-body">
                                            <div class="paw-category-icon" aria-hidden="true">
                                                <ui:categoryIcon category="${category}" />
                                            </div>
                                            <span class="paw-category-title"><spring:message code="category.${category}" /></span>
                                            <div class="paw-category-check" aria-hidden="true">
                                                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
                                                    <polyline points="20 6 9 17 4 12"></polyline>
                                                </svg>
                                            </div>
                                        </div>
                                    </label>
                                </c:forEach>
                            </div>
                        </div>
                    </ui:wizardStep>

                    <!-- STEP 3: Level. Each option sends the CEFR level the tutor must cover. -->
                    <ui:wizardStep titleCode="assistant.step3.title" descCode="assistant.step3.desc" hidden="true">
                        <ui:optionGroup columns="1" labelCode="assistant.step3.title">
                            <ui:optionCard name="level" value="A1" checked="${assistantForm.level eq 'A1'}"
                                           titleCode="assistant.level.beginner.title" descCode="assistant.level.beginner.desc"
                                           badgeClass="paw-badge-green">
                                <jsp:attribute name="icon">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                         stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                                        <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"></path>
                                    </svg>
                                </jsp:attribute>
                            </ui:optionCard>

                            <ui:optionCard name="level" value="B1" checked="${assistantForm.level eq 'B1'}"
                                           titleCode="assistant.level.intermediate.title" descCode="assistant.level.intermediate.desc"
                                           badgeClass="paw-badge-gold">
                                <jsp:attribute name="icon">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                         stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                                        <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
                                    </svg>
                                </jsp:attribute>
                            </ui:optionCard>

                            <ui:optionCard name="level" value="C1" checked="${assistantForm.level eq 'C1'}"
                                           titleCode="assistant.level.advanced.title" descCode="assistant.level.advanced.desc"
                                           badgeClass="paw-badge-indigo">
                                <jsp:attribute name="icon">
                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                         stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                                        <circle cx="12" cy="8" r="7"></circle>
                                        <polyline points="8.21 13.89 7 23 12 20 17 23 15.79 13.88"></polyline>
                                    </svg>
                                </jsp:attribute>
                            </ui:optionCard>
                        </ui:optionGroup>
                    </ui:wizardStep>

                    <!-- STEP 4: Preferences. Every group has a "no preference" option (empty value), checked by default. -->
                    <ui:wizardStep titleCode="assistant.step4.title" descCode="assistant.step4.desc" hidden="true">
                        <div class="paw-pref-grid">
                            <ui:prefBlock titleCode="assistant.modality.title">
                                <ui:optionGroup columns="3" labelCode="assistant.modality.title">
                                    <ui:optionCard name="modality" value="VIRTUAL" checked="${assistantForm.modality eq 'VIRTUAL'}"
                                                   titleCode="assistant.modality.online.title" descCode="assistant.modality.online.desc" />
                                    <ui:optionCard name="modality" value="PRESENCIAL" checked="${assistantForm.modality eq 'PRESENCIAL'}"
                                                   titleCode="assistant.modality.presencial.title" descCode="assistant.modality.presencial.desc" />
                                    <ui:optionCard name="modality" value="" checked="${empty assistantForm.modality}"
                                                   titleCode="assistant.modality.both.title" descCode="assistant.modality.both.desc" />
                                </ui:optionGroup>
                            </ui:prefBlock>

                            <ui:prefBlock titleCode="assistant.price.title">
                                <spring:message var="hourlySuffix" code="tutor.detail.hourlySuffix" htmlEscape="false" />
                                <ui:optionGroup columns="3" labelCode="assistant.price.title">
                                    <ui:optionCard name="maxPrice" value="${assistantForm.lowBudget}"
                                                   checked="${assistantForm.maxPrice eq assistantForm.lowBudget}"
                                                   titleCode="assistant.price.low">
                                        <jsp:attribute name="detail">
                                            <spring:message code="assistant.price.upTo" />
                                            <ui:price amount="${assistantForm.lowBudget}" suffix="${hourlySuffix}" />
                                        </jsp:attribute>
                                    </ui:optionCard>
                                    <ui:optionCard name="maxPrice" value="${assistantForm.standardBudget}"
                                                   checked="${assistantForm.maxPrice eq assistantForm.standardBudget}"
                                                   titleCode="assistant.price.mid">
                                        <jsp:attribute name="detail">
                                            <spring:message code="assistant.price.upTo" />
                                            <ui:price amount="${assistantForm.standardBudget}" suffix="${hourlySuffix}" />
                                        </jsp:attribute>
                                    </ui:optionCard>
                                    <ui:optionCard name="maxPrice" value="" checked="${empty assistantForm.maxPrice}"
                                                   titleCode="assistant.price.high" />
                                </ui:optionGroup>
                            </ui:prefBlock>

                            <div class="paw-pref-grid-full">
                                <ui:prefBlock titleCode="assistant.time.title">
                                    <div class="paw-option-pills">
                                        <c:forEach var="band" items="${allBands}">
                                            <label class="paw-checkbox-pill">
                                                <input type="checkbox" name="bands" value="<c:out value='${band}'/>"
                                                       <c:if test="${assistantForm.bands.contains(band)}">checked</c:if>>
                                                <span><spring:message code="band.${band}" /></span>
                                            </label>
                                        </c:forEach>
                                        <label class="paw-checkbox-pill">
                                            <input type="checkbox" name="weekend" value="true"
                                                   <c:if test="${assistantForm.weekend}">checked</c:if>>
                                            <span><spring:message code="assistant.time.weekend" /></span>
                                        </label>
                                    </div>
                                </ui:prefBlock>
                            </div>
                        </div>
                    </ui:wizardStep>

                </div>
            </form>

            <div class="paw-wizard-nav">
                <button type="button" class="paw-btn paw-btn-ghost" id="btn-wizard-prev">
                    &larr; <spring:message code="assistant.btnPrev" />
                </button>

                <spring:message var="nextText" code="assistant.btnNext" htmlEscape="false" />
                <spring:message var="finishText" code="assistant.btnFinish" htmlEscape="false" />
                <button type="button" class="paw-btn paw-btn-primary" id="btn-wizard-next"
                        data-next-label="<c:out value='${nextText}'/>"
                        data-finish-label="<c:out value='${finishText}'/>">
                    <span><c:out value="${nextText}" /></span>
                    <span aria-hidden="true">&rarr;</span>
                </button>
            </div>
        </div>

        <c:if test="${matches ne null}">
            <section class="paw-assistant-results" id="assistant-results">
                <c:choose>
                    <c:when test="${not empty matches}">
                        <div class="paw-results-header">
                            <span class="paw-results-badge">
                                <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                                    <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
                                </svg>
                                <span><spring:message code="assistant.results.badge" /></span>
                            </span>
                            <h2 class="paw-step-title"><spring:message code="assistant.results.title" /></h2>
                            <p class="paw-step-desc"><spring:message code="assistant.results.desc" /></p>
                        </div>

                        <div class="paw-tutor-list">
                            <c:forEach var="match" items="${matches}">
                                <ui:tutorCard tutor="${match.tutor}" affinity="${match.affinityPercent}" />
                            </c:forEach>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="paw-tutor-empty">
                            <p><spring:message code="assistant.results.empty" /></p>
                        </div>
                    </c:otherwise>
                </c:choose>

                <%-- The listing with the answers it can filter by: c:param does the encoding. --%>
                <c:url var="exploreUrl" value="/">
                    <c:param name="language" value="${assistantForm.language}" />
                    <c:forEach var="category" items="${assistantForm.categories}"><c:param name="categories" value="${category}" /></c:forEach>
                    <c:if test="${not empty assistantForm.level}"><c:param name="level" value="${assistantForm.level}" /></c:if>
                    <c:if test="${not empty assistantForm.modality}"><c:param name="modalities" value="${assistantForm.modality}" /></c:if>
                    <c:if test="${not empty assistantForm.maxPrice}"><c:param name="maxPrice" value="${assistantForm.maxPrice}" /></c:if>
                </c:url>
                <div class="paw-results-actions">
                    <a href="<c:out value='${exploreUrl}'/>" class="paw-btn paw-btn-primary">
                        <spring:message code="assistant.btnExploreAll" />
                    </a>
                    <button type="button" class="paw-btn paw-btn-ghost" id="btn-edit-answers">
                        <spring:message code="assistant.btnEditAnswers" />
                    </button>
                    <a href="<c:url value='/assistant'/>" class="paw-btn paw-btn-ghost">
                        <spring:message code="assistant.btnRestart" />
                    </a>
                </div>
            </section>
        </c:if>
    </div>

    <script src="<c:url value='/assets/js/assistant.js'/>"></script>
    <ui:footer />
</body>

</html>
