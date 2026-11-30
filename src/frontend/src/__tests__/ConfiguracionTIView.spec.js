import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ConfiguracionTIView from '../views/ConfiguracionTIView.vue'
import { configuracionService } from '../services/configuracionService'

vi.mock('../services/configuracionService', () => ({
  configuracionService: {
    obtenerConfiguraciones: vi.fn(),
    actualizarParametro: vi.fn()
  }
}))

describe('ConfiguracionTIView', () => {
  const parametrosMock = [
    { clave: 'smtp.host', valor: 'smtp.gmail.com', descripcion: 'Host SMTP', sensible: false, editable: true },
    { clave: 'smtp.password', valor: '********', descripcion: 'Pass SMTP', sensible: true, editable: true },
    { clave: 'sistema.core', valor: 'fijo', descripcion: 'Core', sensible: false, editable: false }
  ]

  beforeEach(() => {
    vi.clearAllMocks()
    configuracionService.obtenerConfiguraciones.mockResolvedValue(
      parametrosMock.map(p => ({ ...p }))
    )
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('carga y muestra la lista de configuraciones con sus etiquetas correctas', async () => {
    const wrapper = mount(ConfiguracionTIView)
    await flushPromises()

    expect(configuracionService.obtenerConfiguraciones).toHaveBeenCalledTimes(1)
    
    expect(wrapper.text()).toContain('smtp.host')
    expect(wrapper.text()).toContain('smtp.password')
    expect(wrapper.text()).toContain('sistema.core')

    // Etiquetas
    expect(wrapper.find('.config-badge-sensible').exists()).toBe(true)
    expect(wrapper.find('.config-badge-bloqueado').exists()).toBe(true)
  })

  it('oculta valores sensibles por defecto y permite alternar su visibilidad', async () => {
    const wrapper = mount(ConfiguracionTIView)
    await flushPromises()

    const inputPass = wrapper.find('#param-smtp\\.password')
    const botonVisibilidad = wrapper.find('.config-boton-visibilidad')

    // Por defecto es tipo password
    expect(inputPass.attributes('type')).toBe('password')
    expect(botonVisibilidad.text()).toBe('Mostrar')

    // Alternar a texto
    await botonVisibilidad.trigger('click')
    expect(inputPass.attributes('type')).toBe('text')
    expect(botonVisibilidad.text()).toBe('Ocultar')
  })

  it('deshabilita inputs y botones de guardar para parámetros de solo lectura', async () => {
    const wrapper = mount(ConfiguracionTIView)
    await flushPromises()

    const inputCore = wrapper.find('#param-sistema\\.core')
    expect(inputCore.element.disabled).toBe(true)

    const formas = wrapper.findAll('.config-item')
    const formaCore = formas.find(f => f.text().includes('sistema.core'))
    const botonGuardar = formaCore.find('.config-boton-guardar')
    
    expect(botonGuardar.element.disabled).toBe(true)
  })

  it('el botón de guardar permanece deshabilitado si no hay cambios', async () => {
    const wrapper = mount(ConfiguracionTIView)
    await flushPromises()

    const formas = wrapper.findAll('.config-item')
    const formaHost = formas.find(f => f.text().includes('smtp.host'))
    const botonGuardar = formaHost.find('.config-boton-guardar')

    // Sin cambios
    expect(botonGuardar.element.disabled).toBe(true)

    // Con cambios
    await formaHost.find('input').setValue('smtp.mailtrap.io')
    expect(botonGuardar.element.disabled).toBe(false)
  })

  it('guarda los cambios, oculta el campo si es sensible y muestra mensaje de éxito', async () => {
    configuracionService.actualizarParametro.mockResolvedValue({
      clave: 'smtp.password', valor: '********', sensible: true, editable: true
    })

    const wrapper = mount(ConfiguracionTIView)
    await flushPromises()

    const formas = wrapper.findAll('.config-item')
    const formaPass = formas.find(f => f.text().includes('smtp.password'))
    
    // Cambiar a visible para probar que se vuelve a ocultar tras guardar
    await formaPass.find('.config-boton-visibilidad').trigger('click')
    
    const inputPass = formaPass.find('input')
    expect(inputPass.attributes('type')).toBe('text')

    // Escribir nueva contraseña y enviar
    await inputPass.setValue('nuevo-secreto')
    await formaPass.trigger('submit')
    await flushPromises()

    expect(configuracionService.actualizarParametro).toHaveBeenCalledWith('smtp.password', 'nuevo-secreto')
    expect(wrapper.find('.config-exito').text()).toContain('actualizado y auditado correctamente')
    
    // Vuelve a enmascararse
    expect(inputPass.attributes('type')).toBe('password')
  })

  it('muestra mensaje de error si la carga falla', async () => {
    configuracionService.obtenerConfiguraciones.mockRejectedValue(new Error('Fallo de conexión'))
    const wrapper = mount(ConfiguracionTIView)
    await flushPromises()

    expect(wrapper.find('.config-error').exists()).toBe(true)
    expect(wrapper.find('.config-error').text()).toContain('Fallo de conexión')
  })

  it('muestra mensaje de error si el guardado falla', async () => {
    configuracionService.actualizarParametro.mockRejectedValue(new Error('Valor inválido'))
    const wrapper = mount(ConfiguracionTIView)
    await flushPromises()

    const formas = wrapper.findAll('.config-item')
    const formaHost = formas.find(f => f.text().includes('smtp.host'))

    await formaHost.find('input').setValue('smtp.invalido')
    await formaHost.trigger('submit')
    await flushPromises()

    expect(wrapper.find('.config-error').exists()).toBe(true)
    expect(wrapper.find('.config-error').text()).toContain('Valor inválido')
  })
})