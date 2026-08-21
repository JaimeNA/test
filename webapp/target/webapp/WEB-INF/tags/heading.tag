<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="level" required="true" rtexprvalue="true" description="1 a 4" %>
<%@ attribute name="text" required="true" rtexprvalue="true" %>

<c:choose>
  <c:when test="${level == 1}"><h1 class="paw-heading paw-h1">${text}</h1></c:when>
  <c:when test="${level == 2}"><h2 class="paw-heading paw-h2">${text}</h2></c:when>
  <c:when test="${level == 3}"><h3 class="paw-heading paw-h3">${text}</h3></c:when>
  <c:otherwise><h4 class="paw-heading paw-h4">${text}</h4></c:otherwise>
</c:choose>
