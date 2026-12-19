<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="tutor" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.Tutor" %>
<%-- The assistant's affinity (0-100); shown only when the tutor meets at least one preference. --%>
<%@ attribute name="affinity" required="false" rtexprvalue="true" type="java.lang.Integer" %>

<c:choose>
  <c:when test="${not empty tutor.profileImageId}">
    <c:set var="photoUrl" value="/images/${tutor.profileImageId}" />
  </c:when>
  <c:otherwise>
    <c:set var="photoUrl" value="/assets/images/tutors/placeholder.svg" />
  </c:otherwise>
</c:choose>

<div class="paw-tutor-wrap">
  <a class="paw-tutor-card" href="<c:url value='/tutors/${tutor.id}'/>" data-tutor-id="${tutor.id}">
    <div class="paw-tutor-photo-wrap">
      <img class="paw-tutor-photo" src="<c:url value='${photoUrl}'/>" alt="<c:out value='${tutor.user.name}'/>">
      <c:if test="${affinity gt 0}">
        <span class="paw-match-tag"><spring:message code="tutor.card.affinity" arguments="${affinity}" /></span>
      </c:if>
    </div>
    <div class="paw-tutor-card-body">
      <div class="paw-tutor-card-head">
        <ui:heading level="3" text="${tutor.user.name}" />
      </div>
      <div class="paw-tutor-langs-compact">
        <c:forEach var="lang" items="${tutor.languages}">
          <ui:languageChip language="${lang.language}" minLevel="${lang.minLevel}" maxLevel="${lang.maxLevel}" />
        </c:forEach>
      </div>
      <div class="paw-tutor-card-foot-compact">
        <span class="paw-tutor-modality-col">
          <span class="paw-tutor-modality">
            <c:if test="${tutor.virtual}"><spring:message code="modality.VIRTUAL" /></c:if>
            <c:if test="${tutor.virtual and tutor.presencial}"> · </c:if>
            <c:if test="${tutor.presencial}"><spring:message code="modality.PRESENCIAL" /></c:if>
            <c:if test="${tutor.presencial and not empty tutor.neighborhood}">
              · <c:out value="${tutor.neighborhood.name}" />
            </c:if>
          </span>
          <ui:ratingStars summary="${tutor.rating}" />
        </span>
        <spring:message var="hourlySuffix" code="tutor.detail.hourlySuffix" htmlEscape="false" />
        <ui:price amount="${tutor.hourlyRate}" suffix="${hourlySuffix}" />
      </div>
    </div>
  </a>
</div>
