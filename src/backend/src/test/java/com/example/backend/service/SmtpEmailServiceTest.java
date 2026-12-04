package com.example.backend.service;

import com.example.backend.exception.SmtpEmailException;
import com.example.backend.model.ConfiguracionSistema;
import com.example.backend.repository.ConfiguracionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.net.SocketTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SmtpEmailServiceTest {

    private static final String SMTP_PASSWORD = "smtp-secret-for-test-only";
    private static final String BREVO_API_KEY = "xkeysib-secret-for-test-only";

    private ConfiguracionRepository configuracionRepository;
    private ObjectMapper objectMapper;
    private SmtpEmailService emailService;

    @BeforeEach
    void setUp() {
        configuracionRepository = mock(ConfiguracionRepository.class);
        objectMapper = new ObjectMapper();
        emailService = new SmtpEmailService(configuracionRepository, objectMapper, "", "");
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
        SmtpEmailException exception = assertThrows(
                SmtpEmailException.class,
                () -> emailService.sendEmail("destinatario@example.com", "Asunto", null, "Texto"));

        assertEquals(SmtpEmailException.Reason.CONFIGURATION, exception.getReason());
        assertFalse(exception.getMessage().contains(SMTP_PASSWORD));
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
            assertFalse(exception.getMessage().contains(SMTP_PASSWORD));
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
            assertFalse(exception.getMessage().contains(SMTP_PASSWORD));
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendsEmailThroughBrevoApiWhenApiKeyIsConfigured() throws Exception {
        HttpClient mockHttpClient = mock(HttpClient.class);
        HttpResponse<String> mockResponse = mock(HttpResponse.class);
        when(mockResponse.statusCode()).thenReturn(201);
        when(mockHttpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        HttpClient.Builder mockBuilder = mock(HttpClient.Builder.class);
        when(mockBuilder.connectTimeout(any())).thenReturn(mockBuilder);
        when(mockBuilder.build()).thenReturn(mockHttpClient);

        try (MockedStatic<HttpClient> mockedHttpClient = mockStatic(HttpClient.class)) {
            mockedHttpClient.when(HttpClient::newBuilder).thenReturn(mockBuilder);

            SmtpEmailService brevoService = new SmtpEmailService(
                    configuracionRepository,
                    objectMapper,
                    BREVO_API_KEY,
                    "no-reply@nexora-tech.com");

            brevoService.sendEmail(
                    "destinatario@example.com",
                    "Recordatorio",
                    "<p>Hola</p>",
                    "Hola");

            verify(mockHttpClient).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportsAuthenticationFailureFromBrevoApiWithoutExposingApiKey() throws Exception {
        HttpClient mockHttpClient = mock(HttpClient.class);
        HttpResponse<String> mockResponse = mock(HttpResponse.class);
        when(mockResponse.statusCode()).thenReturn(401);
        when(mockResponse.body()).thenReturn("Unauthorized key " + BREVO_API_KEY);
        when(mockHttpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        HttpClient.Builder mockBuilder = mock(HttpClient.Builder.class);
        when(mockBuilder.connectTimeout(any())).thenReturn(mockBuilder);
        when(mockBuilder.build()).thenReturn(mockHttpClient);

        try (MockedStatic<HttpClient> mockedHttpClient = mockStatic(HttpClient.class)) {
            mockedHttpClient.when(HttpClient::newBuilder).thenReturn(mockBuilder);

            SmtpEmailService brevoService = new SmtpEmailService(
                    configuracionRepository,
                    objectMapper,
                    BREVO_API_KEY,
                    "no-reply@nexora-tech.com");

            SmtpEmailException exception = assertThrows(
                    SmtpEmailException.class,
                    () -> brevoService.sendEmail("destinatario@example.com", "Recordatorio", null, "Hola"));

            assertEquals(SmtpEmailException.Reason.AUTHENTICATION, exception.getReason());
            assertFalse(exception.getMessage().contains(BREVO_API_KEY));
        }
    }
}