<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="tutor" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.Tutor" %>
<%@ attribute name="theme" required="false" rtexprvalue="true" description="teal|gold|orange|indigo, default teal" %>

<c:set var="cardTheme" value="${not empty theme ? theme : 'teal'}" />

<article class="paw-tutor-card paw-tutor-card-${cardTheme}">
  <div class="paw-tutor-card-body">
    <div class="paw-tutor-card-head">
      <ui:heading level="3" text="${tutor.nombre}" />
      <span class="paw-tutor-level">${tutor.nivel}</span>
    </div>
    <p class="paw-tutor-bio">${tutor.bio}</p>
    <div class="paw-tutor-card-foot">
      <div class="paw-tutor-next">
        <span class="paw-label">Próximo turno</span>
        <ui:date value="${tutor.proximoTurno}" pattern="EEE dd MMM · HH:mm" />
      </div>
      <ui:price amount="${tutor.precioHora}" suffix="/ hora" />
    </div>
  </div>
</article>
