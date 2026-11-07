<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>
<%@ attribute name="month" required="true" rtexprvalue="true" type="java.time.YearMonth"
             description="the month on display" %>
<%@ attribute name="entriesByDay" required="true" rtexprvalue="true" type="java.util.Map"
             description="LocalDate to the list of CalendarEntryDTO on that day, in the viewer's zone" %>
<%@ attribute name="conflicts" required="true" rtexprvalue="true" type="java.util.Map"
             description="weekly request id to the single Reservations it clashes with" %>
<%@ attribute name="state" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.ReservationState" %>
<%@ attribute name="role" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.CalendarRole" %>

<%-- One month: its toolbar and a Monday-to-Sunday grid. The section is the
     fragment /calendar/month returns, and its data-* URLs are what the page
     uses to fetch the neighbouring months (prev/next) and to keep the address
     bar on the month on display (page). Days of the neighbouring months are
     empty cells: their classes belong to their own month. --%>
<c:set var="prevFragmentHref"><ui:calendarLink path="/calendar/month" month="${month.minusMonths(1)}" state="${state}" role="${role}" /></c:set>
<c:set var="nextFragmentHref"><ui:calendarLink path="/calendar/month" month="${month.plusMonths(1)}" state="${state}" role="${role}" /></c:set>
<c:set var="pageHref"><ui:calendarLink path="/calendar" month="${month}" state="${state}" role="${role}" /></c:set>
<c:set var="titleId" value="paw-cal-title-${month}" />

<%-- DayOfWeek.getValue() is 1 (Monday) to 7 (Sunday). --%>
<c:set var="leadingDays" value="${month.atDay(1).dayOfWeek.value - 1}" />
<c:set var="monthLength" value="${month.lengthOfMonth()}" />
<c:set var="trailingDays" value="${(7 - (leadingDays + monthLength) % 7) % 7}" />
<c:set var="today" value="${paw:nowUtc().atZoneSameInstant(currentUser.timezone).toLocalDate()}" />

<section id="paw-calendar-month" class="paw-cal-month" aria-labelledby="<c:out value='${titleId}' />"
         data-prev-url="<c:out value='${prevFragmentHref}' />"
         data-next-url="<c:out value='${nextFragmentHref}' />"
         data-page-url="<c:out value='${pageHref}' />">

    <ui:calendarFilters month="${month}" titleId="${titleId}" state="${state}" role="${role}" />

    <div class="paw-cal-grid">
        <div class="paw-cal-weekdays" aria-hidden="true">
            <c:forEach var="weekday" begin="0" end="6">
                <span class="paw-cal-weekday"><spring:message code="weekday.short.${weekday}" /></span>
            </c:forEach>
        </div>

        <ol class="paw-cal-days">
            <c:forEach begin="1" end="${leadingDays}">
                <li class="paw-cal-day paw-cal-day-outside" aria-hidden="true"></li>
            </c:forEach>

            <c:forEach var="dayOfMonth" begin="1" end="${monthLength}">
                <c:set var="day" value="${month.atDay(dayOfMonth)}" />
                <c:set var="dayEntries" value="${entriesByDay[day]}" />
                <%-- Saturday and Sunday open their window to the left: to the
                     right there is no room left on the grid. --%>
                <c:set var="opensLeft" value="${day.dayOfWeek.value >= 6}" />
                <li class="paw-cal-day${day == today ? ' paw-cal-day-today' : ''}"
                    <c:if test="${day == today}">aria-current="date"</c:if>>
                    <span class="paw-cal-day-number"><c:out value="${dayOfMonth}" /></span>
                    <c:if test="${not empty dayEntries}">
                        <ul class="paw-cal-entries">
                            <c:forEach var="entry" items="${dayEntries}" varStatus="entryStatus">
                                <ui:calendarEntry entry="${entry}" conflicts="${conflicts}"
                                                  popId="paw-cal-pop-${day}-${entryStatus.index}" opensLeft="${opensLeft}"
                                                  month="${month}" state="${state}" role="${role}" />
                            </c:forEach>
                        </ul>
                    </c:if>
                </li>
            </c:forEach>

            <c:forEach begin="1" end="${trailingDays}">
                <li class="paw-cal-day paw-cal-day-outside" aria-hidden="true"></li>
            </c:forEach>
        </ol>
    </div>
</section>
