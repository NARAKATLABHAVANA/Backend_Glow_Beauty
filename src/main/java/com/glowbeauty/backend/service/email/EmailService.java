package com.glowbeauty.backend.service.email;

import com.glowbeauty.backend.exception.ApiException;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Transactional SMTP email delivery service configured via environment variables.
 * Never logs or exposes SMTP passwords, OTPs, or reset tokens.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final String smtpHost;
    private final int smtpPort;
    private final String smtpUser;
    private final String smtpPassword;
    private final String emailFrom;
    private final boolean startTls;

    public EmailService(
        @Value("${app.mail.host:}") String smtpHost,
        @Value("${app.mail.port:587}") int smtpPort,
        @Value("${app.mail.username:}") String smtpUser,
        @Value("${app.mail.password:}") String smtpPassword,
        @Value("${app.mail.from:no-reply@glowbeauty.local}") String emailFrom,
        @Value("${app.mail.starttls:true}") boolean startTls
    ) {
        this.smtpHost = smtpHost == null ? "" : smtpHost.trim();
        this.smtpPort = smtpPort;
        this.smtpUser = smtpUser == null ? "" : smtpUser.trim();
        this.smtpPassword = smtpPassword == null ? "" : smtpPassword;
        this.emailFrom = emailFrom == null ? "no-reply@glowbeauty.local" : emailFrom.trim();
        this.startTls = startTls;
    }

    public String getSmtpHost() {
        return smtpHost;
    }

    public boolean isSmtpConfigured() {
        return !smtpHost.isBlank() && !smtpUser.isBlank() && !smtpPassword.isBlank();
    }

    public boolean sendHtmlEmail(String recipientEmail, String subject, String htmlContent) {
        if (!isSmtpConfigured()) {
            log.warn(
                "SMTP credentials are not configured (SMTP_HOST/SMTP_USER/SMTP_PASSWORD). Skipping outbound email '{}' to {}. Configure .env to send live emails.",
                subject,
                recipientEmail
            );
            return false;
        }

        try {
            Session session = createMailSession();
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(emailFrom));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
            message.setSubject(subject, StandardCharsets.UTF_8.name());
            message.setContent(htmlContent, "text/html; charset=UTF-8");
            Transport.send(message);
            log.info("Dispatched email '{}' to {}", subject, recipientEmail);
            return true;
        } catch (MessagingException ex) {
            log.error("SMTP error sending '{}' to {}: {}", subject, recipientEmail, ex.getMessage());
            throw new ApiException(
                HttpStatus.BAD_GATEWAY,
                "Failed to deliver email via SMTP. Please verify SMTP configuration."
            );
        }
    }

    private Session createMailSession() {
        Properties props = new Properties();
        props.put("mail.smtp.host", smtpHost);
        props.put("mail.smtp.port", String.valueOf(smtpPort));
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.connectiontimeout", "8000");
        props.put("mail.smtp.timeout", "8000");
        props.put("mail.smtp.writetimeout", "8000");

        if (smtpPort == 465) {
            props.put("mail.smtp.ssl.enable", "true");
        } else if (startTls) {
            props.put("mail.smtp.starttls.enable", "true");
        }

        return Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUser, smtpPassword);
            }
        });
    }
}
