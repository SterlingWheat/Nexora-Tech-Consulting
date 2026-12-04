package com.example.backend.service;

import com.example.backend.exception.SmtpEmailException;
import com.example.backend.repository.ConfiguracionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

@Service
public class SmtpEmailService {

    private static final Logger logger = LoggerFactory.getLogger(SmtpEmailService.class);
    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    private final ConfiguracionRepository configuracionRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String defaultBrevoApiKey;
    private final String defaultFrom;

    public SmtpEmailService(
            ConfiguracionRepository configuracionRepository,
            ObjectMapper objectMapper,
            @Value("${app.brevo.api-key:}") String defaultBrevoApiKey,
            @Value("${app.smtp.from:}") String defaultFrom) {
        this.configuracionRepository = configuracionRepository;
        this.objectMapper = objectMapper;
        this.defaultBrevoApiKey = defaultBrevoApiKey;
        this.defaultFrom = defaultFrom;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    private String getConfigValue(String key, String defaultValue) {
        return configuracionRepository.findByClave(key)
                .map(c -> c.getValor())
                .filter(v -> v != null && !v.isBlank())
                .orElse(defaultValue);
    }

    private String resolveBrevoApiKey() {
        String fromDb = getConfigValue("brevo.api.key", "");
        if (!isBlank(fromDb)) {
            return fromDb.trim();
        }
        return defaultBrevoApiKey != null ? defaultBrevoApiKey.trim() : "";
    }

    private String resolveSenderEmail() {
        String fromDb = getConfigValue("smtp.from", "");
        if (!isBlank(fromDb)) {
            return fromDb.trim();
        }
        return defaultFrom != null ? defaultFrom.trim() : "";
    }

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

    private boolean isSmtpConfigured() {
        String host = getConfigValue("smtp.host", "");
        String username = getConfigValue("smtp.username", "");
        String password = getConfigValue("smtp.password", "");
        String from = resolveSenderEmail();

        return !host.isBlank() && !username.isBlank() && !password.isBlank() && !from.isBlank();
    }

    public void sendEmail(String recipient, String subject, String html, String text) {
        validateAddress(recipient);
        if (subject == null || subject.isBlank() || (isBlank(html) && isBlank(text))) {
            throw new IllegalArgumentException("El asunto y al menos un cuerpo del correo son obligatorios.");
        }

        String apiKey = resolveBrevoApiKey();
        String from = resolveSenderEmail();

        if (!isBlank(apiKey)) {
            if (isBlank(from)) {
                logger.warn("Brevo API delivery unavailable: sender address is missing");
                throw new SmtpEmailException(SmtpEmailException.Reason.CONFIGURATION);
            }
            sendViaBrevoApi(apiKey, from, recipient, subject, html, text);
            return;
        }

        if (!isSmtpConfigured()) {
            logger.warn("SMTP delivery unavailable: configuration is incomplete in the database");
            throw new SmtpEmailException(SmtpEmailException.Reason.CONFIGURATION);
        }

        JavaMailSenderImpl mailSender = buildMailSender();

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

    private void sendViaBrevoApi(
            String apiKey,
            String from,
            String recipient,
            String subject,
            String html,
            String text) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sender", Map.of("email", from));
            payload.put("to", List.of(Map.of("email", recipient.trim())));
            payload.put("subject", subject);

            if (!isBlank(html)) {
                payload.put("htmlContent", html);
            }
            if (!isBlank(text)) {
                payload.put("textContent", text);
            }

            String jsonBody = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BREVO_API_URL))
                    .timeout(Duration.ofSeconds(15))
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                return;
            }

            logger.warn("Brevo API delivery failed with HTTP status {}: {}", status, response.body());
            if (status == 401 || status == 403) {
                throw new SmtpEmailException(SmtpEmailException.Reason.AUTHENTICATION);
            }
            throw new SmtpEmailException(SmtpEmailException.Reason.DELIVERY);

        } catch (SmtpEmailException e) {
            throw e;
        } catch (java.net.http.HttpTimeoutException e) {
            logger.warn("Brevo API delivery timed out");
            throw new SmtpEmailException(SmtpEmailException.Reason.TIMEOUT);
        } catch (ConnectException e) {
            logger.warn("Brevo API connection failed");
            throw new SmtpEmailException(SmtpEmailException.Reason.CONNECTION);
        } catch (IOException e) {
            logger.warn("Brevo API I/O error: {}", e.getMessage());
            throw new SmtpEmailException(SmtpEmailException.Reason.DELIVERY);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.warn("Brevo API delivery interrupted");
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