<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ attribute name="id" required="true" rtexprvalue="true"
             description="DOM id of the card this toggles (see counterpartCard), unique on the page" %>
<%@ attribute name="user" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.User"
             description="the other party of the class" %>

<%-- "With <name>" as the button that unfolds the other party's card. Its
     ::after covers the whole row (stretched link, see components.css), so
     clicking anywhere on the row toggles the card; the row's own actions and
     the card sit above that layer and keep working. --%>
<div class="paw-myclasses-name">
    <spring:message code="myclasses.withLabel" />
    <button type="button" class="paw-myclasses-contact" data-bs-toggle="collapse"
            data-bs-target="#${id}" aria-expanded="false" aria-controls="${id}"><c:out value="${user.name}" /></button>
</div>
