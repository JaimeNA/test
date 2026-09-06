<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="id" required="true" rtexprvalue="true" %>
<%@ attribute name="name" required="true" rtexprvalue="true" description="request parameter this field is submitted as" %>
<%@ attribute name="label" required="false" rtexprvalue="true" %>
<%@ attribute name="placeholder" required="false" rtexprvalue="true" %>
<%@ attribute name="noResultsText" required="false" rtexprvalue="true" description="shown when what was typed matches no option" %>
<%@ attribute name="bare" required="false" rtexprvalue="true" type="java.lang.Boolean"
             description="drop the .paw-field wrapper (to group several under one label)" %>

<%-- Typeable dropdown. Same idea as selectField: a native <select> stays the
     source of truth for the value and works on its own without JS; combobox.js
     hides it and wires the text input + option panel of our own (same look as
     .paw-select). Whatever is typed only filters the list -- the value that gets
     submitted is always one of the <option>s or empty. The tag body holds the
     <option>s. --%>
<c:choose>
  <c:when test="${bare}">
    <div class="paw-combo" data-combo="${id}" data-no-results="<c:out value='${noResultsText}'/>">
      <select id="${id}" name="<c:out value='${name}'/>" class="paw-combo-native"><jsp:doBody/></select>
      <input type="text" class="paw-combo-input" id="${id}-input" role="combobox"
             aria-expanded="false" aria-autocomplete="list" aria-controls="${id}-panel"
             autocomplete="off" placeholder="<c:out value='${placeholder}'/>" hidden>
      <span class="paw-select-caret paw-combo-caret" aria-hidden="true">&#9662;</span>
      <div class="paw-combo-panel paw-select-panel" id="${id}-panel" role="listbox" hidden></div>
    </div>
  </c:when>
  <c:otherwise>
    <div class="paw-field">
      <label class="paw-field-label" for="${id}-input"><c:out value="${label}" /></label>
      <div class="paw-combo" data-combo="${id}" data-no-results="<c:out value='${noResultsText}'/>">
        <select id="${id}" name="<c:out value='${name}'/>" class="paw-combo-native"><jsp:doBody/></select>
        <input type="text" class="paw-combo-input" id="${id}-input" role="combobox"
               aria-expanded="false" aria-autocomplete="list" aria-controls="${id}-panel"
               autocomplete="off" placeholder="<c:out value='${placeholder}'/>" hidden>
        <span class="paw-select-caret paw-combo-caret" aria-hidden="true">&#9662;</span>
        <div class="paw-combo-panel paw-select-panel" id="${id}-panel" role="listbox" hidden></div>
      </div>
    </div>
  </c:otherwise>
</c:choose>
