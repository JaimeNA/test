<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ attribute name="path" required="true" rtexprvalue="true" %>
<%@ attribute name="label" required="true" rtexprvalue="true" %>
<%@ attribute name="type" required="false" rtexprvalue="true" description="text|email|number|... or textarea" %>
<%@ attribute name="hint" required="false" rtexprvalue="true" %>
<%@ attribute name="required" required="false" rtexprvalue="true" type="java.lang.Boolean" %>
<%@ attribute name="rows" required="false" rtexprvalue="true" description="only for type=textarea" %>

<c:set var="inputType" value="${not empty type ? type : 'text'}" />

<div class="paw-field">
  <label for="${path}" class="paw-field-label"><c:out value="${label}" /><c:if test="${required}"> *</c:if></label>
  <c:choose>
    <c:when test="${inputType == 'textarea'}">
      <form:textarea path="${path}" id="${path}" rows="${not empty rows ? rows : 4}"
          cssClass="paw-input" cssErrorClass="paw-input paw-input-error" />
    </c:when>
    <c:otherwise>
      <form:input path="${path}" id="${path}" type="${inputType}"
          cssClass="paw-input" cssErrorClass="paw-input paw-input-error" />
    </c:otherwise>
  </c:choose>
  <c:if test="${not empty hint}"><span class="paw-field-hint"><c:out value="${hint}" /></span></c:if>
  <form:errors path="${path}" element="span" cssClass="paw-field-error" />
</div>
