import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'

vi.mock('../services/asistenciaService', async (importOriginal) => {
  const original = await importOriginal()
  return {
    ...original,
    asistenciaService: {
      registrar: vi.fn(),
      actualizar: vi.fn()
    }
  }
})

import AsistenciaFormModal from '../components/AsistenciaFormModal.vue'
import { asistenciaService } from '../services/asistenciaService'

const OCURRENCIA_SABADO = {
  idHorario: 10,
  idVoluntario: 1,
  nombreVoluntario: 'Ana',
  apellidoVoluntario: 'Quispe',
  fecha: '2026-11-28',
  diaSemana: 'SABADO',
  horaInicio: '09:30:00',
  horaFin: '12:00:00'
}

describe('AsistenciaFormModal', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('no renderiza cuando visible es false', () => {
    const wrapper = mount(AsistenciaFormModal, {
      props: { visible: false, ocurrencia: OCURRENCIA_SABADO }
    })
    expect(wrapper.find('.modal-overlay').exists()).toBe(false)
  })

  it('muestra los datos del horario de referencia y registra asistencia', async () => {
    asistenciaService.registrar.mockResolvedValue({ idAsistencia: 50 })

    const wrapper = mount(AsistenciaFormModal, {
      props: { visible: true, ocurrencia: OCURRENCIA_SABADO }
    })

    expect(wrapper.text()).toContain('Ana Quispe')
    expect(wrapper.text()).toContain('28/11/2026')
    expect(wrapper.text()).toContain('09:30')
    expect(wrapper.text()).toContain('12:00')

    await wrapper.find('#estadoAsistencia').setValue('TARDANZA')
    await wrapper.find('#horaEntrada').setValue('09:45')
    await wrapper.find('#horaSalida').setValue('12:00')
    await wrapper.find('#observacionesAsistencia').setValue('Llegó 15 minutos tarde')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(asistenciaService.registrar).toHaveBeenCalledWith({
      idVoluntario: 1,
      idHorario: 10,
      fechaAsistencia: '2026-11-28',
      estadoAsistencia: 'TARDANZA',
      horaEntrada: '09:45',
      horaSalida: '12:00',
      observaciones: 'Llegó 15 minutos tarde'
    })
    expect(wrapper.emitted('guardada')).toBeTruthy()
    expect(wrapper.emitted('close')).toBeTruthy()
  })

  it('valida que horaSalida sea posterior a horaEntrada sin llamar al servicio', async () => {
    const wrapper = mount(AsistenciaFormModal, {
      props: { visible: true, ocurrencia: OCURRENCIA_SABADO }
    })

    await wrapper.find('#horaEntrada').setValue('12:00')
    await wrapper.find('#horaSalida').setValue('09:30')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toContain('posterior a la hora de entrada')
    expect(asistenciaService.registrar).not.toHaveBeenCalled()
  })

  it('actualiza un registro existente cuando recibe prop asistencia', async () => {
    asistenciaService.actualizar.mockResolvedValue({ idAsistencia: 50 })

    const wrapper = mount(AsistenciaFormModal, {
      props: {
        visible: true,
        asistencia: {
          idAsistencia: 50,
          idVoluntario: 1,
          nombreVoluntario: 'Ana',
          apellidoVoluntario: 'Quispe',
          idHorario: 10,
          fechaAsistencia: '2026-11-28',
          horaInicioProgramada: '09:30:00',
          horaFinProgramada: '12:00:00',
          estadoAsistencia: 'AUSENTE',
          horaEntrada: null,
          horaSalida: null,
          observaciones: 'Falta sin aviso'
        }
      }
    })

    await wrapper.find('#estadoAsistencia').setValue('JUSTIFICADO')
    await wrapper.find('#observacionesAsistencia').setValue('Justificó con certificado')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(asistenciaService.actualizar).toHaveBeenCalledWith(50, {
      idVoluntario: 1,
      idHorario: 10,
      fechaAsistencia: '2026-11-28',
      estadoAsistencia: 'JUSTIFICADO',
      horaEntrada: null,
      horaSalida: null,
      observaciones: 'Justificó con certificado'
    })
    expect(wrapper.emitted('guardada')).toBeTruthy()
  })
})