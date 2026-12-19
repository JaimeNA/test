<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="page" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.dto.PageDTO"
              description="the PageDTO being paginated" %>
<%@ attribute name="ariaLabel" required="true" rtexprvalue="true" description="accessible name of the navigation" %>
<%@ attribute name="prevUrl" required="true" rtexprvalue="true"
              description="full URL of the previous page, with the listing's active filters" %>
<%@ attribute name="nextUrl" required="true" rtexprvalue="true"
              description="full URL of the next page, with the listing's active filters" %>

<%-- Previous / "Page X of Y" / next. Each listing builds its own two URLs (c:url,
     searchLink, classesLink...) because only it knows which parameters must
     survive the page change; this tag only draws the controls. --%>
<c:if test="${page.totalPages > 1}">
    <nav class="paw-pagination" aria-label="<c:out value='${ariaLabel}'/>">
        <c:choose>
            <c:when test="${page.hasPrevious}">
                <a class="paw-btn paw-btn-ghost paw-btn-sm" href="<c:out value='${prevUrl}'/>">&#8592; <spring:message code="pagination.prev" /></a>
            </c:when>
            <c:otherwise>
                <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true">&#8592; <spring:message code="pagination.prev" /></span>
            </c:otherwise>
        </c:choose>
        <span class="paw-pagination-status"><spring:message code="pagination.status" arguments="${page.page},${page.totalPages}" /></span>
        <c:choose>
            <c:when test="${page.hasNext}">
                <a class="paw-btn paw-btn-ghost paw-btn-sm" href="<c:out value='${nextUrl}'/>"><spring:message code="pagination.next" /> &#8594;</a>
            </c:when>
            <c:otherwise>
                <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true"><spring:message code="pagination.next" /> &#8594;</span>
            </c:otherwise>
        </c:choose>
    </nav>
</c:if>
