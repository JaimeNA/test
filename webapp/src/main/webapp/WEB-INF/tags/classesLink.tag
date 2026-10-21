<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="form" required="true" rtexprvalue="true" type="ar.edu.itba.paw.webapp.form.ClassesPageForm" %>
<%@ attribute name="tab" required="true" rtexprvalue="true"
             description="STUDENT or TUTOR: which tab this link stays on, and whose page it overrides" %>
<%@ attribute name="page" required="false" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="state" required="false" rtexprvalue="true"
             description="the tutor side's active ReservationState filter, so paginating keeps it" %>

<%-- Rebuilds the /classes URL from both tabs' current page, overriding only
     the active tab's: paginating one side never resets the other (AGENTS.md
     — pagination keeps the active filters). Same reason "state" only travels
     on the TUTOR tab: it is that side's filter, and must survive its own
     pagination links. --%>
<c:url value="/classes">
  <c:param name="tab" value="${tab}" />
  <c:param name="studentPage" value="${tab == 'STUDENT' and not empty page ? page : form.studentPage}" />
  <c:param name="tutorPage" value="${tab == 'TUTOR' and not empty page ? page : form.tutorPage}" />
  <c:if test="${tab == 'TUTOR' and not empty state}">
    <c:param name="state" value="${state}" />
  </c:if>
</c:url>
