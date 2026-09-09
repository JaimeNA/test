<%@ tag language="java" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="form" required="true" rtexprvalue="true" type="ar.edu.itba.paw.webapp.form.TutorSearchForm" %>
<%@ attribute name="page" required="true" rtexprvalue="true" type="java.lang.Integer" %>
<%@ attribute name="pageSize" required="false" rtexprvalue="true" type="java.lang.Integer"
             description="pisa el tamaño de página actual, para el selector de la paginación" %>

<%-- URL del listado con los filtros activos y la página pedida: navegar entre
     páginas no puede perder la búsqueda. El encoding lo hace c:param. --%>
<c:url value="/">
  <c:if test="${not empty form.q}"><c:param name="q" value="${form.q}" /></c:if>
  <c:if test="${not empty form.language}"><c:param name="language" value="${form.language}" /></c:if>
  <c:if test="${not empty form.level}"><c:param name="level" value="${form.level}" /></c:if>
  <c:if test="${not empty form.neighborhood}"><c:param name="neighborhood" value="${form.neighborhood}" /></c:if>
  <c:forEach var="modalityOption" items="${form.modalities}"><c:param name="modalities" value="${modalityOption}" /></c:forEach>
  <c:if test="${not empty form.day}"><c:param name="day" value="${form.day}" /></c:if>
  <c:if test="${not empty form.band}"><c:param name="band" value="${form.band}" /></c:if>
  <c:if test="${form.priceCapped}"><c:param name="maxPrice" value="${form.maxPrice}" /></c:if>
  <c:param name="priceCeiling" value="${form.priceCeiling}" />
  <c:param name="sort" value="${form.sort}" />
  <c:param name="pageSize" value="${not empty pageSize ? pageSize : form.pageSize}" />
  <c:param name="page" value="${page}" />
</c:url>
