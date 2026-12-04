import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import UsuariosView from '../views/UsuariosView.vue'
import { usuarioService } from '../services/usuarioService'

vi.mock('../services/usuarioService', () => ({
  usuarioService: {
    listar: vi.fn(),
    crear: vi.fn(),
    actualizar: vi.fn(),
    desactivar: vi.fn(),
    activar: vi.fn()
  }
}))

describe('UsuariosView', () => {
  let router

  beforeEach(async () => {
    vi.clearAllMocks()
    router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/usuarios', component: UsuariosView },
        { path: '/usuarios/:id/perfil', component: { template: '<div />' } }
      ]
    })
    await router.push('/usuarios')
    await router.isReady()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('permite crear una cuenta con rol y credenciales', async () => {
    usuarioService.listar.mockResolvedValue([])
    usuarioService.crear.mockResolvedValue({
      idUsuario: 9,
      nombre: 'Luis Gestor',
      email: 'luis@example.com',
      rol: 'GESTOR_TAREAS',
      activo: true
    })

    const wrapper = mount(UsuariosView, {
      global: { plugins: [router] }
    })
    await flushPromises()

    await wrapper.find('button.usuarios-boton').trigger('click')
    const inputs = wrapper.findAll('form input')
    await inputs[0].setValue('Luis Gestor')
    await inputs[1].setValue('luis@example.com')
    await inputs[2].setValue('password-seguro')
    await wrapper.find('form select').setValue('GESTOR_TAREAS')

    usuarioService.listar.mockResolvedValue([
      {
        idUsuario: 9,
        nombre: 'Luis Gestor',
        email: 'luis@example.com',
        rol: 'GESTOR_TAREAS',
        activo: true
      }
    ])

    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(usuarioService.crear).toHaveBeenCalledWith({
      nombre: 'Luis Gestor',
      email: 'luis@example.com',
      password: 'password-seguro',
      rol: 'GESTOR_TAREAS'
    })
    expect(wrapper.text()).toContain('Luis Gestor')
  })

  it('permite editar una cuenta y filtrar por rol y estado', async () => {
    usuarioService.listar
      .mockResolvedValueOnce([
        {
          idUsuario: 7,
          nombre: 'Ana',
          email: 'ana@example.com',
          rol: 'GESTOR_TAREAS',
          activo: true
        }
      ])
      .mockResolvedValueOnce([
        {
          idUsuario: 7,
          nombre: 'Ana Actualizada',
          email: 'ana@example.com',
          rol: 'GESTOR_TAREAS',
          activo: true
        }
      ])
      .mockResolvedValueOnce([])

    usuarioService.actualizar.mockResolvedValue({
      idUsuario: 7,
      nombre: 'Ana Actualizada',
      email: 'ana@example.com',
      rol: 'GESTOR_TAREAS',
      activo: true
    })

    const wrapper = mount(UsuariosView, {
      global: { plugins: [router] }
    })
    await flushPromises()

    await wrapper.find('tbody button.usuarios-enlace').trigger('click')
    const inputs = wrapper.findAll('form input')
    await inputs[0].setValue('Ana Actualizada')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(usuarioService.actualizar).toHaveBeenCalledWith(7, {
      nombre: 'Ana Actualizada',
      email: 'ana@example.com',
      rol: 'GESTOR_TAREAS'
    })
    expect(wrapper.text()).toContain('Ana Actualizada')

    const filtrosSelects = wrapper.findAll('.usuarios-filtros select')
    await filtrosSelects[0].setValue('GESTOR_TAREAS')
    await filtrosSelects[1].setValue('false')
    await flushPromises()

    expect(usuarioService.listar).toHaveBeenLastCalledWith({
      rol: 'GESTOR_TAREAS',
      activo: 'false'
    })
  })

  it('permite desactivar y activar usuarios', async () => {
    vi.stubGlobal('confirm', vi.fn().mockReturnValue(true))
    usuarioService.listar
      .mockResolvedValueOnce([
        {
          idUsuario: 7,
          nombre: 'Ana',
          email: 'ana@example.com',
          rol: 'GESTOR_TAREAS',
          activo: true
        }
      ])
      .mockResolvedValueOnce([
        {
          idUsuario: 7,
          nombre: 'Ana',
          email: 'ana@example.com',
          rol: 'GESTOR_TAREAS',
          activo: false
        }
      ])
      .mockResolvedValueOnce([
        {
          idUsuario: 7,
          nombre: 'Ana',
          email: 'ana@example.com',
          rol: 'GESTOR_TAREAS',
          activo: true
        }
      ])
    usuarioService.desactivar.mockResolvedValue()
    usuarioService.activar.mockResolvedValue()

    const wrapper = mount(UsuariosView, {
      global: { plugins: [router] }
    })
    await flushPromises()

    await wrapper.find('button.peligro').trigger('click')
    await flushPromises()
    expect(usuarioService.desactivar).toHaveBeenCalledWith(7)
    expect(wrapper.text()).toContain('Inactivo')

    const activarBtn = wrapper.findAll('tbody button.usuarios-enlace').find((b) => b.text().includes('Activar'))
    await activarBtn.trigger('click')
    await flushPromises()
    expect(usuarioService.activar).toHaveBeenCalledWith(7)
    expect(wrapper.text()).toContain('Activo')
  })
})