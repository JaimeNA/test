<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
        <%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
        <%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
            <%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
                <%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
                <%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>

                    <spring:message var="pageTitle" code="tutor.new.pageTitle" htmlEscape="false" />
                    <ui:pageHead title="${pageTitle}" />

                    <body class="paw-page">
                        <ui:navbar />
                        <div class="paw-container paw-newtutor-page">

                            <a class="paw-back-link" href="<c:url value='/'/>">
                                <spring:message code="tutor.new.back" />
                            </a>

                            <header class="paw-header">
                                <span class="paw-eyebrow">
                                    <spring:message code="tutor.new.eyebrow" />
                                </span>
                                <spring:message var="newTutorHeadingText" code="tutor.new.heading" htmlEscape="false" />
                                <ui:heading level="1" text="${newTutorHeadingText}" />
                            </header>

                            <form:form method="post" modelAttribute="tutorProfileForm"
                                id="new-tutor-form" cssClass="paw-newtutor-form" enctype="multipart/form-data">




                                    <div class="paw-field">
                                        <label class="paw-field-label" for="nt-price">
                                            <spring:message code="tutor.new.priceLabel" />
                                        </label>
                                        <form:input path="hourlyRate" id="nt-price" type="number" min="0" step="0.01"
                                            cssClass="paw-input" cssErrorClass="paw-input paw-input-error" />
                                        <form:errors path="hourlyRate" element="span" cssClass="paw-field-error" />
                                    </div>

                                    <div class="paw-field">
                                        <label class="paw-field-label">
                                            <spring:message code="tutor.new.languagesLabel" />
                                        </label>
                                        <span class="paw-field-hint">
                                            <spring:message code="tutor.new.languagesHint" />
                                        </span>
                                        <div class="paw-lang-toggles">
                                            <c:forEach var="lang" items="${allLanguages}">
                                                <button type="button" class="paw-lang-toggle" data-lang="${lang}"
                                                    data-flag="<spring:message code='language.${lang}.flag'/>"><span
                                                        class="paw-lang-flag"></span>
                                                    <spring:message code="language.${lang}" />
                                                </button>
                                            </c:forEach>
                                        </div>
                                        <div class="paw-lang-rows" id="nt-lang-rows">
                                            <c:forEach var="lang" items="${allLanguages}">
                                                <spring:message var="langFlag" code="language.${lang}.flag"
                                                    htmlEscape="false" />
                                                <div class="paw-lang-row" data-lang-row="${lang}" hidden>
                                                    <span class="paw-lang-row-name"><span class="paw-lang-flag"
                                                            style="background-image:url('https://flagcdn.com/w40/<c:out value='${langFlag}'/>.png');"></span>
                                                        <spring:message code="language.${lang}" />
                                                    </span>
                                                    <div class="paw-level-toggles">
                                                        <c:forEach var="lvl" items="${allLevels}">
                                                            <button type="button" class="paw-level-toggle"
                                                                data-lang="${lang}" data-level="${lvl}">${lvl}</button>
                                                        </c:forEach>
                                                    </div>
                                                    <ui:certificateField language="${lang}"
                                                        submittedFile="${tutorProfileForm.certificates[lang]}" />
                                                </div>
                                            </c:forEach>
                                        </div>
                                        <form:errors path="languages*" element="span" cssClass="paw-field-error" />
                                    </div>

                                    <div class="paw-newtutor-modality-row">
                                        <div class="paw-field">
                                            <span class="paw-field-label">
                                                <spring:message code="tutor.new.modalityLabel" />
                                            </span>
                                            <div class="paw-modality-toggles">
                                                <button type="button" class="paw-mode-toggle" id="nt-mode-virtual"
                                                    data-modality="VIRTUAL">
                                                    <spring:message code="modality.VIRTUAL" />
                                                </button>
                                                <button type="button" class="paw-mode-toggle" id="nt-mode-presencial"
                                                    data-modality="PRESENCIAL">
                                                    <spring:message code="modality.PRESENCIAL" />
                                                </button>
                                            </div>
                                            <form:errors path="modalities" element="span" cssClass="paw-field-error" />
                                        </div>
                                        <div class="paw-field" id="nt-neighborhood-field" <c:if
                                            test="${!tutorProfileForm.modalities.contains('PRESENCIAL')}">hidden</c:if>>
                                            <label class="paw-field-label" for="nt-neighborhood-input">
                                                <spring:message code="tutor.new.neighborhoodLabel" />
                                            </label>
                                            <spring:message var="neighborhoodPlaceholder"
                                                code="tutor.new.neighborhoodPlaceholder" htmlEscape="false" />
                                            <spring:message var="comboNoResults" code="combo.noResults"
                                                htmlEscape="false" />
                                            <ui:comboBoxField id="nt-neighborhood" name="neighborhoodId" bare="true"
                                                placeholder="${neighborhoodPlaceholder}"
                                                noResultsText="${comboNoResults}">
                                                <option value=""></option>
                                                <c:forEach var="n" items="${allNeighborhoods}">
                                                    <option value="${n.id}" <c:if
                                                        test="${tutorProfileForm.neighborhoodId == n.id}">selected
                                                        </c:if>>
                                                        <c:out value="${n.name}" />
                                                    </option>
                                                </c:forEach>
                                            </ui:comboBoxField>
                                            <form:errors path="neighborhoodId" element="span"
                                                cssClass="paw-field-error" />
                                        </div>
                                    </div>

                                    <div class="paw-field">
                                        <span class="paw-field-label" id="nt-categories-label">
                                            <spring:message code="tutor.new.categoriesLabel" arguments="${maxCategories}" />
                                            <span id="nt-categories-count" aria-live="polite"><c:out value="${fn:length(tutorProfileForm.categories)}" />/<c:out value="${maxCategories}" /></span>
                                        </span>
                                        <div class="paw-modality-toggles paw-category-toggles" id="nt-categories" role="group"
                                             aria-labelledby="nt-categories-label" data-max="<c:out value='${maxCategories}'/>">
                                            <c:forEach var="category" items="${allCategories}">
                                                <button type="button" class="paw-mode-toggle" data-category="<c:out value='${category}'/>">
                                                    <spring:message code="category.${category}" />
                                                </button>
                                            </c:forEach>
                                        </div>
                                        <form:errors path="categories" element="span" cssClass="paw-field-error" />
                                        <div id="nt-categories-fields" hidden>
                                            <c:forEach var="category" items="${tutorProfileForm.categories}">
                                                <input type="hidden" name="categories" value="<c:out value='${category}'/>">
                                            </c:forEach>
                                        </div>
                                    </div>

                                    <div class="paw-field">
                                        <label class="paw-field-label" for="nt-description">
                                            <spring:message code="tutor.new.descriptionLabel" />
                                        </label>
                                        <spring:message var="descPlaceholder" code="tutor.new.descriptionPlaceholder"
                                            htmlEscape="false" />
                                        <form:textarea path="presentation" id="nt-description" rows="3"
                                            cssClass="paw-input" cssErrorClass="paw-input paw-input-error"
                                            placeholder="${descPlaceholder}" />
                                        <form:errors path="presentation" element="span" cssClass="paw-field-error" />
                                    </div>

                                    <div class="paw-newtutor-advance-row">
                                        <div class="paw-field">
                                            <label class="paw-field-label" for="nt-min-advance">
                                                <spring:message code="tutor.new.minAdvanceDaysLabel" />
                                            </label>
                                            <span class="paw-field-hint">
                                                <spring:message code="tutor.new.minAdvanceDaysHint" />
                                            </span>
                                            <spring:message var="minAdvancePlaceholder"
                                                code="tutor.new.minAdvanceDaysPlaceholder" htmlEscape="false" />
                                            <spring:message var="minRequiredError"
                                                code="NotNull.minAdvanceDays" htmlEscape="false" />
                                            <spring:message var="minRangeError"
                                                code="tutor.new.minAdvanceDaysRangeError" htmlEscape="false" />
                                            <spring:message var="advanceOrderError"
                                                code="tutor.new.advanceOrderError" htmlEscape="false" />
                                            <form:input path="minAdvanceDays" id="nt-min-advance" type="number"
                                                min="1" max="30" step="1"
                                                placeholder="${minAdvancePlaceholder}"
                                                data-err-required="${minRequiredError}"
                                                data-err-range="${minRangeError}"
                                                data-err-order="${advanceOrderError}"
                                                cssClass="paw-input" cssErrorClass="paw-input paw-input-error" />
                                            <span class="paw-field-error" id="nt-min-advance-error" style="display: none;"></span>
                                            <form:errors path="minAdvanceDays" element="span"
                                                cssClass="paw-field-error" />
                                        </div>
                                        <div class="paw-field">
                                            <label class="paw-field-label" for="nt-max-advance">
                                                <spring:message code="tutor.new.maxAdvanceDaysLabel" />
                                            </label>
                                            <span class="paw-field-hint">
                                                <spring:message code="tutor.new.maxAdvanceDaysHint" />
                                            </span>
                                            <spring:message var="maxAdvancePlaceholder"
                                                code="tutor.new.maxAdvanceDaysPlaceholder" htmlEscape="false" />
                                            <spring:message var="maxRequiredError"
                                                code="NotNull.maxAdvanceDays" htmlEscape="false" />
                                            <spring:message var="maxRangeError"
                                                code="tutor.new.maxAdvanceDaysRangeError" htmlEscape="false" />
                                            <form:input path="maxAdvanceDays" id="nt-max-advance" type="number"
                                                min="1" max="365" step="1"
                                                placeholder="${maxAdvancePlaceholder}"
                                                data-err-required="${maxRequiredError}"
                                                data-err-range="${maxRangeError}"
                                                data-err-order="${advanceOrderError}"
                                                cssClass="paw-input" cssErrorClass="paw-input paw-input-error" />
                                            <span class="paw-field-error" id="nt-max-advance-error" style="display: none;"></span>
                                            <form:errors path="maxAdvanceDays" element="span"
                                                cssClass="paw-field-error" />
                                        </div>
                                    </div>

                                    <div class="paw-field">
                                        <div class="paw-newtutor-avail-head">
                                            <label class="paw-field-label">
                                                <spring:message code="tutor.new.hoursLabel" />
                                            </label>
                                            <div class="paw-newtutor-hours">
                                                <span class="paw-eyebrow">
                                                    <spring:message code="tutor.new.agendaRange" />
                                                </span>
                                                <spring:message var="startAria" code="tutor.new.agendaStartAria"
                                                    htmlEscape="false" />
                                                <select id="nt-start-hour" class="paw-input paw-input-sm"
                                                    aria-label="${startAria}"></select>
                                                <span>
                                                    <spring:message code="tutor.new.agendaTo" />
                                                </span>
                                                <spring:message var="endAria" code="tutor.new.agendaEndAria"
                                                    htmlEscape="false" />
                                                <select id="nt-end-hour" class="paw-input paw-input-sm"
                                                    aria-label="${endAria}"></select>
                                                <%-- Without arguments the bundle hands back the raw
                                                     template: tutor-new.js fills its {0} on every repaint. --%>
                                                <spring:message var="hoursSelectedTemplate" code="tutor.new.hoursSelected"
                                                    htmlEscape="false" />
                                                <span class="paw-newtutor-avail-count" id="nt-avail-count"
                                                    data-template="<c:out value='${hoursSelectedTemplate}'/>">
                                                    <spring:message code="tutor.new.hoursSelected" arguments="0" />
                                                </span>
                                            </div>
                                        </div>
                                        <spring:message var="agendaZoneText" code="tutor.new.agendaZoneHint" htmlEscape="false">
                                            <spring:argument value="${paw:zoneName(currentUser.timezone, pageContext.response.locale)}" />
                                        </spring:message>
                                        <p class="paw-slotgrid-zone">
                                            <c:out value="${agendaZoneText}" />
                                        </p>
                                        <ui:calendarGrid gridId="edit-new" mode="edit" startHour="0" endHour="24" />
                                        <form:errors path="availability" element="span" cssClass="paw-field-error" />
                                    </div>

                                    <div id="nt-dynamic-fields" hidden>
                                        <c:forEach var="m" items="${tutorProfileForm.modalities}">
                                            <input type="hidden" name="modalities" value="<c:out value='${m}'/>">
                                        </c:forEach>
                                        <c:forEach var="row" items="${tutorProfileForm.availability}" varStatus="day">
                                            <c:forEach var="marked" items="${row}" varStatus="block">
                                                <c:if test="${marked}">
                                                <input type="hidden" name="availability[${day.index}][${block.index}]" value="true">
                                                </c:if>
                                            </c:forEach>
                                        </c:forEach>
                                        <c:forEach var="lang" items="${tutorProfileForm.languages}" varStatus="s">
                                            <input type="hidden" name="languages[${s.index}].language"
                                                value="<c:out value='${lang.language}'/>">
                                            <input type="hidden" name="languages[${s.index}].minLevel"
                                                value="<c:out value='${lang.minLevel}'/>">
                                            <input type="hidden" name="languages[${s.index}].maxLevel"
                                                value="<c:out value='${lang.maxLevel}'/>">
                                        </c:forEach>
                                        <c:forEach var="removed" items="${tutorProfileForm.removedCertificates}">
                                            <input type="hidden" name="removedCertificates" value="<c:out value='${removed}'/>">
                                        </c:forEach>
                                    </div>

                                    <div class="paw-newtutor-footer">
                                        <spring:message var="cancelBtnText" code="tutor.new.cancelBtn"
                                            htmlEscape="false" />
                                        <ui:button text="${cancelBtnText}" type="ghost" size="md"
                                            href="${pageContext.request.contextPath}/" />
                                        <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="nt-save">
                                            <spring:message code="tutor.new.saveBtn" />
                                        </button>
                                    </div>
                            </form:form>
                        </div>

                        <script src="<c:url value='/assets/js/parla.js'/>"></script>
                        <script src="<c:url value='/assets/js/combobox.js'/>"></script>
                        <script src="<c:url value='/assets/js/tutor-new.js'/>"></script>
                        <script src="<c:url value='/assets/js/tutor-categories.js'/>"></script>
                        <ui:footer />
                    </body>

                    </html>