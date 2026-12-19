<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<spring:message var="pageTitle" code="verification.status.pageTitle" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />

<body class="paw-page"> <ui:navbar />
<div class="paw-container">
    <div class="paw-auth-wrap">

        <div class="paw-auth-card">

            <a class="paw-auth-back" href="<c:url value='/'/>">
                <spring:message code="verification.status.back" />
            </a>

            <header class="paw-header">
                <span class="paw-eyebrow">
                    <spring:message code="verification.status.title" />
                </span>

                <spring:message
                    var="verificationHeadingText"
                    code="verification.status.title"
                    htmlEscape="false" />

                <ui:heading
                    level="1"
                    text="${verificationHeadingText}" />
            </header>

            <div class="paw-auth-form paw-auth-sent">

                <%-- SUCCESS --%>
                <c:if test="${param.verificationSuccessful}">
                    <div class="paw-verification-status paw-verification-success">
                        <div class="paw-alert-success" role="alert">
                            <spring:message
                                code="verification.status.success.heading" />
                        </div>

                        <p class="paw-field-hint">
                            <spring:message
                                code="verification.status.success.message" />
                        </p>
                    </div>
                </c:if>

                <%-- ERROR --%>
                <c:if test="${not param.verificationSuccessful}">
                    <div class="paw-verification-status paw-verification-error">
                        
                        <div class="paw-alert-error" role="alert">
                            <spring:message
                                code="verification.status.error.heading" />
                        </div>

                        <p class="paw-field-hint">
                            <spring:message
                                code="verification.status.error.message" />
                        </p>
                    </div>
                </c:if>

            </div>

            <div class="paw-newtutor-footer verification-actions">
                <spring:message
                    var="backText"
                    code="verification.status.back"
                    htmlEscape="false" />

                <ui:button
                    text="${backText}"
                    type="primary"
                    size="md"
                    href="${pageContext.request.contextPath}/" />
            </div>

        </div>
    </div>
</div>

<script src="<c:url value='/assets/js/parla.js'/>"></script>
<ui:footer />

</body> </html>