<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="id" required="true" rtexprvalue="true" %>
<%@ attribute name="name" required="true" rtexprvalue="true" description="request parameter this field is submitted as" %>
<%@ attribute name="label" required="false" rtexprvalue="true" %>
<%@ attribute name="bare" required="false" rtexprvalue="true" type="java.lang.Boolean"
             description="drop the .paw-field wrapper (to group several under one label)" %>

<%-- Select field. The native <select> stays hidden and is the source of truth
     for the value; select.js wraps it in a menu of our own (rounded, green
     accent, flags). The tag body holds the <option>s. --%>
<c:choose>
  <c:when test="${bare}">
    <div class="paw-select" data-select="${id}">
      <select id="${id}" name="<c:out value='${name}'/>" class="paw-select-native"><jsp:doBody/></select>
      <button type="button" class="paw-select-btn" aria-haspopup="listbox" aria-expanded="false">
        <span class="paw-select-value"></span><span class="paw-select-caret">&#9662;</span>
      </button>
      <div class="paw-select-panel" role="listbox" hidden></div>
    </div>
  </c:when>
  <c:otherwise>
    <div class="paw-field">
      <label class="paw-field-label" for="${id}"><c:out value="${label}" /></label>
      <div class="paw-select" data-select="${id}">
        <select id="${id}" name="<c:out value='${name}'/>" class="paw-select-native"><jsp:doBody/></select>
        <button type="button" class="paw-select-btn" aria-haspopup="listbox" aria-expanded="false">
          <span class="paw-select-value"></span><span class="paw-select-caret">&#9662;</span>
        </button>
        <div class="paw-select-panel" role="listbox" hidden></div>
      </div>
    </div>
  </c:otherwise>
</c:choose>
