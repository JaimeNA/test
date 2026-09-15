package ar.edu.itba.paw.webapp.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationWithCounterpart;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyGrid;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.webapp.form.ReservationForm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class ReservationControllerTest {

    private static final long TUTOR_ID = 7L;
    private static final long RESERVATION_ID = 100L;
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final User CURRENT_USER = new User(21L, "ana@mail.com", "hash", "Ana", null, "es",
            User.DEFAULT_TIMEZONE, OffsetDateTime.now());

    /** Same fake-over-mock choice as TutorControllerTest: real state, no verify(). */
    private static final class FakeReservationService implements ReservationService {
        private Long createdWithStudentId;
        private OffsetDateTime createdWithStart;
        private OffsetDateTime createdWithEnd;
        private long confirmedId = -1;
        private long cancelledByTutorId = -1;
        private long cancelledByStudentId = -1;

        @Override
        public Reservation createReservation(final long tutorId, final long studentId, final Language language,
                                              final OffsetDateTime timeStart, final OffsetDateTime timeEnd) {
            this.createdWithStudentId = studentId;
            this.createdWithStart = timeStart;
            this.createdWithEnd = timeEnd;
            return reservation();
        }

        @Override
        public Reservation getById(final long reservationId) { return reservation(); }

        @Override
        public List<Reservation> getByTutorId(final long tutorId) { return Collections.emptyList(); }

        @Override
        public WeeklyGrid getBookedGrid(final long tutorId, final ZoneId zone, final LocalDate firstDay) {
            return new WeeklyGrid(zone, firstDay);
        }

        @Override
        public List<Reservation> getByStudentId(final long studentId) { return Collections.emptyList(); }

        @Override
        public List<ReservationWithCounterpart> getByStudentIdWithTutorName(final long studentId) {
            return Collections.emptyList();
        }

        @Override
        public List<ReservationWithCounterpart> getByTutorIdWithStudentName(final long tutorId) {
            return Collections.emptyList();
        }

        @Override
        public Reservation cancelByTutor(final long reservationId) {
            this.cancelledByTutorId = reservationId;
            return reservation();
        }

        @Override
        public Reservation cancelByStudent(final long reservationId) {
            this.cancelledByStudentId = reservationId;
            return reservation();
        }

        @Override
        public Reservation confirmReservation(final long reservationId) {
            this.confirmedId = reservationId;
            return reservation();
        }

        private static Reservation reservation() {
            return new Reservation(RESERVATION_ID, TUTOR_ID, CURRENT_USER.getUserId(), Language.EN, null,
                    OffsetDateTime.now(), OffsetDateTime.now(), "PENDING",
                    new BigDecimal("8000"), "ARS", OffsetDateTime.now(), null);
        }
    }

    @Mock
    private TutorDetailView tutorDetailView;

    private final FakeReservationService reservationService = new FakeReservationService();
    private final ReservationController controller = new ReservationController(reservationService, tutorDetailView);

    /** Monday 2026-09-14, blocks 28 to 30: 14:00-15:00 on whatever clock the grid was painted in. */
    private static ReservationForm form() {
        final ReservationForm form = new ReservationForm();
        form.setLanguage(Language.EN);
        form.setDate(LocalDate.of(2026, 9, 14));
        form.setFromSlot(28);
        form.setToSlot(30);
        return form;
    }

    private static BindingResult noErrors(final Object form, final String name) {
        return new BeanPropertyBindingResult(form, name);
    }

    @Test
    void reserveBooksOnBehalfOfTheAuthenticatedStudent() {
        final RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

        final ModelAndView mav = controller.reserve(TUTOR_ID, form(), noErrors(form(), "reservationForm"),
                redirectAttributes, CURRENT_USER, User.DEFAULT_TIMEZONE);

        assertEquals(CURRENT_USER.getUserId(), reservationService.createdWithStudentId);
        assertEquals("redirect:/tutors/" + TUTOR_ID, mav.getViewName());
        assertEquals(Boolean.TRUE, redirectAttributes.getFlashAttributes().get("reservationSuccess"));
    }

    /**
     * The block a student in Madrid drew at 14:00 is 14:00 in Madrid, not in
     * Buenos Aires: the zone the request resolved to is the one that turns
     * the run into an instant.
     */
    @Test
    void reserveTurnsTheRunIntoAnInstantOnTheViewersClock() {
        controller.reserve(TUTOR_ID, form(), noErrors(form(), "reservationForm"),
                new RedirectAttributesModelMap(), CURRENT_USER, MADRID);

        assertEquals(OffsetDateTime.parse("2026-09-14T14:00+02:00").toInstant(),
                reservationService.createdWithStart.toInstant());
        assertEquals(OffsetDateTime.parse("2026-09-14T15:00+02:00").toInstant(),
                reservationService.createdWithEnd.toInstant());
    }

    @Test
    void confirmReservationRedirectsToTheTutorsClassesTab() {
        final RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

        final ModelAndView mav = controller.confirmReservation(RESERVATION_ID, redirectAttributes);

        assertEquals(RESERVATION_ID, reservationService.confirmedId);
        assertEquals("redirect:/tutor/profile/edit", mav.getViewName());
        assertEquals("classes", redirectAttributes.getFlashAttributes().get("activeTab"));
        assertTrue(((String) redirectAttributes.getFlashAttributes().get("classActionMessageKey")).contains("confirmed"));
    }

    @Test
    void cancelByTutorRedirectsToTheTutorsClassesTab() {
        final RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

        final ModelAndView mav = controller.cancelByTutor(RESERVATION_ID, redirectAttributes);

        assertEquals(RESERVATION_ID, reservationService.cancelledByTutorId);
        assertEquals("redirect:/tutor/profile/edit", mav.getViewName());
    }

    @Test
    void cancelByStudentRedirectsToTheStudentsClassesTab() {
        final RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

        final ModelAndView mav = controller.cancelByStudent(RESERVATION_ID, redirectAttributes);

        assertEquals(RESERVATION_ID, reservationService.cancelledByStudentId);
        assertEquals("redirect:/profile", mav.getViewName());
        assertEquals("classes", redirectAttributes.getFlashAttributes().get("activeTab"));
    }
}
