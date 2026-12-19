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
<%@ attribute name="classInfo" required="false" rtexprvalue="true" type="java.lang.String"
             description="tutor-editable class details (address, meeting link, or instructions)" %>
<%@ attribute name="classInfoAction" required="false" rtexprvalue="true" type="java.lang.String"
             description="POST endpoint to save classInfo when rendered on the tutor's side" %>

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
    <div class="paw-myclasses-card-layout">
        <div class="paw-myclasses-card-left">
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

        <div class="paw-myclasses-card-info">
            <c:choose>
                <c:when test="${empty tutor and not empty classInfoAction}">
                    <spring:message var="infoPlaceholder" code="classes.contact.classInfo.placeholder" htmlEscape="false" />
                    <spring:message var="saveInfoLabel" code="classes.contact.classInfo.save" htmlEscape="false" />
                    <form method="post" action="<c:url value='${classInfoAction}'/>" class="paw-myclasses-card-info-form" data-class-info-form>
                        <c:if test="${not empty _csrf}">
                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                        </c:if>
                        <div class="paw-myclasses-card-info-head">
                            <span class="paw-myclasses-card-info-title"><spring:message code="classes.contact.classInfo" /></span>
                            <button type="submit" class="paw-btn paw-btn-primary paw-myclasses-card-info-save"
                                    data-class-info-submit disabled
                                    title="<c:out value='${saveInfoLabel}' />" aria-label="<c:out value='${saveInfoLabel}' />">
                                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                                    <path d="M19 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11l5 5v11a2 2 0 0 1-2 2z"></path>
                                    <polyline points="17 21 17 13 7 13 7 21"></polyline>
                                    <polyline points="7 3 7 8 15 8"></polyline>
                                </svg>
                            </button>
                        </div>
                        <textarea name="classInfo"
                                  class="paw-input paw-myclasses-card-info-box"
                                  maxlength="200"
                                  data-class-info-input
                                  placeholder="<c:out value='${infoPlaceholder}' />"><c:out value="${classInfo}" /></textarea>
                    </form>
                </c:when>
                <c:otherwise>
                    <div class="paw-myclasses-card-info-head">
                        <span class="paw-myclasses-card-info-title"><spring:message code="classes.contact.classInfo" /></span>
                    </div>
                    <div class="paw-myclasses-card-info-box paw-myclasses-card-info-readonly${empty classInfo ? ' paw-myclasses-card-info-empty' : ''}"><c:choose><c:when test="${not empty classInfo}"><c:out value="${classInfo}" /></c:when><c:otherwise><spring:message code="classes.contact.classInfo.emptyStudent" /></c:otherwise></c:choose></div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>
