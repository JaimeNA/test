<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ attribute name="amount" required="true" rtexprvalue="true" type="java.lang.Number" %>
<%@ attribute name="suffix" required="false" rtexprvalue="true" %>

<span class="paw-price">$&nbsp;<fmt:formatNumber value="${amount}" pattern="#,##0"/><c:if test="${not empty suffix}">&nbsp;<span class="paw-price-suffix"><c:out value="${suffix}" /></span></c:if></span>