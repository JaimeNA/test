<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="variant" required="false" rtexprvalue="true" description="p|span, default p" %>
<%@ attribute name="text" required="true" rtexprvalue="true" %>

<c:choose>
  <c:when test="${variant == 'span'}"><span class="paw-text paw-span"><c:out value="${text}" /></span></c:when>
  <c:otherwise><p class="paw-text paw-p"><c:out value="${text}" /></p></c:otherwise>
</c:choose>
