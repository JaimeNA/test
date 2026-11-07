<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>
<%@ attribute name="entry" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.dto.CalendarEntryDTO" %>
<%@ attribute name="conflicts" required="true" rtexprvalue="true" type="java.util.Map"
             description="weekly request id to the single Reservations it clashes with" %>
<%@ attribute name="popId" required="true" rtexprvalue="true"
             description="DOM id of the information window, unique among every month on the page" %>
<%@ attribute name="opensLeft" required="false" rtexprvalue="true" type="java.lang.Boolean"
             description="true when the window opens to the left of the card (no room to its right)" %>
<%@ attribute name="month" required="true" rtexprvalue="true" type="java.time.YearMonth"
             description="the month on display, where the actions send the user back to" %>
<%@ attribute name="state" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.ReservationState" %>
<%@ attribute name="role" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.CalendarRole" %>

<%-- One class on the calendar and its information window. Colour says the
     side (student orange, tutor teal), a tenuous dashed card says pending and
     a stacked card says weekly (components.css). The window shows the same
     actions as the classes screen, with the same conditions: the endpoints
     are what protects them, the buttons are only UX. --%>
<c:set var="now" value="${paw:nowUtc()}" />
<c:set var="zoneId" value="${currentUser.timezone.id}" />
<c:set var="tutorSide" value="${entry.role == 'TUTOR'}" />
<c:set var="counterpart" value="${tutorSide ? entry.student : entry.tutor.user}" />
<c:set var="upcoming" value="${paw:isAfter(entry.end, now)}" />
<c:set var="pending" value="${entry.state == 'PENDING'}" />
<c:set var="entryConflicts" value="${entry.recurring ? conflicts[entry.sourceId] : null}" />

<%-- The one place that knows a weekly series has its own endpoints and that
     cancelling it cancels every date, not only this one. --%>
<c:choose>
    <c:when test="${entry.recurring}">
        <c:set var="actionBase" value="/recurring-reservations/${entry.sourceId}" />
        <spring:message var="cancelConfirmText" code="calendar.entry.confirmCancelSeries" htmlEscape="false" />
    </c:when>
    <c:otherwise>
        <c:set var="actionBase" value="/reservations/${entry.sourceId}" />
        <spring:message var="cancelConfirmText" code="myclasses.actions.confirmCancel" htmlEscape="false" />
    </c:otherwise>
</c:choose>

<c:set var="canAnswer" value="${tutorSide and pending}" />
<c:set var="canCancel" value="${upcoming and not canAnswer}" />
<%-- A confirmed class that already ended is the completed class
     ReviewService.canReview requires; the tutor's page re-checks it. --%>
<c:set var="canReview" value="${not tutorSide and not pending and not upcoming}" />

<spring:message var="flagCode" code="language.${entry.language}.flag" htmlEscape="false" />
<spring:message var="languageText" code="language.${entry.language}" htmlEscape="false" />
<spring:message var="stateText" code="myclasses.state.${entry.state}" htmlEscape="false" />
<spring:message var="roleText" code="calendar.entry.as.${entry.role}" htmlEscape="false" />
<spring:message var="recurrenceText" code="${entry.recurring ? 'calendar.entry.weekly' : 'calendar.entry.single'}" htmlEscape="false" />
<fmt:formatDate var="startTime" value="${paw:asDate(entry.start)}" timeZone="${zoneId}" type="time" timeStyle="short" />
<fmt:formatDate var="endTime" value="${paw:asDate(entry.end)}" timeZone="${zoneId}" type="time" timeStyle="short" />
<c:set var="rangeText"><ui:dateTimeRange from="${entry.start}" to="${entry.end}" zone="${zoneId}" /></c:set>
<c:set var="rangeText" value="${fn:trim(rangeText)}" />
<spring:message var="entryLabel" code="calendar.entry.aria" htmlEscape="false">
    <spring:argument value="${counterpart.name}" />
    <spring:argument value="${roleText}" />
    <spring:argument value="${languageText}" />
    <spring:argument value="${rangeText}" />
    <spring:argument value="${stateText}" />
    <spring:argument value="${recurrenceText}" />
</spring:message>

<c:set var="nameParts" value="${fn:split(fn:trim(counterpart.name), ' ')}" />
<c:set var="initials" value="${fn:substring(nameParts[0], 0, 1)}${fn:length(nameParts) > 1 ? fn:substring(nameParts[fn:length(nameParts) - 1], 0, 1) : ''}" />

<li class="paw-cal-entry paw-cal-entry-${tutorSide ? 'tutor' : 'student'}${pending ? ' paw-cal-entry-pending' : ''}${entry.recurring ? ' paw-cal-entry-recurring' : ''}"
    style="--paw-cal-minutes: <c:out value='${entry.durationMinutes}' />">
    <button type="button" class="paw-cal-entry-face" aria-expanded="false"
            aria-controls="<c:out value='${popId}' />" aria-label="<c:out value='${entryLabel}' />">
        <span class="paw-lang-flag" aria-hidden="true"
              style="background-image:url('https://flagcdn.com/w40/<c:out value='${flagCode}' />.png');"></span>
        <span class="paw-cal-entry-text">
            <span class="paw-cal-entry-name"><c:out value="${counterpart.name}" /></span>
            <span class="paw-cal-entry-time"><c:out value="${startTime}" /> – <c:out value="${endTime}" /></span>
        </span>
    </button>

    <div class="paw-cal-pop${opensLeft ? ' paw-cal-pop-left' : ''}" id="<c:out value='${popId}' />"
         role="dialog" aria-labelledby="<c:out value='${popId}' />-name" hidden>
        <div class="paw-cal-pop-who">
            <c:choose>
                <c:when test="${not empty counterpart.profileImageId}">
                    <img class="paw-cal-pop-avatar" src="<c:url value='/images/${counterpart.profileImageId}' />" alt="" />
                </c:when>
                <c:otherwise>
                    <span class="paw-cal-pop-avatar" aria-hidden="true"><c:out value="${fn:toUpperCase(initials)}" /></span>
                </c:otherwise>
            </c:choose>
            <div class="paw-cal-pop-person">
                <p class="paw-cal-pop-name" id="<c:out value='${popId}' />-name"><c:out value="${counterpart.name}" /></p>
                <p class="paw-cal-pop-sub">
                    <span class="paw-lang-flag" aria-hidden="true"
                          style="background-image:url('https://flagcdn.com/w40/<c:out value='${flagCode}' />.png');"></span>
                    <span>
                        <c:out value="${languageText}" /> ·
                        <c:choose>
                            <c:when test="${entry.recurring}">
                                <spring:message code="calendar.entry.weeklyShort" /> ·
                                <%-- getRecurring(), not .recurring: EL resolves that property to the
                                     boolean isRecurring(). --%>
                                <spring:message code="weekday.short.${entry.getRecurring().getWeekday(currentUser.timezone)}" />
                                <c:out value="${startTime}" />
                            </c:when>
                            <c:otherwise><c:out value="${rangeText}" /></c:otherwise>
                        </c:choose>
                    </span>
                </p>
                <p class="paw-cal-pop-sub"><c:out value="${roleText}" /></p>
            </div>
        </div>

        <div class="paw-cal-pop-row">
            <fmt:formatNumber var="hoursText" value="${entry.durationMinutes / 60}" maxFractionDigits="1" />
            <span><ui:price amount="${entry.totalPrice}" /> · <spring:message code="calendar.entry.hours"><spring:argument value="${hoursText}" /></spring:message></span>
            <c:choose>
                <c:when test="${not empty entry.expiresAt}">
                    <c:set var="expiresText"><ui:dateTimeRange from="${entry.expiresAt}" zone="${zoneId}" /></c:set>
                    <span class="paw-cal-pop-status">
                        <spring:message code="calendar.entry.expires"><spring:argument value="${fn:trim(expiresText)}" /></spring:message>
                    </span>
                </c:when>
                <c:when test="${canReview}">
                    <span class="paw-cal-pop-status"><spring:message code="calendar.entry.completed" /></span>
                </c:when>
                <c:otherwise>
                    <span class="paw-cal-pop-status"><c:out value="${stateText}" /></span>
                </c:otherwise>
            </c:choose>
        </div>

        <c:if test="${not empty entryConflicts}">
            <c:set var="conflictDates" value="" />
            <c:forEach var="clash" items="${entryConflicts}" varStatus="clashStatus">
                <fmt:formatDate var="clashDate" value="${paw:asDate(clash.timeStart)}" timeZone="${zoneId}" type="date" dateStyle="medium" />
                <c:set var="conflictDates" value="${conflictDates}${clashStatus.first ? '' : '; '}${clashDate}" />
            </c:forEach>
            <p class="paw-cal-pop-warn">
                <spring:message code="calendar.entry.conflict"><spring:argument value="${conflictDates}" /></spring:message>
            </p>
            <spring:message var="acceptConfirmText" code="calendar.entry.confirmAcceptConflicts" htmlEscape="false" />
        </c:if>

        <p class="paw-cal-pop-contact">
            <a href="mailto:<c:out value='${counterpart.email}' />"><c:out value="${counterpart.email}" /></a>
        </p>

        <c:if test="${canAnswer or canCancel or not tutorSide}">
            <div class="paw-cal-pop-actions">
                <c:if test="${canAnswer}">
                    <spring:message var="acceptText" code="myclasses.actions.accept" htmlEscape="false" />
                    <spring:message var="declineText" code="myclasses.actions.decline" htmlEscape="false" />
                    <spring:message var="declineConfirmText" code="myclasses.actions.confirmDecline" htmlEscape="false" />
                    <ui:calendarActionForm action="${actionBase}/confirm" text="${acceptText}" primary="true"
                                           confirmMessage="${acceptConfirmText}"
                                           month="${month}" state="${state}" role="${role}" />
                    <ui:calendarActionForm action="${actionBase}/cancel-tutor" text="${declineText}"
                                           confirmMessage="${declineConfirmText}"
                                           month="${month}" state="${state}" role="${role}" />
                </c:if>
                <c:if test="${canCancel}">
                    <spring:message var="cancelText" code="myclasses.actions.cancel" htmlEscape="false" />
                    <ui:calendarActionForm action="${actionBase}/${tutorSide ? 'cancel-tutor' : 'cancel-student'}"
                                           text="${cancelText}" confirmMessage="${cancelConfirmText}"
                                           month="${month}" state="${state}" role="${role}" />
                </c:if>
                <%-- A tutor has a public page; a student does not, so the
                     tutor's side has no profile button. --%>
                <c:if test="${not tutorSide}">
                    <c:if test="${canReview}">
                        <spring:message var="leaveReviewText" code="myclasses.actions.leaveReview" htmlEscape="false" />
                        <c:url var="leaveReviewUrl" value="/tutors/${entry.tutor.id}#reviews" />
                        <ui:button text="${leaveReviewText}" type="primary" size="sm" href="${leaveReviewUrl}" />
                    </c:if>
                    <spring:message var="profileText" code="calendar.entry.profile" htmlEscape="false" />
                    <c:url var="profileUrl" value="/tutors/${entry.tutor.id}" />
                    <ui:button text="${profileText}" type="ghost" size="sm" href="${profileUrl}" />
                </c:if>
            </div>
        </c:if>
    </div>
</li>
