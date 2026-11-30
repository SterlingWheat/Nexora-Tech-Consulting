package com.example.backend.service;

import com.example.backend.exception.SmtpEmailException;
import com.example.backend.model.ConfiguracionSistema;
import com.example.backend.repository.ConfiguracionRepository;
//import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;

//import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SmtpEmailServiceTest {

    private static final String SMTP_PASSWORD = "smtp-secret-for-test-only";
    
    private ConfiguracionRepository configuracionRepository;
    private SmtpEmailService emailService;

    @BeforeEach
    void setUp() {
        configuracionRepository = mock(ConfiguracionRepository.class);
        emailService = new SmtpEmailService(configuracionRepository);
    }

    private void mockConfig(String key, String value) {
        ConfiguracionSistema config = new ConfiguracionSistema();
        config.setClave(key);
        config.setValor(value);
        when(configuracionRepository.findByClave(key)).thenReturn(Optional.of(config));
    }

    private void setupValidConfig() {
        mockConfig("smtp.host", "smtp.gmail.com");
        mockConfig("smtp.port", "465");
        mockConfig("smtp.secure", "true");
        mockConfig("smtp.username", "sender@example.com");
        mockConfig("smtp.password", SMTP_PASSWORD);
        mockConfig("smtp.from", "sender@example.com");
    }

    @Test
    void sendsPlainTextAndHtmlThroughConfiguredTransport() throws Exception {
        setupValidConfig();
        
        try (MockedConstruction<JavaMailSenderImpl> mocked = mockConstruction(JavaMailSenderImpl.class, (mock, context) -> {
            when(mock.getJavaMailProperties()).thenReturn(new Properties());
            when(mock.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        })) {
            emailService.sendEmail(
                    "destinatario@example.com",
                    "Asunto de prueba",
                    "<p>Contenido HTML</p>",
                    "Contenido de texto");

            JavaMailSenderImpl mailSender = mocked.constructed().get(0);
            verify(mailSender).send(any(MimeMessage.class));
        }
    }

    @Test
    void refusesToSendWhenRequiredConfigurationIsMissing() {
        // Al no cargar setupValidConfig(), el repositorio devuelve Optional.empty()
        SmtpEmailException exception = assertThrows(
                SmtpEmailException.class,
                () -> emailService.sendEmail("destinatario@example.com", "Asunto", null, "Texto"));

        assertEquals(SmtpEmailException.Reason.CONFIGURATION, exception.getReason());
        assertTrue(!exception.getMessage().contains(SMTP_PASSWORD));
    }

    @Test
    void rejectsInvalidRecipientBeforeSending() {
        setupValidConfig();
        assertThrows(
                IllegalArgumentException.class,
                () -> emailService.sendEmail("no-es-un-correo", "Asunto", null, "Texto"));
    }

    @Test
    void reportsAuthenticationFailureWithoutExposingProviderDetails() throws Exception {
        setupValidConfig();
        try (MockedConstruction<JavaMailSenderImpl> mocked = mockConstruction(JavaMailSenderImpl.class, (mock, context) -> {
            when(mock.getJavaMailProperties()).thenReturn(new Properties());
            when(mock.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
            doThrow(new MailAuthenticationException("provider echoed " + SMTP_PASSWORD))
                    .when(mock).send(any(MimeMessage.class));
        })) {
            SmtpEmailException exception = assertThrows(
                    SmtpEmailException.class,
                    () -> emailService.sendEmail("destinatario@example.com", "Asunto", null, "Texto"));

            assertEquals(SmtpEmailException.Reason.AUTHENTICATION, exception.getReason());
            assertTrue(!exception.getMessage().contains(SMTP_PASSWORD));
        }
    }

    @Test
    void reportsTimeoutWithoutExposingProviderDetails() throws Exception {
        setupValidConfig();
        try (MockedConstruction<JavaMailSenderImpl> mocked = mockConstruction(JavaMailSenderImpl.class, (mock, context) -> {
            when(mock.getJavaMailProperties()).thenReturn(new Properties());
            when(mock.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
            doThrow(new MailSendException("provider echoed " + SMTP_PASSWORD, new SocketTimeoutException()))
                    .when(mock).send(any(MimeMessage.class));
        })) {
            SmtpEmailException exception = assertThrows(
                    SmtpEmailException.class,
                    () -> emailService.sendEmail("destinatario@example.com", "Asunto", null, "Texto"));

            assertEquals(SmtpEmailException.Reason.TIMEOUT, exception.getReason());
            assertTrue(!exception.getMessage().contains(SMTP_PASSWORD));
        }
    }
}