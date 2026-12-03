import { request } from './apiClient';

export const ESTADOS_ASISTENCIA_DIARIA = [
  { valor: 'PRESENTE', etiqueta: 'Presente' },
  { valor: 'FALTA', etiqueta: 'Falta' },
  { valor: 'JUSTIFICADO', etiqueta: 'Justificado' }
];

export const ESTADOS_ASISTENCIA = [
  { valor: 'PRESENTE', etiqueta: 'Presente' },
  { valor: 'FALTA', etiqueta: 'Falta' },
  { valor: 'JUSTIFICADO', etiqueta: 'Justificado' },
  { valor: 'TARDANZA', etiqueta: 'Tardanza' },
  { valor: 'AUSENTE', etiqueta: 'Ausente' }
];

export const asistenciaService = {
  obtenerPorDia(fecha) {
    return request(`/asistencias/dia/${encodeURIComponent(fecha)}`, {
      mensajeError: 'Error al obtener la asistencia del día.'
    });
  },

  guardarDiaria(payload) {
    return request('/asistencias/diaria', {
      method: 'POST',
      body: payload,
      mensajeError: 'Error al guardar la asistencia del día.'
    });
  },

  registrar(asistencia) {
    return request('/asistencias', {
      method: 'POST',
      body: asistencia,
      mensajeError: 'Error al registrar la asistencia.'
    });
  },

  actualizar(idAsistencia, asistencia) {
    return request(`/asistencias/${encodeURIComponent(idAsistencia)}`, {
      method: 'PUT',
      body: asistencia,
      mensajeError: 'Error al actualizar la asistencia.'
    });
  },

  obtenerHistorialVoluntario(idVoluntario, desde, hasta) {
    const query = new URLSearchParams();
    if (desde) query.set('desde', desde);
    if (hasta) query.set('hasta', hasta);

    const suffix = query.size ? `?${query.toString()}` : '';
    return request(`/asistencias/voluntario/${encodeURIComponent(idVoluntario)}/historial${suffix}`, {
      mensajeError: 'Error al obtener el historial de asistencia del voluntario.'
    });
  },

  consultarPorRango({ desde, hasta, idVoluntario } = {}) {
    const query = new URLSearchParams({ desde, hasta });
    if (idVoluntario) query.set('idVoluntario', idVoluntario);

    return request(`/asistencias?${query.toString()}`, {
      mensajeError: 'Error al consultar las asistencias.'
    });
  }
};