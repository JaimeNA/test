package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.Map;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring5.SpringTemplateEngine;

import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.User;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger LOGGER = LoggerFactory.getLogger(EmailServiceImpl.class);

    @Value("${mail.from:${mail.address}}")
    private String mailFrom;

    /** Para los links de los mails; nunca se construye desde HttpServletRequest. */
    @Value("${app.base-url}")
    private String baseUrl;

    @Autowired
    private MessageSource messageSource;

    @Autowired
    private JavaMailSender emailSender;

    @Autowired
    private SpringTemplateEngine thymeleafTemplateEngine;
    
    @Async
    @Override
    public void sendWelcomeEmail(User user) {
        try {
            // FIXME: Get locale from user
            Context thymeleafContext = new Context(Locale.forLanguageTag("es"));
            thymeleafContext.setVariable("recipientName", user.getName());
            String htmlBody = thymeleafTemplateEngine.process("welcome", thymeleafContext);
            final String subject = messageSource.getMessage("email.welcome.title", null, thymeleafContext.getLocale());
            
            sendHtmlMessage(user.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            
        }
    }

    @Async
    @Override
    public void sendTutorReservationEmail(User student, User tutor, Reservation reservation) {
        try {
            // FIXME: Get locale from user
            final Locale locale = Locale.forLanguageTag("es");
            final Context context = reservationContext(tutor.getName(), student.getName(), locale, reservation);
            final String htmlBody = thymeleafTemplateEngine.process("tutor-reservation", context);
            final String subject = messageSource.getMessage("email.reservation.tutor.title", null, locale);

            sendHtmlMessage(tutor.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("No se pudo enviar el mail de nueva reserva al tutor {}", tutor.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendStudentReservationEmail(User student, User tutor, Reservation reservation) {
        try {
            // FIXME: Get locale from user
            final Locale locale = Locale.forLanguageTag("es");
            final Context context = reservationContext(student.getName(), tutor.getName(), locale, reservation);
            final String htmlBody = thymeleafTemplateEngine.process("student-reservation", context);
            final String subject = messageSource.getMessage("email.reservation.student.title", null, locale);

            sendHtmlMessage(student.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send booking request email to student {}", student.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReservationConfirmedStudentEmail(User student, User tutor, Reservation reservation) {
        try {
            final Locale locale = Locale.forLanguageTag("es");
            final Context context = reservationContext(student.getName(), tutor.getName(), locale, reservation);
            final String htmlBody = thymeleafTemplateEngine.process("student-confirmed", context);
            final String subject = messageSource.getMessage("email.reservation.confirmed.student.title", null, locale);

            sendHtmlMessage(student.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send confirmation notification to student {}", student.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReservationCancelledStudentEmail(User student, User tutor, Reservation reservation) {
        try {
            final Locale locale = Locale.forLanguageTag("es");
            final Context context = reservationContext(student.getName(), tutor.getName(), locale, reservation);
            final String htmlBody = thymeleafTemplateEngine.process("student-cancelled", context);
            final String subject = messageSource.getMessage("email.reservation.cancelled.student.title", null, locale);

            sendHtmlMessage(student.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send cancellation notification to student {}", student.getEmail(), e);
        }
    }

    @Async
    @Override
    public void sendReservationCancelledTutorEmail(User student, User tutor, Reservation reservation) {
        try {
            final Locale locale = Locale.forLanguageTag("es");
            final Context context = reservationContext(tutor.getName(), student.getName(), locale, reservation);
            final String htmlBody = thymeleafTemplateEngine.process("tutor-cancelled", context);
            final String subject = messageSource.getMessage("email.reservation.cancelled.tutor.title", null, locale);

            sendHtmlMessage(tutor.getEmail(), subject, htmlBody);
        } catch (MessagingException e) {
            LOGGER.error("Failed to send cancellation notification to tutor {}", tutor.getEmail(), e);
        }
    }

    /** Variables comunes a los 2 mails de reserva: cambia quien es el destinatario y quien es "la otra parte". */
    private Context reservationContext(String recipientName, String otherPartyName, Locale locale, Reservation reservation) {
        final long id = reservation.getReservationId();
        final Context context = new Context(locale);
        context.setVariable("recipientName", recipientName);
        context.setVariable("otherPartyName", otherPartyName);
        context.setVariable("language", messageSource.getMessage("language." + reservation.getLanguage().name(), null, locale));
        context.setVariable("when", formatWhen(reservation.getTimeStart(), reservation.getTimeEnd(), locale));
        context.setVariable("price", formatPrice(reservation.getPrice(), reservation.getCurrency(), locale));
        context.setVariable("baseUrl", baseUrl);
        context.setVariable("confirmUrl",      baseUrl + "/reservations/" + id + "/confirm");
        context.setVariable("cancelTutorUrl",  baseUrl + "/reservations/" + id + "/cancel-tutor");
        context.setVariable("cancelStudentUrl", baseUrl + "/reservations/" + id + "/cancel-student");
        return context;
    }

    /** Misma zona que usa la grilla de reservas para pintar horarios ocupados: la del server. */
    private static String formatWhen(OffsetDateTime start, OffsetDateTime end, Locale locale) {
        final ZoneId zone = ZoneId.systemDefault();
        final LocalDateTime localStart = start.atZoneSameInstant(zone).toLocalDateTime();
        final LocalDateTime localEnd = end.atZoneSameInstant(zone).toLocalDateTime();
        final DateTimeFormatter dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale);
        final DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm", locale);

        return localStart.format(dateFmt) + ", " + localStart.format(timeFmt) + " - " + localEnd.format(timeFmt);
    }

    private static String formatPrice(BigDecimal price, String currency, Locale locale) {
        final NumberFormat numberFormat = NumberFormat.getNumberInstance(locale);
        numberFormat.setMaximumFractionDigits(0);
        return currency + " " + numberFormat.format(price);
    }

    // TODO: Delete
    @Override
    public void sendTestEmail() {

        try {
            // FIXME: Get locale from user
            Context thymeleafContext = new Context(Locale.forLanguageTag("es"));
            String htmlBody = thymeleafTemplateEngine.process("welcome", thymeleafContext);
            
            sendHtmlMessage("jnazaranchorena@itba.edu.ar", "test", htmlBody);
        } catch (MessagingException e) {
            
        }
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

    private void sendMessageUsingThymeleafTemplate(String to, String subject, String template, Map<String, Object> templateModel, Locale locale) throws MessagingException {
        final Context thymeleafContext = new Context(locale);
        thymeleafContext.setVariables(templateModel);
        final String htmlBody = thymeleafTemplateEngine.process(template, thymeleafContext);
        sendHtmlMessage(to, subject, htmlBody);
    }

}