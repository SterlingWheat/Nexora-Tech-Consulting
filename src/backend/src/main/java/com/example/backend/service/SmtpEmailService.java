package com.example.backend.service;

import com.example.backend.exception.SmtpEmailException;
import com.example.backend.repository.ConfiguracionRepository;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

@Service
public class SmtpEmailService {

    private static final Logger logger = LoggerFactory.getLogger(SmtpEmailService.class);

    private final ConfiguracionRepository configuracionRepository;

    public SmtpEmailService(ConfiguracionRepository configuracionRepository) {
        this.configuracionRepository = configuracionRepository;
    }

    private String getConfigValue(String key, String defaultValue) {
        return configuracionRepository.findByClave(key)
                .map(c -> c.getValor())
                .orElse(defaultValue);
    }

    /**
     * HU2: Reconstrucción dinámica del MailSender para soportar recarga en caliente
     * desde la base de datos sin necesidad de reiniciar el servidor.
     */
    private JavaMailSenderImpl buildMailSender() {
        String host = getConfigValue("smtp.host", "");
        String portStr = getConfigValue("smtp.port", "465");
        String username = getConfigValue("smtp.username", "");
        String password = getConfigValue("smtp.password", "");
        boolean secure = Boolean.parseBoolean(getConfigValue("smtp.secure", "true"));

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host);
        try {
            mailSender.setPort(Integer.parseInt(portStr));
        } catch (NumberFormatException e) {
            mailSender.setPort(465);
        }
        mailSender.setUsername(username);
        mailSender.setPassword(password);
        mailSender.setDefaultEncoding(StandardCharsets.UTF_8.name());

        Properties mailProperties = mailSender.getJavaMailProperties();
        mailProperties.put("mail.smtp.auth", "true");
        mailProperties.put("mail.smtp.ssl.enable", Boolean.toString(secure));
        mailProperties.put("mail.smtp.starttls.enable", Boolean.toString(!secure));
        mailProperties.put("mail.smtp.starttls.required", Boolean.toString(!secure));
        mailProperties.put("mail.smtp.connectiontimeout", "10000");
        mailProperties.put("mail.smtp.timeout", "10000");
        mailProperties.put("mail.smtp.writetimeout", "10000");

        return mailSender;
    }

    private boolean isConfigured() {
        String host = getConfigValue("smtp.host", "");
        String username = getConfigValue("smtp.username", "");
        String password = getConfigValue("smtp.password", "");
        String from = getConfigValue("smtp.from", "");
        
        return !host.isBlank() && !username.isBlank() && !password.isBlank() && !from.isBlank();
    }

    public void sendEmail(String recipient, String subject, String html, String text) {
        if (!isConfigured()) {
            logger.warn("SMTP delivery unavailable: configuration is incomplete in the database");
            throw new SmtpEmailException(SmtpEmailException.Reason.CONFIGURATION);
        }

        validateAddress(recipient);
        if (subject == null || subject.isBlank() || (isBlank(html) && isBlank(text))) {
            throw new IllegalArgumentException("El asunto y al menos un cuerpo del correo son obligatorios.");
        }

        JavaMailSenderImpl mailSender = buildMailSender();
        String from = getConfigValue("smtp.from", "no-reply@nexora-tech.com");

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    true,
                    StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject(subject);
            
            if (!isBlank(html) && !isBlank(text)) {
                helper.setText(text, html);
            } else if (!isBlank(html)) {
                helper.setText(html, true);
            } else {
                helper.setText(text, false);
            }
            
            mailSender.send(message);
            
        } catch (MailException exception) {
            SmtpEmailException.Reason reason = classify(exception);
            logger.warn("SMTP delivery failed: {}", reason);
            throw new SmtpEmailException(reason);
        } catch (MessagingException exception) {
            logger.warn("SMTP message could not be prepared");
            throw new SmtpEmailException(SmtpEmailException.Reason.DELIVERY);
        }
    }

    private void validateAddress(String recipient) {
        try {
            InternetAddress address = new InternetAddress(recipient, true);
            address.validate();
        } catch (AddressException | NullPointerException exception) {
            throw new IllegalArgumentException("El destinatario debe ser un correo válido.");
        }
    }

    private SmtpEmailException.Reason classify(MailException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof MailAuthenticationException
                    || cause instanceof AuthenticationFailedException) {
                return SmtpEmailException.Reason.AUTHENTICATION;
            }
            if (cause instanceof SocketTimeoutException) {
                return SmtpEmailException.Reason.TIMEOUT;
            }
            if (cause instanceof ConnectException) {
                return SmtpEmailException.Reason.CONNECTION;
            }
            cause = cause.getCause();
        }
        return SmtpEmailException.Reason.DELIVERY;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}