package com.example.backend.controller;

import com.example.backend.dto.LogEntryDTO;
import com.example.backend.service.LogOperativoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class LogOperativoControllerTest {

    private MockMvc mockMvc;

    @Mock
    private LogOperativoService logOperativoService;

    @InjectMocks
    private LogOperativoController logOperativoController;

    private LogEntryDTO logEntryDTO;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(logOperativoController)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        logEntryDTO = LogEntryDTO.builder()
                .timestamp("2026-11-29 10:00:00.000")
                .level("ERROR")
                .thread("http-nio-8080-exec-1")
                .logger("com.example.backend.TestClass")
                .message("NullPointerException")
                .build();
    }

    @Test
    void obtenerLogs_DebeRetornar200YPagina() throws Exception {
        Page<LogEntryDTO> page = new SimplePage<>(List.of(logEntryDTO));
        when(logOperativoService.obtenerLogs(any(), any(), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/logs")
                .param("nivel", "ERROR")
                .param("fecha", LocalDate.now().toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].level").value("ERROR"))
                .andExpect(jsonPath("$.content[0].message").value("NullPointerException"));
    }

    private record SimplePage<T>(List<T> content) implements Page<T> {
        @Override public int getTotalPages() { return 1; }
        @Override public long getTotalElements() { return content.size(); }
        @Override public <U> Page<U> map(Function<? super T, ? extends U> converter) {
            List<U> mapped = content.stream().<U>map(converter).toList();
            return new SimplePage<>(mapped);
        }
        @Override public int getNumber() { return 0; }
        @Override public int getSize() { return content.size(); }
        @Override public int getNumberOfElements() { return content.size(); }
        @Override public List<T> getContent() { return content; }
        @Override public boolean hasContent() { return !content.isEmpty(); }
        @Override public Sort getSort() { return Sort.unsorted(); }
        @Override public boolean isFirst() { return true; }
        @Override public boolean isLast() { return true; }
        @Override public boolean hasNext() { return false; }
        @Override public boolean hasPrevious() { return false; }
        @Override public Pageable nextPageable() { return Pageable.unpaged(); }
        @Override public Pageable previousPageable() { return Pageable.unpaged(); }
        @Override public Iterator<T> iterator() { return content.iterator(); }
    }
}