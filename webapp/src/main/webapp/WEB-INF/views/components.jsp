<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<!doctype html>
<html>
<head>
    <meta charset="utf-8">
    <title>Librería de componentes · Tutores de inglés</title>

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
        <span class="paw-eyebrow">TPE 0 · Librería de custom tags</span>
        <ui:heading level="1" text="Tutores de inglés. Componentes" />
        <ui:text text="Catálogo de los tags JSP del proyecto: tipografía, botones, cards de tutor, inputs con validación y alertas." />
    </header>

    <c:if test="${reserved}">
        <ui:alert id="alertReserva" type="success" title="Turno solicitado"
            text="Gracias ${reservationName}, te escribimos por email para confirmar el turno."
            show="true" confirmText="Cerrar" />
    </c:if>

    <section class="paw-section">
        <h2 class="paw-section-title">01 · Tipografía</h2>
        <div class="paw-card">
            <ui:heading level="1" text="H1 · Encontrá tu tutor" />
            <ui:heading level="2" text="H2 · Clases desde casa" />
            <ui:heading level="3" text="H3 · Disponibilidad semanal" />
            <ui:heading level="4" text="H4 · Detalle de la reserva" />
            <ui:text text="Párrafo. Reservá una clase de 60 minutos con un tutor verificado." />
            <ui:text variant="span" text="Span · nivel B2 · conversación" />
            <div class="paw-inline-demo">
                <ui:price amount="${8500}" suffix="/ hora" />
                <ui:date value="${tutores[0].proximoTurno}" />
            </div>
        </div>
    </section>

    <section class="paw-section">
        <h2 class="paw-section-title">02 · Botón</h2>
        <div class="paw-card paw-row">
            <ui:button text="Reservar turno" type="primary" size="md" />
            <ui:button text="Confirmar pago" type="secondary" size="md" />
            <ui:button text="Ver perfil" type="ghost" size="md" />
            <ui:button text="Cancelar" type="link" size="md" />
            <ui:button text="Sin cupos" type="primary" size="md" disabled="true" />
            <ui:button text="size sm" type="primary" size="sm" />
            <ui:button text="size lg" type="primary" size="lg" />
        </div>
    </section>

    <section class="paw-section">
        <h2 class="paw-section-title">03 · Card de tutor</h2>
        <div class="paw-tutor-list">
            <c:forEach var="t" items="${tutores}">
                <ui:tutorCard tutor="${t}" theme="${t.theme}" />
            </c:forEach>
        </div>
    </section>

    <section class="paw-section">
        <h2 class="paw-section-title">04 · Input</h2>
        <div class="paw-card">
            <form:form modelAttribute="reservationForm" method="post"
                action="${pageContext.request.contextPath}/components/reservation" cssClass="paw-form">
                <ui:input path="name" label="Nombre y apellido" hint="Requerido · entre 2 y 60 caracteres" required="true" />
                <ui:input path="email" label="Email" type="email" hint="Te avisamos ahí cuando el tutor acepte" required="true" />
                <ui:input path="level" label="Nivel (A1-C2)" hint="Ej. B2" required="true" />
                <ui:input path="weeklyLectures" label="Clases por semana" type="number" hint="Entre 1 y 7" required="true" />
                <ui:button text="Reservar turno" type="primary" size="md" htmlType="submit" />
            </form:form>
        </div>
    </section>

    <section class="paw-section">
        <h2 class="paw-section-title">05 · Alert y Modal</h2>
        <div class="paw-card paw-row">
            <ui:button text="Abrir modal" type="secondary" size="md" modalTarget="modalDemo" />
        </div>
        <ui:alert id="modalDemo" type="info" title="Confirmar reserva"
            text="Clase de 60 minutos. El tutor tiene 12 horas para aceptar la solicitud."
            confirmText="Reservar" cancelText="Volver" />
    </section>

</div>

<script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
</body>
</html>
