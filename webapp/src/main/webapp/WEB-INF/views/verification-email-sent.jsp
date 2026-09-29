<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<spring:message var="pageTitle" code="verification.sent.pageTitle" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />

<body class="paw-page">
    <ui:navbar />
        <div class="paw-container">
            <div class="paw-auth-wrap">

            <div class="paw-auth-card">
                <a class="paw-auth-back" href="<c:url value='/logout'/>">
                    <spring:message code="verification.sent.backToLogin" />
                </a>

                <header class="paw-header">
                    <span class="paw-eyebrow">
                        <spring:message code="verification.sent.eyebrow" />
                    </span>
                    <spring:message var="sentHeadingText" code="verification.sent.heading" htmlEscape="false" />
                    <ui:heading level="1" text="${sentHeadingText}" />
                    <p class="paw-subtitle">
                        <spring:message code="verification.sent.subtitle" />
                    </p>
                </header>

                <div class="paw-auth-form paw-auth-sent">
                    <c:if test="${verificationEmailSent}">
                        <div class="paw-alert paw-alert-info" role="alert">
                            <spring:message code="verification.emailSent" />
                        </div>
                    </c:if>

                    <c:url var="sendVerificationUrl" value="/send-verification-email" />
                    <form:form method="post" action="${sendVerificationUrl}" cssClass="paw-auth-form">
                        <button type="submit" class="paw-btn paw-btn-primary paw-btn-md" id="resend-verification-submit">
                        <spring:message code="notVerified.resend" />
                        </button>
                    </form:form>
                </div>
            </div>
        </div>
    </div>

    <script src="<c:url value='/assets/js/parla.js'/>"></script>
    <ui:footer />
</body>

</html>