<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="paw" uri="http://paw.itba.edu.ar/tags/functions" %>
<%@ attribute name="from" required="true" rtexprvalue="true" type="java.time.OffsetDateTime" %>
<%@ attribute name="to" required="false" rtexprvalue="true" type="java.time.OffsetDateTime"
             description="end of the range; when absent only the start is printed" %>
<%@ attribute name="zone" required="true" rtexprvalue="true"
             description="java.time.ZoneId or an IANA zone id string; fmt:formatDate accepts either as text" %>

<%-- Bridges OffsetDateTime (mandatory for every instant, AGENTS.md) into the
     java.util.Date fmt:formatDate needs, then lets JSTL do the locale- and
     zone-aware formatting: no date formatting logic in Java (AGENTS.md —
     formatting to the user's locale is the view's job). dateStyle/timeStyle
     (not a fixed pattern) so AM/PM vs 24h follows the reader's locale. --%>
<fmt:formatDate var="paw_dtr_date" value="${paw:asDate(from)}" timeZone="${zone}" type="date" dateStyle="medium" />
<fmt:formatDate var="paw_dtr_start" value="${paw:asDate(from)}" timeZone="${zone}" type="time" timeStyle="short" />
<c:choose>
    <c:when test="${not empty to}">
        <fmt:formatDate var="paw_dtr_end" value="${paw:asDate(to)}" timeZone="${zone}" type="time" timeStyle="short" />
        ${paw_dtr_date}, ${paw_dtr_start} - ${paw_dtr_end}
    </c:when>
    <c:otherwise>${paw_dtr_date}, ${paw_dtr_start}</c:otherwise>
</c:choose>
