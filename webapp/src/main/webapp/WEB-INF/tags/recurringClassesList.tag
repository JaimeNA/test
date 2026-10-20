<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>
<%@ attribute name="rows" required="true" rtexprvalue="true" type="java.util.List"
             description="the recurring classes to list, each a RecurringReservationWithCounterpart" %>
<%@ attribute name="tutorSide" required="false" rtexprvalue="true" type="java.lang.Boolean"
             description="true for the tutor's side (accepts/declines), false/absent for the student's" %>
<%@ attribute name="zone" required="false" rtexprvalue="true" type="java.time.ZoneId"
             description="viewer zone; defaults to currentUser.timezone" %>

<c:set var="userZone" value="${not empty zone ? zone : currentUser.timezone}" />
<c:set var="userZoneId" value="${userZone.id}" />

<div class="paw-myclasses-list">
    <c:forEach var="row" items="${rows}">
        <c:set var="res" value="${row}" />
        <c:set var="counterpartId" value="${tutorSide ? row.student.userId : row.tutor.id}" />
        <div class="paw-myclasses-row">
            <div class="paw-myclasses-main">
                <span class="paw-myclasses-with">
                    <span class="paw-myclasses-name">
                        <spring:message code="myclasses.withLabel" />
                        <c:choose>
                            <c:when test="${tutorSide}">
                                <c:out value="${row.student.name}" />
                            </c:when>
                            <c:otherwise>
                                <a href="<c:url value='/tutors/${counterpartId}'/>"><c:out value="${row.tutor.user.name}" /></a>
                            </c:otherwise>
                        </c:choose>
                    </span>
                    <c:choose>
                        <c:when test="${tutorSide}">
                        <a class="paw-myclasses-email" href="mailto:<c:out value='${row.student.email}' />"><c:out value="${row.student.email}" /></a>
                        </c:when>
                        <c:otherwise>
                        <a class="paw-myclasses-email" href="mailto:<c:out value='${row.tutor.user.email}' />"><c:out value="${row.tutor.user.email}" /></a>
                        </c:otherwise>
                    </c:choose>
                </span>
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
                            <form method="post" action="<c:url value='/recurring-reservations/${res.recurringReservationId}/confirm'/>">
                                <c:if test="${not empty _csrf}">
                                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                </c:if>
                                <button type="submit" class="paw-btn paw-btn-primary paw-btn-sm"><spring:message code="myclasses.actions.accept" /></button>
                            </form>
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
        </div>
    </c:forEach>
</div>
