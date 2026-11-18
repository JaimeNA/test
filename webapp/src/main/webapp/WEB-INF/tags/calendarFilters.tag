<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>
<%@ attribute name="month" required="true" rtexprvalue="true" type="java.time.YearMonth"
             description="the month on display" %>
<%@ attribute name="titleId" required="true" rtexprvalue="true"
             description="DOM id for the month title, so the month section can be labelled by it" %>
<%@ attribute name="state" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.ReservationState" %>
<%@ attribute name="role" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.CalendarRole" %>

<%-- The month's toolbar: previous/next month and the filters. It lives inside
     the month fragment, so when the page swaps months the hidden month and
     the links are always the ones of the month on display. Without
     JavaScript, previous/next are plain links to the full page. --%>
<c:set var="previousHref"><ui:calendarLink path="/calendar" month="${month.minusMonths(1)}" state="${state}" role="${role}" /></c:set>
<c:set var="nextHref"><ui:calendarLink path="/calendar" month="${month.plusMonths(1)}" state="${state}" role="${role}" /></c:set>
<spring:message var="previousText" code="calendar.nav.previous" htmlEscape="false" />
<spring:message var="nextText" code="calendar.nav.next" htmlEscape="false" />
<%-- Mid-month, so no zone offset can push the instant into the next or the
     previous month; the month name follows the reader's locale. --%>
<fmt:formatDate var="monthTitle" value="${paw:asDateFromLocalDate(month.atDay(15))}" pattern="MMMM yyyy" />

<div class="paw-cal-toolbar">
  <div class="paw-cal-toolbar-start">
    <nav class="paw-cal-nav" aria-label="<spring:message code='calendar.nav.aria' />">
        <a class="paw-btn paw-btn-ghost paw-btn-sm paw-cal-nav-prev" href="<c:out value='${previousHref}' />"
           rel="prev" aria-label="<c:out value='${previousText}' />"><span aria-hidden="true">&#8592;</span></a>
        <h2 class="paw-cal-title" id="<c:out value='${titleId}' />"><c:out value="${monthTitle}" /></h2>
        <a class="paw-btn paw-btn-ghost paw-btn-sm paw-cal-nav-next" href="<c:out value='${nextHref}' />"
           rel="next" aria-label="<c:out value='${nextText}' />"><span aria-hidden="true">&#8594;</span></a>
    </nav>

    <%-- What the colours and shapes of the cards mean, next to the month. --%>
    <ul class="paw-cal-legend" aria-label="<spring:message code='calendar.legend.aria' />">
        <li><span class="paw-cal-legend-swatch paw-cal-legend-tutor" aria-hidden="true"></span><spring:message code="calendar.legend.tutor" /></li>
        <li><span class="paw-cal-legend-swatch paw-cal-legend-student" aria-hidden="true"></span><spring:message code="calendar.legend.student" /></li>
        <li><span class="paw-cal-legend-swatch paw-cal-legend-pending" aria-hidden="true"></span><spring:message code="calendar.legend.pending" /></li>
        <li><span class="paw-cal-legend-swatch paw-cal-legend-recurring" aria-hidden="true"></span><spring:message code="calendar.legend.recurring" /></li>
    </ul>
  </div>

    <%-- Both filters combine, so they are one GET form (AGENTS.md): the URL
         stays shareable and the browser does the encoding. "All" is the empty
         value, which Spring binds as no filter. --%>
    <c:url var="calendarAction" value="/calendar" />
    <form method="get" action="<c:out value='${calendarAction}' />" class="paw-cal-filters">
        <input type="hidden" name="month" value="<c:out value='${month}' />" />

        <fieldset class="paw-cal-filter-group">
            <legend class="paw-cal-filter-legend"><spring:message code="calendar.filter.state" /></legend>
            <label class="paw-cal-pill">
                <input type="radio" name="state" value="" ${empty state ? 'checked' : ''} />
                <span><spring:message code="myclasses.filter.all" /></span>
            </label>
            <label class="paw-cal-pill">
                <input type="radio" name="state" value="PENDING" ${state == 'PENDING' ? 'checked' : ''} />
                <span><spring:message code="myclasses.state.PENDING" /></span>
            </label>
            <label class="paw-cal-pill">
                <input type="radio" name="state" value="CONFIRMED" ${state == 'CONFIRMED' ? 'checked' : ''} />
                <span><spring:message code="myclasses.state.CONFIRMED" /></span>
            </label>
        </fieldset>

        <fieldset class="paw-cal-filter-group">
            <legend class="paw-cal-filter-legend"><spring:message code="calendar.filter.role" /></legend>
            <label class="paw-cal-pill">
                <input type="radio" name="role" value="" ${empty role ? 'checked' : ''} />
                <span><spring:message code="myclasses.filter.all" /></span>
            </label>
            <label class="paw-cal-pill">
                <input type="radio" name="role" value="TUTOR" ${role == 'TUTOR' ? 'checked' : ''} />
                <span><spring:message code="calendar.role.TUTOR" /></span>
            </label>
            <label class="paw-cal-pill">
                <input type="radio" name="role" value="STUDENT" ${role == 'STUDENT' ? 'checked' : ''} />
                <span><spring:message code="calendar.role.STUDENT" /></span>
            </label>
        </fieldset>

        <%-- calendar.js submits on every change; without JavaScript this button applies them. --%>
        <noscript><button type="submit" class="paw-btn paw-btn-primary paw-btn-sm paw-cal-filter-apply"><spring:message code="calendar.filter.apply" /></button></noscript>
    </form>
</div>
