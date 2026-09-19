package ar.edu.itba.paw.webapp.controller;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationWithCounterpart;
import ar.edu.itba.paw.services.ReservationService;

/**
 * Builds the rows the "my classes" tabs show, for both sides of a
 * reservation. One place for the join-backed lookups and the date
 * formatting, so neither {@link ProfileController} nor {@link TutorController}
 * repeats it. Dates come out in the locale and the zone the request resolved
 * to: the reader's own, as everywhere else on the site.
 */
@Component
class MyClassesView {

    private final ReservationService reservationService;

    @Autowired
    MyClassesView(final ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** The student's tab: every class they booked, most recent first, tutor's name attached. */
    List<ReservationRow> forStudent(final long studentId) {
        return reservationService.getByStudentIdWithTutorName(studentId, 1, ar.edu.itba.paw.model.Page.DEFAULT_PAGE_SIZE)
                .getItems().stream()
                .map(row -> toRow(row, row.getReservation().getTutorId()))
                .collect(Collectors.toList());
    }

    /** The tutor's tab: every class booked with them, student's name attached. */
    List<ReservationRow> forTutor(final long tutorId) {
        return reservationService.getByTutorIdWithStudentName(tutorId, 1, ar.edu.itba.paw.model.Page.DEFAULT_PAGE_SIZE)
                .getItems().stream()
                .map(row -> toRow(row, row.getReservation().getStudentId()))
                .collect(Collectors.toList());
    }

    private static ReservationRow toRow(final ReservationWithCounterpart row, final long counterpartId) {
        final Reservation reservation = row.getReservation();
        return new ReservationRow(
                reservation.getReservationId(),
                counterpartId,
                row.getCounterpartName(),
                reservation.getLanguage(),
                formatWhen(reservation.getTimeStart(), reservation.getTimeEnd()),
                reservation.getPrice(),
                reservation.getHours(),
                reservation.getTotalPrice(),
                reservation.getCurrency(),
                reservation.getState().name());
    }

    private static String formatWhen(final OffsetDateTime start, final OffsetDateTime end) {
        final Locale locale = LocaleContextHolder.getLocale();
        final ZoneId zone = LocaleContextHolder.getTimeZone().toZoneId();
        final ZonedDateTime startInZone = start.atZoneSameInstant(zone);
        final ZonedDateTime endInZone = end.atZoneSameInstant(zone);
        final DateTimeFormatter dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale);
        final DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm", locale);

        return startInZone.format(dateFmt) + ", " + startInZone.format(timeFmt) + " - " + endInZone.format(timeFmt);
    }
}
