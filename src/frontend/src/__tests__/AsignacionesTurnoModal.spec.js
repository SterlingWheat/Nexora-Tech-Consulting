import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import AsignacionesTurnoModal from '../components/AsignacionesTurnoModal.vue'
import { turnoService } from '../services/turnoService'
import { voluntarioService } from '../services/voluntarioService'

vi.mock('../services/turnoService', () => ({
  turnoService: {
    obtenerAsignaciones: vi.fn(),
    asignarVoluntarios: vi.fn(),
    confirmarAsignacion: vi.fn(),
    cancelarAsignacion: vi.fn(),
  },
}))

vi.mock('../services/voluntarioService', () => ({
  voluntarioService: { obtenerVoluntarios: vi.fn() },
}))

describe('AsignacionesTurnoModal', () => {
  const turno = { idTurno: 8, actividad: 'Clasificación', estado: 'ACTIVO', fecha: '2050-01-01', horaInicio: '10:00:00' }
  const asignacion = { idAsignacion: 30, idVoluntario: 1, nombreVoluntario: 'Ana Paz', estado: 'Pendiente' }

  beforeEach(() => {
    vi.clearAllMocks()
    turnoService.obtenerAsignaciones.mockResolvedValue([asignacion])
    turnoService.asignarVoluntarios.mockResolvedValue({ asignaciones: [], advertencias: [] })
    turnoService.confirmarAsignacion.mockResolvedValue(null)
    turnoService.cancelarAsignacion.mockResolvedValue(null)
    voluntarioService.obtenerVoluntarios.mockResolvedValue([
      { idVoluntario: 1, nombre: 'Ana', apellido: 'Paz', activo: true },
      { idVoluntario: 2, nombre: 'Luis', apellido: 'Rojas', activo: true },
      { idVoluntario: 3, nombre: 'Marta', apellido: 'Vega', activo: false },
    ])
  })

  it('muestra historial y solo ofrece voluntarios activos aún no asignados', async () => {
    const wrapper = mount(AsignacionesTurnoModal, {
      props: { visible: false, turno },
    })
    await wrapper.setProps({ visible: true })
    await flushPromises()

    expect(wrapper.text()).toContain('Ana Paz')
    expect(wrapper.text()).toContain('Luis Rojas')
    expect(wrapper.text()).not.toContain('Marta Vega')
    expect(wrapper.findAll('.voluntario-opcion')).toHaveLength(1)
  })

  it('asigna voluntarios seleccionados y refresca el historial sin avisos de disponibilidad', async () => {
    const wrapper = mount(AsignacionesTurnoModal, {
      props: { visible: false, turno },
    })
    await wrapper.setProps({ visible: true })
    await flushPromises()

    await wrapper.find('input[type="checkbox"]').setValue(true)
    await wrapper.find('.btn-guardar').trigger('click')
    await flushPromises()

    expect(turnoService.asignarVoluntarios).toHaveBeenCalledWith(8, [2])
    expect(turnoService.obtenerAsignaciones).toHaveBeenCalledTimes(2)
    expect(wrapper.find('.modal-aviso').exists()).toBe(false)
    expect(wrapper.emitted('updated')).toHaveLength(1)
  })

  it('confirma una asignación pendiente y refresca el historial', async () => {
    const wrapper = mount(AsignacionesTurnoModal, {
      props: { visible: true, turno },
    })
    await flushPromises()

    await wrapper.find('.btn-confirmar-asignacion').trigger('click')
    await flushPromises()

    expect(turnoService.confirmarAsignacion).toHaveBeenCalledWith(8, 30)
    expect(turnoService.obtenerAsignaciones).toHaveBeenCalledTimes(2)
    expect(wrapper.emitted('updated')).toHaveLength(1)
  })

  it('cancela una asignación vigente antes de que inicie el turno', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const wrapper = mount(AsignacionesTurnoModal, {
      props: { visible: false, turno },
    })
    await wrapper.setProps({ visible: true })
    await flushPromises()

    await wrapper.find('.btn-cancelar-asignacion').trigger('click')
    await flushPromises()

    expect(turnoService.cancelarAsignacion).toHaveBeenCalledWith(8, 30)
    expect(wrapper.emitted('updated')).toHaveLength(1)
    vi.restoreAllMocks()
  })

  it('inhabilita el botón de cancelar si el turno ya ha iniciado', async () => {
    const turnoPasado = { idTurno: 8, actividad: 'X', estado: 'ACTIVO', fecha: '2000-01-01', horaInicio: '10:00:00' }

    const wrapper = mount(AsignacionesTurnoModal, {
      props: { visible: true, turno: turnoPasado },
    })
    await flushPromises()

    const btnCancelar = wrapper.find('.btn-cancelar-asignacion')
    expect(btnCancelar.exists()).toBe(true)
    expect(btnCancelar.element.disabled).toBe(true)
    expect(btnCancelar.attributes('title')).toContain('ya inició')

    await btnCancelar.trigger('click')
    expect(turnoService.cancelarAsignacion).not.toHaveBeenCalled()
  })
})