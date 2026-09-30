<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
        <%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
            <%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
                <%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

                    <ui:pageHead />

                    <body class="paw-page" data-has-results="${hasResults eq true}">
                        <ui:navbar />

                        <div class="paw-container paw-container-narrow">
                            <div class="paw-assistant-top">
                                <a href="<c:url value='/'/>"
                                    class="paw-btn paw-btn-ghost paw-btn-sm paw-assistant-back">
                                    <span aria-hidden="true">&larr;</span>
                                    <span>
                                        <spring:message code="assistant.back" />
                                    </span>
                                </a>
                            </div>

                            <header class="paw-header paw-assistant-header">
                                <span class="paw-eyebrow">
                                    <spring:message code="assistant.eyebrow" />
                                </span>
                                <spring:message var="assistantHeading" code="assistant.title" htmlEscape="false" />
                                <ui:heading level="1" text="${assistantHeading}" />
                                <p class="paw-assistant-subtitle">
                                    <spring:message code="assistant.subtitle" />
                                </p>
                            </header>

                            <!-- Progress indicator -->
                            <div class="paw-wizard-progress" id="wizard-progress">
                                <div class="paw-wizard-progress-info">
                                    <span class="paw-wizard-step-label">
                                        <spring:message code="assistant.step" /> <strong id="step-number">1</strong>
                                        <spring:message code="assistant.stepOf" /> 4
                                    </span>
                                    <span class="paw-wizard-percent" id="step-percent">25%</span>
                                </div>
                                <div class="paw-wizard-track" role="progressbar" aria-valuenow="25" aria-valuemin="0"
                                    aria-valuemax="100">
                                    <div class="paw-wizard-fill" id="wizard-fill" style="width: 25%;"></div>
                                </div>
                            </div>

                            <!-- Wizard Steps Container -->
                            <form method="get" action="<c:url value='/assistant'/>" id="wizard-form">
                            <div class="paw-wizard-body" id="wizard-body">

                                <!-- STEP 1: Language -->
                                <section class="paw-wizard-step" id="step-1" data-step="1">
                                    <div class="paw-step-head">
                                        <h2 class="paw-step-title">
                                            <spring:message code="assistant.step1.title" />
                                        </h2>
                                        <p class="paw-step-desc">
                                            <spring:message code="assistant.step1.desc" />
                                        </p>
                                    </div>

                                    <div class="paw-cards-grid paw-cards-grid-3" role="radiogroup"
                                        aria-label="<spring:message code='assistant.step1.title' />">
                                        <c:forEach var="lang" items="${allLanguages}">
                                            <spring:message var="flagCode" code="language.${lang}.flag"
                                                htmlEscape="false" />
                                            <label class="paw-selection-card paw-lang-card">
                                                <input type="radio" name="selectedLanguage" value="${lang}"
                                                    class="paw-sr-only">
                                                <div class="paw-selection-card-inner">
                                                    <span class="paw-lang-flag-lg"
                                                        style="background-image:url('https://flagcdn.com/w40/<c:out value='${flagCode}'/>.png');"
                                                        aria-hidden="true"></span>
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="language.${lang}" />
                                                    </span>
                                                </div>
                                            </label>
                                        </c:forEach>
                                    </div>
                                </section>

                                <!-- STEP 2: Goal -->
                                <section class="paw-wizard-step" id="step-2" data-step="2" hidden>
                                    <div class="paw-step-head">
                                        <h2 class="paw-step-title">
                                            <spring:message code="assistant.step2.title" />
                                        </h2>
                                        <p class="paw-step-desc">
                                            <spring:message code="assistant.step2.desc" />
                                        </p>
                                    </div>

                                    <div class="paw-cards-grid paw-cards-grid-2" role="radiogroup"
                                        aria-label="<spring:message code='assistant.step2.title' />">
                                        <!-- Goal 1: Learn from scratch -->
                                        <label class="paw-selection-card">
                                            <input type="radio" name="selectedGoal" value="basics" class="paw-sr-only">
                                            <div class="paw-selection-card-inner">
                                                <div class="paw-card-icon-badge" aria-hidden="true">
                                                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="2" stroke-linecap="round"
                                                        stroke-linejoin="round">
                                                        <path
                                                            d="M4.5 16.5c-1.5 1.26-2 5-2 5s3.74-.5 5-2c.71-.84.7-2.13-.09-2.91a2.18 2.18 0 0 0-2.91-.09z">
                                                        </path>
                                                        <path
                                                            d="m12 15-3-3a22 22 0 0 1 2-3.95A12.88 12.88 0 0 1 22 2c0 2.72-.78 7.5-6 11a22.35 22.35 0 0 1-4 2z">
                                                        </path>
                                                        <path d="M9 12H4s.55-3.03 2-4c1.62-1.08 5 0 5 0"></path>
                                                        <path d="M12 15v5s3.03-.55 4-2c1.08-1.62 0-5 0-5"></path>
                                                    </svg>
                                                </div>
                                                <div class="paw-selection-card-content">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.goal.basics.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.goal.basics.desc" />
                                                    </span>
                                                </div>
                                            </div>
                                        </label>

                                        <!-- Goal 2: Conversation and fluency -->
                                        <label class="paw-selection-card">
                                            <input type="radio" name="selectedGoal" value="conversation"
                                                class="paw-sr-only">
                                            <div class="paw-selection-card-inner">
                                                <div class="paw-card-icon-badge" aria-hidden="true">
                                                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="2" stroke-linecap="round"
                                                        stroke-linejoin="round">
                                                        <path
                                                            d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z">
                                                        </path>
                                                    </svg>
                                                </div>
                                                <div class="paw-selection-card-content">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.goal.conversation.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.goal.conversation.desc" />
                                                    </span>
                                                </div>
                                            </div>
                                        </label>

                                        <!-- Goal 3: Exams -->
                                        <label class="paw-selection-card">
                                            <input type="radio" name="selectedGoal" value="exams" class="paw-sr-only">
                                            <div class="paw-selection-card-inner">
                                                <div class="paw-card-icon-badge" aria-hidden="true">
                                                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="2" stroke-linecap="round"
                                                        stroke-linejoin="round">
                                                        <path d="M22 10v6M2 10l10-5 10 5-10 5z"></path>
                                                        <path d="M6 12v5c3 3 9 3 12 0v-5"></path>
                                                    </svg>
                                                </div>
                                                <div class="paw-selection-card-content">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.goal.exams.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.goal.exams.desc" />
                                                    </span>
                                                </div>
                                            </div>
                                        </label>

                                        <!-- Goal 4: Career -->
                                        <label class="paw-selection-card">
                                            <input type="radio" name="selectedGoal" value="career" class="paw-sr-only">
                                            <div class="paw-selection-card-inner">
                                                <div class="paw-card-icon-badge" aria-hidden="true">
                                                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="2" stroke-linecap="round"
                                                        stroke-linejoin="round">
                                                        <rect x="2" y="7" width="20" height="14" rx="2" ry="2"></rect>
                                                        <path d="M16 21V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v16"></path>
                                                    </svg>
                                                </div>
                                                <div class="paw-selection-card-content">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.goal.career.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.goal.career.desc" />
                                                    </span>
                                                </div>
                                            </div>
                                        </label>

                                        <!-- Goal 5: Travel -->
                                        <label class="paw-selection-card">
                                            <input type="radio" name="selectedGoal" value="travel" class="paw-sr-only">
                                            <div class="paw-selection-card-inner">
                                                <div class="paw-card-icon-badge" aria-hidden="true">
                                                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="2" stroke-linecap="round"
                                                        stroke-linejoin="round">
                                                        <circle cx="12" cy="12" r="10"></circle>
                                                        <line x1="2" y1="12" x2="22" y2="12"></line>
                                                        <path
                                                            d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z">
                                                        </path>
                                                    </svg>
                                                </div>
                                                <div class="paw-selection-card-content">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.goal.travel.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.goal.travel.desc" />
                                                    </span>
                                                </div>
                                            </div>
                                        </label>

                                        <!-- Goal 6: Other / General learning -->
                                        <label class="paw-selection-card">
                                            <input type="radio" name="selectedGoal" value="other" class="paw-sr-only">
                                            <div class="paw-selection-card-inner">
                                                <div class="paw-card-icon-badge" aria-hidden="true">
                                                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="2" stroke-linecap="round"
                                                        stroke-linejoin="round">
                                                        <line x1="4" y1="21" x2="4" y2="14"></line>
                                                        <line x1="4" y1="10" x2="4" y2="3"></line>
                                                        <line x1="12" y1="21" x2="12" y2="12"></line>
                                                        <line x1="12" y1="8" x2="12" y2="3"></line>
                                                        <line x1="20" y1="21" x2="20" y2="16"></line>
                                                        <line x1="20" y1="12" x2="20" y2="3"></line>
                                                        <line x1="1" y1="14" x2="7" y2="14"></line>
                                                        <line x1="9" y1="8" x2="15" y2="8"></line>
                                                        <line x1="17" y1="16" x2="23" y2="16"></line>
                                                    </svg>
                                                </div>
                                                <div class="paw-selection-card-content">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.goal.other.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.goal.other.desc" />
                                                    </span>
                                                </div>
                                            </div>
                                        </label>
                                    </div>
                                </section>

                                <!-- STEP 3: Level -->
                                <section class="paw-wizard-step" id="step-3" data-step="3" hidden>
                                    <div class="paw-step-head">
                                        <h2 class="paw-step-title">
                                            <spring:message code="assistant.step3.title" />
                                        </h2>
                                        <p class="paw-step-desc">
                                            <spring:message code="assistant.step3.desc" />
                                        </p>
                                    </div>

                                    <div class="paw-cards-grid paw-cards-grid-1" role="radiogroup"
                                        aria-label="<spring:message code='assistant.step3.title' />">
                                        <label class="paw-selection-card paw-level-card">
                                            <input type="radio" name="selectedLevel" value="beginner"
                                                class="paw-sr-only">
                                            <div class="paw-selection-card-inner">
                                                <div class="paw-card-icon-badge paw-badge-green" aria-hidden="true">
                                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="2" stroke-linecap="round"
                                                        stroke-linejoin="round">
                                                        <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"></path>
                                                    </svg>
                                                </div>
                                                <div class="paw-selection-card-content">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.level.beginner.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.level.beginner.desc" />
                                                    </span>
                                                </div>
                                            </div>
                                        </label>

                                        <label class="paw-selection-card paw-level-card">
                                            <input type="radio" name="selectedLevel" value="intermediate"
                                                class="paw-sr-only">
                                            <div class="paw-selection-card-inner">
                                                <div class="paw-card-icon-badge paw-badge-gold" aria-hidden="true">
                                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="2" stroke-linecap="round"
                                                        stroke-linejoin="round">
                                                        <polygon
                                                            points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2">
                                                        </polygon>
                                                    </svg>
                                                </div>
                                                <div class="paw-selection-card-content">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.level.intermediate.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.level.intermediate.desc" />
                                                    </span>
                                                </div>
                                            </div>
                                        </label>

                                        <label class="paw-selection-card paw-level-card">
                                            <input type="radio" name="selectedLevel" value="advanced"
                                                class="paw-sr-only">
                                            <div class="paw-selection-card-inner">
                                                <div class="paw-card-icon-badge paw-badge-indigo" aria-hidden="true">
                                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="2" stroke-linecap="round"
                                                        stroke-linejoin="round">
                                                        <circle cx="12" cy="8" r="7"></circle>
                                                        <polyline points="8.21 13.89 7 23 12 20 17 23 15.79 13.88">
                                                        </polyline>
                                                    </svg>
                                                </div>
                                                <div class="paw-selection-card-content">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.level.advanced.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.level.advanced.desc" />
                                                    </span>
                                                </div>
                                            </div>
                                        </label>
                                    </div>
                                </section>

                                <!-- STEP 4: Preferences -->
                                <section class="paw-wizard-step" id="step-4" data-step="4" hidden>
                                    <div class="paw-step-head">
                                        <h2 class="paw-step-title">
                                            <spring:message code="assistant.step4.title" />
                                        </h2>
                                        <p class="paw-step-desc">
                                            <spring:message code="assistant.step4.desc" />
                                        </p>
                                    </div>

                                    <!-- Modality -->
                                    <div class="paw-pref-block">
                                        <h3 class="paw-pref-label">
                                            <spring:message code="assistant.modality.title" />
                                        </h3>
                                        <div class="paw-cards-grid paw-cards-grid-3" role="radiogroup"
                                            aria-label="<spring:message code='assistant.modality.title' />">
                                            <label class="paw-selection-card">
                                                <input type="radio" name="selectedModality" value="VIRTUAL"
                                                    class="paw-sr-only" checked>
                                                <div class="paw-selection-card-inner">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.modality.online.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.modality.online.desc" />
                                                    </span>
                                                </div>
                                            </label>

                                            <label class="paw-selection-card">
                                                <input type="radio" name="selectedModality" value="PRESENCIAL"
                                                    class="paw-sr-only">
                                                <div class="paw-selection-card-inner">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.modality.presencial.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.modality.presencial.desc" />
                                                    </span>
                                                </div>
                                            </label>

                                            <label class="paw-selection-card">
                                                <input type="radio" name="selectedModality" value="BOTH"
                                                    class="paw-sr-only">
                                                <div class="paw-selection-card-inner">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.modality.both.title" />
                                                    </span>
                                                    <span class="paw-selection-card-desc">
                                                        <spring:message code="assistant.modality.both.desc" />
                                                    </span>
                                                </div>
                                            </label>
                                        </div>
                                    </div>

                                    <!-- Time band -->
                                    <div class="paw-pref-block">
                                        <h3 class="paw-pref-label">
                                            <spring:message code="assistant.time.title" />
                                        </h3>
                                        <div class="paw-time-pills">
                                            <label class="paw-checkbox-pill">
                                                <input type="checkbox" name="selectedBands" value="MORNING" checked>
                                                <span>
                                                    <spring:message code="assistant.time.morning" />
                                                </span>
                                            </label>
                                            <label class="paw-checkbox-pill">
                                                <input type="checkbox" name="selectedBands" value="AFTERNOON">
                                                <span>
                                                    <spring:message code="assistant.time.afternoon" />
                                                </span>
                                            </label>
                                            <label class="paw-checkbox-pill">
                                                <input type="checkbox" name="selectedBands" value="EVENING">
                                                <span>
                                                    <spring:message code="assistant.time.evening" />
                                                </span>
                                            </label>
                                            <label class="paw-checkbox-pill">
                                                <input type="checkbox" name="selectedBands" value="WEEKEND">
                                                <span>
                                                    <spring:message code="assistant.time.weekend" />
                                                </span>
                                            </label>
                                        </div>
                                    </div>

                                    <!-- Budget -->
                                    <div class="paw-pref-block">
                                        <h3 class="paw-pref-label">
                                            <spring:message code="assistant.price.title" />
                                        </h3>
                                        <div class="paw-cards-grid paw-cards-grid-3" role="radiogroup"
                                            aria-label="<spring:message code='assistant.price.title' />">
                                            <label class="paw-selection-card">
                                                <input type="radio" name="selectedPrice" value="5000"
                                                    class="paw-sr-only">
                                                <div class="paw-selection-card-inner">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.price.low" />
                                                    </span>
                                                </div>
                                            </label>
                                            <label class="paw-selection-card">
                                                <input type="radio" name="selectedPrice" value="10000"
                                                    class="paw-sr-only" checked>
                                                <div class="paw-selection-card-inner">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.price.mid" />
                                                    </span>
                                                </div>
                                            </label>
                                            <label class="paw-selection-card">
                                                <input type="radio" name="selectedPrice" value="any"
                                                    class="paw-sr-only">
                                                <div class="paw-selection-card-inner">
                                                    <span class="paw-selection-card-title">
                                                        <spring:message code="assistant.price.high" />
                                                    </span>
                                                </div>
                                            </label>
                                        </div>
                                    </div>
                                </section>

                                <!-- STEP 5: Results screen -->
                                <section class="paw-wizard-step" id="step-5" data-step="5" hidden>
                                    <div class="paw-results-header">
                                        <span class="paw-results-badge">
                                            <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"
                                                aria-hidden="true">
                                                <polygon
                                                    points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2">
                                                </polygon>
                                            </svg>
                                            <span>
                                                <spring:message code="assistant.results.badge" />
                                            </span>
                                        </span>
                                        <h2 class="paw-step-title">
                                            <spring:message code="assistant.results.title" />
                                        </h2>
                                        <p class="paw-step-desc">
                                            <spring:message code="assistant.results.desc" />
                                        </p>
                                    </div>

                                    <div class="paw-assistant-results-list">
                                        <c:choose>
                                            <c:when test="${not empty recommendedTutors}">
                                                <c:forEach var="match" items="${recommendedTutors}">
                                                    <c:set var="t" value="${match.tutor}" />
                                                    <c:choose>
                                                        <c:when test="${not empty t.profileImageId}">
                                                            <c:set var="photoUrl" value="/images/${t.profileImageId}" />
                                                        </c:when>
                                                        <c:otherwise>
                                                            <c:set var="photoUrl" value="/assets/images/tutors/placeholder.svg" />
                                                        </c:otherwise>
                                                    </c:choose>
                                                    <div class="paw-mock-tutor-card">
                                                        <div class="paw-mock-tutor-main">
                                                            <div class="paw-mock-photo">
                                                                <img src="<c:url value='${photoUrl}'/>" alt="<c:out value='${t.user.name}'/>" width="76" height="76">
                                                                <span class="paw-match-tag"><c:out value="${match.affinityPercent}"/>%
                                                                    <spring:message code="assistant.results.match" />
                                                                </span>
                                                            </div>
                                                            <div class="paw-mock-info">
                                                                <div class="paw-mock-name-row">
                                                                    <h3 class="paw-mock-name"><c:out value="${t.user.name}"/></h3>
                                                                    <c:if test="${t.rating.count > 0}">
                                                                        <span class="paw-mock-rating">★
                                                                            <fmt:formatNumber value="${t.rating.average}" minFractionDigits="1" maxFractionDigits="1" />
                                                                            <small>(<spring:message code="assistant.results.reviews" arguments="${t.rating.count}" />)</small>
                                                                        </span>
                                                                    </c:if>
                                                                </div>
                                                                <c:if test="${not empty t.presentation}">
                                                                    <p class="paw-mock-bio"><c:out value="${t.presentation}" /></p>
                                                                </c:if>
                                                                <div class="paw-mock-badges">
                                                                    <c:if test="${t.virtual and t.presencial}">
                                                                        <span class="paw-mock-pill"><spring:message code="assistant.results.bothModalities" /></span>
                                                                    </c:if>
                                                                    <c:if test="${t.virtual and not t.presencial}">
                                                                        <span class="paw-mock-pill"><spring:message code="assistant.modality.online.title" /></span>
                                                                    </c:if>
                                                                    <c:if test="${t.presencial and not t.virtual}">
                                                                        <span class="paw-mock-pill"><spring:message code="assistant.modality.presencial.title" /></span>
                                                                    </c:if>
                                                                    <c:forEach var="lang" items="${t.languages}">
                                                                        <span class="paw-mock-pill"><spring:message code="language.${lang.language}" /></span>
                                                                    </c:forEach>
                                                                </div>
                                                            </div>
                                                        </div>
                                                        <div class="paw-mock-tutor-side">
                                                            <div class="paw-mock-price-wrap">
                                                                <ui:price amount="${t.hourlyRate}" />
                                                                <span class="paw-span">
                                                                    <spring:message code="tutor.detail.hourlySuffix" />
                                                                </span>
                                                            </div>
                                                            <a href="<c:url value='/tutors/${t.id}'/>" class="paw-btn paw-btn-primary paw-btn-sm">
                                                                <spring:message code="assistant.results.viewProfile" />
                                                            </a>
                                                        </div>
                                                    </div>
                                                </c:forEach>
                                            </c:when>
                                            <c:otherwise>
                                                <p class="paw-empty-state"><spring:message code="assistant.results.empty" /></p>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>

                                    <!-- Final action buttons -->
                                    <div class="paw-results-actions">
                                        <a href="<c:url value='/'/>" class="paw-btn paw-btn-primary"
                                            id="btn-explore-matches">
                                            <spring:message code="assistant.btnExploreAll" />
                                        </a>
                                        <button type="button" class="paw-btn paw-btn-ghost" id="btn-restart-wizard">
                                            <spring:message code="assistant.btnRestart" />
                                        </button>
                                    </div>
                                </section>

                            </div>
                            </form>

                            <!-- Wizard Bottom Navigation Bar -->
                            <div class="paw-wizard-nav" id="wizard-nav">
                                <button type="button" class="paw-btn paw-btn-ghost" id="btn-wizard-prev" disabled>
                                    &larr;
                                    <spring:message code="assistant.btnPrev" />
                                </button>

                                <spring:message var="nextText" code="assistant.btnNext" htmlEscape="false" />
                                <spring:message var="finishText" code="assistant.btnFinish" htmlEscape="false" />
                                <button type="button" class="paw-btn paw-btn-primary" id="btn-wizard-next"
                                    data-next-label="<c:out value='${nextText}'/>"
                                    data-finish-label="<c:out value='${finishText}'/>">
                                    <span>
                                        <c:out value="${nextText}" />
                                    </span>
                                    <span aria-hidden="true">&rarr;</span>
                                </button>
                            </div>

                        </div>

                        <script src="<c:url value='/assets/js/assistant.js'/>"></script>
                        <ui:footer />
                    </body>

                    </html>