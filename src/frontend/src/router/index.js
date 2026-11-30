import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '../views/LoginView.vue'
import PasswordRecoveryView from '../views/PasswordRecoveryView.vue'
import PasswordResetView from '../views/PasswordResetView.vue'
import PerfilView from '../views/PerfilView.vue'
import TareasView from '../views/TareasView.vue'
import TareaFormView from '../views/TareaFormView.vue'
import UsuariosView from '../views/UsuariosView.vue'
import VoluntariosView from '../views/VoluntariosView.vue'
import VoluntarioFormView from '../views/VoluntarioFormView.vue'
import { useAuthStore } from '../stores/authStore'

const routes = [
  {
    path: '/',
    redirect: '/tareas'
  },
  {
    path: '/login',
    name: 'login',
    component: LoginView,
    meta: { guestOnly: true }
  },
  {
    path: '/recuperar-contrasena',
    name: 'recuperar-contrasena',
    component: PasswordRecoveryView
  },
  {
    path: '/restablecer-contrasena',
    name: 'restablecer-contrasena',
    component: PasswordResetView
  },
  {
    path: '/dashboard',
    name: 'dashboard',
    component: () => import('../views/DashboardView.vue'),
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] }
  },
  {
    path: '/tareas',
    name: 'tareas',
    component: TareasView,
    meta: { requiresAuth: true }
  },
  {
    path: '/perfil',
    name: 'mi-perfil',
    component: PerfilView,
    meta: { requiresAuth: true }
  },
  {
    path: '/usuarios',
    name: 'usuarios',
    component: UsuariosView,
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] }
  },
  {
    path: '/plantillas-notificacion',
    name: 'plantillas-notificacion',
    component: () => import('../views/NotificationTemplatesView.vue'),
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] }
  },
  // HU2: Nueva ruta para gestionar el catálogo de habilidades
  {
    path: '/habilidades',
    name: 'habilidades',
    component: () => import('../views/HabilidadesView.vue'),
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] }
  },
  {
    path: '/usuarios/:id/perfil',
    name: 'perfil-voluntario',
    component: PerfilView,
    props: true,
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] }
  },
  {
    path: '/tareas/nueva',
    name: 'nueva-tarea',
    component: TareaFormView,
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'GESTOR_TAREAS'] }
  },
  {
    path: '/tareas/editar/:id',
    name: 'editar-tarea',
    component: TareaFormView,
    props: true,
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'GESTOR_TAREAS'] }
  },
  {
    path: '/voluntarios',
    name: 'voluntarios',
    component: VoluntariosView,
    meta: { requiresAuth: true }
  },
  {
    path: '/voluntarios/nuevo',
    name: 'nuevo-voluntario',
    component: VoluntarioFormView,
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'TI', 'GESTOR_TAREAS'] }
  },
  {
    path: '/voluntarios/editar/:id',
    name: 'editar-voluntario',
    component: VoluntarioFormView,
    props: true,
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'TI', 'GESTOR_TAREAS'] }
  },
  {
    path: '/voluntarios/:id/disponibilidad',
    name: 'disponibilidad-voluntario',
    component: () => import('../views/DisponibilidadView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/turnos',
    name: 'turnos',
    component: () => import('../views/TurnosView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/calendario-disponibilidad',
    name: 'calendario-disponibilidad',
    component: () => import('../views/CalendarioDisponibilidadView.vue'),
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'TI', 'GESTOR_TAREAS'] }
  },
  {
    path: '/turnos/calendario',
    name: 'calendario-turnos',
    component: () => import('../views/CalendarioTurnosView.vue'),
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'GESTOR_TAREAS'] }
  },
  {
    path: '/turnos/nuevo',
    name: 'nuevo-turno',
    component: () => import('../views/TurnoFormView.vue'),
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'GESTOR_TAREAS'] }
  },
  {
    path: '/turnos/:id/editar',
    name: 'editar-turno',
    component: () => import('../views/TurnoFormView.vue'),
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR', 'GESTOR_TAREAS'] }
  },
  // RF-45/46/47 (KAN-56/58): reportes de voluntarios, tareas y turnos, y su exportación a PDF y Excel
  {
    path: '/reportes',
    name: 'reportes',
    component: () => import('../views/ReportesView.vue'),
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] }
  },
  // HU1: Registro de Auditoría (solo para Administrador)
  {
    path: '/auditoria',
    name: 'auditoria',
    component: () => import('../views/AuditoriaView.vue'),
    meta: { requiresAuth: true, roles: ['ADMINISTRADOR'] }
  },
  // HU2: Visor de Logs Operativos (solo para personal TI)
  {
    path: '/logs-ti',
    name: 'logs-ti',
    component: () => import('../views/LogsTIView.vue'),
    meta: { requiresAuth: true, roles: ['TI'] }
  },
  // HU2: Gestión de parámetros técnicos y credenciales (solo para personal TI)
  {
    path: '/configuracion-ti',
    name: 'configuracion-ti',
    component: () => import('../views/ConfiguracionTIView.vue'),
    meta: { requiresAuth: true, roles: ['TI'] }
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0, behavior: 'smooth' }
  }
})

router.beforeEach((to) => {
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

export default router