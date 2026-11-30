import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import PerfilView from '../views/PerfilView.vue'

const { obtenerMiPerfil, obtenerPerfil } = vi.hoisted(() => ({
  obtenerMiPerfil: vi.fn(),
  obtenerPerfil: vi.fn()
}))

vi.mock('../services/perfilService', () => ({
  perfilService: {
    obtenerMiPerfil,
    obtenerPerfil
  }
}))

describe('PerfilView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders the volunteer profile without exposing a password', async () => {
    obtenerMiPerfil.mockResolvedValue({
      idUsuario: 7,
      nombre: 'Ana Voluntaria',
      email: 'ana@example.com',
      rol: 'VOLUNTARIO',
      activo: true,
      estado: 'ACTIVO',
      fechaCreacion: '2026-01-15T10:00:00',
      password: 'must-not-render'
    })

    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/perfil', component: PerfilView }]
    })
    await router.push('/perfil')
    await router.isReady()

    const wrapper = mount(PerfilView, {
      global: { plugins: [createPinia(), router] }
    })
    await flushPromises()

    expect(obtenerMiPerfil).toHaveBeenCalledOnce()
    expect(wrapper.text()).toContain('Ana Voluntaria')
    expect(wrapper.text()).toContain('ana@example.com')
    expect(wrapper.text()).toContain('Activo')
    expect(wrapper.text()).not.toContain('must-not-render')
  })

  it('renders institutional fields, dates and documentation checkboxes when present', async () => {
    obtenerPerfil.mockResolvedValue({
      idUsuario: 12,
      nombre: 'Carlos Mendoza',
      documento: '8899776',
      email: 'carlos@example.com',
      telefono: '76543210',
      institucion: 'Universidad Católica Boliviana',
      carrera: 'Ingeniería de Sistemas',
      tipoVinculacion: 'PASANTE',
      fechaIngreso: '2026-02-01',
      fechaConclusion: '2026-07-15',
      copiaCarnetEntregada: true,
      actaCompromisoFirmada: false,
      estado: 'FINALIZADO',
      fechaCreacion: '2026-02-01T08:30:00'
    })

    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/usuarios/:id/perfil', component: PerfilView }]
    })
    await router.push('/usuarios/12/perfil')
    await router.isReady()

    const wrapper = mount(PerfilView, {
      global: { plugins: [createPinia(), router] }
    })
    await flushPromises()

    expect(obtenerPerfil).toHaveBeenCalledWith('12')
    expect(wrapper.text()).toContain('8899776')
    expect(wrapper.text()).toContain('Universidad Católica Boliviana')
    expect(wrapper.text()).toContain('Ingeniería de Sistemas')
    expect(wrapper.text()).toContain('Pasante')
    expect(wrapper.text()).toContain('Entregada')
    expect(wrapper.text()).toContain('Pendiente de firma')
    expect(wrapper.text()).toContain('Finalizado')
  })
})