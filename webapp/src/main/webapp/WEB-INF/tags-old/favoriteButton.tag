<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="tutorId" required="true" rtexprvalue="true" type="java.lang.Long" %>
<%@ attribute name="favorite" required="true" rtexprvalue="true" type="java.lang.Boolean" %>

<%-- The star of a tutor's page. Two idempotent POSTs, not a toggle: a stale
     tab must not flip the state. An anonymous visitor is sent to the login
     instead: a POST intercepted by the login would come back as a GET. --%>
<spring:message var="addText" code="tutor.detail.favorite.add" htmlEscape="false" />
<spring:message var="removeText" code="tutor.detail.favorite.remove" htmlEscape="false" />

<sec:authorize access="isAnonymous()">
  <c:url var="loginUrl" value="/login" />
  <ui:button text="☆ ${addText}" type="outline" size="sm" href="${loginUrl}" />
</sec:authorize>
<sec:authorize access="isAuthenticated()">
  <c:url var="actionUrl" value="/tutors/${tutorId}/${favorite ? 'unfavorite' : 'favorite'}" />
  <form method="post" action="${actionUrl}" class="paw-favorite-form">
    <c:if test="${not empty _csrf}">
      <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
    </c:if>
    <c:choose>
      <c:when test="${favorite}"><ui:button text="★ ${removeText}" type="primary" size="sm" htmlType="submit" /></c:when>
      <c:otherwise><ui:button text="☆ ${addText}" type="outline" size="sm" htmlType="submit" /></c:otherwise>
    </c:choose>
  </form>
</sec:authorize>
