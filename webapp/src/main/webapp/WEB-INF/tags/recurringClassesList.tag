<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>
<%@ attribute name="rows" required="true" rtexprvalue="true" type="java.util.List"
             description="the recurring classes to list, each a RecurringReservation" %>
<%@ attribute name="tutorSide" required="false" rtexprvalue="true" type="java.lang.Boolean"
             description="true for the tutor's side (accepts/declines), false/absent for the student's" %>
<%@ attribute name="zone" required="false" rtexprvalue="true" type="java.time.ZoneId"
             description="viewer zone; defaults to currentUser.timezone" %>
<%@ attribute name="recurringConflicts" required="false" rtexprvalue="true" type="java.util.Map"
             description="map of recurringReservationId to list of conflicting single Reservation" %>

<c:set var="userZone" value="${not empty zone ? zone : currentUser.timezone}" />
<c:set var="userZoneId" value="${userZone.id}" />

<div class="paw-myclasses-list">
    <c:forEach var="row" items="${rows}">
        <c:set var="res" value="${row}" />
        <c:set var="conflicts" value="${not empty recurringConflicts ? recurringConflicts[res.recurringReservationId] : null}" />
        <c:set var="hasConflicts" value="${not empty conflicts}" />
        <div class="paw-myclasses-row">
            <div class="paw-myclasses-main">
                <div class="paw-myclasses-with">
                    <ui:counterpartToggle id="counterpart-rec-${row.recurringReservationId}"
                                          user="${tutorSide ? row.student : row.tutor.user}" />
                </div>
                <span class="paw-myclasses-when">
                    <span class="paw-myclasses-schedule">
                        <spring:message code="weekday.every.${res.getWeekday(userZone)}" />, <fmt:formatDate value="${paw:asDate(res.firstClassStartInstant)}" timeZone="${userZoneId}" type="time" timeStyle="short" /> - <fmt:formatDate value="${paw:asDate(res.firstClassEndInstant)}" timeZone="${userZoneId}" type="time" timeStyle="short" />
                    </span>
                    <span class="paw-myclasses-date-hint">
                        <fmt:formatDate var="formattedFirstClass" value="${paw:asDate(res.firstClassStartInstant)}" timeZone="${userZoneId}" type="date" dateStyle="medium" />
                        <spring:message code="myclasses.recurring.firstClassDate" arguments="${formattedFirstClass}" />
                    </span>
                </span>
                <span class="paw-myclasses-lang"><spring:message code="language.${res.language}" /></span>
                <span class="paw-myclasses-price">
                    <spring:message var="perClassSuffix" code="myclasses.recurring.perClass" />
                    <ui:price amount="${res.totalPrice}" suffix="${perClassSuffix}" />
                    <fmt:formatNumber var="hourlyRateText" value="${res.price}" pattern="#,##0" />
                    <fmt:formatNumber var="hoursText" value="${res.hours}" maxFractionDigits="1" />
                    <span class="paw-myclasses-price-detail">
                        <spring:message code="myclasses.priceBreakdown" arguments="${hourlyRateText}|${hoursText}" argumentSeparator="|" />
                    </span>
                </span>
                <span class="paw-badge paw-badge-${res.state}"><spring:message code="myclasses.state.${res.state}" /></span>
            </div>

            <div class="paw-myclasses-actions">
                <c:choose>
                    <c:when test="${tutorSide}">
                        <c:if test="${res.state == 'PENDING'}">
                            <c:choose>
                                <c:when test="${hasConflicts}">
                                    <button type="button" class="paw-btn paw-btn-primary paw-btn-sm paw-btn-has-badge"
                                            data-bs-toggle="modal"
                                            data-bs-target="#modal-recurring-conflict-${res.recurringReservationId}">
                                        <spring:message code="myclasses.actions.accept" />
                                        <span class="paw-conflict-indicator" title="<spring:message code='myclasses.recurring.conflictIndicatorTitle' htmlEscape='true'/>">!</span>
                                    </button>
                                </c:when>
                                <c:otherwise>
                                    <form method="post" action="<c:url value='/recurring-reservations/${res.recurringReservationId}/confirm'/>">
                                        <c:if test="${not empty _csrf}">
                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                        </c:if>
                                        <button type="submit" class="paw-btn paw-btn-primary paw-btn-sm"><spring:message code="myclasses.actions.accept" /></button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                            <form method="post" action="<c:url value='/recurring-reservations/${res.recurringReservationId}/cancel-tutor'/>"
                                  data-confirm-message="<spring:message code='myclasses.actions.confirmDecline' />">
                                <c:if test="${not empty _csrf}">
                                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                </c:if>
                                <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><spring:message code="myclasses.actions.decline" /></button>
                            </form>
                        </c:if>
                        <c:if test="${res.state == 'CONFIRMED'}">
                            <form method="post" action="<c:url value='/recurring-reservations/${res.recurringReservationId}/cancel-tutor'/>"
                                  data-confirm-message="<spring:message code='myclasses.recurring.confirmCancel' />">
                                <c:if test="${not empty _csrf}">
                                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                </c:if>
                                <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><spring:message code="myclasses.actions.cancel" /></button>
                            </form>
                        </c:if>
                    </c:when>
                    <c:otherwise>
                        <form method="post" action="<c:url value='/recurring-reservations/${res.recurringReservationId}/cancel-student'/>"
                              data-confirm-message="<spring:message code='myclasses.recurring.confirmCancel' />">
                            <c:if test="${not empty _csrf}">
                                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                            </c:if>
                            <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><spring:message code="myclasses.actions.cancel" /></button>
                        </form>
                    </c:otherwise>
                </c:choose>
            </div>
            <ui:counterpartCard id="counterpart-rec-${row.recurringReservationId}"
                                user="${tutorSide ? row.student : row.tutor.user}"
                                tutor="${tutorSide ? null : row.tutor}"
                                language="${res.language}"
                                classInfo="${res.classInfo}"
                                classInfoAction="/recurring-reservations/${row.recurringReservationId}/class-info">
                <spring:message code="weekday.every.${res.getWeekday(userZone)}" />, <fmt:formatDate value="${paw:asDate(res.firstClassStartInstant)}" timeZone="${userZoneId}" type="time" timeStyle="short" /> - <fmt:formatDate value="${paw:asDate(res.firstClassEndInstant)}" timeZone="${userZoneId}" type="time" timeStyle="short" />
            </ui:counterpartCard>
        </div>
    </c:forEach>

    <c:if test="${tutorSide}">
        <c:forEach var="row" items="${rows}">
            <c:set var="conflicts" value="${not empty recurringConflicts ? recurringConflicts[row.recurringReservationId] : null}" />
            <c:if test="${row.state == 'PENDING' and not empty conflicts}">
                <div class="modal fade" id="modal-recurring-conflict-${row.recurringReservationId}" tabindex="-1" aria-labelledby="modal-recurring-conflict-label-${row.recurringReservationId}" aria-hidden="true">
                    <div class="modal-dialog modal-dialog-centered">
                        <div class="modal-content">
                            <div class="modal-header">
                                <h5 class="modal-title" id="modal-recurring-conflict-label-${row.recurringReservationId}">
                                    <spring:message code="myclasses.recurring.conflictModalTitle" />
                                </h5>
                                <spring:message var="modalCloseText" code="common.close" htmlEscape="true" />
                                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="${modalCloseText}"></button>
                            </div>
                            <div class="modal-body">
                                <p class="mb-3">
                                    <spring:message code="myclasses.recurring.conflictWarning" />
                                </p>
                                <div class="table-responsive">
                                    <table class="table table-sm paw-conflict-table">
                                        <thead>
                                            <tr>
                                                <th><spring:message code="myclasses.recurring.conflictDate" /></th>
                                                <th><spring:message code="myclasses.recurring.conflictTime" /></th>
                                                <th><spring:message code="myclasses.recurring.conflictStudent" /></th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            <c:forEach var="c" items="${conflicts}">
                                                <tr>
                                                    <td>
                                                        <fmt:formatDate value="${paw:asDate(c.timeStart)}" timeZone="${userZoneId}" dateStyle="medium" type="date" />
                                                    </td>
                                                    <td>
                                                        <fmt:formatDate value="${paw:asDate(c.timeStart)}" timeZone="${userZoneId}" type="time" timeStyle="short" />
                                                        &ndash;
                                                        <fmt:formatDate value="${paw:asDate(c.timeEnd)}" timeZone="${userZoneId}" type="time" timeStyle="short" />
                                                    </td>
                                                    <td>
                                                        <c:out value="${c.student.name}" />
                                                    </td>
                                                </tr>
                                            </c:forEach>
                                        </tbody>
                                    </table>
                                </div>
                            </div>
                            <div class="modal-footer">
                                <button type="button" class="paw-btn paw-btn-ghost paw-btn-sm" data-bs-dismiss="modal">
                                    <spring:message code="myclasses.actions.confirmNo" />
                                </button>
                                <form method="post" action="<c:url value='/recurring-reservations/${row.recurringReservationId}/confirm'/>">
                                    <c:if test="${not empty _csrf}">
                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                    </c:if>
                                    <button type="submit" class="paw-btn paw-btn-primary paw-btn-sm">
                                        <spring:message code="myclasses.recurring.confirmAcceptAnyway" />
                                    </button>
                                </form>
                            </div>
                        </div>
                    </div>
                </div>
            </c:if>
        </c:forEach>
    </c:if>
</div>
