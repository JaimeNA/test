<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<footer class="paw-footer">
    <span><spring:message code="footer.copyright" /></span>
</footer>

<%-- Every page includes this tag once, so this is the single place that
     loads Bootstrap's JS: the navbar account dropdown (H7.9) needs it on
     every screen for data-bs-toggle="dropdown" to work, not just the pages
     that happened to add the script tag themselves.

     Same for timezone.js: whichever page a visitor lands on first is the one
     that tells the server the clock they live by. --%>
<script src="<c:url value='/assets/bootstrap/js/bootstrap.bundle.min.js'/>"></script>
<script src="<c:url value='/assets/js/timezone.js'/>"></script>
