<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="columns" required="true" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="labelCode" required="true" rtexprvalue="true" description="message code of the group's accessible name" %>

<%-- Grid of option cards that answer one question (one radio group). --%>
<spring:message var="groupLabel" code="${labelCode}" htmlEscape="false" />
<div class="paw-cards-grid paw-cards-grid-<c:out value='${columns}'/>" role="radiogroup" aria-label="<c:out value='${groupLabel}'/>">
  <jsp:doBody />
</div>
