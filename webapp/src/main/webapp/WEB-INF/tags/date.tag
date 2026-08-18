<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ attribute name="value" required="true" rtexprvalue="true" type="java.util.Date" %>
<%@ attribute name="pattern" required="false" rtexprvalue="true" %>

<span class="paw-date"><fmt:formatDate value="${value}" pattern="${not empty pattern ? pattern : 'EEE dd MMM · HH:mm'}"/></span>
