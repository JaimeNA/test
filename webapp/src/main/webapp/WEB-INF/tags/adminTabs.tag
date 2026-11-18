<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="active" required="true" rtexprvalue="true" type="ar.edu.itba.paw.webapp.controller.AdminTab" %>
<%@ attribute name="reportsCount" required="true" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="certificatesCount" required="true" rtexprvalue="true" type="java.lang.Integer" %>

<%-- The admin panel's tabs: plain links (no data-tabs, so tabs.js never attaches),
     with the count of pending items on the two work queues. --%>
<div class="paw-tabs">
    <c:url var="reportsUrl" value="/admin"><c:param name="tab" value="reports" /></c:url>
    <c:url var="certificatesUrl" value="/admin"><c:param name="tab" value="certificates" /></c:url>
    <c:url var="adminsUrl" value="/admin"><c:param name="tab" value="admins" /></c:url>

    <a class="paw-tab" href="<c:out value='${reportsUrl}'/>" <c:if test="${active == 'REPORTS'}">aria-current="page"</c:if>>
        <spring:message code="adminPanel.tabs.reports" />
        <c:if test="${reportsCount > 0}"><span class="paw-badge paw-badge-PENDING"><c:out value="${reportsCount}" /></span></c:if>
    </a>
    <a class="paw-tab" href="<c:out value='${certificatesUrl}'/>" <c:if test="${active == 'CERTIFICATES'}">aria-current="page"</c:if>>
        <spring:message code="adminPanel.tabs.certificates" />
        <c:if test="${certificatesCount > 0}"><span class="paw-badge paw-badge-PENDING"><c:out value="${certificatesCount}" /></span></c:if>
    </a>
    <a class="paw-tab" href="<c:out value='${adminsUrl}'/>" <c:if test="${active == 'ADMINS'}">aria-current="page"</c:if>>
        <spring:message code="adminPanel.tabs.admins" />
    </a>
</div>
