<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="titleCode" required="true" rtexprvalue="true" description="message code of the step's question" %>
<%@ attribute name="descCode" required="true" rtexprvalue="true" description="message code of the step's hint" %>
<%@ attribute name="hidden" required="false" rtexprvalue="true" type="java.lang.Boolean"
             description="every step but the first starts hidden; assistant.js shows one at a time" %>

<%-- One step of the search assistant: its question and hint, then the body (the answers). --%>
<section class="paw-wizard-step"<c:if test="${hidden}"> hidden</c:if>>
  <div class="paw-step-head">
    <h2 class="paw-step-title"><spring:message code="${titleCode}" /></h2>
    <p class="paw-step-desc"><spring:message code="${descCode}" /></p>
  </div>
  <jsp:doBody />
</section>
