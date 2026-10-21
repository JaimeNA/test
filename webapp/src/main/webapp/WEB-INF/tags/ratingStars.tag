<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="summary" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.dto.RatingSummaryDTO" %>

<%-- Nothing renders for a tutor with no reviews yet: no average to show, and
     an empty star row would read as "0 stars", not "unrated". --%>
<c:if test="${summary.count > 0}">
  <span class="paw-rating">
    <ui:stars filled="${summary.roundedStars}" />
    <fmt:formatNumber var="paw_rt_avg" value="${summary.average}" pattern="0.0" />
    <span class="paw-rating-value"><c:out value="${paw_rt_avg}" /></span>
    <span class="paw-rating-count">(<c:out value="${summary.count}" />)</span>
  </span>
</c:if>
