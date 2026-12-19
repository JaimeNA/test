<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%@ attribute name="form" required="true" rtexprvalue="true"
              type="ar.edu.itba.paw.webapp.form.ClassesPageForm" %>
<%@ attribute name="tab" required="true" rtexprvalue="true" %>
<%@ attribute name="page" required="false" rtexprvalue="true"
              type="java.lang.Integer" %>
<%@ attribute name="state" required="false" rtexprvalue="true" %>
<%@ attribute name="recurring" required="false" rtexprvalue="true"
              type="java.lang.Boolean" %>

<c:url value="/classes">
    <c:param name="tab" value="${tab}" />
	<c:param name="studentPage"
			value="${not recurring and tab == 'STUDENT' and not empty page
					? page : form.studentPage}" />

	<c:param name="tutorPage"
			value="${not recurring and tab == 'TUTOR' and not empty page
					? page : form.tutorPage}" />

	<c:param name="studentRecurringPage"
			value="${recurring and tab == 'STUDENT' and not empty page
					? page : form.studentRecurringPage}" />

	<c:param name="tutorRecurringPage"
			value="${recurring and tab == 'TUTOR' and not empty page
					? page : form.tutorRecurringPage}" />

    <c:if test="${tab == 'TUTOR' and not empty state}">
        <c:param name="state" value="${state}" />
    </c:if>
</c:url>