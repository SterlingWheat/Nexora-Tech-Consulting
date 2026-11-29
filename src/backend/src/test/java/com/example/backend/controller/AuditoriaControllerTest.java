package com.example.backend.controller;

import com.example.backend.dto.AuditoriaResponseDTO;
import com.example.backend.service.AuditoriaService;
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

import java.time.ZonedDateTime;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuditoriaControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private AuditoriaController auditoriaController;

    private AuditoriaResponseDTO auditoriaDTO;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(auditoriaController)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        auditoriaDTO = AuditoriaResponseDTO.builder()
                .id(1L)
                .usuario("admin@test.com")
                .accion("EXITO: update")
                .ip("192.168.1.1")
                .detalle("Actualización de configuración")
                .fechaHora(ZonedDateTime.now())
                .build();
    }

    @Test
    void obtenerAuditorias_DebeRetornar200YPagina() throws Exception {
        Page<AuditoriaResponseDTO> page = new SimplePage<>(List.of(auditoriaDTO));
        when(auditoriaService.obtenerAuditorias(any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/auditoria")
                .param("usuario", "admin")
                .param("page", "0")
                .param("size", "10")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].usuario").value("admin@test.com"))
                .andExpect(jsonPath("$.content[0].accion").value("EXITO: update"));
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