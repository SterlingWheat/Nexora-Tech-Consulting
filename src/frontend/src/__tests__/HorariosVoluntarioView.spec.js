import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '../stores/authStore'

const push = vi.fn()

vi.mock('vue-router', () => ({
  useRouter: () => ({ push }),
  useRoute: () => ({ params: { id: '1' } })
}))

vi.mock('../services/voluntarioService', () => ({
  voluntarioService: { obtenerVoluntario: vi.fn() }
}))

vi.mock('../services/horarioService', async (importOriginal) => {
  const original = await importOriginal()
  return {
    ...original,
    horarioService: {
      listarPorVoluntario: vi.fn(),
      cambiarEstado: vi.fn()
    }
  }
})

vi.mock('../services/asistenciaService', async (importOriginal) => {
  const original = await importOriginal()
  return {
    ...original,
    asistenciaService: {
      obtenerHistorialVoluntario: vi.fn()
    }
  }
})

import HorariosVoluntarioView from '../views/HorariosVoluntarioView.vue'
import { voluntarioService } from '../services/voluntarioService'
import { horarioService } from '../services/horarioService'
import { asistenciaService } from '../services/asistenciaService'

async function montar(voluntario, rol = 'ADMINISTRADOR', opciones = {}) {
  const pinia = createPinia()
  setActivePinia(pinia)
  const authStore = useAuthStore(pinia)
  authStore.token = 'jwt-test'
  authStore.rol = rol

  voluntarioService.obtenerVoluntario.mockResolvedValue(voluntario)
  horarioService.listarPorVoluntario.mockResolvedValue(
    opciones.horarios || [
      {
        idHorario: 10,
        idVoluntario: voluntario.idVoluntario,
        diaSemana: 'SABADO',
        horaInicio: '09:30:00',
        horaFin: '12:00:00',
        activo: true,
        fechaFinVigencia: null,
        observaciones: 'Turno sabatino'
      }
    ]
  )
  asistenciaService.obtenerHistorialVoluntario.mockResolvedValue(
    opciones.historial || [
      {
        idAsistencia: 55,
        idVoluntario: voluntario.idVoluntario,
        nombreVoluntario: voluntario.nombre,
        apellidoVoluntario: voluntario.apellido,
        idHorario: 10,
        diaSemana: 'SABADO',
        fechaAsistencia: '2026-11-21',
        horaInicioProgramada: '09:30:00',
        horaFinProgramada: '12:00:00',
        estadoAsistencia: 'PRESENTE',
        horaEntrada: '09:30:00',
        horaSalida: '12:00:00',
        observaciones: 'Asistió',
        finalizada: false
      }
    ]
  )

  const wrapper = mount(HorariosVoluntarioView, {
    global: {
      plugins: [pinia],
      stubs: { HorarioFormModal: true, AsistenciaFormModal: true }
    }
  })
  await flushPromises()
  return wrapper
}

describe('HorariosVoluntarioView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('muestra horarios e historial de asistencia para un voluntario activo', async () => {
    const wrapper = await montar({
      idVoluntario: 1,
      nombre: 'Ana',
      apellido: 'Quispe',
      estado: 'ACTIVO',
      activo: true
    })

    expect(wrapper.text()).toContain('Ana Quispe')
    expect(wrapper.text()).toContain('09:30')
    expect(wrapper.text()).toContain('12:00')
    expect(wrapper.text()).toContain('Presente')
    expect(wrapper.find('.horv-boton-nuevo').exists()).toBe(true)
  })

  it('diferencia horarios historicos en gris y oculta boton editar cuando la asistencia esta finalizada', async () => {
    const wrapper = await montar(
      {
        idVoluntario: 1,
        nombre: 'Ana',
        apellido: 'Quispe',
        estado: 'ACTIVO',
        activo: true
      },
      'ADMINISTRADOR',
      {
        horarios: [
          {
            idHorario: 8,
            idVoluntario: 1,
            diaSemana: 'LUNES',
            horaInicio: '08:00:00',
            horaFin: '10:00:00',
            activo: false,
            fechaFinVigencia: '2026-06-30',
            observaciones: 'Ciclo anterior'
          },
          {
            idHorario: 10,
            idVoluntario: 1,
            diaSemana: 'SABADO',
            horaInicio: '09:30:00',
            horaFin: '12:00:00',
            activo: true,
            fechaFinVigencia: null,
            observaciones: 'Ciclo actual'
          }
        ],
        historial: [
          {
            idAsistencia: 55,
            idVoluntario: 1,
            nombreVoluntario: 'Ana',
            apellidoVoluntario: 'Quispe',
            idHorario: 10,
            diaSemana: 'SABADO',
            fechaAsistencia: '2026-11-21',
            horaInicioProgramada: '09:30:00',
            horaFinProgramada: '12:00:00',
            estadoAsistencia: 'PRESENTE',
            finalizada: true
          }
        ]
      }
    )

    expect(wrapper.find('tr.fila-historica').exists()).toBe(true)
    expect(wrapper.text()).toContain('Anterior (hasta 30/06/2026)')
    expect(wrapper.find('.horv-texto-finalizado').text()).toBe('Finalizada')
  })

  it('conserva el historial de asistencia cuando el voluntario esta FINALIZADO y bloquea nuevos horarios', async () => {
    const wrapper = await montar({
      idVoluntario: 1,
      nombre: 'Ana',
      apellido: 'Quispe',
      estado: 'FINALIZADO',
      activo: false
    })

    expect(wrapper.text()).toContain('FINALIZADO')
    expect(wrapper.text()).toContain('Presente')
    expect(wrapper.find('.horv-boton-nuevo').exists()).toBe(false)
  })

  it('aplica filtros de fecha desde y hasta en el historial de asistencia', async () => {
    const wrapper = await montar({
      idVoluntario: 1,
      nombre: 'Ana',
      apellido: 'Quispe',
      estado: 'ACTIVO',
      activo: true
    })

    const inputsFecha = wrapper.findAll('.horv-filtros-historial input[type="date"]')
    await inputsFecha[0].setValue('2026-11-01')
    await inputsFecha[1].setValue('2026-11-30')
    await flushPromises()

    expect(asistenciaService.obtenerHistorialVoluntario).toHaveBeenLastCalledWith(
      '1',
      '2026-11-01',
      '2026-11-30'
    )
  })
})