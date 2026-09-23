<%@ tag language="java" pageEncoding="UTF-8" %>

<%@ attribute name="title" required="true" %>
<%@ attribute name="text" required="true" %>
<%@ attribute name="cssClass" required="false" %>
<%@ attribute name="show" required="false" %>
<%@ attribute name="id" required="true" %>
<%@ attribute name="type" required="false" %>
<%@ attribute name="confirmText" required="false" %>
<%@ attribute name="cancelText" required="false" %>

<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<c:set var="classes" value="${not empty cssClass ? cssClass : ''}" />
<c:set var="is_visible" value="${not empty show ? show : false}" />
<c:set var="alertType" value="${not empty type ? type : 'info'}" />
<spring:message var="closeLabel" code="alert.close" htmlEscape="false" />
<c:set var="confirmLabel" value="${not empty confirmText ? confirmText : closeLabel}" />

<div class="modal fade alert paw-alert-${alertType} ${classes}" id="${id}" tabindex="-1" aria-labelledby="alertModalLabel-${id}">
    <div class="modal-dialog">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title" id="alertModalLabel-${id}"><c:out value="${title}" /></h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="<c:out value='${closeLabel}' />"></button>
            </div>
            <div class="modal-body">
                <c:out value="${text}" />
            </div>
            <div class="modal-footer">
                <c:if test="${not empty cancelText}">
                <button type="button" class="btn paw-btn paw-btn-ghost" data-bs-dismiss="modal"><c:out value="${cancelText}" /></button>
                </c:if>
                <button type="button" class="btn paw-btn paw-btn-primary paw-alert-confirm" data-bs-dismiss="modal"><c:out value="${confirmLabel}" /></button>
            </div>
        </div>
    </div>
</div>

<c:if test="${is_visible}">
    <script>
        document.addEventListener("DOMContentLoaded", function () {
            const modalElement = document.getElementById("${id}");

            if (modalElement) {
                const modal = new bootstrap.Modal(modalElement);
                modal.show();
            }
        });
    </script>
</c:if>
