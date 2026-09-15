<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- Edicion de un perfil de tutor ya publicado (/tutor/profile/edit). Mismo
     widget interactivo que tutor-new.jsp (chips de idioma, grilla de
     horarios, preview de foto): mismos ids/clases a proposito, para que
     assets/js/tutor-new.js quede sin tocar y sirva a las dos vistas — nunca
     dos scripts casi idénticos para el mismo caso de uso (CLAUDE.md). --%>

<spring:message var="pageTitle" code="tutor.edit.pageTitle" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container paw-newtutor-page">

    <a class="paw-detail-back" href="<c:url value='/tutors/${currentUser.userId}'/>"><spring:message code="tutor.edit.back" /></a>

    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="tutor.edit.eyebrow" /></span>
        <spring:message var="editTutorHeadingText" code="tutor.edit.heading" htmlEscape="false" />
        <ui:heading level="1" text="${editTutorHeadingText}" />
    </header>

    <%-- Same "which tab starts open is decided server-side" rule as
         profile.jsp: a failed submit of the edit form has to reopen on
         "edit", a redirect back from accepting/declining a class on
         "classes" (H7.8). --%>
    <c:set var="tab" value="${not empty activeTab ? activeTab : 'edit'}" />

    <div class="paw-tabs" data-tabs role="tablist">
        <spring:message var="editTabText" code="tutor.edit.tabs.edit" htmlEscape="false" />
        <spring:message var="classesTabText" code="myclasses.tabLabel" htmlEscape="false" />
        <button type="button" class="paw-tab" id="tutor-edit-tab-edit" data-tab="edit" role="tab"
                aria-selected="${tab == 'edit'}" aria-controls="tutor-edit-panel-edit"><c:out value="${editTabText}" /></button>
        <button type="button" class="paw-tab" id="tutor-edit-tab-classes" data-tab="classes" role="tab"
                aria-selected="${tab == 'classes'}" aria-controls="tutor-edit-panel-classes"><c:out value="${classesTabText}" /></button>
    </div>

    <div class="paw-tab-panel" id="tutor-edit-panel-edit" data-tab-panel="edit" role="tabpanel"
         aria-labelledby="tutor-edit-tab-edit" <c:if test="${tab != 'edit'}">hidden</c:if>>

    <form:form method="post" modelAttribute="tutorProfileForm" enctype="multipart/form-data"
                id="new-tutor-form" cssClass="paw-newtutor-form">

        <div class="paw-field">
            <label class="paw-field-label" for="nt-photo-input"><spring:message code="tutor.new.photoLabel" /></label>
            <div class="paw-photo-upload">
                <c:if test="${not empty tutor.profileImageId}">
                    <c:set var="currentPhotoUrl" value="/imagenes/${tutor.profileImageId}" />
                </c:if>
                <div class="paw-photo-preview" id="nt-photo-preview">
                    <span class="paw-photo-placeholder" <c:if test="${not empty currentPhotoUrl}">hidden</c:if>>
                        <spring:message code="tutor.new.photoPlaceholder" />
                    </span>
                    <img id="nt-photo-preview-img" alt=""
                         <c:if test="${not empty currentPhotoUrl}">src="<c:url value='${currentPhotoUrl}'/>"</c:if>
                         <c:if test="${empty currentPhotoUrl}">hidden</c:if>>
                </div>
                <div class="paw-photo-upload-actions">
                    <spring:message var="photoTooLargeText" code="tutor.new.photoTooLarge" htmlEscape="false" />
                    <input type="file" id="nt-photo-input" name="profilePhoto"
                           accept="image/png,image/jpeg,image/webp" data-max-bytes="${maxPhotoBytes}"
                           data-oversize-message="<c:out value='${photoTooLargeText}'/>" hidden>
                    <spring:message var="chooseImageText" code="tutor.new.chooseImage" htmlEscape="false" />
                    <ui:button text="${chooseImageText}" type="ghost" size="sm" htmlType="button" />
                    <span class="paw-field-hint"><spring:message code="tutor.new.photoHint" /></span>
                    <form:errors path="profilePhoto" element="span" cssClass="paw-field-error" />
                </div>
            </div>
        </div>

        <div class="paw-newtutor-basics">
            <div class="paw-field">
                <label class="paw-field-label" for="nt-price"><spring:message code="tutor.new.priceLabel" /></label>
                <form:input path="hourlyRate" id="nt-price" type="number" min="0" step="0.01"
                            cssClass="paw-input" cssErrorClass="paw-input paw-input-error" />
                <form:errors path="hourlyRate" element="span" cssClass="paw-field-error" />
            </div>
        </div>

        <div class="paw-field">
            <label class="paw-field-label"><spring:message code="tutor.new.languagesLabel" /></label>
            <div class="paw-lang-toggles">
                <c:forEach var="lang" items="${allLanguages}">
                    <button type="button" class="paw-lang-toggle"
                            data-lang="${lang}"
                            data-flag="<spring:message code='language.${lang}.flag'/>"><span class="paw-lang-flag"></span><spring:message code="language.${lang}" /></button>
                </c:forEach>
            </div>
            <div class="paw-lang-rows" id="nt-lang-rows">
                <c:forEach var="lang" items="${allLanguages}">
                    <spring:message var="langFlag" code="language.${lang}.flag" htmlEscape="false" />
                    <div class="paw-lang-row" data-lang-row="${lang}" hidden>
                        <span class="paw-lang-row-name"><span class="paw-lang-flag" style="background-image:url('https://flagcdn.com/w40/<c:out value='${langFlag}'/>.png');"></span><spring:message code="language.${lang}" /></span>
                        <div class="paw-level-toggles">
                            <c:forEach var="lvl" items="${allLevels}">
                                <button type="button" class="paw-level-toggle"
                                        data-lang="${lang}"
                                        data-level="${lvl}">${lvl}</button>
                            </c:forEach>
                        </div>
                    </div>
                </c:forEach>
            </div>
            <form:errors path="languages*" element="span" cssClass="paw-field-error" />
        </div>

        <div class="paw-newtutor-modality-row">
            <div class="paw-field">
                <span class="paw-field-label"><spring:message code="tutor.new.modalityLabel" /></span>
                <div class="paw-modality-toggles">
                    <button type="button" class="paw-mode-toggle" id="nt-mode-virtual" data-modality="VIRTUAL"><spring:message code="modality.VIRTUAL" /></button>
                    <button type="button" class="paw-mode-toggle" id="nt-mode-presencial" data-modality="PRESENCIAL"><spring:message code="modality.PRESENCIAL" /></button>
                </div>
                <form:errors path="modalities" element="span" cssClass="paw-field-error" />
            </div>
            <div class="paw-field" id="nt-neighborhood-field" <c:if test="${!tutorProfileForm.modalities.contains('PRESENCIAL')}">hidden</c:if>>
                <label class="paw-field-label" for="nt-neighborhood-input"><spring:message code="tutor.new.neighborhoodLabel" /></label>
                <spring:message var="neighborhoodPlaceholder" code="tutor.new.neighborhoodPlaceholder" htmlEscape="false" />
                <spring:message var="comboNoResults" code="combo.noResults" htmlEscape="false" />
                <ui:comboBoxField id="nt-neighborhood" name="neighborhoodId" bare="true"
                                  placeholder="${neighborhoodPlaceholder}" noResultsText="${comboNoResults}">
                    <option value=""></option>
                    <c:forEach var="n" items="${allNeighborhoods}">
                        <option value="${n.id}" <c:if test="${tutorProfileForm.neighborhoodId == n.id}">selected</c:if>><c:out value="${n.name}" /></option>
                    </c:forEach>
                </ui:comboBoxField>
                <form:errors path="neighborhoodId" element="span" cssClass="paw-field-error" />
            </div>
        </div>

        <div class="paw-field">
            <label class="paw-field-label" for="nt-description"><spring:message code="tutor.new.descriptionLabel" /></label>
            <spring:message var="descPlaceholder" code="tutor.new.descriptionPlaceholder" htmlEscape="false" />
            <form:textarea path="presentation" id="nt-description" rows="3" cssClass="paw-input"
                           cssErrorClass="paw-input paw-input-error" placeholder="${descPlaceholder}" />
            <form:errors path="presentation" element="span" cssClass="paw-field-error" />
        </div>

        <div class="paw-field">
            <div class="paw-newtutor-avail-head">
                <label class="paw-field-label"><spring:message code="tutor.new.hoursLabel" /></label>
                <div class="paw-newtutor-hours">
                    <span class="paw-eyebrow"><spring:message code="tutor.new.agendaRange" /></span>
                    <spring:message var="startAria" code="tutor.new.agendaStartAria" htmlEscape="false" />
                    <select id="nt-start-hour" class="paw-input paw-input-sm" aria-label="${startAria}"></select>
                    <span><spring:message code="tutor.new.agendaTo" /></span>
                    <spring:message var="endAria" code="tutor.new.agendaEndAria" htmlEscape="false" />
                    <select id="nt-end-hour" class="paw-input paw-input-sm" aria-label="${endAria}"></select>
                    <span class="paw-newtutor-avail-count" id="nt-avail-count"><spring:message code="tutor.new.hoursSelected" arguments="0" /></span>
                </div>
            </div>
            <spring:message var="agendaZoneText" code="tutor.new.agendaZoneHint" arguments="${currentUser.timezone}" htmlEscape="false" />
            <p class="paw-slotgrid-zone"><c:out value="${agendaZoneText}" /></p>
            <ui:calendarGrid gridId="edit-new" mode="edit" startHour="0" endHour="24" />
            <form:errors path="availability" element="span" cssClass="paw-field-error" />
        </div>

        <%-- Precargadas con lo que el tutor ya tenia (GET) o con lo que
             volvio del server tras un submit invalido (POST): tutor-new.js
             lee estos mismos hidden al cargar (rehydrate()) sin distinguir
             entre los dos casos, así que "editar" y "reintentar tras error"
             son un solo camino de código. --%>
        <div id="nt-dynamic-fields" hidden>
            <c:forEach var="m" items="${tutorProfileForm.modalities}">
                <input type="hidden" name="modalities" value="<c:out value='${m}'/>">
            </c:forEach>
            <c:forEach var="slot" items="${tutorProfileForm.availability}">
                <input type="hidden" name="availability" value="<c:out value='${slot}'/>">
            </c:forEach>
            <c:forEach var="lang" items="${tutorProfileForm.languages}" varStatus="s">
                <input type="hidden" name="languages[${s.index}].language" value="<c:out value='${lang.language}'/>">
                <input type="hidden" name="languages[${s.index}].minLevel" value="<c:out value='${lang.minLevel}'/>">
                <input type="hidden" name="languages[${s.index}].maxLevel" value="<c:out value='${lang.maxLevel}'/>">
            </c:forEach>
        </div>

        <div class="paw-newtutor-footer">
            <spring:message var="cancelBtnText" code="tutor.edit.cancelBtn" htmlEscape="false" />
            <ui:button text="${cancelBtnText}" type="ghost" size="md" href="${pageContext.request.contextPath}/tutors/${currentUser.userId}" />
            <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="nt-save"><spring:message code="tutor.edit.saveBtn" /></button>
        </div>
    </form:form>
    </div>

    <div class="paw-tab-panel" id="tutor-edit-panel-classes" data-tab-panel="classes" role="tabpanel"
         aria-labelledby="tutor-edit-tab-classes" <c:if test="${tab != 'classes'}">hidden</c:if>>

        <c:if test="${not empty classActionMessageKey}">
            <div class="paw-form-success" role="status"><spring:message code="${classActionMessageKey}" /></div>
        </c:if>

        <c:choose>
            <c:when test="${empty myClasses}">
                <div class="paw-tutor-empty">
                    <p><spring:message code="myclasses.empty.tutor" /></p>
                </div>
            </c:when>
            <c:otherwise>
                <spring:message var="classesZoneText" code="myclasses.zoneLabel" arguments="${currentUser.timezone}" htmlEscape="false" />
                <p class="paw-field-hint"><c:out value="${classesZoneText}" /></p>
                <div class="paw-myclasses-list">
                    <c:forEach var="row" items="${myClasses}">
                        <div class="paw-myclasses-row">
                            <div class="paw-myclasses-main">
                                <span class="paw-myclasses-with">
                                    <spring:message code="myclasses.withLabel" /> <c:out value="${row.counterpartName}" />
                                </span>
                                <span class="paw-myclasses-when"><c:out value="${row.whenText}" /></span>
                                <span class="paw-myclasses-lang"><spring:message code="language.${row.language}" /></span>
                                <ui:price amount="${row.price}" />
                                <span class="paw-badge paw-badge-${row.state}"><spring:message code="myclasses.state.${row.state}" /></span>
                            </div>
                            <div class="paw-myclasses-actions">
                                <c:if test="${row.pending}">
                                    <form method="post" action="<c:url value='/reservations/${row.reservationId}/confirm'/>">
                                        <c:if test="${not empty _csrf}">
                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                        </c:if>
                                        <button type="submit" class="paw-btn paw-btn-primary paw-btn-sm"><spring:message code="myclasses.actions.accept" /></button>
                                    </form>
                                    <form method="post" action="<c:url value='/reservations/${row.reservationId}/cancel-tutor'/>"
                                          data-confirm-message="<spring:message code='myclasses.actions.confirmDecline' />">
                                        <c:if test="${not empty _csrf}">
                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                        </c:if>
                                        <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><spring:message code="myclasses.actions.decline" /></button>
                                    </form>
                                </c:if>
                                <c:if test="${row.confirmed}">
                                    <form method="post" action="<c:url value='/reservations/${row.reservationId}/cancel-tutor'/>"
                                          data-confirm-message="<spring:message code='myclasses.actions.confirmCancel' />">
                                        <c:if test="${not empty _csrf}">
                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                        </c:if>
                                        <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><spring:message code="myclasses.actions.cancel" /></button>
                                    </form>
                                </c:if>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<script src="<c:url value='/assets/js/parla.js'/>"></script>
<script src="<c:url value='/assets/js/combobox.js'/>"></script>
<script src="<c:url value='/assets/js/tutor-new.js'/>"></script>
<script src="<c:url value='/assets/js/tabs.js'/>"></script>
<script src="<c:url value='/assets/js/confirm-submit.js'/>"></script>
<ui:footer/>
</body>
</html>
