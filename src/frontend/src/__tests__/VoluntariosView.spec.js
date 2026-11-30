import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import VoluntariosView from '../views/VoluntariosView.vue'
import { voluntarioService } from '../services/voluntarioService'
import { habilidadService } from '../services/habilidadService'

vi.mock('../services/voluntarioService', () => ({
  voluntarioService: {
    buscarVoluntarios: vi.fn(),
    habilitarAcceso: vi.fn(),
    cambiarEstado: vi.fn()
  }
}))

vi.mock('../services/habilidadService', () => ({
  habilidadService: {
    obtenerHabilidades: vi.fn()
  }
}))

const voluntariosMock = [
  {
    idVoluntario: 1,
    idUsuario: 10,
    nombre: 'Ana',
    apellido: 'Quispe',
    documento: '1234567',
    email: 'ana@correo.com',
    telefono: '70012345',
    institucion: 'Universidad Católica Boliviana',
    carrera: 'Ingeniería de Sistemas',
    fechaIngreso: '2026-03-01',
    fechaConclusion: null,
    tipoVinculacion: 'VOLUNTARIO',
    estado: 'ACTIVO',
    activo: true,
    copiaCarnetEntregada: true,
    actaCompromisoFirmada: true
  },
  {
    idVoluntario: 2,
    idUsuario: null,
    nombre: 'Luis',
    apellido: 'Mamani',
    documento: '7654321',
    email: 'luis@correo.com',
    telefono: '',
    institucion: 'UMSA',
    carrera: 'Trabajo Social',
    fechaIngreso: '2026-01-15',
    fechaConclusion: '2026-06-30',
    tipoVinculacion: 'PASANTE',
    estado: 'FINALIZADO',
    activo: false,
    copiaCarnetEntregada: true,
    actaCompromisoFirmada: false
  }
]

const crearRouter = async (rutaInicial = '/voluntarios') => {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/voluntarios', component: VoluntariosView },
      { path: '/voluntarios/nuevo', component: { template: '<div />' } },
      { path: '/voluntarios/editar/:id', component: { template: '<div />' } },
      { path: '/voluntarios/:id/disponibilidad', component: { template: '<div />' } }
    ]
  })
  await router.push(rutaInicial)
  await router.isReady()
  return router
}

const montarVista = async (rutaInicial = '/voluntarios', lista = voluntariosMock) => {
  voluntarioService.buscarVoluntarios.mockResolvedValue({
    content: lista,
    number: 0,
    totalPages: 1,
    totalElements: lista.length
  })
  const router = await crearRouter(rutaInicial)
  const wrapper = mount(VoluntariosView, {
    global: {
      plugins: [router],
      stubs: {
        HistorialVoluntarioModal: true
      }
    }
  })
  await flushPromises()
  return { wrapper, router }
}

describe('VoluntariosView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    habilidadService.obtenerHabilidades.mockResolvedValue([
      { id: 1, nombre: 'Primeros Auxilios' }
    ])
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('carga y muestra los voluntarios con sus nuevos datos institucionales y estados', async () => {
    const { wrapper } = await montarVista()

    expect(voluntarioService.buscarVoluntarios).toHaveBeenCalledWith(
      expect.objectContaining({
        page: 0,
        size: 10
      })
    )

    expect(wrapper.text()).toContain('Ana Quispe')
    expect(wrapper.text()).toContain('Universidad Católica Boliviana')
    expect(wrapper.text()).toContain('Ingeniería de Sistemas')
    expect(wrapper.text()).toContain('Activo')

    expect(wrapper.text()).toContain('Luis Mamani')
    expect(wrapper.text()).toContain('Pasante')
    expect(wrapper.text()).toContain('Finalizado')
    expect(wrapper.text()).toContain('Salida: 30/06/2026')
  })

  it('aplica el filtro inicial desde query param estado=activos', async () => {
    await montarVista('/voluntarios?estado=activos')

    expect(voluntarioService.buscarVoluntarios).toHaveBeenCalledWith(
      expect.objectContaining({
        estado: 'ACTIVO'
      })
    )
  })

  it('filtra por estado Finalizados al hacer clic en el botón de filtro correspondiente', async () => {
    const { wrapper } = await montarVista()

    const botonFinalizados = wrapper
      .findAll('.vols-filtro-boton')
      .find((b) => b.text() === 'Finalizados')

    await botonFinalizados.trigger('click')
    await flushPromises()

    expect(voluntarioService.buscarVoluntarios).toHaveBeenLastCalledWith(
      expect.objectContaining({
        estado: 'FINALIZADO',
        page: 0
      })
    )
  })

  it('abre el modal de cambio de estado y recarga la lista al confirmar', async () => {
    const { wrapper } = await montarVista()
    voluntarioService.cambiarEstado.mockResolvedValue({
      ...voluntariosMock[0],
      estado: 'FINALIZADO',
      fechaConclusion: '2026-11-30'
    })

    const botonEstado = wrapper.findAll('tbody tr')[0].find('.btn-desactivar')
    expect(botonEstado.text()).toContain('Cambiar Estado')

    await botonEstado.trigger('click')
    await flushPromises()

    expect(wrapper.find('#cambiar-estado-vol-titulo').exists()).toBe(true)

    await wrapper.find('#nuevoEstadoVoluntario').setValue('FINALIZADO')
    await wrapper.find('#fechaConclusionVoluntario').setValue('2026-11-30')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(voluntarioService.cambiarEstado).toHaveBeenCalledWith(1, {
      nuevoEstado: 'FINALIZADO',
      fechaConclusion: '2026-11-30'
    })
    expect(voluntarioService.buscarVoluntarios).toHaveBeenCalledTimes(2)
  })

  it('permite reactivar un voluntario finalizado desde el modal sin duplicar registro', async () => {
    const { wrapper } = await montarVista()
    voluntarioService.cambiarEstado.mockResolvedValue({
      ...voluntariosMock[1],
      estado: 'ACTIVO',
      fechaConclusion: null
    })

    const botonReactivar = wrapper.findAll('tbody tr')[1].find('.btn-activar')
    expect(botonReactivar.text()).toContain('Reactivar / Estado')

    await botonReactivar.trigger('click')
    await flushPromises()

    await wrapper.find('#nuevoEstadoVoluntario').setValue('ACTIVO')
    expect(wrapper.find('.modal-aviso-reactivacion').exists()).toBe(true)

    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(voluntarioService.cambiarEstado).toHaveBeenCalledWith(2, {
      nuevoEstado: 'ACTIVO',
      fechaConclusion: null
    })
    expect(voluntarioService.buscarVoluntarios).toHaveBeenCalledTimes(2)
  })

  it('muestra mensaje de error si falla la carga de voluntarios', async () => {
    voluntarioService.buscarVoluntarios.mockRejectedValue(new Error('Error de conexión con servidor'))
    const router = await crearRouter()
    const wrapper = mount(VoluntariosView, {
      global: {
        plugins: [router],
        stubs: { HistorialVoluntarioModal: true }
      }
    })
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toContain('Error de conexión con servidor')
  })
})