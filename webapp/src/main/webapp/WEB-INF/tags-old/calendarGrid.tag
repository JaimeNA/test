<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="gridId" required="true" rtexprvalue="true" description="unique id of this grid within the page" %>
<%@ attribute name="startHour" required="true" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="endHour" required="true" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="mode" required="false" rtexprvalue="true" description="view (default, read-only + booking) | edit (tutor sign-up)" %>
<%@ attribute name="availability" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.WeeklyGrid"
             description="the agenda being drawn, projected onto the days shown in the viewer's zone; mode=view only" %>
<%@ attribute name="booked" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.WeeklyGrid"
             description="active single reservations on those same days, painted as taken; mode=view only" %>
<%@ attribute name="recurringBooked" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.WeeklyGrid"
             description="active recurring reservations on those same days; mode=view only" %>
<%@ attribute name="effectiveRecurringBooked" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.WeeklyGrid"
             description="active recurring reservations on or after their first class date; mode=view only" %>
<%@ attribute name="recurringDates" required="false" rtexprvalue="true" type="java.util.List"
             description="first class date per day (0-6) for recurring booking; mode=view only" %>

<%-- Weekly grid, Monday to Sunday, in 30' blocks. Which blocks are free is
     painted by the server; the drag-select and the booking itself are handled
     by tutor-detail.js / tutor-new.js, which read and update these same
     classes and the data-day/data-slot attributes.

     In view mode every column is a concrete date (data-date), read on the
     viewer's clock: the script hands that date back with the run picked, so
     what gets booked is exactly the block that was drawn. In edit mode the
     agenda is weekly and recurring: no dates. --%>
<c:set var="gridMode" value="${not empty mode ? mode : 'view'}" />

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
    <spring:message var="dayEvery" code="weekday.every.${day}" htmlEscape="false" />
    <c:if test="${gridMode == 'view' and not empty availability}">
      <c:set var="columnDate" value="${availability.dates[day]}" />
      <c:if test="${not empty recurringDates}">
        <c:set var="columnRecurringDate" value="${recurringDates[day]}" />
      </c:if>
      <%-- The columns keep Monday-to-Sunday order, so the days already past
           this week show next week's date: flag them, or they read as this week's. --%>
      <c:set var="columnNextWeek" value="${availability.nextWeek[day]}" />
    </c:if>
    <div class="paw-slotgrid-day<c:if test='${columnNextWeek}'> paw-slotgrid-day-nextweek</c:if>" data-day="${day}" data-day-name="<c:out value='${dayName}'/>" data-day-every="<c:out value='${dayEvery}'/>"
         <c:if test="${not empty columnDate}">data-date="<c:out value='${columnDate}'/>"</c:if>
         <c:if test="${not empty columnRecurringDate}">data-recurring-date="<c:out value='${columnRecurringDate}'/>"</c:if>>
      <c:if test="${columnNextWeek}"><spring:message var="nextWeekText" code="calendar.nextWeek" htmlEscape="false" /></c:if>
      <div class="paw-slotgrid-dayname"<c:if test="${columnNextWeek}"> title="<c:out value='${nextWeekText}'/>"</c:if>><span class="paw-slotgrid-dayname-text"><spring:message code="weekday.short.${day}" /></span><c:if test="${not empty columnDate}"><span class="paw-slotgrid-daynumber"> <c:out value="${columnDate.dayOfMonth}" /></span></c:if><c:if test="${columnNextWeek}"><span class="paw-slotgrid-nextweek-mark" aria-hidden="true"></span><span class="paw-sr-only"> (<c:out value="${nextWeekText}" />)</span></c:if></div>
      <c:forEach var="hour" begin="${startHour}" end="${endHour - 1}">
        <c:forEach var="half" begin="0" end="1">
          <c:set var="slot" value="${hour * 2 + half}" />
          <c:set var="isAvailable" value="${not empty availability and availability.cells[day][slot]}" />
          <c:set var="isSingleBusy" value="${not empty booked and booked.cells[day][slot]}" />
          <c:set var="isRecurringBusy" value="${not empty recurringBooked and recurringBooked.cells[day][slot]}" />
          <c:set var="isRecurringStarted" value="${not empty effectiveRecurringBooked and effectiveRecurringBooked.cells[day][slot]}" />
          <c:choose>
            <c:when test="${gridMode == 'edit'}"><c:set var="cellState" value="off" /></c:when>
            <c:when test="${isSingleBusy or isRecurringStarted}"><c:set var="cellState" value="busy" /></c:when>
            <c:when test="${isAvailable}"><c:set var="cellState" value="free" /></c:when>
            <c:otherwise><c:set var="cellState" value="off" /></c:otherwise>
          </c:choose>
          <div class="paw-slotgrid-cell paw-slotgrid-cell-${cellState}" data-day="${day}" data-slot="${slot}"
               data-available="${isAvailable}" data-single-busy="${isSingleBusy}" data-recurring-busy="${isRecurringBusy}" data-recurring-started="${isRecurringStarted}"></div>
        </c:forEach>
      </c:forEach>
    </div>
  </c:forEach>
</div>
