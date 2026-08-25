<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="tutor" required="true" rtexprvalue="true" type="ar.edu.itba.paw.webapp.viewmodel.TutorCardView" %>

<%-- Card de tutor + panel de reserva (colapsado). reserva.js abre/cierra el panel,
     hace el drag-select sobre la ui:calendarGrid de acá abajo y dispara el modal
     de inscripción; nada de esto recarga la página. --%>
<div class="paw-tutor-wrap">
  <article class="paw-tutor-card" data-tutor-id="${tutor.id}" tabindex="0" role="button"
      aria-expanded="false" aria-controls="tutor-panel-${tutor.id}">
    <div class="paw-tutor-photo-wrap">
      <img class="paw-tutor-photo" src="<c:url value='${tutor.photoPath}'/>" alt="Foto de <c:out value='${tutor.name}'/>">
    </div>
    <div class="paw-tutor-card-body">
      <div class="paw-tutor-card-head">
        <ui:heading level="3" text="${tutor.name}" />
      </div>
      <div class="paw-tutor-langs">
        <c:forEach var="lang" items="${tutor.languages}">
          <ui:languageChip name="${lang.name}" levelsLabel="${lang.levelsLabel}" />
        </c:forEach>
      </div>
      <p class="paw-tutor-description"><c:out value="${tutor.description}" /></p>
      <div class="paw-tutor-card-foot">
        <div class="paw-tutor-meta">
          <span class="paw-tutor-modality"><c:out value="${tutor.modalityLabel}" /></span>
          <span class="paw-tutor-hours">Agenda <c:out value="${tutor.hoursLabel}" /></span>
          <c:if test="${not empty tutor.nextFreeSlot}">
            <span class="paw-tutor-next">Próxima clase libre: <ui:date value="${tutor.nextFreeSlot}" pattern="EEE dd MMM · HH:mm" /></span>
          </c:if>
        </div>
        <div class="paw-tutor-foot-right">
          <span class="paw-tutor-toggle" data-toggle-label>Ver horarios<span class="paw-tutor-chevron">▼</span></span>
          <ui:price amount="${tutor.price}" suffix="/ hora" />
        </div>
      </div>
    </div>
  </article>

  <div class="paw-tutor-panel" id="tutor-panel-${tutor.id}" data-tutor-panel="${tutor.id}" hidden>
    <div class="paw-tutor-panel-head">
      <h4 class="paw-slotgrid-title">Arrastrá sobre los bloques libres para elegir tu horario</h4>
      <div class="paw-slotgrid-legend">
        <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-free"></span>libre</span>
        <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-busy"></span>ocupado</span>
        <span class="paw-legend-item"><span class="paw-legend-swatch paw-legend-sel"></span>tu selección</span>
      </div>
    </div>
    <ui:calendarGrid gridId="book-${tutor.id}" mode="view" startHour="${tutor.startHour}" endHour="${tutor.endHour}"
        availability="${tutor.availability}" booked="${tutor.booked}" />
    <div class="paw-tutor-selection-bar">
      <div class="paw-tutor-selection-label">
        <span class="paw-eyebrow">Selección</span>
        <span data-selection-label>Todavía no elegiste un horario</span>
      </div>
      <ui:button text="Inscribirme a esta clase" type="oncolor" htmlType="button" disabled="${true}" />
    </div>
  </div>
</div>
