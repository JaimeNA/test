<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="form" required="true" rtexprvalue="true" type="ar.edu.itba.paw.webapp.form.TutorSearchForm" %>
<%@ attribute name="page" required="true" rtexprvalue="true" type="java.lang.Integer" %>

<%-- Listing URL with the active filters and the requested page: moving between
     pages must not lose the search. c:param does the encoding. --%>
<c:url value="/">
  <c:if test="${not empty form.q}"><c:param name="q" value="${form.q}" /></c:if>
  <c:if test="${form.forYou}"><c:param name="forYou" value="true" /></c:if>
  <c:if test="${form.favorites}"><c:param name="favorites" value="true" /></c:if>
  <c:if test="${not empty form.language}"><c:param name="language" value="${form.language}" /></c:if>
  <c:if test="${not empty form.level}"><c:param name="level" value="${form.level}" /></c:if>
  <c:if test="${not empty form.neighborhood}"><c:param name="neighborhood" value="${form.neighborhood}" /></c:if>
  <c:forEach var="modalityOption" items="${form.modalities}"><c:param name="modalities" value="${modalityOption}" /></c:forEach>
  <c:forEach var="categoryOption" items="${form.categories}"><c:param name="categories" value="${categoryOption}" /></c:forEach>
  <c:if test="${not empty form.day}"><c:param name="day" value="${form.day}" /></c:if>
  <c:if test="${not empty form.band}"><c:param name="band" value="${form.band}" /></c:if>
  <c:if test="${form.priceCapped}"><c:param name="maxPrice" value="${form.maxPrice}" /></c:if>
  <c:if test="${form.priceCeilingCustom}"><c:param name="priceCeiling" value="${form.priceCeiling}" /></c:if>
  <c:param name="sort" value="${form.sort}" />
  <c:param name="page" value="${page}" />
</c:url>
