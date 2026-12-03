import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '../stores/authStore'

vi.mock('../services/horarioService', async (importOriginal) => {
  const original = await importOriginal()
  return {
    ...original,
    horarioService: {
      obtenerCalendarioMensual: vi.fn(),
      crear: vi.fn(),
      actualizar: vi.fn(),
      cambiarEstado: vi.fn()
    }
  }
})

vi.mock('../services/voluntarioService', () => ({
  voluntarioService: { obtenerVoluntarios: vi.fn() }
}))

vi.mock('../services/habilidadService', () => ({
  habilidadService: { obtenerHabilidades: vi.fn() }
}))

import CalendarioHorariosView from '../views/CalendarioHorariosView.vue'
import { horarioService } from '../services/horarioService'
import { voluntarioService } from '../services/voluntarioService'
import { habilidadService } from '../services/habilidadService'

const VOLUNTARIOS = [
  { idVoluntario: 1, nombre: 'Ana', apellido: 'Quispe', estado: 'ACTIVO', activo: true },
  { idVoluntario: 2, nombre: 'Carlos', apellido: 'Perez', estado: 'INACTIVO', activo: false },
  { idVoluntario: 3, nombre: 'Luis', apellido: 'Mamani', estado: 'FINALIZADO', activo: false }
]

const HABILIDADES = [{ id: 5, nombre: 'Logística' }]

async function montar(rol = 'ADMINISTRADOR', ocurrencias = [], diasConAsistenciaFinalizada = []) {
  const pinia = createPinia()
  setActivePinia(pinia)
  const authStore = useAuthStore(pinia)
  authStore.token = 'jwt-test'
  authStore.rol = rol

  voluntarioService.obtenerVoluntarios.mockResolvedValue(VOLUNTARIOS)
  habilidadService.obtenerHabilidades.mockResolvedValue(HABILIDADES)
  horarioService.obtenerCalendarioMensual.mockResolvedValue({
    desde: '2026-11-01',
    hasta: '2026-11-30',
    ocurrencias,
    diasConAsistenciaFinalizada
  })

  const wrapper = mount(CalendarioHorariosView, {
    global: {
      plugins: [pinia],
      stubs: {
        HorarioFormModal: true,
        AsistenciaDiariaModal: true
      }
    }
  })
  await flushPromises()
  return wrapper
}

describe('CalendarioHorariosView', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date(2026, 10, 28)) // Sábado 28 de noviembre de 2026
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.clearAllMocks()
  })

  it('carga el calendario mensual y filtra en el selector solo voluntarios activos', async () => {
    const wrapper = await montar('ADMINISTRADOR', [
      {
        idHorario: 10,
        idVoluntario: 1,
        nombreVoluntario: 'Ana',
        apellidoVoluntario: 'Quispe',
        fecha: '2026-11-28',
        diaSemana: 'SABADO',
        horaInicio: '09:30:00',
        horaFin: '12:00:00',
        observaciones: 'Recepción',
        historico: false
      }
    ])

    expect(horarioService.obtenerCalendarioMensual).toHaveBeenCalledWith(
      expect.objectContaining({ anio: 2026, mes: 11 })
    )
    expect(wrapper.text()).toContain('Ana Quispe')
    expect(wrapper.text()).toContain('09:30')
    expect(wrapper.text()).toContain('12:00')

    const opcionesVoluntario = wrapper.findAll('select')[0].findAll('option').map((o) => o.text())
    expect(opcionesVoluntario).toContain('Ana Quispe')
    expect(opcionesVoluntario).not.toContain('Carlos Perez')
    expect(opcionesVoluntario).not.toContain('Luis Mamani')
  })

  it('no muestra boton + en domingos y marca visualmente dias con asistencia finalizada', async () => {
    // 2026-11-01 es domingo; 2026-11-07 es sábado
    const wrapper = await montar('ADMINISTRADOR', [], ['2026-11-07'])

    const dias = wrapper.findAll('.calh-grilla > .calh-dia:not(.calh-dia-vacio)')
    const primerDia = dias[0] // 2026-11-01 (domingo)
    const septimoDia = dias[6] // 2026-11-07 (sábado)

    expect(primerDia.find('.calh-btn-mini').exists()).toBe(false)
    expect(septimoDia.find('.calh-btn-mini').exists()).toBe(true)
    expect(septimoDia.classes()).toContain('calh-dia-asistencia-finalizada')
    expect(septimoDia.find('.calh-badge-asistencia-dia').exists()).toBe(true)
    expect(primerDia.classes()).not.toContain('calh-dia-asistencia-finalizada')
  })

  it('muestra solo voluntario y horario en las tarjetas sin botones de editar ni asistencia', async () => {
    const wrapper = await montar('ADMINISTRADOR', [
      {
        idHorario: 10,
        idVoluntario: 1,
        nombreVoluntario: 'Ana',
        apellidoVoluntario: 'Quispe',
        fecha: '2026-11-28',
        diaSemana: 'SABADO',
        horaInicio: '09:30:00',
        horaFin: '12:00:00',
        historico: false
      },
      {
        idHorario: 12,
        idVoluntario: 3,
        nombreVoluntario: 'Luis',
        apellidoVoluntario: 'Mamani',
        fecha: '2026-11-28',
        diaSemana: 'SABADO',
        horaInicio: '14:00:00',
        horaFin: '16:00:00',
        historico: true
      }
    ])

    const tarjetas = wrapper.findAll('.calh-tarjeta-horario')
    expect(tarjetas).toHaveLength(2)
    expect(tarjetas[0].text()).toContain('Ana Quispe')
    expect(tarjetas[0].text()).toContain('09:30')
    expect(tarjetas[0].text()).toContain('12:00')
    expect(tarjetas[0].findAll('button')).toHaveLength(0)

    expect(tarjetas[1].classes()).toContain('calh-tarjeta-historica')
    expect(tarjetas[1].text()).toContain('Luis Mamani')
    expect(tarjetas[1].text()).toContain('14:00')
    expect(tarjetas[1].text()).toContain('16:00')
    expect(tarjetas[1].text()).toContain('Anterior')
    expect(tarjetas[1].findAll('button')).toHaveLength(0)
  })

  it('abre el modal de asistencia diaria al pulsar Tomar asistencia de hoy para administrador', async () => {
    const wrapper = await montar('ADMINISTRADOR', [])
    const btnHoy = wrapper.find('.calh-boton-asistencia-hoy')
    expect(btnHoy.exists()).toBe(true)

    await btnHoy.trigger('click')
    expect(wrapper.findComponent({ name: 'AsistenciaDiariaModal' }).props('visible')).toBe(true)
    expect(wrapper.findComponent({ name: 'AsistenciaDiariaModal' }).props('fecha')).toBe('2026-11-28')
  })

  it('navega al mes siguiente y vuelve a consultar el calendario', async () => {
    const wrapper = await montar('ADMINISTRADOR', [])

    await wrapper.find('[aria-label="Mes siguiente"]').trigger('click')
    await flushPromises()

    expect(horarioService.obtenerCalendarioMensual).toHaveBeenLastCalledWith(
      expect.objectContaining({ anio: 2026, mes: 12 })
    )
  })

  it('muestra boton de tomar asistencia de hoy solo a administrador y registrar horario a roles permitidos sin botones en tarjetas', async () => {
    const ocurr = [
      {
        idHorario: 10,
        idVoluntario: 1,
        nombreVoluntario: 'Ana',
        apellidoVoluntario: 'Quispe',
        fecha: '2026-11-28',
        diaSemana: 'SABADO',
        horaInicio: '09:30:00',
        horaFin: '12:00:00',
        historico: false
      }
    ]

    const adminWrapper = await montar('ADMINISTRADOR', ocurr)
    expect(adminWrapper.find('.calh-boton-asistencia-hoy').exists()).toBe(true)
    expect(adminWrapper.find('.calh-boton-primario').exists()).toBe(true)
    expect(adminWrapper.find('.calh-tarjeta-horario button').exists()).toBe(false)

    const gestorWrapper = await montar('GESTOR_TAREAS', ocurr)
    expect(gestorWrapper.find('.calh-boton-primario').exists()).toBe(true)
    expect(gestorWrapper.find('.calh-boton-asistencia-hoy').exists()).toBe(false)
    expect(gestorWrapper.find('.calh-tarjeta-horario button').exists()).toBe(false)
  })

  it('muestra el mensaje de error si falla la carga del calendario', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const authStore = useAuthStore(pinia)
    authStore.token = 'jwt-test'
    authStore.rol = 'ADMINISTRADOR'

    voluntarioService.obtenerVoluntarios.mockResolvedValue([])
    habilidadService.obtenerHabilidades.mockResolvedValue([])
    horarioService.obtenerCalendarioMensual.mockRejectedValue(new Error('Error al obtener el calendario mensual'))

    const wrapper = mount(CalendarioHorariosView, {
      global: {
        plugins: [pinia],
        stubs: {
          HorarioFormModal: true,
          AsistenciaDiariaModal: true
        }
      }
    })
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toContain('Error al obtener el calendario mensual')
  })
})