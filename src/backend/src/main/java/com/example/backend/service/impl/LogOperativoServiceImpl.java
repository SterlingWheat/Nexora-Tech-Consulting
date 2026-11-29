package com.example.backend.service.impl;

import com.example.backend.dto.LogEntryDTO;
import com.example.backend.service.LogOperativoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class LogOperativoServiceImpl implements LogOperativoService {

    @Value("${LOGS_DIR:./logs}")
    private String logsDir;

    // Patrón que coincide con la configuración de logback-spring.xml: %d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n
    private static final Pattern LOG_PATTERN = Pattern.compile("^(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3}) \\[(.*?)\\] (\\S+)\\s+(.*?) - (.*)$");

    @Override
    public Page<LogEntryDTO> obtenerLogs(String nivel, LocalDate fecha, Pageable pageable) {
        List<LogEntryDTO> allLogs = new ArrayList<>();
        Path logFilePath = determineLogFilePath(fecha);

        if (!Files.exists(logFilePath)) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        try (Stream<String> lines = Files.lines(logFilePath)) {
            allLogs = lines.map(this::parseLogLine)
                    .filter(dto -> dto != null) // Ignora líneas que no hagan match (e.g. stacktraces multilínea sin parseo avanzado)
                    .filter(dto -> nivel == null || nivel.isBlank() || dto.getLevel().equalsIgnoreCase(nivel))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.error("Error al leer el archivo de logs operativos: {}", e.getMessage());
            throw new RuntimeException("No se pudieron procesar los logs del sistema.");
        }

        // Aplicar paginación en memoria
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), allLogs.size());

        List<LogEntryDTO> paginatedList = new ArrayList<>();
        if (start <= allLogs.size()) {
            paginatedList = allLogs.subList(start, end);
        }

        return new PageImpl<>(paginatedList, pageable, allLogs.size());
    }

    private Path determineLogFilePath(LocalDate fecha) {
        if (fecha == null || fecha.equals(LocalDate.now())) {
            return Paths.get(logsDir, "spring-boot-logger.log");
        } else {
            String dateStr = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE);
            // Dependiendo del patrón de rotación, asume la lectura del archivo .0 (o iteraría si hubieran múltiples ficheros por día)
            return Paths.get(logsDir, "archived", "spring-boot-logger-" + dateStr + ".0.log");
        }
    }

    private LogEntryDTO parseLogLine(String line) {
        Matcher matcher = LOG_PATTERN.matcher(line);
        if (matcher.find()) {
            return LogEntryDTO.builder()
                    .timestamp(matcher.group(1))
                    .thread(matcher.group(2))
                    .level(matcher.group(3))
                    .logger(matcher.group(4))
                    .message(matcher.group(5))
                    .build();
        }
        return null;
    }
}