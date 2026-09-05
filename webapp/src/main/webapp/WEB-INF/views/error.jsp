<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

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
    <div class="paw-detail-error">
        <ui:heading level="1" text="${errorCode}" />
        <spring:message var="headingText" code="${errorMessageCode}" />
        <ui:heading level="3" text="${headingText}" />
        <p><spring:message code="${errorDescriptionCode}" /></p>
        <spring:message var="allTutorsBtn" code="error.button.back" />
        <ui:button text="${allTutorsBtn}" type="primary" href="${pageContext.request.contextPath}/" />
    </div>
</div>
</body>
</html>
