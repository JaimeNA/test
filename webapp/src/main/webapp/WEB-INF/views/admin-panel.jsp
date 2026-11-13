<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<spring:message var="pageTitle" code="adminPanel.title" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">

    <header class="paw-header">
        <span class="paw-eyebrow"><spring:message code="adminPanel.eyebrow" /></span>
        <ui:heading level="1" text="${pageTitle}" />
    </header>

    <c:if test="${adminMessage == 'adminAdded'}">
        <div class="paw-form-success" role="status"><spring:message code="adminPanel.makeAdmin.success" /></div>
    </c:if>

    <%-- Global (non-field) errors, e.g. admin.assign.error.unableToAssign --%>
    <spring:hasBindErrors name="assignAdminForm">
        <c:forEach var="err" items="${errors.globalErrors}">
            <div class="paw-form-error" role="alert"><spring:message message="${err}" /></div>
        </c:forEach>
    </spring:hasBindErrors>

    <%-- Section: make admin. Add future admin tools as further sections below. --%>
    <section class="paw-admin-section">
        <spring:message var="makeAdminHeading" code="adminPanel.makeAdmin.title" htmlEscape="false" />
        <ui:heading level="2" text="${makeAdminHeading}" />

        <c:url var="makeAdminUrl" value="/admin/admins" />
        <form:form modelAttribute="assignAdminForm" action="${makeAdminUrl}" method="post" cssClass="paw-form">

            <c:if test="${not empty _csrf}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
            </c:if>

            <p class="paw-form-hint"><spring:message code="adminPanel.makeAdmin.description" /></p>

            <div class="paw-field">
                <label class="paw-field-label" for="make-admin-email">
                    <spring:message code="adminPanel.makeAdmin.email.label" />
                </label>

                <spring:message var="makeAdminEmailPlaceholder"
                                code="adminPanel.makeAdmin.email.placeholder"
                                htmlEscape="false" />

                <form:input path="email" id="make-admin-email" type="email"
                            cssClass="paw-input" cssErrorClass="paw-input paw-input-error"
                            placeholder="${makeAdminEmailPlaceholder}"
                            autocomplete="off"
                            maxlength="254"
                            required="required" />
                <form:errors path="email" element="span" cssClass="paw-field-error" />
            </div>

            <div class="paw-newtutor-footer">
                <button type="submit" class="paw-btn paw-btn-primary paw-btn-md">
                    <spring:message code="adminPanel.makeAdmin.submit" />
                </button>
            </div>
        </form:form>
    </section>
</div>

<script src="<c:url value='/assets/js/parla.js'/>"></script>
<ui:footer/>
</body>
</html>
