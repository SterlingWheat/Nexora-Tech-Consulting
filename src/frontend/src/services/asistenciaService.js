import { request } from './apiClient';

export const ESTADOS_ASISTENCIA = [
  { valor: 'PRESENTE', etiqueta: 'Presente' },
  { valor: 'TARDANZA', etiqueta: 'Tardanza' },
  { valor: 'AUSENTE', etiqueta: 'Ausente' },
  { valor: 'JUSTIFICADO', etiqueta: 'Justificado' }
];

export const asistenciaService = {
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