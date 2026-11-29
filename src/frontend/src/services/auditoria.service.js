import { request } from './apiClient';

export const auditoriaService = {
  async obtenerAuditorias(params = {}) {
    const query = new URLSearchParams();

    if (params.usuario) {
      query.append('usuario', params.usuario);
    }
    if (params.fechaInicio) {
      query.append('fechaInicio', params.fechaInicio);
    }
    if (params.fechaFin) {
      query.append('fechaFin', params.fechaFin);
    }
    if (params.page !== undefined && params.page !== null) {
      query.append('page', params.page);
    }
    if (params.size !== undefined && params.size !== null) {
      query.append('size', params.size);
    }

    const queryString = query.toString();
    const endpoint = queryString ? `/auditoria?${queryString}` : '/auditoria';

    return request(endpoint, {
      method: 'GET',
    });
  },
};

export default auditoriaService;