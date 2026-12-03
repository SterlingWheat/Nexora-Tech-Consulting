import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import DashboardView from '../views/DashboardView.vue'
import { dashboardService } from '../services/dashboardService'

const push = vi.fn()

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    ...actual,
    useRouter: () => ({ push })
  }
})

vi.mock('../services/dashboardService', () => ({
  dashboardService: {
    obtenerMetricas: vi.fn()
  }
}))

describe('DashboardView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    push.mockReset()
  })

  function montar(metricas = {
    voluntariosActivos: 12,
    voluntariosInactivos: 3,
    voluntariosFinalizados: 2,
    tareasAbiertas: 7,
    tareasPorEstado: [
      { estado: 'Pendiente', cantidad: 4 },
      { estado: 'Finalizada', cantidad: 10 }
    ],
    horariosActivos: 5,
    asignacionesPendientes: 9
  }) {
    dashboardService.obtenerMetricas.mockResolvedValue(metricas)
    return mount(DashboardView)
  }

  it('muestra los cuatro indicadores clave y el desglose de voluntarios activos, inactivos y finalizados', async () => {
    const wrapper = montar()
    await flushPromises()

    expect(wrapper.text()).toContain('12')
    expect(wrapper.text()).toContain('Voluntarios activos')
    expect(wrapper.text()).toContain('7')
    expect(wrapper.text()).toContain('Tareas abiertas')
    expect(wrapper.text()).toContain('5')
    expect(wrapper.text()).toContain('Horarios activos')
    expect(wrapper.text()).toContain('9')
    expect(wrapper.text()).toContain('Asignaciones pendientes')
    expect(wrapper.text()).toContain('Activos (12)')
    expect(wrapper.text()).toContain('Inactivos (3)')
    expect(wrapper.text()).toContain('Finalizados (2)')
    expect(wrapper.text()).toContain('Total: 17')
  })

  it('al hacer clic en "Voluntarios activos", navega a /voluntarios filtrado', async () => {
    const wrapper = montar()
    await flushPromises()

    await wrapper.findAll('.dash-kpi')[0].trigger('click')

    expect(push).toHaveBeenCalledWith({ path: '/voluntarios', query: { estado: 'activos' } })
  })

  it('al hacer clic en "Tareas abiertas", navega a /tareas filtrado', async () => {
    const wrapper = montar()
    await flushPromises()

    await wrapper.findAll('.dash-kpi')[1].trigger('click')

    expect(push).toHaveBeenCalledWith({ path: '/tareas', query: { vista: 'abiertas' } })
  })

  it('al hacer clic en "Horarios activos", navega al calendario de horarios', async () => {
    const wrapper = montar()
    await flushPromises()

    await wrapper.findAll('.dash-kpi')[2].trigger('click')

    expect(push).toHaveBeenCalledWith({ path: '/calendario-horarios', query: undefined })
  })

  it('al hacer clic en "Asignaciones pendientes", navega a /tareas', async () => {
    const wrapper = montar()
    await flushPromises()

    await wrapper.findAll('.dash-kpi')[3].trigger('click')

    expect(push).toHaveBeenCalledWith({ path: '/tareas', query: undefined })
  })

  it('muestra el desglose de tareas por estado para el gráfico', async () => {
    const wrapper = montar()
    await flushPromises()

    expect(wrapper.text()).toContain('Pendiente')
    expect(wrapper.text()).toContain('4')
    expect(wrapper.text()).toContain('Finalizada')
    expect(wrapper.text()).toContain('10')
  })

  it('muestra el error devuelto por el backend', async () => {
    dashboardService.obtenerMetricas.mockRejectedValue(new Error('Error al obtener las métricas del panel'))
    const wrapper = mount(DashboardView)
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toContain('Error al obtener las métricas del panel')
  })
})