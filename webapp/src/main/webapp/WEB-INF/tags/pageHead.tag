<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="title" required="false" rtexprvalue="true"
             description="page name shown before the site name; the site name alone when empty" %>

<%-- Document shell every screen opens with: one place for the language of the
     page, the favicon, the fonts and the stylesheets. The view takes over at
     <body>.

     lang carries the locale Spring resolved for this response as a BCP-47 tag
     (es, es-AR, en) and not Locale#toString, because the scripts format money
     and dates with it and Intl only accepts the tag form. It belongs here and
     not in a view: when a single screen declares it, every other screen falls
     back to the browser locale and the same price prints two different ways. --%>
<!doctype html>
<html lang="${pageContext.response.locale.toLanguageTag()}">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:if test="${not empty title}"><c:out value="${title}" /> · </c:if>Parla</title>

    <link rel="icon" type="image/svg+xml" href="<c:url value='/assets/images/logo.svg'/>">

    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Archivo:wght@400;500;600;700&family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="<c:url value='/assets/bootstrap/css/bootstrap.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/components.css'/>">
</head>
