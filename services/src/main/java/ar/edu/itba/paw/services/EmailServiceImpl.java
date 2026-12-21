package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.chrono.IsoChronology;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.FormatStyle;
import java.util.Locale;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring5.SpringTemplateEngine;

import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;

/**
 * Every mail is written for its recipient: in the locale and the time zone
 * saved on their profile, never in whatever the request that triggered it
 * carried (these run on the async executor, where there is no request).
 */
@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger LOGGER = LoggerFactory.getLogger(EmailServiceImpl.class);

    /** Where the mails the user can turn off point to, so they can do it. */
    private static final String NOTIFICATION_SETTINGS_PATH = "/profile/notifications";

    private final String mailFrom;
    private final String baseUrl;
    private final MessageSource messageSource;
    private final JavaMailSender emailSender;
    private final SpringTemplateEngine thymeleafTemplateEngine;

    @Autowired
    public EmailServiceImpl(
            final MessageSource messageSource,
            final JavaMailSender emailSender,
            final SpringTemplateEngine thymeleafTemplateEngine,
            @Value("${mail.from:${mail.address}}") final String mailFrom,
            @Value("${app.base-url}") final String baseUrl) {
        this.messageSource = messageSource;
        this.emailSender = emailSender;
        this.thymeleafTemplateEngine = thymeleafTemplateEngine;
        this.mailFrom = mailFrom;
        this.baseUrl = baseUrl;
    }

    @Async
    @Override
    public void sendReservationMadeTutorEmail(User student, User tutor, Reservation reservation, String studentGoal) {
        final Context context = reservationContext(tutor, student, reservation,
                bookingLink("TUTOR", "res", reservation.getReservationId()));
        // Only the goal for the language being booked, never the student's other
        // languages: the tutor is told why this class, not the whole profile.
        context.setVariable("goal", studentGoal);
        final String htmlBody = thymeleafTemplateEngine.process("tutor-reservation-notify", context);
        final String subject = messageSource.getMessage("email.reservation.made.tutor.title", null,
                context.getLocale());
        try {
            sendHtmlMessage(tutor.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send new reservation notification to tutor {}", tutor.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReminderEmail(
        Reservation reservation,
        User recipient, 
        User other) {
        final String tab = recipient.equals(reservation.getTutor().getUser()) ? "TUTOR" : "STUDENT";
        final Context context = reservationContext(recipient, other, reservation,
                bookingLink(tab, "res", reservation.getReservationId()));
        final String htmlBody = thymeleafTemplateEngine.process("reservation-reminder", context);
        final String subject = messageSource.getMessage("email.reservationReminder.title", null, context.getLocale());
        try {
            sendHtmlMessage(recipient.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send reservation reminder email to {}", recipient.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendCertificateRejectedEmail(final User tutor, final Language language) {
        final Locale locale = localeOf(tutor);
        final Context context = new Context(locale);
        final String languageName = messageSource.getMessage("language." + language.name(), null, locale);
        context.setVariable("languageName", languageName);
        context.setVariable("actionUrl", appLink("/tutor/profile/edit"));
        final String htmlBody = thymeleafTemplateEngine.process("certificate-rejected", context);
        final String subject = messageSource.getMessage("email.certificateRejected.subject",
                new Object[] { languageName }, locale);
        try {
            sendHtmlMessage(tutor.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send certificate rejected email to {}", tutor.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReservationConfirmedStudentEmail(User student, User tutor, Reservation reservation) {
        final Context context = reservationContext(student, tutor, reservation,
                bookingLink("STUDENT", "res", reservation.getReservationId()));
        // The one piece of contact information the domain has for a
        // tutor: their account email. The student needs it to coordinate
        // the class once the tutor has accepted.
        context.setVariable("tutorEmail", tutor.getEmail());
        final String htmlBody = thymeleafTemplateEngine.process("student-confirmed", context);
        final String subject = messageSource.getMessage("email.reservation.confirmed.student.title", null,
                context.getLocale());
        try {
            sendHtmlMessage(student.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send confirmation notification to student {}", student.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReservationCancelledStudentEmail(User student, User tutor, Reservation reservation) {
        final Context context = reservationContext(student, tutor, reservation, appLink("/classes?tab=STUDENT"));
        final String htmlBody = thymeleafTemplateEngine.process("student-cancelled", context);
        final String subject = messageSource.getMessage("email.reservation.cancelled.student.title", null,
                context.getLocale());
        try {
            sendHtmlMessage(student.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send cancellation notification to student {}", student.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReservationCancelledTutorEmail(User student, User tutor, Reservation reservation) {
        final Context context = reservationContext(tutor, student, reservation, appLink("/classes?tab=TUTOR"));
        final String htmlBody = thymeleafTemplateEngine.process("tutor-cancelled", context);
        final String subject = messageSource.getMessage("email.reservation.cancelled.tutor.title", null,
                context.getLocale());
        try {
            sendHtmlMessage(tutor.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send cancellation notification to tutor {}", tutor.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReservationMadeTutorEmail(User student, User tutor, RecurringReservation recurringReservation, String studentGoal) {
        final Context context = reservationContext(tutor, student, recurringReservation,
                bookingLink("TUTOR", "rec", recurringReservation.getRecurringReservationId()));
        context.setVariable("goal", studentGoal);
        final String htmlBody = thymeleafTemplateEngine.process("tutor-reservation-notify", context);
        final String subject = messageSource.getMessage("email.reservation.made.tutor.title", null,
                context.getLocale());
        try {
            sendHtmlMessage(tutor.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send new recurring reservation notification to tutor {}", tutor.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReminderEmail(
            RecurringReservation recurringReservation,
            User recipient,
            User other) {
        final String tab = recipient.equals(recurringReservation.getTutor().getUser()) ? "TUTOR" : "STUDENT";
        final Context context = reservationContext(recipient, other, recurringReservation,
                bookingLink(tab, "rec", recurringReservation.getRecurringReservationId()));
        final String htmlBody = thymeleafTemplateEngine.process("reservation-reminder", context);
        final String subject = messageSource.getMessage("email.reservationReminder.title", null, context.getLocale());
        try {
            sendHtmlMessage(recipient.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send recurring reservation reminder email to {}", recipient.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendAdminAssignedEmail(
        User recipient) {
        final Context context = new Context(localeOf(recipient));
        context.setVariable("recipientName", recipient.getName());
        context.setVariable("actionUrl", appLink("/admin"));
        final String htmlBody = thymeleafTemplateEngine.process("admin-assigned", context);
        final String subject = messageSource.getMessage("email.adminAssigned.title", null, context.getLocale());
        try {
            sendHtmlMessage(recipient.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send admin assigned email to {}", recipient.getEmail(), e);
        }
    }
 
    @Async
    @Override
    public void sendReservationConfirmedStudentEmail(User student, User tutor, RecurringReservation recurringReservation) {
        final Context context = reservationContext(student, tutor, recurringReservation,
                bookingLink("STUDENT", "rec", recurringReservation.getRecurringReservationId()));
        context.setVariable("tutorEmail", tutor.getEmail());
        final String htmlBody = thymeleafTemplateEngine.process("student-confirmed", context);
        final String subject = messageSource.getMessage("email.reservation.confirmed.student.title", null,
                context.getLocale());
        try {
            sendHtmlMessage(student.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send recurring confirmation notification to student {}", student.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReservationCancelledStudentEmail(User student, User tutor, RecurringReservation recurringReservation) {
        final Context context = reservationContext(student, tutor, recurringReservation,
                appLink("/classes?tab=STUDENT"));
        final String htmlBody = thymeleafTemplateEngine.process("student-cancelled", context);
        final String subject = messageSource.getMessage("email.reservation.cancelled.student.title", null,
                context.getLocale());
        try {
            sendHtmlMessage(student.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send recurring cancellation notification to student {}", student.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReservationCancelledTutorEmail(User student, User tutor, RecurringReservation recurringReservation) {
        final Context context = reservationContext(tutor, student, recurringReservation,
                appLink("/classes?tab=TUTOR"));
        final String htmlBody = thymeleafTemplateEngine.process("tutor-cancelled", context);
        final String subject = messageSource.getMessage("email.reservation.cancelled.tutor.title", null,
                context.getLocale());
        try {
            sendHtmlMessage(tutor.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send recurring cancellation notification to tutor {}", tutor.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendChangePasswordEmail(User user, String resetToken) {

        String resetUrl = tokenLink("/reset-password", user.getEmail(), resetToken);

        final Context thymeleafContext = new Context(localeOf(user));
        thymeleafContext.setVariable("recipientName", user.getName());
        thymeleafContext.setVariable("actionUrl", resetUrl);
        final String htmlBody = thymeleafTemplateEngine.process("reset-password", thymeleafContext);
        final String subject = messageSource.getMessage("email.resetPassword.title", null, thymeleafContext.getLocale());
        try {
            sendHtmlMessage(user.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send reset password email to {}", user.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendVerificationEmail(User user, String resetToken) {

        String resetUrl = tokenLink("/verify-email", user.getEmail(), resetToken);

        final Context thymeleafContext = new Context(localeOf(user));
        thymeleafContext.setVariable("recipientName", user.getName());
        thymeleafContext.setVariable("actionUrl", resetUrl);
        final String htmlBody = thymeleafTemplateEngine.process("email-verification", thymeleafContext);
        final String subject = messageSource.getMessage("email.verification.title", null, thymeleafContext.getLocale());
        try {
            sendHtmlMessage(user.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send verify email email to {}", user.getEmail(), e);
        }
    }

	@Async
    @Override
    public void sendReviewReceivedEmail(User tutor, User student, int rating, String comment) {
        final Locale locale = localeOf(tutor);
        final Context thymeleafContext = new Context(locale);
        thymeleafContext.setVariable("recipientName", tutor.getName());
        thymeleafContext.setVariable("reviewerName", student.getName());
        thymeleafContext.setVariable("rating", rating);
        thymeleafContext.setVariable("comment", comment);
        thymeleafContext.setVariable("reviewsUrl", appLink("/tutors/" + tutor.getUserId() + "#reviews"));
        thymeleafContext.setVariable("manageNotificationsUrl", appLink(NOTIFICATION_SETTINGS_PATH));

        final String htmlBody = thymeleafTemplateEngine.process("review-received", thymeleafContext);
        final String subject = messageSource.getMessage("email.review.received.title", null, locale);
        try {
            sendHtmlMessage(tutor.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send review received email to {}", tutor.getEmail(), e);
        }
    }

    /**
     * app.base-url may or may not end in "/": appended as is, a trailing one
     * makes "//verify-email", which Spring Security's firewall rejects with a 500.
     */
    private String tokenLink(final String path, final String email, final String token) {
        return appLink(path) + "?email=" + email + "&token=" + token;
    }
 
    /** Absolute link to a page of the app, tolerant of a trailing "/" in app.base-url. */
    private String appLink(final String path) {
        final String root = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        return root + path;
    }

    private String bookingLink(final String tab, final String kind, final long id) {
        return appLink("/classes?tab=" + tab + "#counterpart-" + kind + "-" + id);
    }

    /** What the reservation mails share: who reads it and who the other party is, is all that changes. */
    private Context reservationContext(User recipient, User otherParty, Reservation reservation, String actionUrl) {
        final Locale locale = localeOf(recipient);
        final Context context = new Context(locale);
        context.setVariable("actionUrl", actionUrl);
        context.setVariable("manageNotificationsUrl", appLink(NOTIFICATION_SETTINGS_PATH));
        context.setVariable("recipientName", recipient.getName());
        context.setVariable("otherPartyName", otherParty.getName());
        context.setVariable("otherPartyContact", otherParty.getEmail());
        context.setVariable("language", messageSource.getMessage("language." + reservation.getLanguage().name(), null, locale));
        context.setVariable("when", formatWhen(reservation.getTimeStart(), reservation.getTimeEnd(), locale,
                recipient.getTimezone()));
        context.setVariable("price", formatPrice(reservation.getPrice(), reservation.getCurrency(), locale));
        context.setVariable("totalPrice", formatPrice(reservation.getTotalPrice(), reservation.getCurrency(), locale));
        return context;
    }

    private Context reservationContext(User recipient, User otherParty, RecurringReservation recurringReservation,
                                       String actionUrl) {
        final Locale locale = localeOf(recipient);
        final Context context = new Context(locale);
        context.setVariable("actionUrl", actionUrl);
        context.setVariable("manageNotificationsUrl", appLink(NOTIFICATION_SETTINGS_PATH));
        context.setVariable("recipientName", recipient.getName());
        context.setVariable("otherPartyName", otherParty.getName());
        context.setVariable("otherPartyContact", otherParty.getEmail());
        context.setVariable("language", messageSource.getMessage("language." + recurringReservation.getLanguage().name(), null, locale));
        context.setVariable("when", formatRecurringWhen(recurringReservation, locale, recipient.getTimezone()));
        context.setVariable("price", formatPrice(recurringReservation.getPrice(), recurringReservation.getCurrency(), locale));
        context.setVariable("totalPrice", formatPrice(recurringReservation.getTotalPrice(), recurringReservation.getCurrency(), locale));
        return context;
    }

    private String formatRecurringWhen(RecurringReservation recurringReservation, Locale locale, ZoneId zone) {
        final short weekday = recurringReservation.getWeekday(zone);
        final String weekdayName = messageSource.getMessage("weekday.plural." + weekday, null, locale);
        final String startTime = recurringReservation.getFormattedTimeStart(zone);
        final String endTime = recurringReservation.getFormattedTimeEnd(zone);
        return messageSource.getMessage("email.reservation.recurring.when",
                new Object[]{weekdayName, startTime, endTime, zone.getId()}, locale);
    }

    private static Locale localeOf(User user) {
        return user.getLocale().toLocale();
    }

    /** The class on the recipient's own clock, the zone spelled out so a tutor and a student never argue about it. */
    private String formatWhen(OffsetDateTime start, OffsetDateTime end, Locale locale, ZoneId zone) {
        final ZonedDateTime startInZone = start.atZoneSameInstant(zone);
        final ZonedDateTime endInZone = end.atZoneSameInstant(zone);
        final DateTimeFormatter dateFmt = dateFmtWithoutYear(locale);
        final DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm", locale);

        return messageSource.getMessage("email.reservation.when",
                new Object[] { startInZone.format(dateFmt), startInZone.format(timeFmt),
                        endInZone.format(timeFmt), zone.getId() },
                locale);
    }

    private static DateTimeFormatter dateFmtWithoutYear(Locale locale) {
        final String fullPattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                FormatStyle.FULL, null, IsoChronology.INSTANCE, locale);
        final String patternWithoutYear = fullPattern
                .replaceAll("[,/\\s]*'de'\\s*y+[^'\\w]*|[,/\\s]*y+[^'\\w]*", "")
                .trim();
        return DateTimeFormatter.ofPattern(patternWithoutYear, locale);
    }

    private static String formatPrice(BigDecimal price, String currency, Locale locale) {
        final NumberFormat numberFormat = NumberFormat.getNumberInstance(locale);
        numberFormat.setMaximumFractionDigits(0);
        return currency + " " + numberFormat.format(price);
    }

    /* https://www.baeldung.com/spring-email-templates */
    private void sendHtmlMessage(String to, String subject, String htmlBody) throws MessagingException {
        final MimeMessage message = emailSender.createMimeMessage();
        final MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(mailFrom);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        emailSender.send(message);
    }
}
