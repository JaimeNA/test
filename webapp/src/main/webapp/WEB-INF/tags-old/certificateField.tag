<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ attribute name="language" required="true" rtexprvalue="true" type="ar.edu.itba.paw.model.Language" %>
<%@ attribute name="tutorId" required="false" rtexprvalue="true" type="java.lang.Long"
    description="the tutor whose stored certificate is linked; only when storedCertificate" %>
<%@ attribute name="storedCertificate" required="false" rtexprvalue="true" type="java.lang.Boolean"
    description="the language already has a certificate saved" %>
<%@ attribute name="submittedFile" required="false" rtexprvalue="true"
    type="org.springframework.web.multipart.MultipartFile"
    description="the file this row posted in a submission that came back with errors" %>

<%--
  The certificate of one language row of the tutor profile form: the file
  input (posted as certificates[EN]) and, when one is already saved, a link to
  it with an X that marks it for removal on submit (tutor-new.js keeps that
  mark). Must sit inside the profile form:form, for its errors.
--%>
<spring:message var="languageName" code="language.${language}" htmlEscape="false" />
<spring:message var="removeLabel" code="tutor.certificate.remove" arguments="${languageName}" htmlEscape="false" />

<div class="paw-cert" data-cert-lang="${language}">
  <c:if test="${storedCertificate}">
    <span class="paw-cert-current" data-cert-current>
      <spring:message code="tutor.certificate.current" />
      <a href="<c:url value='/tutors/${tutorId}/certificates/${language}'/>" target="_blank" rel="noopener"
         class="paw-cert-link"><spring:message code="tutor.certificate.view" /></a>
      <button type="button" class="paw-cert-remove" data-cert-remove="${language}"
              aria-label="<c:out value='${removeLabel}'/>">&times;</button>
    </span>
    <span class="paw-cert-pending" data-cert-pending hidden>
      <spring:message code="tutor.certificate.removePending" />
      <button type="button" class="paw-cert-undo" data-cert-undo="${language}">
        <spring:message code="tutor.certificate.undo" />
      </button>
    </span>
  </c:if>

  <label class="paw-cert-label" for="cert-${language}">
    <c:choose>
      <c:when test="${storedCertificate}"><spring:message code="tutor.certificate.replace" /></c:when>
      <c:otherwise><spring:message code="tutor.certificate.label" /></c:otherwise>
    </c:choose>
  </label>
  <input type="file" id="cert-${language}" name="certificates[${language}]" class="paw-cert-input"
         accept="application/pdf,image/png,image/jpeg,image/webp">
  <span class="paw-field-hint"><spring:message code="tutor.certificate.hint" /></span>

  <spring:bind path="certificates[${language}]">
    <%-- size, not .empty: "empty" is an EL keyword and would not compile. --%>
    <c:if test="${not empty submittedFile and submittedFile.size > 0 and not status.error}">
      <span class="paw-field-hint paw-cert-reselect"><spring:message code="tutor.certificate.reselect" /></span>
    </c:if>
  </spring:bind>
  <form:errors path="certificates[${language}]" element="span" cssClass="paw-field-error" />
</div>
