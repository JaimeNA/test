<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="titleCode" required="true" rtexprvalue="true" %>

<%-- A titled block of answers inside the assistant's preferences step. --%>
<div class="paw-pref-block">
  <h3 class="paw-pref-label"><spring:message code="${titleCode}" /></h3>
  <jsp:doBody />
</div>
