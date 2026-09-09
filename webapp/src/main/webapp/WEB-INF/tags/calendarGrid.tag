<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="gridId" required="true" rtexprvalue="true" description="id único de esta grilla en la página" %>
<%@ attribute name="startHour" required="true" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="endHour" required="true" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="mode" required="false" rtexprvalue="true" description="view (default, solo lectura + reserva) | edit (alta de tutor)" %>
<%@ attribute name="tutor" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.Tutor"
             description="de quién es la agenda que se dibuja, solo mode=view" %>
<%@ attribute name="bookedGrid" required="false" rtexprvalue="true" type="boolean[][]"
             description="grilla [dia][bloque] de reservas activas, pintadas como ocupadas" %>

<%-- Grilla semanal lun-dom en bloques de 30'. Que bloques estan libres lo pinta
     el server desde la disponibilidad del tutor; el drag-select y la reserva en
     si los manejan tutor-detail.js / tutor-new.js, leyendo y actualizando estas
     mismas clases y los atributos data-day/data-slot. --%>
<c:set var="gridMode" value="${not empty mode ? mode : 'view'}" />
<c:if test="${gridMode == 'view' and not empty tutor}">
  <c:set var="availability" value="${tutor.availabilityGrid}" />
</c:if>

<div class="paw-slotgrid" data-grid-id="${gridId}" data-mode="${gridMode}" data-start-hour="${startHour}" data-end-hour="${endHour}">
  <div class="paw-slotgrid-labels">
    <c:forEach var="hour" begin="${startHour}" end="${endHour - 1}">
      <c:forEach var="half" begin="0" end="1">
        <div class="paw-slotgrid-label">
          <c:if test="${half == 0}"><c:if test="${hour < 10}">0</c:if>${hour}:00</c:if>
        </div>
      </c:forEach>
    </c:forEach>
  </div>
  <c:forEach var="day" begin="0" end="6">
    <%-- The full name travels with the column so the scripts can label a
         selection without carrying a translation of their own. --%>
    <spring:message var="dayName" code="weekday.${day}" htmlEscape="false" />
    <div class="paw-slotgrid-day" data-day="${day}" data-day-name="<c:out value='${dayName}'/>">
      <div class="paw-slotgrid-dayname"><spring:message code="weekday.short.${day}" /></div>
      <c:forEach var="hour" begin="${startHour}" end="${endHour - 1}">
        <c:forEach var="half" begin="0" end="1">
          <c:set var="slot" value="${hour * 2 + half}" />
          <c:choose>
            <c:when test="${gridMode == 'edit'}"><c:set var="cellState" value="off" /></c:when>
            <c:when test="${not empty bookedGrid and bookedGrid[day][slot]}"><c:set var="cellState" value="busy" /></c:when>
            <c:when test="${not empty availability and availability[day][slot]}"><c:set var="cellState" value="free" /></c:when>
            <c:otherwise><c:set var="cellState" value="off" /></c:otherwise>
          </c:choose>
          <div class="paw-slotgrid-cell paw-slotgrid-cell-${cellState}" data-day="${day}" data-slot="${slot}"></div>
        </c:forEach>
      </c:forEach>
    </div>
  </c:forEach>
</div>
