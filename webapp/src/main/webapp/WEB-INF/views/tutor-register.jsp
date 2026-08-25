<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<!doctype html>
<html>
<head>
    <meta charset="utf-8">
    <title>Tutor register</title>

    <link rel="icon" type="image/x-icon" href="<c:url value="/assets/images/logo.png"/>">
    
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Archivo:wght@400;500;600;700&family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="<c:url value='/assets/bootstrap/css/bootstrap.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/components.css'/>">
</head>
<body class="paw-page">
<div class="paw-container">

    <header class="paw-header">
        <ui:heading level="1" text="Registrate como tutor" />
    </header>


    <main class="paw-main">

        <form:form method="POST"
                   modelAttribute="tutorRegisterForm"
                   class="paw-form">

            <ui:input path="headline" label="Subtítulo" required="true"
                      hint="Ej: Profesor de alemán con 5 años de experiencia" />

            <ui:input path="presentation" label="Presentación" type="textarea" rows="5" required="true"
                      hint="Contale a los alumnos sobre vos..." />

            <ui:button text="Registrarme como tutor" type="primary" htmlType="submit" />

        </form:form>

    </main>
</div>

<script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
</body>
</html>
