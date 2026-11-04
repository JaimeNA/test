<%@ tag language="java" pageEncoding="UTF-8" body-content="scriptless" %>
<%@ attribute name="id" required="true" rtexprvalue="true" description="the modal's id, the one its trigger targets" %>
<%@ attribute name="title" required="true" rtexprvalue="true" %>
<%@ attribute name="confirmText" required="true" rtexprvalue="true" description="label of the button that submits" %>
<%@ attribute name="cancelText" required="true" rtexprvalue="true" description="label of the button that closes" %>
<%@ attribute name="action" required="false" rtexprvalue="true" description="where the form posts; a full URL from c:url" %>
<%@ attribute name="formId" required="false" rtexprvalue="true" description="for a script that sets the action itself" %>
<%@ attribute name="actionBase" required="false" rtexprvalue="true"
              description="prefix that script completes with the clicked item's id, when there is no fixed action" %>

<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<%-- A confirmation before an action that changes something: the body says what
     happens, the confirm button posts the form, cancel closes it. The button
     that opens it stays on the page (data-bs-target="#<id>"), since each one
     looks different. --%>
<div class="modal fade" id="${id}" tabindex="-1" aria-labelledby="${id}-label" aria-hidden="true">
    <div class="modal-dialog">
        <div class="modal-content paw-modal-content">
            <form method="post"
                  <c:if test="${not empty action}">action="<c:out value='${action}'/>"</c:if>
                  <c:if test="${not empty formId}">id="<c:out value='${formId}'/>"</c:if>
                  <c:if test="${not empty actionBase}">data-action-base="<c:out value='${actionBase}'/>"</c:if>>
                <c:if test="${not empty _csrf}">
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                </c:if>
                <div class="modal-header">
                    <h3 class="modal-title paw-modal-title" id="${id}-label"><c:out value="${title}" /></h3>
                    <spring:message var="closeText" code="tutor.detail.close" htmlEscape="false" />
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="<c:out value='${closeText}'/>"></button>
                </div>
                <div class="modal-body paw-modal-body">
                    <jsp:doBody />
                </div>
                <div class="modal-footer">
                    <button type="button" class="paw-btn paw-btn-ghost paw-btn-md" data-bs-dismiss="modal">
                        <c:out value="${cancelText}" />
                    </button>
                    <button type="submit" class="paw-btn paw-btn-primary paw-btn-md">
                        <c:out value="${confirmText}" />
                    </button>
                </div>
            </form>
        </div>
    </div>
</div>
