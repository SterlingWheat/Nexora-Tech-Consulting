import { request } from './apiClient';

export const configuracionService = {
  obtenerConfiguraciones() {
    return request('/configuracion', {
      mensajeError: 'Error al cargar los parámetros de configuración.'
    });
  },

  actualizarParametro(clave, valor) {
    return request(`/configuracion/${encodeURIComponent(clave)}`, {
      method: 'PUT',
      body: { valor },
      mensajeError: `Error al actualizar el parámetro "${clave}".`
    });
  }
};