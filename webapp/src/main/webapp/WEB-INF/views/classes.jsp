<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<%-- The user's classes, from both sides of the reservation. Each view
     (?tab=STUDENT or ?tab=TUTOR) is an independent page: the user switches
     views from the navbar. Each side paginates separately
     (studentPage/tutorPage): changing page on one side does not reset the
     other. --%>
<sec:authorize access="hasRole('ROLE_TUTOR')" var="isTutor" />
<c:set var="activeTab" value="${isTutor and tab == 'TUTOR' ? 'TUTOR' : 'STUDENT'}" />
<c:set var="titleKey" value="${activeTab == 'TUTOR' ? 'classes.pageTitle.tutor' : 'classes.pageTitle.student'}" />
<c:set var="activePage" value="${activeTab == 'TUTOR' ? tutorClasses : studentClasses}" />
<c:set var="activeRecurringClasses" value="${activeTab == 'TUTOR' ? tutorRecurringClasses : studentRecurringClasses}" />
<c:set var="activeRecurringPage" value="${activeRecurringClasses}" />

<spring:message var="pageTitle" code="${titleKey}" htmlEscape="false" />
<ui:pageHead title="${pageTitle}" />
<body class="paw-page">
<ui:navbar/>
<div class="paw-container">

    <a class="paw-back-link" href="<c:url value='/'/>"><spring:message code="classes.back" /></a>

    <header class="paw-header">
        <div class="paw-header-row">
            <div class="paw-header-title">
                <span class="paw-eyebrow"><spring:message code="${titleKey}" /></span>
                <spring:message var="classesHeadingText" code="${titleKey}" htmlEscape="false" />
                <ui:heading level="1" text="${classesHeadingText}" />
            </div>
            <c:if test="${activeTab == 'TUTOR' and isTutor}">
                <div class="paw-header-action">
                    <spring:message var="editAnnouncementText" code="classes.tutor.editAnnouncement" htmlEscape="false" />
                    <c:url var="editTutorUrl" value="/tutor/profile/edit" />
                    <ui:button text="${editAnnouncementText}" type="primary" size="md" href="${editTutorUrl}" />
                </div>
            </c:if>
        </div>
    </header>

    <c:if test="${not empty classActionMessageKey}">
        <div class="paw-form-success" role="status"><spring:message code="${classActionMessageKey}" /></div>
    </c:if>

    <c:if test="${not empty activeRecurringClasses and not empty activeRecurringClasses.items}">
        <div class="paw-section" style="margin-bottom: 2rem;">
            <h2 class="paw-heading paw-heading-2"
                style="font-size: 1.25rem; font-weight: 600; margin-bottom: 1rem;">
                <spring:message code="myclasses.recurring.title" />
            </h2>

            <ui:recurringClassesList
                rows="${activeRecurringClasses.items}"
                tutorSide="${activeTab == 'TUTOR' and isTutor}"
                recurringConflicts="${recurringConflicts}" />

            <c:if test="${activeRecurringPage.totalPages > 1}">
                <spring:message var="paginationAria"
                                code="myclasses.paginationAria"
                                htmlEscape="false" />

                <nav class="paw-pagination" aria-label="${paginationAria}">
                    <c:choose>
                        <c:when test="${activeRecurringPage.hasPrevious}">
                            <a class="paw-btn paw-btn-ghost paw-btn-sm"
                                href="<ui:classesLink
                                    form='${pageForm}'
                                    tab='${activeTab}'
                                    page='${activeRecurringPage.page - 1}'
                                    recurring='true'
                                    state='${tutorState}'/>">
                                &#8592; <spring:message code="myclasses.paginationPrev" />
                            </a>
                        </c:when>
                        <c:otherwise>
                            <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled"
                                aria-disabled="true">
                                &#8592; <spring:message code="myclasses.paginationPrev" />
                            </span>
                        </c:otherwise>
                    </c:choose>

                    <span class="paw-pagination-status">
                        <spring:message code="myclasses.paginationStatus"
                                        arguments="${activeRecurringPage.page},${activeRecurringPage.totalPages}" />
                    </span>

                    <c:choose>
                        <c:when test="${activeRecurringPage.hasNext}">

                            <a class="paw-btn paw-btn-ghost paw-btn-sm"
                                href="<ui:classesLink
                                    form='${pageForm}'
                                    tab='${activeTab}'
                                    page='${activeRecurringPage.page + 1}'
                                    recurring='true'
                                    state='${tutorState}'/>">
                                <spring:message code="myclasses.paginationNext" /> &#8594;
                            </a>
                        </c:when>
                        <c:otherwise>
                            <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled"
                                aria-disabled="true">
                                <spring:message code="myclasses.paginationNext" /> &#8594;
                            </span>
                        </c:otherwise>
                    </c:choose>
                </nav>
            </c:if>
        </div>
    </c:if>

    <c:choose>
        <c:when test="${activeTab == 'TUTOR' and isTutor}">
            <ui:classesList
                rows="${tutorClasses.items}"
                totalItems="${tutorClasses.totalItems}"
                form="${pageForm}"
                tab="${activeTab}"
                tutorSide="true"
                stateFilter="${tutorState}" />
        </c:when>
        <c:otherwise>
            <ui:classesList
                rows="${studentClasses.items}"
                totalItems="${studentClasses.totalItems}"
                form="${pageForm}"
                tab="${activeTab}" />
        </c:otherwise>
    </c:choose>

    <c:if test="${activePage.totalPages > 1}">
        <spring:message var="paginationAria" code="myclasses.paginationAria" htmlEscape="false" />
        <nav class="paw-pagination" aria-label="${paginationAria}">
            <c:choose>
                <c:when test="${activePage.hasPrevious}">
                    <a class="paw-btn paw-btn-ghost paw-btn-sm"
                        href="<ui:classesLink
                            form='${pageForm}'
                            tab='${activeTab}'
                            page='${activePage.page - 1}'
                            state='${tutorState}'/>">
                        &#8592; <spring:message code="myclasses.paginationPrev" />
                    </a>
                </c:when>
                <c:otherwise>
                    <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true">&#8592; <spring:message code="myclasses.paginationPrev" /></span>
                </c:otherwise>
            </c:choose>

            <span class="paw-pagination-status"><spring:message code="myclasses.paginationStatus" arguments="${activePage.page},${activePage.totalPages}" /></span>

            <c:choose>
                <c:when test="${activePage.hasNext}">
                    <a class="paw-btn paw-btn-ghost paw-btn-sm"
                        href="<ui:classesLink
                            form='${pageForm}'
                            tab='${activeTab}'
                            page='${activePage.page + 1}'
                            state='${tutorState}'/>">
                        <spring:message code="myclasses.paginationNext" /> &#8594;
                    </a>
                </c:when>
                <c:otherwise>
                    <span class="paw-btn paw-btn-ghost paw-btn-sm paw-btn-disabled" aria-disabled="true"><spring:message code="myclasses.paginationNext" /> &#8594;</span>
                </c:otherwise>
            </c:choose>
        </nav>
    </c:if>
    <spring:message var="paginationAria" code="myclasses.paginationAria" htmlEscape="false" />
    <c:set var="prevUrl"><ui:classesLink form='${pageForm}' tab='${activeTab}' page='${activePage.page - 1}' state='${tutorState}'/></c:set>
    <c:set var="nextUrl"><ui:classesLink form='${pageForm}' tab='${activeTab}' page='${activePage.page + 1}' state='${tutorState}'/></c:set>
    <ui:pagination page="${activePage}" ariaLabel="${paginationAria}" prevUrl="${prevUrl}" nextUrl="${nextUrl}" />

    <%-- One dialog for every destructive action on the page: the JS fills
         its body with the submitting form's data-confirm-message. --%>
    <spring:message var="confirmTitle" code="myclasses.actions.confirmTitle" htmlEscape="false" />
    <spring:message var="confirmYes" code="myclasses.actions.confirmYes" htmlEscape="false" />
    <spring:message var="confirmNo" code="myclasses.actions.confirmNo" htmlEscape="false" />
    <ui:alert id="confirm-dialog" title="${confirmTitle}" text="" type="info"
              confirmText="${confirmYes}" cancelText="${confirmNo}" />

</div>

<script src="<c:url value='/assets/js/confirm-submit.js'/>"></script>
<script src="<c:url value='/assets/js/open-card.js'/>"></script>
<ui:footer/>
