import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import VoluntarioFormView from '../views/VoluntarioFormView.vue'
import { voluntarioService } from '../services/voluntarioService'
import { habilidadService } from '../services/habilidadService'

vi.mock('../services/voluntarioService', () => ({
  voluntarioService: {
    obtenerVoluntario: vi.fn(),
    registrarVoluntario: vi.fn(),
    actualizarVoluntario: vi.fn()
  }
}))

vi.mock('../services/habilidadService', () => ({
  habilidadService: {
    obtenerHabilidades: vi.fn()
  }
}))

const crearRouter = async (rutaInicial = '/voluntarios/nuevo') => {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/voluntarios', component: { template: '<div />' } },
      { path: '/voluntarios/nuevo', component: VoluntarioFormView },
      { path: '/voluntarios/editar/:id', component: VoluntarioFormView }
    ]
  })
  await router.push(rutaInicial)
  await router.isReady()
  return router
}

const montarFormulario = async (rutaInicial = '/voluntarios/nuevo') => {
  const router = await crearRouter(rutaInicial)
  const wrapper = mount(VoluntarioFormView, {
    global: { plugins: [router] }
  })
  await flushPromises()
  return { wrapper, router }
}

describe('VoluntarioFormView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    habilidadService.obtenerHabilidades.mockResolvedValue([
      { id: 1, nombre: 'Primeros Auxilios', descripcion: 'Atención básica' },
      { id: 2, nombre: 'Logística', descripcion: 'Organización de insumos' }
    ])
  })

  it('en registro inicial no muestra fecha de conclusión ni casillas de documentación', async () => {
    const { wrapper } = await montarFormulario('/voluntarios/nuevo')

    expect(wrapper.find('#fechaConclusion').exists()).toBe(false)
    expect(wrapper.find('#copiaCarnetEntregada').exists()).toBe(false)
    expect(wrapper.find('#actaCompromisoFirmada').exists()).toBe(false)
    expect(wrapper.find('#institucion').exists()).toBe(true)
    expect(wrapper.find('#carrera').exists()).toBe(true)
    expect(wrapper.find('#fechaIngreso').exists()).toBe(true)
    expect(wrapper.find('#tipoVinculacion').exists()).toBe(true)
  })

  it('valida campos obligatorios institucionales y personales antes de enviar', async () => {
    const { wrapper } = await montarFormulario('/voluntarios/nuevo')

    await wrapper.find('#fechaIngreso').setValue('')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.text()).toContain('El nombre es obligatorio')
    expect(wrapper.text()).toContain('Se necesita un apellido')
    expect(wrapper.text()).toContain('El carnet de identidad es obligatorio')
    expect(wrapper.text()).toContain('La universidad o instituto es obligatoria')
    expect(wrapper.text()).toContain('La carrera es obligatoria')
    expect(wrapper.text()).toContain('La fecha de ingreso es obligatoria')
    expect(voluntarioService.registrarVoluntario).not.toHaveBeenCalled()
  })

  it('registra un nuevo voluntario o pasante con todos los campos requeridos', async () => {
    voluntarioService.registrarVoluntario.mockResolvedValue({ idVoluntario: 10 })
    const { wrapper, router } = await montarFormulario('/voluntarios/nuevo')
    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('#nombre').setValue('Carla')
    await wrapper.find('#apellido').setValue('Mendoza')
    await wrapper.find('#documento').setValue('9876543')
    await wrapper.find('#tipoVinculacion').setValue('PASANTE')
    await wrapper.find('#institucion').setValue('Universidad Católica Boliviana')
    await wrapper.find('#carrera').setValue('Psicología')
    await wrapper.find('#fechaIngreso').setValue('2026-04-01')
    await wrapper.find('#telefono').setValue('71234567')
    await wrapper.find('#email').setValue('carla@correo.com')
    await wrapper.find('input[type="checkbox"][value="1"]').setValue(true)

    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(voluntarioService.registrarVoluntario).toHaveBeenCalledWith({
      nombre: 'Carla',
      apellido: 'Mendoza',
      documento: '9876543',
      email: 'carla@correo.com',
      telefono: '71234567',
      institucion: 'Universidad Católica Boliviana',
      carrera: 'Psicología',
      fechaIngreso: '2026-04-01',
      tipoVinculacion: 'PASANTE',
      habilidadesIds: [1],
      crearCuenta: false
    })
    expect(pushSpy).toHaveBeenCalledWith('/voluntarios')
  })

  it('en modo edición carga los datos existentes y permite marcar las casillas de documentación', async () => {
    voluntarioService.obtenerVoluntario.mockResolvedValue({
      idVoluntario: 5,
      nombre: 'Pedro',
      apellido: 'Rojas',
      documento: '5556667',
      email: 'pedro@correo.com',
      telefono: '72223333',
      institucion: 'UMSA',
      carrera: 'Enfermería',
      fechaIngreso: '2026-02-10',
      tipoVinculacion: 'VOLUNTARIO',
      copiaCarnetEntregada: true,
      actaCompromisoFirmada: false,
      habilidades: [{ id: 2, nombre: 'Logística' }]
    })
    voluntarioService.actualizarVoluntario.mockResolvedValue({ idVoluntario: 5 })

    const { wrapper, router } = await montarFormulario('/voluntarios/editar/5')
    const pushSpy = vi.spyOn(router, 'push')

    const checkCarnet = wrapper.find('#copiaCarnetEntregada')
    const checkActa = wrapper.find('#actaCompromisoFirmada')

    expect(checkCarnet.exists()).toBe(true)
    expect(checkActa.exists()).toBe(true)
    expect(checkCarnet.element.checked).toBe(true)
    expect(checkActa.element.checked).toBe(false)

    await checkActa.setValue(true)
    await wrapper.find('#institucion').setValue('EMI')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(voluntarioService.actualizarVoluntario).toHaveBeenCalledWith('5', {
      nombre: 'Pedro',
      apellido: 'Rojas',
      documento: '5556667',
      email: 'pedro@correo.com',
      telefono: '72223333',
      institucion: 'EMI',
      carrera: 'Enfermería',
      fechaIngreso: '2026-02-10',
      tipoVinculacion: 'VOLUNTARIO',
      copiaCarnetEntregada: true,
      actaCompromisoFirmada: true,
      habilidadesIds: [2]
    })
    expect(pushSpy).toHaveBeenCalledWith('/voluntarios')
  })

  it('muestra el error devuelto por el backend si falla el guardado', async () => {
    voluntarioService.registrarVoluntario.mockRejectedValue(
      new Error('Ya existe un voluntario registrado con el documento 9876543')
    )
    const { wrapper } = await montarFormulario('/voluntarios/nuevo')

    await wrapper.find('#nombre').setValue('Carla')
    await wrapper.find('#apellido').setValue('Mendoza')
    await wrapper.find('#documento').setValue('9876543')
    await wrapper.find('#institucion').setValue('UCB')
    await wrapper.find('#carrera').setValue('Psicología')
    await wrapper.find('#fechaIngreso').setValue('2026-04-01')
    await wrapper.find('#email').setValue('carla@correo.com')

    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toContain('Ya existe un voluntario registrado')
  })
})