import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import CambiarEstadoVoluntarioModal from '../components/CambiarEstadoVoluntarioModal.vue'
import { voluntarioService } from '../services/voluntarioService'

vi.mock('../services/voluntarioService', () => ({
  voluntarioService: {
    cambiarEstado: vi.fn()
  }
}))

describe('CambiarEstadoVoluntarioModal', () => {
  const voluntarioActivo = {
    idVoluntario: 1,
    nombre: 'Ana',
    apellido: 'Quispe',
    estado: 'ACTIVO',
    fechaIngreso: '2026-03-01',
    fechaConclusion: null
  }

  const voluntarioFinalizado = {
    idVoluntario: 2,
    nombre: 'Luis',
    apellido: 'Mamani',
    estado: 'FINALIZADO',
    fechaIngreso: '2026-01-15',
    fechaConclusion: '2026-06-30'
  }

  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('no renderiza contenido cuando visible es false', () => {
    const wrapper = mount(CambiarEstadoVoluntarioModal, {
      props: {
        visible: false,
        voluntario: voluntarioActivo
      }
    })

    expect(wrapper.find('.modal-overlay').exists()).toBe(false)
  })

  it('muestra el estado actual y oculta el campo de fecha de salida por defecto', () => {
    const wrapper = mount(CambiarEstadoVoluntarioModal, {
      props: {
        visible: true,
        voluntario: voluntarioActivo
      }
    })

    expect(wrapper.text()).toContain('Ana Quispe')
    expect(wrapper.find('.estado-actual').text()).toBe('Activo')
    expect(wrapper.find('#fechaConclusionVoluntario').exists()).toBe(false)
    expect(wrapper.find('.btn-guardar').element.disabled).toBe(true)
  })

  it('permite cambiar a INACTIVO sin fecha de salida y emite eventos', async () => {
    const respuestaActualizada = { ...voluntarioActivo, estado: 'INACTIVO' }
    voluntarioService.cambiarEstado.mockResolvedValue(respuestaActualizada)

    const wrapper = mount(CambiarEstadoVoluntarioModal, {
      props: {
        visible: true,
        voluntario: voluntarioActivo
      }
    })

    await wrapper.find('#nuevoEstadoVoluntario').setValue('INACTIVO')
    expect(wrapper.find('#fechaConclusionVoluntario').exists()).toBe(false)
    expect(wrapper.find('.btn-guardar').element.disabled).toBe(false)

    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(voluntarioService.cambiarEstado).toHaveBeenCalledWith(1, {
      nuevoEstado: 'INACTIVO',
      fechaConclusion: null
    })
    expect(wrapper.emitted('estadoCambiado')?.[0]).toEqual([respuestaActualizada])
    expect(wrapper.emitted('close')).toBeTruthy()
  })

  it('muestra el campo de fecha de conclusión al seleccionar FINALIZADO y bloquea guardar si está vacío', async () => {
    const wrapper = mount(CambiarEstadoVoluntarioModal, {
      props: {
        visible: true,
        voluntario: voluntarioActivo
      }
    })

    await wrapper.find('#nuevoEstadoVoluntario').setValue('FINALIZADO')

    const inputFecha = wrapper.find('#fechaConclusionVoluntario')
    expect(inputFecha.exists()).toBe(true)
    expect(wrapper.find('.btn-guardar').element.disabled).toBe(true)
    expect(wrapper.find('.btn-guardar').text()).toBe('Finalizar Voluntariado')
  })

  it('rechaza una fecha de conclusión anterior a la fecha de ingreso sin llamar al servicio', async () => {
    const wrapper = mount(CambiarEstadoVoluntarioModal, {
      props: {
        visible: true,
        voluntario: voluntarioActivo
      }
    })

    await wrapper.find('#nuevoEstadoVoluntario').setValue('FINALIZADO')
    await wrapper.find('#fechaConclusionVoluntario').setValue('2026-02-15')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('.modal-error').text()).toContain('no puede ser anterior a la fecha de ingreso')
    expect(voluntarioService.cambiarEstado).not.toHaveBeenCalled()
  })

  it('envía la fecha de conclusión al finalizar el voluntariado con fecha válida', async () => {
    const respuestaFinalizada = {
      ...voluntarioActivo,
      estado: 'FINALIZADO',
      fechaConclusion: '2026-11-30'
    }
    voluntarioService.cambiarEstado.mockResolvedValue(respuestaFinalizada)

    const wrapper = mount(CambiarEstadoVoluntarioModal, {
      props: {
        visible: true,
        voluntario: voluntarioActivo
      }
    })

    await wrapper.find('#nuevoEstadoVoluntario').setValue('FINALIZADO')
    await wrapper.find('#fechaConclusionVoluntario').setValue('2026-11-30')
    expect(wrapper.find('.btn-guardar').element.disabled).toBe(false)

    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(voluntarioService.cambiarEstado).toHaveBeenCalledWith(1, {
      nuevoEstado: 'FINALIZADO',
      fechaConclusion: '2026-11-30'
    })
    expect(wrapper.emitted('estadoCambiado')?.[0]).toEqual([respuestaFinalizada])
    expect(wrapper.emitted('close')).toBeTruthy()
  })

  it('muestra aviso de reactivación y envía fechaConclusion en null al reactivar un voluntario finalizado', async () => {
    const respuestaReactivada = {
      ...voluntarioFinalizado,
      estado: 'ACTIVO',
      fechaConclusion: null
    }
    voluntarioService.cambiarEstado.mockResolvedValue(respuestaReactivada)

    const wrapper = mount(CambiarEstadoVoluntarioModal, {
      props: {
        visible: true,
        voluntario: voluntarioFinalizado
      }
    })

    await wrapper.find('#nuevoEstadoVoluntario').setValue('ACTIVO')

    expect(wrapper.find('.modal-aviso-reactivacion').exists()).toBe(true)
    expect(wrapper.find('#fechaConclusionVoluntario').exists()).toBe(false)
    expect(wrapper.find('.btn-guardar').text()).toBe('Reactivar Voluntario')

    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(voluntarioService.cambiarEstado).toHaveBeenCalledWith(2, {
      nuevoEstado: 'ACTIVO',
      fechaConclusion: null
    })
    expect(wrapper.emitted('estadoCambiado')?.[0]).toEqual([respuestaReactivada])
    expect(wrapper.emitted('close')).toBeTruthy()
  })

  it('muestra el mensaje de error si el servicio falla', async () => {
    voluntarioService.cambiarEstado.mockRejectedValue(new Error('Error al cambiar el estado'))

    const wrapper = mount(CambiarEstadoVoluntarioModal, {
      props: {
        visible: true,
        voluntario: voluntarioActivo
      }
    })

    await wrapper.find('#nuevoEstadoVoluntario').setValue('INACTIVO')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('.modal-error').text()).toContain('Error al cambiar el estado')
    expect(wrapper.emitted('estadoCambiado')).toBeFalsy()
    expect(wrapper.emitted('close')).toBeFalsy()
  })
})