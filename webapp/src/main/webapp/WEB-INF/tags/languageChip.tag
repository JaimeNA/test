<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="name" required="true" rtexprvalue="true" description="Inglés|Portugués|Italiano|Francés|Alemán" %>
<%@ attribute name="levelsLabel" required="true" rtexprvalue="true" description="niveles ya unidos, ej. B2 · C1 · C2" %>

<c:choose>
  <c:when test="${name == 'Inglés'}"><c:set var="flagCode" value="gb" /></c:when>
  <c:when test="${name == 'Portugués'}"><c:set var="flagCode" value="br" /></c:when>
  <c:when test="${name == 'Italiano'}"><c:set var="flagCode" value="it" /></c:when>
  <c:when test="${name == 'Francés'}"><c:set var="flagCode" value="fr" /></c:when>
  <c:when test="${name == 'Alemán'}"><c:set var="flagCode" value="de" /></c:when>
  <c:otherwise><c:set var="flagCode" value="un" /></c:otherwise>
</c:choose>

<span class="paw-lang-chip">
  <span class="paw-lang-flag" style="background-image:url('https://flagcdn.com/w40/${flagCode}.png');"></span>
  <span class="paw-lang-name"><c:out value="${name}" /></span>
  <span class="paw-lang-levels"><c:out value="${levelsLabel}" /></span>
</span>
