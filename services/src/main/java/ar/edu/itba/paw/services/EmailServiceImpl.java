package ar.edu.itba.paw.services;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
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

    @Value("${mail.from:${mail.address}}")
    private String mailFrom;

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
            
            sendHtmlMessage(user.getEmail(), user.getName(), htmlBody);
        } catch (MessagingException e) {
            
        }
    }

    @Async
    @Override
    public void sendTutorReservationEmail(
            User student,
            User tutor,
            Reservation reservation) {

    }

    @Async
    @Override
    public void sendStudentReservationEmail(
            User student,
            User tutor,
            Reservation reservation) {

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