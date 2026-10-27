<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ attribute name="published" required="true" rtexprvalue="true" type="java.lang.Boolean"
              description="whether the tutor's publication is visible to students right now" %>

<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- The tutor's own control over their publication, on their page and on the
     profile form. Published: a button that asks for confirmation before
     pausing. Paused: a notice of what that means, with the button to resume.
     Both actions are POSTs outside any other form, so it can sit next to the
     profile form without being nested in it. --%>
<c:choose>
    <c:when test="${published}">
        <button type="button" class="paw-btn paw-btn-ghost paw-btn-md"
                data-bs-toggle="modal" data-bs-target="#modal-pause-publication">
            <spring:message code="tutor.pause.action" />
        </button>

        <div class="modal fade" id="modal-pause-publication" tabindex="-1" aria-labelledby="modal-pause-publication-label" aria-hidden="true">
            <div class="modal-dialog">
                <div class="modal-content paw-modal-content">
                    <form method="post" action="<c:url value='/tutor/profile/pause'/>">
                        <c:if test="${not empty _csrf}">
                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                        </c:if>
                        <div class="modal-header">
                            <h3 class="modal-title paw-modal-title" id="modal-pause-publication-label">
                                <spring:message code="tutor.pause.confirmTitle" />
                            </h3>
                            <spring:message var="closeText" code="tutor.detail.close" htmlEscape="false" />
                            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="<c:out value='${closeText}'/>"></button>
                        </div>
                        <div class="modal-body paw-modal-body">
                            <p><spring:message code="tutor.pause.confirmText" /></p>
                            <p><spring:message code="tutor.pause.confirmKeeps" /></p>
                        </div>
                        <div class="modal-footer">
                            <button type="button" class="paw-btn paw-btn-ghost paw-btn-md" data-bs-dismiss="modal">
                                <spring:message code="tutor.pause.cancel" />
                            </button>
                            <button type="submit" class="paw-btn paw-btn-primary paw-btn-md">
                                <spring:message code="tutor.pause.action" />
                            </button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    </c:when>
    <c:otherwise>
        <div class="paw-paused-notice" role="status">
            <div class="paw-paused-notice-text">
                <strong><spring:message code="tutor.pause.noticeTitle" /></strong>
                <span><spring:message code="tutor.pause.noticeText" /></span>
            </div>
            <form method="post" action="<c:url value='/tutor/profile/resume'/>">
                <c:if test="${not empty _csrf}">
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                </c:if>
                <spring:message var="resumeText" code="tutor.pause.resume" htmlEscape="false" />
                <ui:button text="${resumeText}" type="primary" size="md" htmlType="submit" />
            </form>
        </div>
    </c:otherwise>
</c:choose>
