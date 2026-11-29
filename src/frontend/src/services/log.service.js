import { request } from './apiClient';

class LogService {
  /**
   * Obtiene los registros de logs operativos paginados y filtrados.
   * @param {Object} params - Parámetros de consulta (nivel, fecha, page, size)
   * @returns {Promise} - Promesa con la respuesta de la API
   */
  async getLogs(params = {}) {
    const query = new URLSearchParams();

    if (params.nivel) {
      query.append('nivel', params.nivel);
    }
    if (params.fecha) {
      query.append('fecha', params.fecha);
    }
    if (params.page !== undefined && params.page !== null) {
      query.append('page', params.page);
    }
    if (params.size !== undefined && params.size !== null) {
      query.append('size', params.size);
    }

    const queryString = query.toString();
    const endpoint = queryString ? `/logs?${queryString}` : '/logs';

    return request(endpoint, {
      method: 'GET',
    });
  }
}

export const logService = new LogService();
export default logService;