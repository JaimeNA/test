<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="name" required="true" rtexprvalue="true" description="request parameter this answer is submitted as" %>
<%@ attribute name="value" required="true" rtexprvalue="true" description="value submitted; empty means no preference" %>
<%@ attribute name="checked" required="false" rtexprvalue="true" type="java.lang.Boolean" %>
<%@ attribute name="titleCode" required="true" rtexprvalue="true" %>
<%@ attribute name="descCode" required="false" rtexprvalue="true" %>
<%@ attribute name="badgeClass" required="false" rtexprvalue="true" description="color of the icon badge (paw-badge-*)" %>
<%@ attribute name="icon" required="false" fragment="true" description="svg shown in a badge before the text" %>
<%@ attribute name="detail" required="false" fragment="true" description="markup that takes the place of descCode" %>

<%-- Selectable card of the search assistant: a radio input the card styles by :has(:checked). --%>
<jsp:invoke fragment="icon" var="iconMarkup" />
<jsp:invoke fragment="detail" var="detailMarkup" />
<label class="paw-selection-card">
  <input type="radio" name="<c:out value='${name}'/>" value="<c:out value='${value}'/>" class="paw-sr-only"<c:if test="${checked}"> checked</c:if>>
  <div class="paw-selection-card-inner">
    <c:if test="${not empty iconMarkup}">
      <div class="paw-card-icon-badge <c:out value='${badgeClass}'/>" aria-hidden="true">${iconMarkup}</div>
    </c:if>
    <div class="paw-selection-card-content">
      <span class="paw-selection-card-title"><spring:message code="${titleCode}" /></span>
      <c:if test="${not empty descCode}">
        <span class="paw-selection-card-desc"><spring:message code="${descCode}" /></span>
      </c:if>
      <c:if test="${not empty detailMarkup}">
        <span class="paw-selection-card-desc">${detailMarkup}</span>
      </c:if>
    </div>
  </div>
</label>
