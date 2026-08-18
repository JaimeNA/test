<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="tutor" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.Tutor" %>
<%@ attribute name="theme" required="false" rtexprvalue="true" description="teal|gold|orange|indigo, default teal" %>

<c:set var="cardTheme" value="${not empty theme ? theme : (not empty tutor.theme ? tutor.theme : 'teal')}" />

<article class="paw-tutor-card paw-tutor-card-${cardTheme}">
  <div class="paw-tutor-photo-wrap">
    <img class="paw-tutor-photo" src="<c:url value='${tutor.fotoUrl}'/>" alt="${tutor.fotoAlt}" />
  </div>
  <div class="paw-tutor-card-body">
    <div class="paw-tutor-card-head">
      <div class="paw-tutor-card-heading">
        <ui:heading level="3" text="${tutor.nombre}" />
        <span class="paw-tutor-subtitle">${tutor.subtitulo}</span>
      </div>
      <span class="paw-tutor-index">${tutor.indice}</span>
    </div>
    <p class="paw-tutor-bio">${tutor.bio}</p>
    <div class="paw-tutor-metrics">
      <span class="paw-tutor-metric">
        <span class="paw-tutor-metric-value">★ <fmt:formatNumber value="${tutor.rating}" pattern="0.0"/></span>
        <span class="paw-tutor-metric-label">(${tutor.reviews} reseñas)</span>
      </span>
      <span class="paw-tutor-metric">
        <span class="paw-tutor-metric-value"><fmt:formatNumber value="${tutor.clasesDadas}" pattern="#,##0"/></span>
        <span class="paw-tutor-metric-label">clases dadas</span>
      </span>
      <a class="paw-tutor-linkedin" href="${tutor.linkedinUrl}" target="_blank" rel="noopener">LinkedIn ↗</a>
    </div>
    <div class="paw-tutor-slots-block">
      <span class="paw-tutor-slots-label">Turnos disponibles esta semana</span>
      <div class="paw-tutor-slots">
        <c:forEach var="slot" items="${tutor.turnosDisponibles}">
          <span class="paw-tutor-slot">${slot}</span>
        </c:forEach>
      </div>
    </div>
    <div class="paw-tutor-card-foot">
      <div class="paw-tutor-next">
        <span class="paw-tutor-slots-label">Próximo turno</span>
        <ui:date value="${tutor.proximoTurno}" pattern="EEE dd MMM · HH:mm" />
      </div>
      <ui:price amount="${tutor.precioHora}" suffix="/ hora" />
    </div>
  </div>
</article>
