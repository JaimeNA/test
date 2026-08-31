<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="text" required="true" rtexprvalue="true" %>
<%@ attribute name="type" required="false" rtexprvalue="true" description="primary|secondary|ghost|link|outline|oncolor" %>
<%@ attribute name="size" required="false" rtexprvalue="true" description="sm|md|lg" %>
<%@ attribute name="disabled" required="false" rtexprvalue="true" type="java.lang.Boolean" %>
<%@ attribute name="htmlType" required="false" rtexprvalue="true" description="button|submit" %>
<%@ attribute name="name" required="false" rtexprvalue="true" %>
<%@ attribute name="value" required="false" rtexprvalue="true" %>
<%@ attribute name="href" required="false" rtexprvalue="true" description="si está presente, el botón se renderiza como <a>" %>
<%@ attribute name="modalTarget" required="false" rtexprvalue="true" description="id de un ui:alert a abrir como modal" %>

<c:set var="t" value="${not empty type ? type : 'primary'}" />
<c:set var="s" value="${not empty size ? size : 'md'}" />
<c:set var="ht" value="${not empty htmlType ? htmlType : 'button'}" />

<c:choose>
  <c:when test="${not empty href}">
    <a href="<c:out value='${href}'/>" class="paw-btn paw-btn-${t} paw-btn-${s}"><c:out value="${text}" /></a>
  </c:when>
  <c:otherwise>
    <button type="${ht}" class="paw-btn paw-btn-${t} paw-btn-${s}"
        <c:if test="${not empty name}">name="<c:out value='${name}'/>"</c:if>
        <c:if test="${not empty value}">value="<c:out value='${value}'/>"</c:if>
        <c:if test="${not empty modalTarget}">data-bs-toggle="modal" data-bs-target="#${modalTarget}"</c:if>
        <c:if test="${disabled}">disabled="disabled"</c:if>
    ><c:out value="${text}" /></button>
  </c:otherwise>
</c:choose>
