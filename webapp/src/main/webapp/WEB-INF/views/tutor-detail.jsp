<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
        <%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
            <%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

                <c:choose>
                    <c:when test="${not empty tutor.profileImageId}">
                        <c:set var="photoUrl" value="/imagenes/${tutor.profileImageId}" />
                    </c:when>
                    <c:otherwise>
                        <c:set var="photoUrl" value="/assets/images/tutors/placeholder.svg" />
                    </c:otherwise>
                </c:choose>
                <c:choose>
                    <c:when test="${tutor.virtual and tutor.presencial}">
                        <c:set var="placeLabel" value="Virtual o presencial en ${tutor.address}" />
                    </c:when>
                    <c:when test="${tutor.presencial}">
                        <c:set var="placeLabel" value="Presencial en ${tutor.address}" />
                    </c:when>
                    <c:otherwise>
                        <c:set var="placeLabel" value="Virtual, te llega el link antes de la clase" />
                    </c:otherwise>
                </c:choose>

                <!doctype html>
                <html>

                <head>
                    <meta charset="utf-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>
                        <c:out value="${tutor.user.name}" /> · Parla
                    </title>

                    <link rel="icon" type="image/x-icon" href="<c:url value=" /assets/images/logo.png" />">

                    <link rel="preconnect" href="https://fonts.googleapis.com">
                    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
                    <link
                        href="https://fonts.googleapis.com/css2?family=Archivo:wght@400;500;600;700&family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500&display=swap"
                        rel="stylesheet">
                    <link rel="stylesheet" href="<c:url value='/assets/bootstrap/css/bootstrap.css'/>">
                    <link rel="stylesheet" href="<c:url value='/assets/css/components.css'/>">
                </head>

                <body class="paw-page">
                    <div class="paw-container paw-container-wide">

                        <a class="paw-detail-back" href="<c:url value='/'/>">&#8592; Volver a los tutores</a>

                        <c:if test="${reservationSuccess}">
                            <spring:message var="resSuccessTitle" code="reservation.success.title" />
                            <spring:message var="resSuccessText" code="reservation.success.text" />
                            <ui:alert id="alert-reservation-success" title="${resSuccessTitle}"
                                text="${resSuccessText}" show="${true}"
                                type="info" />
                        </c:if>
                        <spring:hasBindErrors name="reservationForm">
                            <spring:message var="resErrorTitle" code="reservation.error.title" />
                            <spring:message var="resErrorText" code="reservation.error.text" />
                            <ui:alert id="alert-reservation-error" title="${resErrorTitle}"
                                text="${resErrorText}"
                                show="${true}" type="error" />
                        </spring:hasBindErrors>

                        <div id="detail-view">
                            <header class="paw-header">
                                <span class="paw-eyebrow">Perfil de tutor</span>
                                <ui:heading level="1" text="${tutor.user.name}" />
                            </header>

                            <section class="paw-detail-hero">
                                <div class="paw-detail-photo">
                                    <img src="<c:url value='${photoUrl}'/>"
                                        alt="Foto de <c:out value='${tutor.user.name}'/>">
                                </div>
                                <div class="paw-detail-info">
                                    <div class="paw-detail-langs">
                                        <c:forEach var="lang" items="${tutor.languages}">
                                            <ui:languageChip language="${lang.language}" minLevel="${lang.minLevel}"
                                                maxLevel="${lang.maxLevel}" />
                                        </c:forEach>
                                    </div>
                                    <div class="paw-detail-meta">
                                        <div class="paw-detail-meta-row">
                                            <span class="paw-detail-meta-k">Modalidad</span>
                                            <span>
                                                <c:if test="${tutor.virtual}">
                                                    <spring:message code="modality.VIRTUAL" />
                                                </c:if>
                                                <c:if test="${tutor.virtual and tutor.presencial}"> · </c:if>
                                                <c:if test="${tutor.presencial}">
                                                    <spring:message code="modality.PRESENCIAL" />
                                                </c:if>
                                            </span>
                                        </div>
                                        <c:if test="${tutor.presencial and not empty tutor.address}">
                                            <div class="paw-detail-meta-row">
                                                <span class="paw-detail-meta-k">Lugar</span>
                                                <span>
                                                    <c:out value="${tutor.address}" />
                                                </span>
                                            </div>
                                        </c:if>
                                        <div class="paw-detail-meta-row">
                                            <span class="paw-detail-meta-k">Agenda</span>
                                            <span>
                                                <c:if test="${tutor.agendaStartHour < 10}">0</c:if>
                                                ${tutor.agendaStartHour}:00–<c:if test="${tutor.agendaEndHour < 10}">0
                                                </c:if>${tutor.agendaEndHour}:00
                                            </span>
                                        </div>
                                    </div>
                                    <div class="paw-detail-priceline">
                                        <ui:price amount="${tutor.hourlyRate}" suffix="/ hora" />
                                    </div>
                                </div>
                            </section>

                            <section class="paw-detail-section">
                                <h2 class="paw-detail-section-title">Sobre las clases</h2>
                                <p class="paw-detail-description">
                                    <c:out value="${tutor.presentation}" />
                                </p>
                            </section>

                            <div class="paw-tutor-panel paw-detail-panel" data-tutor-panel="${tutor.id}"
                                data-tutor-name="<c:out value='${tutor.user.name}'/>"
                                data-tutor-email="<c:out value='${tutor.user.email}'/>"
                                data-hourly-rate="${tutor.hourlyRate}" data-place="<c:out value='${placeLabel}'/>">
                                <div class="paw-tutor-panel-head">
                                    <h4 class="paw-slotgrid-title">Arrastrá sobre los bloques libres para elegir tu
                                        horario</h4>
                                    <div class="paw-slotgrid-legend">
                                        <span class="paw-legend-item"><span
                                                class="paw-legend-swatch paw-legend-free"></span>libre</span>
                                        <span class="paw-legend-item"><span
                                                class="paw-legend-swatch paw-legend-busy"></span>ocupado</span>
                                        <span class="paw-legend-item"><span
                                                class="paw-legend-swatch paw-legend-sel"></span>tu selección</span>
                                    </div>
                                </div>
                                <ui:calendarGrid gridId="detail-grid" mode="view" tutor="${tutor}"
                                    bookedGrid="${bookedGrid}" startHour="${tutor.agendaStartHour}"
                                    endHour="${tutor.agendaEndHour}" />
                                <div class="paw-tutor-selection-bar">
                                    <div class="paw-tutor-selection-label">
                                        <span class="paw-eyebrow">Selección</span>
                                        <span data-selection-label>Todavía no elegiste un horario</span>
                                    </div>
                                    <ui:button text="Inscribirme a esta clase" type="oncolor" htmlType="button"
                                        disabled="${true}" />
                                </div>
                            </div>
                        </div>

                        <%--=====================Modal: confirmar inscripción=====================--%>
                            <div class="modal fade" id="modal-enroll" tabindex="-1" aria-labelledby="modal-enroll-label"
                                aria-hidden="true">
                                <div class="modal-dialog">
                                    <div class="modal-content paw-modal-content">
                                        <form id="enroll-form" action="<c:url value='/${tutor.id}/reservar'/>"
                                            method="POST">
                                            <input type="hidden" id="enroll-start" name="startDateTime">
                                            <input type="hidden" id="enroll-end" name="endDateTime">
                                            <div class="modal-header">
                                                <h3 class="modal-title paw-modal-title" id="modal-enroll-label">
                                                    Confirmar inscripción</h3>
                                                <button type="button" class="btn-close" data-bs-dismiss="modal"
                                                    aria-label="Cerrar"></button>
                                            </div>
                                            <div class="modal-body paw-modal-body">
                                                <p class="paw-modal-summary" id="enroll-summary"></p>
                                                <div class="paw-field">
                                                    <label class="paw-field-label" for="enroll-language">Idioma de la
                                                        clase</label>
                                                    <select id="enroll-language" name="language" class="paw-input">
                                                        <c:forEach var="lang" items="${tutor.languages}">
                                                            <spring:message var="langName"
                                                                code="language.${lang.language}" />
                                                            <option value="${lang.language}"
                                                                data-name="<c:out value='${langName}'/>">
                                                                <c:out value="${langName}" /> — niveles
                                                                <c:out value="${lang.minLevel}" />–
                                                                <c:out value="${lang.maxLevel}" />
                                                            </option>
                                                        </c:forEach>
                                                    </select>
                                                </div>
                                                <div class="paw-field">
                                                    <label class="paw-field-label" for="enroll-email">Tu email</label>
                                                    <input id="enroll-email" name="studentEmail" class="paw-input"
                                                        placeholder="vos@mail.com">
                                                    <span class="paw-field-hint" id="enroll-email-hint">Te mandamos la
                                                        confirmación acá</span>
                                                </div>
                                                <div class="paw-field">
                                                    <label class="paw-field-label" for="enroll-name">Tu nombre</label>
                                                    <input id="enroll-name" name="studentName" class="paw-input"
                                                        placeholder="Ana Pérez">
                                                </div>
                                            </div>
                                            <div class="modal-footer">
                                                <button type="button" class="paw-btn paw-btn-ghost paw-btn-md"
                                                    data-bs-dismiss="modal">Volver</button>
                                                <button type="submit" class="paw-btn paw-btn-primary paw-btn-md"
                                                    id="enroll-confirm" disabled>Confirmar</button>
                                            </div>
                                        </form>
                                    </div>
                                </div>
                            </div>
                    </div>

                    <script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
                    <script src="<c:url value='/assets/js/parla.js'/>"></script>
                    <script src="<c:url value='/assets/js/tutor-detail.js'/>"></script>
                </body>

                </html>