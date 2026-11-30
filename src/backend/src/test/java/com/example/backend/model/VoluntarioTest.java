package com.example.backend.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class VoluntarioTest {

    @Test
    void preUpdate_registraFechaDeModificacion() {
        Voluntario v = new Voluntario();
        assertNull(v.getFechaModificacion());

        v.onUpdate();

        assertNotNull(v.getFechaModificacion());
    }

    @Test
    void prePersist_inicializaEstadoFechaIngresoTipoVinculacionYDocumentacion() {
        Voluntario v = new Voluntario();
        v.setEstado(null);
        v.setFechaIngreso(null);
        v.setTipoVinculacion(null);
        v.setCopiaCarnetEntregada(null);
        v.setActaCompromisoFirmada(null);

        v.onCreate();

        assertEquals(Voluntario.ESTADO_ACTIVO, v.getEstado());
        assertTrue(v.getActivo());
        assertEquals(LocalDate.now(), v.getFechaIngreso());
        assertEquals(Voluntario.VINCULACION_VOLUNTARIO, v.getTipoVinculacion());
        assertFalse(v.getCopiaCarnetEntregada());
        assertFalse(v.getActaCompromisoFirmada());
        assertNull(v.getFechaConclusion());
        assertNotNull(v.getFechaCreacion());
    }
}