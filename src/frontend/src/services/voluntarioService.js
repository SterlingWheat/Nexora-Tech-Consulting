import { request } from './apiClient';

export const voluntarioService = {
  obtenerVoluntarios() {
    return request('/voluntarios', { mensajeError: 'Error al obtener los voluntarios' });
  },

  obtenerVoluntario(id) {
    return request(`/voluntarios/${id}/detalle`, { mensajeError: 'Error al obtener el voluntario' });
  },

  registrarVoluntario(voluntario) {
    const payload = { ...voluntario };
    delete payload.fechaConclusion;
    delete payload.fecha_conclusion;
    return request('/voluntarios', {
      method: 'POST',
      body: payload,
      mensajeError: 'Error al registrar el voluntario'
    });
  },

  actualizarVoluntario(id, voluntario) {
    return request(`/voluntarios/${id}`, {
      method: 'PUT',
      body: voluntario,
      mensajeError: 'Error al actualizar el voluntario'
    });
  },

  habilitarAcceso(idVoluntario, password) {
    return request(`/voluntarios/${idVoluntario}/habilitar-acceso`, {
      method: 'POST',
      body: { password },
      mensajeError: 'Error al habilitar la cuenta de acceso.'
    });
  },

  cambiarEstado(id, { nuevoEstado, fechaConclusion = null } = {}) {
    return request(`/voluntarios/${id}/estado`, {
      method: 'PATCH',
      body: {
        nuevoEstado,
        fechaConclusion: nuevoEstado === 'FINALIZADO' ? fechaConclusion : null
      },
      mensajeError: 'Error al cambiar el estado del voluntario'
    });
  },

  buscarVoluntarios({ texto, estado, activo, diaSemana, habilidadId, page = 0, size = 10 } = {}) {
    const query = new URLSearchParams({ page, size });
    if (texto) query.set('texto', texto);

    const estadoEfectivo = estado || (activo === true ? 'ACTIVO' : activo === false ? 'INACTIVO' : null);
    if (estadoEfectivo) query.set('estado', String(estadoEfectivo).toUpperCase());
    if (diaSemana) query.set('diaSemana', diaSemana);
    if (habilidadId) query.set('habilidadId', habilidadId);

    return request(`/voluntarios/filtrar?${query.toString()}`, {
      mensajeError: 'Error al buscar voluntarios'
    });
  },

  obtenerHistorial(idVoluntario, fechaDesde, fechaHasta) {
    const query = new URLSearchParams();
    if (fechaDesde) query.set('desde', fechaDesde);
    if (fechaHasta) query.set('hasta', fechaHasta);

    const queryString = query.toString();
    const url = queryString
      ? `/voluntarios/${idVoluntario}/historial?${queryString}`
      : `/voluntarios/${idVoluntario}/historial`;

    return request(url, {
      mensajeError: 'Error al cargar el historial del voluntario.'
    });
  }
};