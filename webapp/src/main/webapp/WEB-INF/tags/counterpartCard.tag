<%@ tag language="java" pageEncoding="UTF-8" body-content="scriptless" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="id" required="true" rtexprvalue="true"
             description="DOM id of the card, the one counterpartToggle points at" %>
<%@ attribute name="user" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.User"
             description="the other party of the class; on the tutor's side, the student with their languages fetched" %>
<%@ attribute name="tutor" required="false" rtexprvalue="true" type="ar.edu.itba.paw.model.Tutor"
             description="the other party's tutor profile when they are the tutor (student's side), with its languages fetched; absent when they are the student" %>
<%@ attribute name="language" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.Language"
             description="the language of the class" %>

<%-- The other party's contact data, unfolded under the row. The schedule is
     the tag body, so this tag does not know which kind of reservation it
     shows. The level is the student's own on the tutor's side and the range
     the tutor teaches the language at on the student's side; if there is none
     (the student no longer studies it) the item is omitted. --%>
<c:set var="level" value="${empty tutor ? user.findLevel(language).orElse(null) : null}" />
<c:set var="offered" value="${empty tutor ? null : tutor.findLanguage(language).orElse(null)}" />
<c:choose>
    <c:when test="${not empty offered}"><c:set var="minLevel" value="${offered.minLevel}" /><c:set var="maxLevel" value="${offered.maxLevel}" /></c:when>
    <c:otherwise><c:set var="minLevel" value="${level}" /><c:set var="maxLevel" value="${level}" /></c:otherwise>
</c:choose>

<div class="collapse paw-myclasses-card" id="${id}">
    <dl class="paw-myclasses-card-details">
        <div class="paw-myclasses-card-item">
            <dt><spring:message code="classes.contact.email" /></dt>
            <dd><a href="mailto:<c:out value='${user.email}' />"><c:out value="${user.email}" /></a></dd>
        </div>
        <div class="paw-myclasses-card-item">
            <dt><spring:message code="classes.contact.when" /></dt>
            <dd><jsp:doBody /></dd>
        </div>
        <div class="paw-myclasses-card-item">
            <dt><spring:message code="classes.contact.language" /></dt>
            <dd><spring:message code="language.${language}" /></dd>
        </div>
        <c:if test="${not empty minLevel}">
            <div class="paw-myclasses-card-item">
                <dt><spring:message code="classes.contact.level" /></dt>
                <dd>
                    <spring:message code="proficiency.${minLevel}" />
                    <c:if test="${maxLevel != minLevel}"> – <spring:message code="proficiency.${maxLevel}" /></c:if>
                </dd>
            </div>
        </c:if>
    </dl>
    <%-- A tutor has a public page to link to; a student does not. --%>
    <c:if test="${not empty tutor}">
        <spring:message var="viewProfileText" code="classes.contact.viewProfile" htmlEscape="false" />
        <c:url var="profileUrl" value="/tutors/${tutor.id}" />
        <div><ui:button text="${viewProfileText}" type="ghost" size="sm" href="${profileUrl}" /></div>
    </c:if>
</div>
