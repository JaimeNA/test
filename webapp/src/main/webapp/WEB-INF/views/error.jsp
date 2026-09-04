<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<!-- Get the error code to display -->
<c:set var="resolvedErrorCode" value="${not empty errorCode ? errorCode : requestScope['javax.servlet.error.status_code']}" />

<!doctype html>
<html>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><spring:message code="tutor.notfound.pageTitle"/> · Parla</title>

    <link rel="icon" type="image/x-icon" href="<c:url value='/assets/images/logo.png'/>">

    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Archivo:wght@400;500;600;700&family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="<c:url value='/assets/bootstrap/css/bootstrap.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/components.css'/>">
</head>
<body class="paw-page">
<div class="paw-container paw-container-wide">

    <c:choose>
        <c:when test="${resolvedErrorCode == 400}">
            <c:set var="resolvedMessageCode" value="error.400.message.badRequest" />
            <c:set var="resolvedDescriptionCode" value="error.400.description.badRequest" />
        </c:when>
        <c:when test="${resolvedErrorCode == 403}">
            <c:set var="resolvedMessageCode" value="error.403.message" />
            <c:set var="resolvedDescriptionCode" value="error.403.description" />
        </c:when>
        <c:when test="${resolvedErrorCode == 404}">
            <c:set var="resolvedMessageCode" value="error.404.message.noHandler" />
            <c:set var="resolvedDescriptionCode" value="error.404.description.noHandler" />
        </c:when>
        <c:when test="${resolvedErrorCode == 405}">
            <c:set var="resolvedMessageCode" value="error.405.message" />
            <c:set var="resolvedDescriptionCode" value="error.405.description" />
        </c:when>
        <c:when test="${resolvedErrorCode == 500}">
            <c:set var="resolvedMessageCode" value="error.500.message.generic" />
            <c:set var="resolvedDescriptionCode" value="error.500.description.generic" />
        </c:when>
        <c:otherwise>
            <c:set var="resolvedMessageCode" value="error.defaultMessage" />
            <c:set var="resolvedDescriptionCode" value="error.defaultDescription" />
        </c:otherwise>
    </c:choose>
    <div class="paw-detail-error">
        <spring:message var="headingText" code="error.defaultMessage" />
        <ui:heading level="3" text="${headingText}" />
        <p><spring:message code="error.defaultDescription" /></p>
        <spring:message var="allTutorsBtn" code="tutor.notfound.allTutorsBtn" />
        <ui:button text="${allTutorsBtn}" type="primary" href="${pageContext.request.contextPath}/" />
    </div>
</div>
</body>
</html>
