<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%-- Only the month section: the calendar page swaps it in when the user
     moves to a neighbouring month. --%>
<ui:calendarMonth month="${calendarMonth.month}" entriesByDay="${calendarMonth.entriesByDay}"
                  conflicts="${calendarMonth.conflicts}" state="${state}" role="${role}" />
