import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'

const push = vi.fn()

vi.mock('vue-router', () => ({
  useRouter: () => ({ push }),
  useRoute: () => ({ query: {} }),
}))

vi.mock('../services/voluntarioService', () => ({
  voluntarioService: {
    buscarVoluntarios: vi.fn(),
    habilitarAcceso: vi.fn(),
  },
}))

vi.mock('../services/habilidadService', () => ({
  habilidadService: {
    obtenerHabilidades: vi.fn(),
  },
}))

import VoluntariosView from '../views/VoluntariosView.vue'
import { voluntarioService } from '../services/voluntarioService'
import { habilidadService } from '../services/habilidadService'

const VOLUNTARIOS_MOCK = [
  {
    idVoluntario: 1,
    idUsuario: 10,
    nombre: 'Ana',
    apellido: 'Quispe',
    documento: '1234567',
    email: 'ana@correo.com',
    telefono: '70012345',
    institucion: 'UCB',
    carrera: 'Ingeniería de Sistemas',
    tipoVinculacion: 'VOLUNTARIO',
    estado: 'ACTIVO',
    activo: true,
    fechaConclusion: null,
  },
  {
    idVoluntario: 2,
    idUsuario: null,
    nombre: 'Carlos',
    apellido: 'Perez',
    documento: '7654321',
    email: 'carlos@correo.com',
    telefono: '71111111',
    institucion: 'UMSA',
    carrera: 'Derecho',
    tipoVinculacion: 'PASANTE',
    estado: 'INACTIVO',
    activo: false,
    fechaConclusion: null,
  },
  {
    idVoluntario: 3,
    idUsuario: null,
    nombre: 'Luis',
    apellido: 'Mamani',
    documento: '9876543',
    email: 'luis@correo.com',
    telefono: '72222222',
    institucion: 'EMI',
    carrera: 'Industrial',
    tipoVinculacion: 'VOLUNTARIO',
    estado: 'FINALIZADO',
    activo: false,
    fechaConclusion: '2026-10-31',
  },
]

async function montar(lista = VOLUNTARIOS_MOCK) {
  habilidadService.obtenerHabilidades.mockResolvedValue([{ id: 1, nombre: 'Primeros Auxilios' }])
  voluntarioService.buscarVoluntarios.mockResolvedValue({
    content: lista,
    number: 0,
    totalPages: 1,
    totalElements: lista.length,
  })

  const wrapper = mount(VoluntariosView, {
    global: {
      stubs: {
        Paginacion: true,
        CambiarEstadoVoluntarioModal: true,
      },
    },
  })
  await flushPromises()
  return wrapper
}

describe('VoluntariosView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('muestra botones de Editar y Horarios solo para voluntarios activos y no muestra Ver Historial', async () => {
    const wrapper = await montar()
    const filas = wrapper.findAll('tbody tr')

    expect(filas).toHaveLength(3)

    // Fila 0: ACTIVO
    expect(filas[0].text()).toContain('Ana Quispe')
    expect(filas[0].text()).toContain('Editar')
    expect(filas[0].text()).toContain('Horarios')
    expect(filas[0].text()).not.toContain('Disponibilidad')
    expect(filas[0].text()).not.toContain('Ver Historial')
    expect(filas[0].text()).toContain('Cambiar Estado')

    // Fila 1: INACTIVO
    expect(filas[1].text()).toContain('Carlos Perez')
    expect(filas[1].text()).not.toContain('Horarios')
    expect(filas[1].text()).not.toContain('Ver Historial')
    expect(filas[1].text()).not.toContain('Habilitar acceso')
    expect(filas[1].text()).toContain('Cambiar Estado')

    // Fila 2: FINALIZADO
    expect(filas[2].text()).toContain('Luis Mamani')
    expect(filas[2].text()).not.toContain('Horarios')
    expect(filas[2].text()).not.toContain('Ver Historial')
    expect(filas[2].text()).toContain('Reactivar / Estado')
  })

  it('navega a la gestion de horarios del voluntario al hacer clic en Horarios', async () => {
    const wrapper = await montar()
    const botonHorarios = wrapper.find('.vols-boton-disp')

    await botonHorarios.trigger('click')

    expect(push).toHaveBeenCalledWith('/voluntarios/1/horarios')
  })

  it('filtra por dia de horario en el selector y consulta al servicio', async () => {
    const wrapper = await montar()
    const selectDia = wrapper.find('select[aria-label="Filtrar por día de horario"]')

    await selectDia.setValue('SABADO')
    await flushPromises()

    expect(voluntarioService.buscarVoluntarios).toHaveBeenLastCalledWith(
      expect.objectContaining({
        diaSemana: 'SABADO',
        page: 0,
      })
    )
  })
})