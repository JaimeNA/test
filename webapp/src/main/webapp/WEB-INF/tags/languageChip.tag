<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="language" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.Language" %>
<%@ attribute name="minLevel" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.ProficiencyLevel" %>
<%@ attribute name="maxLevel" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.ProficiencyLevel" %>

<%-- A language a tutor teaches and the range of levels they teach in it. --%>
<spring:message var="flagCode" code="language.${language}.flag" htmlEscape="false" />
<c:choose>
  <c:when test="${minLevel == maxLevel}"><c:set var="levelsLabel" value="${minLevel}" /></c:when>
  <c:otherwise><c:set var="levelsLabel" value="${minLevel} – ${maxLevel}" /></c:otherwise>
</c:choose>

<span class="paw-lang-chip">
  <span class="paw-lang-flag" style="background-image:url('https://flagcdn.com/w40/<c:out value='${flagCode}'/>.png');"></span>
  <span class="paw-lang-name"><spring:message code="language.${language}" /></span>
  <span class="paw-lang-levels"><c:out value="${levelsLabel}" /></span>
</span>
