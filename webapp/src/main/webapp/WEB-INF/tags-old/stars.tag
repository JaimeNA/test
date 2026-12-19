<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="filled" required="true" rtexprvalue="true" type="java.lang.Integer"
             description="how many of the 5 stars render filled, 0-5" %>

<span class="paw-rating-stars">
  <c:forEach begin="1" end="5" var="i">
    <span class="paw-rating-star${i <= filled ? ' filled' : ''}">★</span>
  </c:forEach>
</span>
