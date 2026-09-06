<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<c:choose>
    <c:when test="${errorType eq 'not_pending'}">
        <spring:message var="headingText" code="reservation.notpending.title" />
        <spring:message var="bodyText" code="reservation.notpending.text" />
    </c:when>
    <c:otherwise>
        <spring:message var="headingText" code="reservation.notfound.title" />
        <spring:message var="bodyText" code="reservation.notfound.text" />
    </c:otherwise>
</c:choose>
<spring:message var="backBtnText" code="reservation.result.back" />

<ui:pageHead title="${headingText}" />
<body class="paw-page">
<div class="paw-container paw-container-wide">
    <div class="paw-detail-notfound">
        <ui:heading level="3" text="${headingText}" />
        <p><c:out value="${bodyText}" /></p>
        <ui:button text="${backBtnText}" type="primary" href="${pageContext.request.contextPath}/" />
    </div>
</div>
</body>
</html>
