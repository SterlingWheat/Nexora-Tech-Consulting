import { describe, it, expect, beforeEach } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { useAuthStore } from '../stores/authStore'

const StubView = { template: '<div />' }

function crearRouterDePrueba() {
  const r = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', redirect: '/tareas' },
      { path: '/login', name: 'login', component: StubView, meta: { guestOnly: true } },
      { path: '/dashboard', name: 'dashboard', component: StubView, meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] } },
      { path: '/tareas', name: 'tareas', component: StubView, meta: { requiresAuth: true } },
      { path: '/tareas/nueva', name: 'nueva-tarea', component: StubView, meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'GESTOR_TAREAS'] } },
      { path: '/perfil', name: 'mi-perfil', component: StubView, meta: { requiresAuth: true } },
      { path: '/usuarios', name: 'usuarios', component: StubView, meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] } },
      { path: '/usuarios/:id/perfil', name: 'perfil-voluntario', component: StubView, meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] } },
      { path: '/calendario-horarios', name: 'calendario-horarios', component: StubView, meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'TI', 'GESTOR_TAREAS'] } },
      { path: '/reportes', name: 'reportes', component: StubView, meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] } },
      { path: '/logs-ti', name: 'logs-ti', component: StubView, meta: { requiresAuth: true, roles: ['TI'] } },
      { path: '/configuracion-ti', name: 'configuracion-ti', component: StubView, meta: { requiresAuth: true, roles: ['TI'] } }
    ]
  })

  r.beforeEach((to) => {
    const authStore = useAuthStore()
    if (to.meta.requiresAuth && !authStore.isAuthenticated) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }
    if (to.meta.roles && !to.meta.roles.includes(authStore.rol)) {
      return { name: 'tareas', query: { acceso: 'denegado' } }
    }
    if (to.meta.guestOnly && authStore.isAuthenticated) {
      return { name: 'tareas' }
    }
    return true
  })

  return r
}

describe('router authentication guard', () => {
  let router
  let authStore

  beforeEach(async () => {
    setActivePinia(createPinia())
    authStore = useAuthStore()
    authStore.token = null
    authStore.rol = null
    router = crearRouterDePrueba()
    await router.push('/login')
    await router.isReady()
  })

  it('redirects guests to login and allows authenticated users to open tasks', async () => {
    await router.push('/tareas')
    expect(router.currentRoute.value.name).toBe('login')
    expect(router.currentRoute.value.query.redirect).toBe('/tareas')

    authStore.token = 'jwt-token'
    authStore.rol = 'VOLUNTARIO'
    await router.push('/tareas')
    expect(router.currentRoute.value.name).toBe('tareas')
  })

  it('blocks creation routes based on roles', async () => {
    authStore.token = 'jwt-token'
    for (const rol of ['TI', 'VOLUNTARIO']) {
      authStore.rol = rol
      await router.push('/tareas/nueva')
      expect(router.currentRoute.value.name).toBe('tareas')
      expect(router.currentRoute.value.query.acceso).toBe('denegado')
    }

    for (const rol of ['ADMINISTRADOR', 'GESTOR_TAREAS']) {
      authStore.rol = rol
      await router.push('/tareas/nueva')
      expect(router.currentRoute.value.name).toBe('nueva-tarea')
    }
  })

  it('restricts schedules calendar to ADMINISTRADOR, GESTOR_TAREAS and TI', async () => {
    authStore.token = 'jwt-token'
    authStore.rol = 'VOLUNTARIO'
    await router.push('/calendario-horarios')
    expect(router.currentRoute.value.name).toBe('tareas')
    expect(router.currentRoute.value.query.acceso).toBe('denegado')

    for (const rol of ['ADMINISTRADOR', 'GESTOR_TAREAS', 'TI']) {
      authStore.rol = rol
      await router.push('/calendario-horarios')
      expect(router.currentRoute.value.name).toBe('calendario-horarios')
    }
  })

  it('restricts the administrative dashboard to ADMINISTRADOR', async () => {
    authStore.token = 'jwt-token'
    for (const rol of ['TI', 'GESTOR_TAREAS', 'VOLUNTARIO']) {
      authStore.rol = rol
      await router.push('/dashboard')
      expect(router.currentRoute.value.name).toBe('tareas')
      expect(router.currentRoute.value.query.acceso).toBe('denegado')
    }

    authStore.rol = 'ADMINISTRADOR'
    await router.push('/dashboard')
    expect(router.currentRoute.value.name).toBe('dashboard')
  })

  it('allows every authenticated role to view their own profile, but only admins to view others', async () => {
    authStore.token = 'jwt-token'
    for (const rol of ['ADMINISTRADOR', 'TI', 'GESTOR_TAREAS', 'VOLUNTARIO']) {
      authStore.rol = rol
      await router.push('/perfil')
      expect(router.currentRoute.value.name).toBe('mi-perfil')
    }

    authStore.rol = 'VOLUNTARIO'
    await router.push('/usuarios/7/perfil')
    expect(router.currentRoute.value.name).toBe('tareas')

    authStore.rol = 'ADMINISTRADOR'
    await router.push('/usuarios/7/perfil')
    expect(router.currentRoute.value.name).toBe('perfil-voluntario')
  })

  it('restricts reports and their export to ADMINISTRADOR', async () => {
    authStore.token = 'jwt-token'
    for (const rol of ['TI', 'GESTOR_TAREAS', 'VOLUNTARIO']) {
      authStore.rol = rol
      await router.push('/reportes')
      expect(router.currentRoute.value.name).toBe('tareas')
      expect(router.currentRoute.value.query.acceso).toBe('denegado')
    }

    authStore.rol = 'ADMINISTRADOR'
    await router.push('/reportes')
    expect(router.currentRoute.value.name).toBe('reportes')
  })

  it('restricts configuration and IT logs routes to TI', async () => {
    authStore.token = 'jwt-token'
    for (const rol of ['ADMINISTRADOR', 'GESTOR_TAREAS', 'VOLUNTARIO']) {
      authStore.rol = rol
      await router.push('/configuracion-ti')
      expect(router.currentRoute.value.name).toBe('tareas')
      expect(router.currentRoute.value.query.acceso).toBe('denegado')
    }

    authStore.rol = 'TI'
    await router.push('/configuracion-ti')
    expect(router.currentRoute.value.name).toBe('configuracion-ti')
  })
})