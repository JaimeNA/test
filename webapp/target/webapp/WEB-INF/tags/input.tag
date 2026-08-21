<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ attribute name="path" required="true" rtexprvalue="true" %>
<%@ attribute name="label" required="true" rtexprvalue="true" %>
<%@ attribute name="type" required="false" rtexprvalue="true" %>
<%@ attribute name="hint" required="false" rtexprvalue="true" %>
<%@ attribute name="required" required="false" rtexprvalue="true" type="java.lang.Boolean" %>

<c:set var="inputType" value="${not empty type ? type : 'text'}" />

<div class="paw-field">
  <label for="${path}" class="paw-field-label">${label}<c:if test="${required}"> *</c:if></label>
  <form:input path="${path}" id="${path}" type="${inputType}"
      cssClass="paw-input" cssErrorClass="paw-input paw-input-error" />
  <c:if test="${not empty hint}"><span class="paw-field-hint">${hint}</span></c:if>
  <form:errors path="${path}" element="span" cssClass="paw-field-error" />
</div>
