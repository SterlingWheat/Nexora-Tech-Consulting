import { request } from './apiClient';

export const DIAS_SEMANA = [
  { valor: 'LUNES', etiqueta: 'Lunes' },
  { valor: 'MARTES', etiqueta: 'Martes' },
  { valor: 'MIERCOLES', etiqueta: 'Miércoles' },
  { valor: 'JUEVES', etiqueta: 'Jueves' },
  { valor: 'VIERNES', etiqueta: 'Viernes' },
  { valor: 'SABADO', etiqueta: 'Sábado' },
  { valor: 'DOMINGO', etiqueta: 'Domingo' }
];

export const DIAS_HABILITADOS = DIAS_SEMANA.filter((d) => d.valor !== 'DOMINGO');

export const horarioService = {
  obtenerCalendarioMensual({ anio, mes, idVoluntario, habilidadId } = {}) {
    const query = new URLSearchParams({ anio, mes });
    if (idVoluntario) query.set('idVoluntario', idVoluntario);
    if (habilidadId) query.set('habilidadId', habilidadId);

    return request(`/horarios/calendario/mensual?${query.toString()}`, {
      mensajeError: 'Error al obtener el calendario mensual de horarios.'
    });
  },

  obtenerCalendarioPorRango({ desde, hasta, idVoluntario, habilidadId } = {}) {
    const query = new URLSearchParams({ desde, hasta });
    if (idVoluntario) query.set('idVoluntario', idVoluntario);
    if (habilidadId) query.set('habilidadId', habilidadId);

    return request(`/horarios/calendario?${query.toString()}`, {
      mensajeError: 'Error al obtener el calendario de horarios.'
    });
  },

  listarPorVoluntario(idVoluntario) {
    return request(`/horarios/voluntario/${encodeURIComponent(idVoluntario)}`, {
      mensajeError: 'Error al obtener los horarios del voluntario.'
    });
  },

  crear(horario) {
    return request('/horarios', {
      method: 'POST',
      body: horario,
      mensajeError: 'Error al registrar el horario del voluntario.'
    });
  },

  actualizar(idHorario, horario) {
    return request(`/horarios/${encodeURIComponent(idHorario)}`, {
      method: 'PUT',
      body: horario,
      mensajeError: 'Error al actualizar el horario del voluntario.'
    });
  },

  cambiarEstado(idHorario, activo) {
    const query = new URLSearchParams({ activo: Boolean(activo) });
    return request(`/horarios/${encodeURIComponent(idHorario)}/estado?${query.toString()}`, {
      method: 'PATCH',
      mensajeError: 'Error al cambiar el estado del horario.'
    });
  }
};