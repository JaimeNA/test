<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="form" required="true" rtexprvalue="true" type="ar.edu.itba.paw.webapp.form.ClassesPageForm" %>
<%@ attribute name="tab" required="true" rtexprvalue="true"
             description="STUDENT or TUTOR: which tab this link stays on, and whose page/pageSize it overrides" %>
<%@ attribute name="page" required="false" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="pageSize" required="false" rtexprvalue="true" type="java.lang.Integer" %>

<%-- Rebuilds the /classes URL from both tabs' current page/pageSize,
     overriding only the active tab's: paginating one side never resets the
     other (CLAUDE.md — la paginación conserva los filtros activos). --%>
<c:url value="/classes">
  <c:param name="tab" value="${tab}" />
  <c:param name="studentPage" value="${tab == 'STUDENT' and not empty page ? page : form.studentPage}" />
  <c:param name="studentPageSize" value="${tab == 'STUDENT' and not empty pageSize ? pageSize : form.studentPageSize}" />
  <c:param name="tutorPage" value="${tab == 'TUTOR' and not empty page ? page : form.tutorPage}" />
  <c:param name="tutorPageSize" value="${tab == 'TUTOR' and not empty pageSize ? pageSize : form.tutorPageSize}" />
</c:url>
