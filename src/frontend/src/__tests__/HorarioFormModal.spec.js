import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'

vi.mock('../services/horarioService', async (importOriginal) => {
  const original = await importOriginal()
  return {
    ...original,
    horarioService: {
      crear: vi.fn(),
      actualizar: vi.fn()
    }
  }
})

import HorarioFormModal from '../components/HorarioFormModal.vue'
import { horarioService } from '../services/horarioService'

const VOLUNTARIOS = [
  { idVoluntario: 1, nombre: 'Ana', apellido: 'Quispe' },
  { idVoluntario: 2, nombre: 'Luis', apellido: 'Rojas' }
]

describe('HorarioFormModal', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('no renderiza cuando visible es false', () => {
    const wrapper = mount(HorarioFormModal, {
      props: { visible: false, voluntarios: VOLUNTARIOS }
    })
    expect(wrapper.find('.modal-overlay').exists()).toBe(false)
  })

  it('no incluye DOMINGO en las opciones del selector de dia de la semana', () => {
    const wrapper = mount(HorarioFormModal, {
      props: { visible: true, voluntarios: VOLUNTARIOS }
    })

    const valores = wrapper.findAll('#horarioDiaSemana option').map((o) => o.element.value)
    expect(valores).not.toContain('DOMINGO')
    expect(valores).toContain('SABADO')
  })

  it('valida que horaFin sea posterior a horaInicio sin llamar al servicio', async () => {
    const wrapper = mount(HorarioFormModal, {
      props: { visible: true, voluntarios: VOLUNTARIOS }
    })

    await wrapper.find('#horarioVoluntario').setValue(1)
    await wrapper.find('#horarioDiaSemana').setValue('SABADO')
    await wrapper.find('#horarioHoraInicio').setValue('12:00')
    await wrapper.find('#horarioHoraFin').setValue('09:30')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toContain('posterior a la hora de inicio')
    expect(horarioService.crear).not.toHaveBeenCalled()
  })

  it('crea un horario valido y emite guardado y close', async () => {
    horarioService.crear.mockResolvedValue({ idHorario: 20 })

    const wrapper = mount(HorarioFormModal, {
      props: { visible: true, voluntarios: VOLUNTARIOS }
    })

    await wrapper.find('#horarioVoluntario').setValue(1)
    await wrapper.find('#horarioDiaSemana').setValue('SABADO')
    await wrapper.find('#horarioHoraInicio').setValue('09:30')
    await wrapper.find('#horarioHoraFin').setValue('12:00')
    await wrapper.find('#horarioObservaciones').setValue('Sábados en recepción')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(horarioService.crear).toHaveBeenCalledWith({
      idVoluntario: 1,
      diaSemana: 'SABADO',
      horaInicio: '09:30',
      horaFin: '12:00',
      activo: true,
      observaciones: 'Sábados en recepción'
    })
    expect(wrapper.emitted('guardado')).toBeTruthy()
    expect(wrapper.emitted('close')).toBeTruthy()
  })

  it('actualiza un horario existente cuando recibe prop horario', async () => {
    horarioService.actualizar.mockResolvedValue({ idHorario: 10 })

    const wrapper = mount(HorarioFormModal, {
      props: {
        visible: true,
        voluntarios: VOLUNTARIOS,
        horario: {
          idHorario: 10,
          idVoluntario: 1,
          diaSemana: 'SABADO',
          horaInicio: '09:30:00',
          horaFin: '12:00:00',
          activo: true,
          observaciones: 'Anterior'
        }
      }
    })

    await wrapper.find('#horarioHoraFin').setValue('13:00')
    await wrapper.find('#horarioObservaciones').setValue('Actualizado')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(horarioService.actualizar).toHaveBeenCalledWith(10, {
      idVoluntario: 1,
      diaSemana: 'SABADO',
      horaInicio: '09:30',
      horaFin: '13:00',
      activo: true,
      observaciones: 'Actualizado'
    })
    expect(wrapper.emitted('guardado')).toBeTruthy()
  })
})