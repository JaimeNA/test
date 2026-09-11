<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<spring:message var="pageTitle" code="tutor.notfound.pageTitle" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container paw-container-wide">
    <div class="paw-detail-error">
        <ui:heading level="1" text="${errorCode}" />
        <spring:message var="headingText" code="${errorMessageCode}" htmlEscape="false" />
        <ui:heading level="3" text="${headingText}" />
        <p><spring:message code="${errorDescriptionCode}" /></p>
        <spring:message var="allTutorsBtn" code="error.button.back" htmlEscape="false" />
        <ui:button text="${allTutorsBtn}" type="primary" href="${pageContext.request.contextPath}/" />
    </div>
</div>
<ui:footer/>
</body>
</html>
