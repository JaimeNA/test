package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import javax.mail.Multipart;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.templatemode.TemplateMode;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    private static final String BASE_URL = "http://localhost:8000";
    private static final String MAIL_FROM = "noreply@parla.test";
    private static final ZoneId BUENOS_AIRES = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final long TUTOR_ID = 2L;
    private static final long STUDENT_ID = 1L;
    private static final long RESERVATION_ID = 42L;
    private static final long RECURRING_ID = 99L;

    @Mock
    private JavaMailSender emailSender;

    private EmailServiceImpl emailService;
    private MimeMessage message;

    @BeforeEach
    void setUp() {
        final ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("i18n/email_messages");
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messageSource.setFallbackToSystemLocale(false);

        final ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("mail-templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding(StandardCharsets.UTF_8.name());

        final SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);
        templateEngine.setTemplateEngineMessageSource(messageSource);

        emailService = new EmailServiceImpl(messageSource, emailSender, templateEngine, MAIL_FROM, BASE_URL);
        message = new MimeMessage((Session) null);
        when(emailSender.createMimeMessage()).thenReturn(message);
    }

    private static User user(final long id, final String email, final String name, final AppLocale locale) {
        return new User(id, email, "hash", name, null, locale, BUENOS_AIRES, OffsetDateTime.now(), true);
    }

    private static Reservation reservation(final User tutorUser, final User student) {
        final Tutor tutor = Tutor.builder(tutorUser.getUserId()).user(tutorUser).published(true).build();
        return new Reservation(
                RESERVATION_ID,
                tutor,
                student,
                Language.EN,
                OffsetDateTime.of(2026, 11, 3, 13, 0, 0, 0, ZoneOffset.UTC),
                OffsetDateTime.of(2026, 11, 3, 14, 0, 0, 0, ZoneOffset.UTC),
                ReservationState.CONFIRMED,
                new BigDecimal("8000"),
                "ARS",
                OffsetDateTime.now());
    }

    private static RecurringReservation recurring(final User tutorUser, final User student) {
        final Tutor tutor = Tutor.builder(tutorUser.getUserId()).user(tutorUser).published(true).build();
        return new RecurringReservation(
                RECURRING_ID,
                tutor,
                student,
                Language.EN,
                (short) 1,
                LocalTime.of(13, 0),
                LocalTime.of(14, 0),
                LocalDate.of(2026, 11, 3),
                ReservationState.CONFIRMED,
                new BigDecimal("8000"),
                "ARS",
                OffsetDateTime.now());
    }

    private String htmlBody() throws Exception {
        return extractHtml(message.getContent());
    }

    private static String extractHtml(final Object content) throws Exception {
        if (content instanceof Multipart multipart) {
            return extractHtml(multipart.getBodyPart(0).getContent());
        }
        return content.toString();
    }

    @Test
    void bookingMadeTutorEmailInSpanishLinksToBookingIncludesHsAndFixesTitle() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.ES);
        final User student = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.EN);
        final Reservation res = reservation(tutorUser, student);

        // Act
        emailService.sendReservationMadeTutorEmail(student, tutorUser, res, "Work travel");

        // Assert
        final String html = htmlBody();
        assertEquals("Nueva reserva", message.getSubject());
        assertTrue(html.contains("<title>Nueva reserva</title>"));
        assertTrue(html.contains("href=\"http://localhost:8000/classes?tab=TUTOR#counterpart-res-42\""));
        assertTrue(html.contains("de 10:00 a 11:00 hs (America/Argentina/Buenos_Aires)"));
        assertTrue(html.contains("Ver reserva"));
    }

    @Test
    void bookingMadeTutorEmailInEnglishOmitsHsUnit() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.EN);
        final User student = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.ES);
        final Reservation res = reservation(tutorUser, student);

        // Act
        emailService.sendReservationMadeTutorEmail(student, tutorUser, res, "Work travel");

        // Assert
        final String html = htmlBody();
        assertEquals("New booking", message.getSubject());
        assertTrue(html.contains("10:00 - 11:00 (America/Argentina/Buenos_Aires)"));
        assertFalse(html.contains("11:00 hs"));
        assertTrue(html.contains("View booking"));
    }

    @Test
    void recurringBookingMadeTutorEmailLinksToRecurringAnchorAndIncludesHsInSpanish() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.ES);
        final User student = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.ES);
        final RecurringReservation rec = recurring(tutorUser, student);

        // Act
        emailService.sendReservationMadeTutorEmail(student, tutorUser, rec, "Conversation");

        // Assert
        final String html = htmlBody();
        assertTrue(html.contains("href=\"http://localhost:8000/classes?tab=TUTOR#counterpart-rec-99\""));
        assertTrue(html.contains("de 10:00 a 11:00 hs (America/Argentina/Buenos_Aires)"));
    }

    @Test
    void reservationConfirmedStudentEmailLinksToStudentTabAnchorAndIncludesTutorEmail() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.ES);
        final User student = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.ES);
        final Reservation res = reservation(tutorUser, student);

        // Act
        emailService.sendReservationConfirmedStudentEmail(student, tutorUser, res);

        // Assert
        final String html = htmlBody();
        assertEquals("Clase confirmada", message.getSubject());
        assertTrue(html.contains("href=\"http://localhost:8000/classes?tab=STUDENT#counterpart-res-42\""));
        assertTrue(html.contains("tutor@test.com"));
    }

    @Test
    void reservationCancelledStudentEmailLinksToStudentClassesWithCancelledCta() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.ES);
        final User student = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.ES);
        final Reservation res = reservation(tutorUser, student);

        // Act
        emailService.sendReservationCancelledStudentEmail(student, tutorUser, res);

        // Assert
        final String html = htmlBody();
        assertTrue(html.contains("href=\"http://localhost:8000/classes?tab=STUDENT\""));
        assertTrue(html.contains("Ir a mis clases"));
    }

    @Test
    void reservationCancelledTutorEmailLinksToTutorClassesWithCancelledCta() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.EN);
        final User student = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.EN);
        final Reservation res = reservation(tutorUser, student);

        // Act
        emailService.sendReservationCancelledTutorEmail(student, tutorUser, res);

        // Assert
        final String html = htmlBody();
        assertTrue(html.contains("href=\"http://localhost:8000/classes?tab=TUTOR\""));
        assertTrue(html.contains("Go to my classes"));
    }

    @Test
    void reminderEmailLinksToTutorTabWhenRecipientIsTutor() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.ES);
        final User student = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.ES);
        final Reservation res = reservation(tutorUser, student);

        // Act
        emailService.sendReminderEmail(res, tutorUser, student);

        // Assert
        assertTrue(htmlBody().contains("href=\"http://localhost:8000/classes?tab=TUTOR#counterpart-res-42\""));
    }

    @Test
    void reminderEmailLinksToStudentTabWhenRecipientIsStudent() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.ES);
        final User student = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.ES);
        final RecurringReservation rec = recurring(tutorUser, student);

        // Act
        emailService.sendReminderEmail(rec, student, tutorUser);

        // Assert
        assertTrue(htmlBody().contains("href=\"http://localhost:8000/classes?tab=STUDENT#counterpart-rec-99\""));
    }

    @Test
    void reviewReceivedEmailLinksToTutorProfileReviewsSection() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.ES);
        final User student = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.ES);

        // Act
        emailService.sendReviewReceivedEmail(tutorUser, student, 5, "Great class!");

        // Assert
        assertTrue(htmlBody().contains("href=\"http://localhost:8000/tutors/2#reviews\""));
    }

    @Test
    void resetPasswordEmailInSpanishUsesFixedAccentAndResetLink() throws Exception {
        // Arrange
        final User user = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.ES);

        // Act
        emailService.sendChangePasswordEmail(user, "tok-123");

        // Assert
        final String html = htmlBody();
        assertTrue(html.contains("botón"));
        assertTrue(html.contains("href=\"http://localhost:8000/reset-password?email=student@test.com&amp;token=tok-123\""));
    }

    @Test
    void verificationEmailLinksToVerifyPathWithToken() throws Exception {
        // Arrange
        final User user = user(STUDENT_ID, "student@test.com", "Ana", AppLocale.EN);

        // Act
        emailService.sendVerificationEmail(user, "ver-456");

        // Assert
        assertTrue(htmlBody().contains("href=\"http://localhost:8000/verify-email?email=student@test.com&amp;token=ver-456\""));
    }

    @Test
    void adminAssignedEmailLinksToAdminPanel() throws Exception {
        // Arrange
        final User user = user(STUDENT_ID, "admin@test.com", "Admin", AppLocale.ES);

        // Act
        emailService.sendAdminAssignedEmail(user);

        // Assert
        assertTrue(htmlBody().contains("href=\"http://localhost:8000/admin\""));
    }

    @Test
    void certificateRejectedEmailLinksToTutorProfileEditAndInterpolatesLanguage() throws Exception {
        // Arrange
        final User tutorUser = user(TUTOR_ID, "tutor@test.com", "Carla", AppLocale.ES);

        // Act
        emailService.sendCertificateRejectedEmail(tutorUser, Language.FR);

        // Assert
        final String html = htmlBody();
        assertEquals("No aceptamos tu certificado de Francés", message.getSubject());
        assertTrue(html.contains("href=\"http://localhost:8000/tutor/profile/edit\""));
        assertFalse(html.contains("{0}"));
    }
}
