<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ attribute name="gridId" required="true" rtexprvalue="true" description="id único de esta grilla en la página" %>
<%@ attribute name="startHour" required="true" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="endHour" required="true" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="mode" required="false" rtexprvalue="true" description="view (default, solo lectura + reserva) | edit (alta de tutor)" %>
<%@ attribute name="availability" required="false" rtexprvalue="true" type="java.util.Set" description="claves dia-bloque disponibles, solo mode=view" %>
<%@ attribute name="booked" required="false" rtexprvalue="true" type="java.util.Set" description="claves dia-bloque ocupadas, solo mode=view" %>

<%-- Grilla semanal lun-dom en bloques de 30'. El estado de cada celda (disponible/
     ocupada/fuera de horario) es el punto de partida que pinta el server; el
     drag-select y la reserva en sí los maneja reserva.js del lado del cliente,
     leyendo/actualizando estas mismas clases y los atributos data-day/data-slot. --%>
<c:set var="gridMode" value="${not empty mode ? mode : 'view'}" />
<c:set var="dayNames" value="${fn:split('Lun,Mar,Mié,Jue,Vie,Sáb,Dom', ',')}" />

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
    <div class="paw-slotgrid-day">
      <div class="paw-slotgrid-dayname">${dayNames[day]}</div>
      <c:forEach var="hour" begin="${startHour}" end="${endHour - 1}">
        <c:forEach var="half" begin="0" end="1">
          <c:set var="slot" value="${hour * 2 + half}" />
          <c:set var="cellKey" value="${day}-${slot}" />
          <c:choose>
            <c:when test="${gridMode == 'edit'}"><c:set var="cellState" value="off" /></c:when>
            <c:when test="${not empty booked and booked.contains(cellKey)}"><c:set var="cellState" value="busy" /></c:when>
            <c:when test="${not empty availability and availability.contains(cellKey)}"><c:set var="cellState" value="free" /></c:when>
            <c:otherwise><c:set var="cellState" value="off" /></c:otherwise>
          </c:choose>
          <div class="paw-slotgrid-cell paw-slotgrid-cell-${cellState}" data-day="${day}" data-slot="${slot}"></div>
        </c:forEach>
      </c:forEach>
    </div>
  </c:forEach>
</div>
