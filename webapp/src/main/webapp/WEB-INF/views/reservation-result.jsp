<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<c:choose>
    <c:when test="${action eq 'confirmed'}">
        <spring:message var="headingText" code="reservation.result.confirmed.title" htmlEscape="false" />
    </c:when>
    <c:otherwise>
        <spring:message var="headingText" code="reservation.result.cancelled.title" htmlEscape="false" />
    </c:otherwise>
</c:choose>
<spring:message var="backBtnText" code="reservation.result.back" htmlEscape="false" />

<ui:pageHead title="${headingText}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container paw-container-wide">
    <div class="paw-detail-notfound">
        <c:choose>
            <c:when test="${action eq 'confirmed'}">
                <ui:heading level="3" text="${headingText}" />
                <p><spring:message code="reservation.result.confirmed.text" arguments="${tutorName},${studentName}" /></p>
            </c:when>
            <c:otherwise>
                <ui:heading level="3" text="${headingText}" />
                <p><spring:message code="reservation.result.cancelled.text" arguments="${tutorName},${studentName}" /></p>
            </c:otherwise>
        </c:choose>

        <ui:button text="${backBtnText}" type="primary" href="${pageContext.request.contextPath}/" />
    </div>
</div>
<ui:footer/>
</body>
</html>
