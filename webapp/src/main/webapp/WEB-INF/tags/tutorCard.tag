<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="tutor" required="true" rtexprvalue="true" type="ar.edu.itba.paw.webapp.viewmodel.TutorCardView" %>

<%-- Card compacta: solo foto, nombre, idiomas, modalidad y precio. Es un link
     a la pantalla del tutor (/{id}), donde vive la descripción, el calendario y
     la reserva. reserva/filtros.js sigue usando .paw-tutor-wrap para ocultarla. --%>
<div class="paw-tutor-wrap">
  <a class="paw-tutor-card" href="<c:url value='/${tutor.id}'/>" data-tutor-id="${tutor.id}">
    <div class="paw-tutor-photo-wrap">
      <img class="paw-tutor-photo" src="<c:url value='${tutor.photoPath}'/>" alt="Foto de <c:out value='${tutor.name}'/>">
    </div>
    <div class="paw-tutor-card-body">
      <div class="paw-tutor-card-head">
        <ui:heading level="3" text="${tutor.name}" />
      </div>
      <div class="paw-tutor-langs-compact">
        <c:forEach var="lang" items="${tutor.languages}">
          <ui:languageChip name="${lang.name}" levelsLabel="${lang.levelsLabel}" />
        </c:forEach>
      </div>
      <div class="paw-tutor-card-foot-compact">
        <span class="paw-tutor-modality"><c:out value="${tutor.modality}" /></span>
        <ui:price amount="${tutor.price}" suffix="/ hora" />
      </div>
    </div>
  </a>
</div>
