<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="path" required="true" rtexprvalue="true"
             description="/calendar for the whole page, /calendar/month for the month fragment" %>
<%@ attribute name="month" required="true" rtexprvalue="true" type="java.time.YearMonth" %>
<%@ attribute name="state" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.ReservationState"
             description="the active state filter, or null for all" %>
<%@ attribute name="role" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.CalendarRole"
             description="the active role filter, or null for both" %>

<%-- A calendar URL for a month that keeps the active filters (AGENTS.md:
     changing page keeps the active filters). Printed unescaped, like
     classesLink: the caller stores it in a variable and escapes it where it
     lands (an attribute). A filter that is not set is left out instead of
     sent empty. --%>
<c:url value="${path}">
  <c:param name="month" value="${month}" />
  <c:if test="${not empty state}">
    <c:param name="state" value="${state}" />
  </c:if>
  <c:if test="${not empty role}">
    <c:param name="role" value="${role}" />
  </c:if>
</c:url>
