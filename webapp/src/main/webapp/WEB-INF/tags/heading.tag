<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="level" required="true" rtexprvalue="true" description="1 to 4" %>
<%@ attribute name="text" required="true" rtexprvalue="true" %>

<c:choose>
  <c:when test="${level == 1}"><h1 class="paw-heading paw-h1"><c:out value="${text}" /></h1></c:when>
  <c:when test="${level == 2}"><h2 class="paw-heading paw-h2"><c:out value="${text}" /></h2></c:when>
  <c:when test="${level == 3}"><h3 class="paw-heading paw-h3"><c:out value="${text}" /></h3></c:when>
  <c:otherwise><h4 class="paw-heading paw-h4"><c:out value="${text}" /></h4></c:otherwise>
</c:choose>
