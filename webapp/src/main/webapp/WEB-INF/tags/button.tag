<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="text" required="true" rtexprvalue="true" %>
<%@ attribute name="type" required="false" rtexprvalue="true" description="primary|ghost|link|outline|oncolor" %>
<%@ attribute name="size" required="false" rtexprvalue="true" description="sm|md" %>
<%@ attribute name="disabled" required="false" rtexprvalue="true" type="java.lang.Boolean" %>
<%@ attribute name="htmlType" required="false" rtexprvalue="true" description="button|submit" %>
<%@ attribute name="href" required="false" rtexprvalue="true" description="when present, the button renders as an <a>" %>

<c:set var="t" value="${not empty type ? type : 'primary'}" />
<c:set var="s" value="${not empty size ? size : 'md'}" />
<c:set var="ht" value="${not empty htmlType ? htmlType : 'button'}" />

<c:choose>
  <c:when test="${not empty href}">
    <a href="<c:out value='${href}'/>" class="paw-btn paw-btn-${t} paw-btn-${s}"><c:out value="${text}" /></a>
  </c:when>
  <c:otherwise>
    <button type="${ht}" class="paw-btn paw-btn-${t} paw-btn-${s}"
        <c:if test="${disabled}">disabled="disabled"</c:if>
    ><c:out value="${text}" /></button>
  </c:otherwise>
</c:choose>
