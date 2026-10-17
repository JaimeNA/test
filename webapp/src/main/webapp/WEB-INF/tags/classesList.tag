<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>
<%@ attribute name="rows" required="true" rtexprvalue="true" type="java.util.List"
             description="the classes to list, each a ReservationWithCounterpartDTO" %>
<%@ attribute name="tutorSide" required="false" rtexprvalue="true" type="java.lang.Boolean"
             description="true for the tutor's side (accepts/declines), false/absent for the student's" %>
<%@ attribute name="totalItems" required="true" rtexprvalue="true" type="java.lang.Integer"
             description="total reservations across all pages, to tell an out-of-range page from a genuinely empty list" %>
<%@ attribute name="form" required="true" rtexprvalue="true" type="ar.edu.itba.paw.webapp.form.ClassesPageForm"
             description="needed to build the 'go to first page' link" %>
<%@ attribute name="tab" required="true" rtexprvalue="true"
             description="STUDENT or TUTOR: which tab the 'go to first page' link should land on" %>
<%@ attribute name="stateFilter" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.ReservationState"
             description="the tutor side's active state filter (PENDING/CONFIRMED), or null/absent for all" %>

<c:set var="now" value="${paw:nowUtc()}" />

<%-- Filter pills, tutor side only: a toggle between three discrete states,
     not a combinable filter set, so plain links (not a <form>) are enough
     (AGENTS.md's "one <form method=get>" rule targets combinable filters).
     Switching filter always lands on tutorPage=1: the new subset may not
     have as many pages as the one being left. --%>
<c:if test="${tutorSide}">
    <spring:message var="filterAllText" code="myclasses.filter.all" htmlEscape="false" />
    <spring:message var="filterPendingText" code="myclasses.state.PENDING" htmlEscape="false" />
    <spring:message var="filterConfirmedText" code="myclasses.state.CONFIRMED" htmlEscape="false" />
    <%-- A custom tag nested inside another custom tag's attribute value is
         never invoked (Jasper only expands nested tags inside plain template
         text, e.g. a literal <a href="...">); the href has to be resolved
         into a variable first, same as classes.jsp's editTutorUrl. --%>
    <c:set var="filterAllHref"><ui:classesLink form="${form}" tab="TUTOR" page="1"/></c:set>
    <c:set var="filterPendingHref"><ui:classesLink form="${form}" tab="TUTOR" page="1" state="PENDING"/></c:set>
    <c:set var="filterConfirmedHref"><ui:classesLink form="${form}" tab="TUTOR" page="1" state="CONFIRMED"/></c:set>
    <div class="paw-myclasses-filters">
        <ui:button text="${filterAllText}" size="sm" type="${empty stateFilter ? 'primary' : 'ghost'}"
                   href="${filterAllHref}" />
        <ui:button text="${filterPendingText}" size="sm" type="${stateFilter == 'PENDING' ? 'primary' : 'ghost'}"
                   href="${filterPendingHref}" />
        <ui:button text="${filterConfirmedText}" size="sm" type="${stateFilter == 'CONFIRMED' ? 'primary' : 'ghost'}"
                   href="${filterConfirmedHref}" />
    </div>
</c:if>

<%-- Both sides of a reservation look alike and act differently: the student
     only cancels, the tutor accepts, declines or cancels. One parametrized
     markup, not two near-identical lists in two views (AGENTS.md). --%>

<c:choose>
    <c:when test="${empty rows}">
        <div class="paw-tutor-empty">
            <c:choose>
                <%-- Real data exists, this page just doesn't have any of it: an
                    out-of-range page number is not the same as "no classes". --%>
                <c:when test="${totalItems > 0}">
                    <spring:message var="emptyPageText" code="myclasses.emptyPage" arguments="${totalItems}" htmlEscape="false" />
                    <p><c:out value="${emptyPageText}" /></p>
                    <spring:message var="goToFirstPageText" code="myclasses.goToFirstPage" htmlEscape="false" />
                    <c:set var="firstPageHref"><ui:classesLink form="${form}" tab="${tab}" page="1" state="${stateFilter}"/></c:set>
                    <ui:button text="${goToFirstPageText}" type="ghost" size="md" href="${firstPageHref}" />
                </c:when>

                <c:when test="${tutorSide and not empty stateFilter}">
                    <p><spring:message code="myclasses.filter.empty" /></p>
                    <spring:message var="viewAllText" code="myclasses.filter.all" htmlEscape="false" />
                    <c:set var="viewAllHref"><ui:classesLink form="${form}" tab="TUTOR" page="1"/></c:set>
                    <ui:button text="${viewAllText}" type="ghost" size="md" href="${viewAllHref}" />
                </c:when>

                <c:when test="${tutorSide}">
                    <p><spring:message code="myclasses.empty.tutor" /></p>
                </c:when>

                <c:otherwise>
                    <p><spring:message code="myclasses.empty.student" /></p>
                    <spring:message var="findTutorsText" code="myclasses.empty.student.cta" htmlEscape="false" />
                    <ui:button text="${findTutorsText}" type="ghost" size="md" href="${pageContext.request.contextPath}/" />
                </c:otherwise>
            </c:choose>
        </div>
    </c:when>
    <c:otherwise>
        <spring:message var="classesZoneText" code="myclasses.zoneLabel" htmlEscape="false">
            <spring:argument value="${paw:zoneName(currentUser.timezone, pageContext.response.locale)}" />
        </spring:message>
        <p class="paw-field-hint"><c:out value="${classesZoneText}" /></p>

        <div class="paw-myclasses-list">
            <c:forEach var="row" items="${rows}">
                <c:set var="counterpartId" value="${tutorSide ? row.student.userId : row.tutor.id}" />
                <div class="paw-myclasses-row">
                    <div class="paw-myclasses-main">
                        <span class="paw-myclasses-with">
                            <span class="paw-myclasses-name">
                                <spring:message code="myclasses.withLabel" />
                                <%-- A tutor has a public page to link to; a student does not.
                                    Both sides get the other party's email to reach them. --%>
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
                                <ui:dateTimeRange from="${row.timeStart}" to="${row.timeEnd}" zone="${currentUser.timezone}" />
                            </span>
                        </span>
                        <span class="paw-myclasses-lang"><spring:message code="language.${row.language}" /></span>
                        <%-- The student pays (and the tutor earns) rate x hours, not the rate the
                             tutor's page advertises: the breakdown says where the total comes from. --%>
                        <span class="paw-myclasses-price">
                            <ui:price amount="${row.totalPrice}" />
                            <fmt:formatNumber var="hourlyRateText" value="${row.price}" pattern="#,##0" />
                            <fmt:formatNumber var="hoursText" value="${row.hours}" maxFractionDigits="1" />
                            <span class="paw-myclasses-price-detail">
                                <spring:message code="myclasses.priceBreakdown" arguments="${hourlyRateText}|${hoursText}" argumentSeparator="|" />
                            </span>
                        </span>
                        <span class="paw-badge paw-badge-${row.state}"><spring:message code="myclasses.state.${row.state}" /></span>
                    </div>

                    <div class="paw-myclasses-actions">
                        <c:choose>
                            <c:when test="${tutorSide}">
                                <c:if test="${row.state == 'PENDING'}">
                                    <form method="post" action="<c:url value='/reservations/${row.reservationId}/confirm'/>">
                                        <c:if test="${not empty _csrf}">
                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                        </c:if>
                                        <button type="submit" class="paw-btn paw-btn-primary paw-btn-sm"><spring:message code="myclasses.actions.accept" /></button>
                                    </form>
                                    <form method="post" action="<c:url value='/reservations/${row.reservationId}/cancel-tutor'/>"
                                          data-confirm-message="<spring:message code='myclasses.actions.confirmDecline' />">
                                        <c:if test="${not empty _csrf}">
                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                        </c:if>
                                        <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><spring:message code="myclasses.actions.decline" /></button>
                                    </form>
                                </c:if>
                                <c:if test="${row.state == 'CONFIRMED' and paw:isAfter(row.timeEnd, now)}">
                                    <form method="post" action="<c:url value='/reservations/${row.reservationId}/cancel-tutor'/>"
                                          data-confirm-message="<spring:message code='myclasses.actions.confirmCancel' />">
                                        <c:if test="${not empty _csrf}">
                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                        </c:if>
                                        <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><spring:message code="myclasses.actions.cancel" /></button>
                                    </form>
                                </c:if>
                            </c:when>
                            <c:otherwise>
                                <c:if test="${paw:isAfter(row.timeEnd, now)}">
                                <form method="post" action="<c:url value='/reservations/${row.reservationId}/cancel-student'/>"
                                      data-confirm-message="<spring:message code='myclasses.actions.confirmCancel' />">
                                    <c:if test="${not empty _csrf}">
                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                    </c:if>
                                    <button type="submit" class="paw-btn paw-btn-ghost paw-btn-sm"><spring:message code="myclasses.actions.cancel" /></button>
                                </form>
                                </c:if>
                                <%-- A confirmed class that already ended is the completed class
                                     ReviewService.canReview requires; the tutor's page re-checks it
                                     and only renders the form if it holds. --%>
                                <c:if test="${row.state == 'CONFIRMED' and not paw:isAfter(row.timeEnd, now)}">
                                    <spring:message var="leaveReviewText" code="myclasses.actions.leaveReview" htmlEscape="false" />
                                    <c:url var="leaveReviewUrl" value="/tutors/${counterpartId}#reviews" />
                                    <ui:button text="${leaveReviewText}" type="primary" size="sm" href="${leaveReviewUrl}" />
                                </c:if>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </c:forEach>
        </div>
    </c:otherwise>
</c:choose>
