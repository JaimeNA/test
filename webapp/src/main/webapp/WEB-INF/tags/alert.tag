<%@ tag language="java" pageEncoding="UTF-8" %>

<%@ attribute name="title" required="true" %>
<%@ attribute name="text" required="true" %>
<%@ attribute name="cssClass" required="false" %>
<%@ attribute name="show" required="false" %>
<%@ attribute name="id" required="true" %>

<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<c:set var="classes" value="${not empty cssClass ? cssClass : ''}" />
<c:set var="is_visible" value="${not empty show ? show : false}" />

<div class="modal fade alert ${classes}" id="${id}" tabindex="-1" aria-labelledby="alertModalLabel">
    <div class="modal-dialog">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title" id="alertModalLabel">${title}</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
            </div>
            <div class="modal-body">
                ${text}
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-primary" data-bs-dismiss="modal">Cerrar</button>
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
