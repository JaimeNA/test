<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ attribute name="title" required="true" rtexprvalue="true" %>
<%@ attribute name="titleUrl" required="false" rtexprvalue="true" description="makes the title a link" %>
<%@ attribute name="meta" required="false" rtexprvalue="true" description="small line above the title (a date)" %>
<%@ attribute name="badges" required="false" fragment="true" description="rendered next to the title" %>
<%@ attribute name="secondary" required="false" fragment="true" description="line(s) under the title" %>
<%@ attribute name="actions" required="false" fragment="true" description="buttons on the right" %>

<%-- One work item of the admin panel: title, badges, meta, secondary line and actions. --%>
<article class="paw-admin-row">
    <div class="paw-admin-row-main">
        <c:if test="${not empty meta}"><span class="paw-eyebrow"><c:out value="${meta}" /></span></c:if>
        <div class="paw-admin-row-head">
            <c:choose>
                <c:when test="${not empty titleUrl}">
                    <a class="paw-admin-row-title paw-cert-link" href="<c:out value='${titleUrl}'/>"><c:out value="${title}" /></a>
                </c:when>
                <c:otherwise><span class="paw-admin-row-title"><c:out value="${title}" /></span></c:otherwise>
            </c:choose>
            <c:if test="${not empty badges}"><jsp:invoke fragment="badges" /></c:if>
        </div>
        <c:if test="${not empty secondary}"><jsp:invoke fragment="secondary" /></c:if>
    </div>
    <c:if test="${not empty actions}">
        <div class="paw-admin-row-actions"><jsp:invoke fragment="actions" /></div>
    </c:if>
</article>
