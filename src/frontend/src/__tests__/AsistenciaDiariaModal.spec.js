import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'

vi.mock('../services/asistenciaService', async (importOriginal) => {
  const original = await importOriginal()
  return {
    ...original,
    asistenciaService: {
      obtenerPorDia: vi.fn(),
      guardarDiaria: vi.fn()
    }
  }
})

import AsistenciaDiariaModal from '../components/AsistenciaDiariaModal.vue'
import { asistenciaService } from '../services/asistenciaService'

const VOLUNTARIOS_DIA = [
  {
    idAsistencia: null,
    idVoluntario: 1,
    nombreVoluntario: 'Ana',
    apellidoVoluntario: 'Quispe',
    idHorario: 10,
    horaInicioProgramada: '09:30:00',
    horaFinProgramada: '12:00:00',
    estadoAsistencia: 'PRESENTE',
    horaEntrada: '09:30:00',
    horaSalida: '12:00:00',
    observaciones: '',
    finalizada: false
  },
  {
    idAsistencia: null,
    idVoluntario: 2,
    nombreVoluntario: 'Luis',
    apellidoVoluntario: 'Rojas',
    fechaConclusion: '2026-11-28',
    idHorario: 11,
    horaInicioProgramada: '14:00:00',
    horaFinProgramada: '17:00:00',
    estadoAsistencia: 'PRESENTE',
    horaEntrada: '14:00:00',
    horaSalida: '17:00:00',
    observaciones: '',
    finalizada: false
  }
]

describe('AsistenciaDiariaModal', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.useFakeTimers()
    vi.setSystemTime(new Date(2026, 10, 28)) // 2026-11-28
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('no renderiza cuando visible es false', () => {
    const wrapper = mount(AsistenciaDiariaModal, {
      props: { visible: false, fecha: '2026-11-28' }
    })
    expect(wrapper.find('.modal-overlay').exists()).toBe(false)
  })

  it('carga los voluntarios del dia incluyendo quienes tienen fecha de salida hasta ese dia inclusive y guarda borrador con finalizar=false', async () => {
    asistenciaService.obtenerPorDia.mockResolvedValue(VOLUNTARIOS_DIA)
    asistenciaService.guardarDiaria.mockResolvedValue([])

    const wrapper = mount(AsistenciaDiariaModal, {
      props: { visible: true, fecha: '2026-11-28' }
    })
    await flushPromises()

    expect(asistenciaService.obtenerPorDia).toHaveBeenCalledWith('2026-11-28')
    expect(wrapper.text()).toContain('Ana Quispe')
    expect(wrapper.text()).toContain('Luis Rojas')
    expect(wrapper.text()).toContain('Salida: 28/11/2026')

    const selects = wrapper.findAll('select')
    expect(selects[0].findAll('option').map((o) => o.element.value)).toEqual([
      'PRESENTE',
      'FALTA',
      'JUSTIFICADO'
    ])
    await selects[1].setValue('FALTA')

    await wrapper.find('.btn-borrador').trigger('click')
    await flushPromises()

    expect(asistenciaService.guardarDiaria).toHaveBeenCalledWith({
      fecha: '2026-11-28',
      finalizar: false,
      registros: [
        {
          idVoluntario: 1,
          idHorario: 10,
          estadoAsistencia: 'PRESENTE',
          horaEntrada: '09:30',
          horaSalida: '12:00',
          observaciones: null
        },
        {
          idVoluntario: 2,
          idHorario: 11,
          estadoAsistencia: 'FALTA',
          horaEntrada: '14:00',
          horaSalida: '17:00',
          observaciones: null
        }
      ]
    })
    expect(wrapper.emitted('guardada')?.[0]).toEqual([{ fecha: '2026-11-28', finalizada: false }])
    expect(wrapper.emitted('close')).toBeTruthy()
  })

  it('muestra modal de confirmacion antes de finalizar y envia finalizar=true al confirmar', async () => {
    asistenciaService.obtenerPorDia.mockResolvedValue(VOLUNTARIOS_DIA)
    asistenciaService.guardarDiaria.mockResolvedValue([])

    const wrapper = mount(AsistenciaDiariaModal, {
      props: { visible: true, fecha: '2026-11-28' }
    })
    await flushPromises()

    await wrapper.findAll('.btn-guardar')[0].trigger('click')
    expect(wrapper.find('[role="alertdialog"]').exists()).toBe(true)
    expect(asistenciaService.guardarDiaria).not.toHaveBeenCalled()

    const botonesConfirm = wrapper.findAll('[role="alertdialog"] button')
    await botonesConfirm[1].trigger('click')
    await flushPromises()

    expect(asistenciaService.guardarDiaria).toHaveBeenCalledWith(
      expect.objectContaining({
        fecha: '2026-11-28',
        finalizar: true
      })
    )
    expect(wrapper.emitted('guardada')?.[0]).toEqual([{ fecha: '2026-11-28', finalizada: true }])
    expect(wrapper.emitted('close')).toBeTruthy()
  })

  it('bloquea la edicion cuando la asistencia del dia ya esta finalizada', async () => {
    asistenciaService.obtenerPorDia.mockResolvedValue([
      { ...VOLUNTARIOS_DIA[0], idAsistencia: 90, finalizada: true }
    ])

    const wrapper = mount(AsistenciaDiariaModal, {
      props: { visible: true, fecha: '2026-11-28' }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('Asistencia Finalizada')
    expect(wrapper.find('select').element.disabled).toBe(true)
    expect(wrapper.find('.btn-borrador').exists()).toBe(false)
    expect(wrapper.find('.btn-guardar').exists()).toBe(false)
  })
})