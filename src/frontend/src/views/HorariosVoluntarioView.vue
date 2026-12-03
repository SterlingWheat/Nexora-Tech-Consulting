<template>
  <section class="horv-pagina">
    <div class="horv-contenedor">
      <button type="button" class="horv-volver" @click="volver">
        &larr; Volver a voluntarios
      </button>

      <span class="horv-etiqueta">HORARIOS E HISTORIAL DE ASISTENCIA</span>
      <h1>
        Gestión de <em>horarios y asistencia.</em>
      </h1>
      <p class="horv-descripcion" v-if="voluntario">
        Voluntario: <strong>{{ voluntario.nombre }} {{ voluntario.apellido }}</strong>
        &middot; Estado: <strong>{{ voluntario.estado }}</strong>
      </p>

      <div v-if="cargando" class="horv-mensaje">Cargando información del voluntario...</div>

      <template v-else>
        <div v-if="error" class="horv-error" role="alert">
          <span aria-hidden="true">&#9888;</span> {{ error }}
        </div>

        <!-- Patrones recurrentes de horario -->
        <section class="horv-seccion">
          <div class="horv-seccion-cabecera">
            <div>
              <h2>Horarios asignados (patrón semanal)</h2>
              <p>
                <template v-if="voluntarioActivo">
                  Registra o modifica los días y horas recurrentes para este voluntario activo.
                </template>
                <template v-else>
                  Los horarios de periodos finalizados son únicamente históricos y no admiten modificaciones ni reactivación.
                </template>
              </p>
            </div>
            <button
              v-if="puedeGestionarHorarios && voluntarioActivo"
              type="button"
              class="horv-boton-nuevo"
              @click="abrirNuevoHorario"
            >
              + Nuevo Horario
            </button>
          </div>

          <p v-if="horarios.length === 0" class="horv-vacio">
            No hay horarios registrados para este voluntario.
          </p>

          <div v-else class="horv-tabla-contenedor">
            <table class="horv-tabla">
              <thead>
                <tr>
                  <th>Día</th>
                  <th>Horario</th>
                  <th>Periodo (Inicio – Fin)</th>
                  <th>Observaciones</th>
                  <th>Estado</th>
                  <th v-if="puedeGestionarHorarios">Acciones</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="h in horarios"
                  :key="h.idHorario"
                  :class="{ 'fila-historica': esHorarioHistorico(h) }"
                >
                  <td><strong>{{ etiquetaDia(h.diaSemana) }}</strong></td>
                  <td>{{ recortarHora(h.horaInicio) }} &ndash; {{ recortarHora(h.horaFin) }}</td>
                  <td>
                    <div class="horv-periodo">
                      <span><strong>Inicio:</strong> {{ formatearFecha(inicioEfectivoHorario(h)) || '—' }}</span>
                      <span><strong>Fin:</strong> {{ formatearFecha(finEfectivoHorario(h)) || 'Vigente' }}</span>
                    </div>
                  </td>
                  <td>{{ h.observaciones || '&mdash;' }}</td>
                  <td>
                    <span
                      :class="[
                        'horv-badge',
                        esHorarioHistorico(h) ? 'badge-historico' : (h.activo ? 'badge-activo' : 'badge-inactivo')
                      ]"
                    >
                      {{ esHorarioHistorico(h) ? 'Historial (Finalizado)' : (h.activo ? 'Activo' : 'Inactivo') }}
                    </span>
                  </td>
                  <td v-if="puedeGestionarHorarios" class="horv-acciones">
                    <template v-if="!esHorarioHistorico(h)">
                      <button
                        type="button"
                        class="horv-btn"
                        :disabled="!voluntarioActivo"
                        @click="abrirEditarHorario(h)"
                      >
                        Editar
                      </button>
                      <button
                        type="button"
                        class="horv-btn"
                        :disabled="!voluntarioActivo && !h.activo"
                        @click="alternarEstadoHorario(h)"
                      >
                        {{ h.activo ? 'Desactivar' : 'Activar' }}
                      </button>
                    </template>
                    <span v-else class="horv-texto-finalizado">Solo historial</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <!-- Historial persistente de asistencia -->
        <section class="horv-seccion">
          <div class="horv-seccion-cabecera">
            <div>
              <h2>Historial de asistencia</h2>
              <p>
                Registro histórico conservado sin pérdida aunque el voluntario cambie de estado o finalice su periodo.
              </p>
            </div>
          </div>

          <div class="horv-filtros-historial">
            <label>
              Desde
              <input v-model="filtroDesde" type="date" />
            </label>
            <label>
              Hasta
              <input v-model="filtroHasta" type="date" />
            </label>
            <button
              v-if="filtroDesde || filtroHasta"
              type="button"
              class="horv-btn"
              @click="limpiarFiltrosHistorial"
            >
              Limpiar
            </button>
          </div>

          <p v-if="historial.length === 0" class="horv-vacio">
            No existen registros de asistencia para los filtros seleccionados.
          </p>

          <div v-else class="horv-tabla-contenedor">
            <table class="horv-tabla">
              <thead>
                <tr>
                  <th>Fecha</th>
                  <th>Día / Programado</th>
                  <th>Estado</th>
                  <th>Entrada / Salida</th>
                  <th>Observaciones</th>
                  <th v-if="esAdministrador">Acciones</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="a in historial" :key="a.idAsistencia">
                  <td><strong>{{ formatearFecha(a.fechaAsistencia) }}</strong></td>
                  <td>
                    {{ etiquetaDia(a.diaSemana) }}
                    <small class="horv-sub">
                      ({{ recortarHora(a.horaInicioProgramada) }} &ndash; {{ recortarHora(a.horaFinProgramada) }})
                    </small>
                  </td>
                  <td>
                    <span :class="['horv-badge', claseAsistencia(a.estadoAsistencia)]">
                      {{ etiquetaEstadoAsistencia(a.estadoAsistencia) }}
                    </span>
                  </td>
                  <td>
                    {{ a.horaEntrada ? recortarHora(a.horaEntrada) : '&mdash;' }}
                    /
                    {{ a.horaSalida ? recortarHora(a.horaSalida) : '&mdash;' }}
                  </td>
                  <td>{{ a.observaciones || '&mdash;' }}</td>
                  <td v-if="esAdministrador">
                    <span v-if="a.finalizada" class="horv-texto-finalizado">Finalizada</span>
                    <button
                      v-else
                      type="button"
                      class="horv-btn"
                      @click="abrirEditarAsistencia(a)"
                    >
                      Editar asistencia
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </template>
    </div>

    <HorarioFormModal
      :visible="modalHorarioVisible"
      :horario="horarioSeleccionado"
      :voluntarios="voluntario ? [voluntario] : []"
      :id-voluntario-fijo="Number(idVoluntario)"
      @close="cerrarModalHorario"
      @guardado="cargarTodo"
    />

    <AsistenciaFormModal
      :visible="modalAsistenciaVisible"
      :asistencia="asistenciaSeleccionada"
      @close="cerrarModalAsistencia"
      @guardada="cargarTodo"
    />
  </section>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/authStore'
import { voluntarioService } from '../services/voluntarioService'
import { horarioService, DIAS_SEMANA } from '../services/horarioService'
import { asistenciaService } from '../services/asistenciaService'
import HorarioFormModal from '../components/HorarioFormModal.vue'
import AsistenciaFormModal from '../components/AsistenciaFormModal.vue'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const idVoluntario = route.params.id

const puedeGestionarHorarios = computed(() =>
  ['ADMINISTRADOR', 'GESTOR_TAREAS'].includes(authStore.rol)
)
const esAdministrador = computed(() => authStore.rol === 'ADMINISTRADOR')

const voluntario = ref(null)
const horarios = ref([])
const historial = ref([])
const cargando = ref(true)
const error = ref('')

const filtroDesde = ref('')
const filtroHasta = ref('')

const modalHorarioVisible = ref(false)
const horarioSeleccionado = ref(null)

const modalAsistenciaVisible = ref(false)
const asistenciaSeleccionada = ref(null)

const voluntarioActivo = computed(() => {
  if (!voluntario.value) return false
  if (voluntario.value.estado) return String(voluntario.value.estado).toUpperCase() === 'ACTIVO'
  return Boolean(voluntario.value.activo)
})

const esHorarioHistorico = (h) => {
  if (!h) return false
  if (h.fechaFinVigencia) return true
  if (voluntario.value && String(voluntario.value.estado || '').toUpperCase() === 'FINALIZADO') {
    return true
  }
  return false
}

const inicioEfectivoHorario = (h) =>
  h?.fechaInicioVigencia || voluntario.value?.fechaIngreso || (h?.fechaCreacion ? String(h.fechaCreacion).slice(0, 10) : '')

const finEfectivoHorario = (h) =>
  h?.fechaFinVigencia || (String(voluntario.value?.estado || '').toUpperCase() === 'FINALIZADO' ? voluntario.value?.fechaConclusion : '')

const etiquetaDia = (dia) =>
  DIAS_SEMANA.find((d) => d.valor === dia)?.etiqueta || dia || ''

const recortarHora = (h) => (h ? String(h).slice(0, 5) : '')

const formatearFecha = (iso) => {
  if (!iso) return ''
  const partes = String(iso).slice(0, 10).split('-')
  return partes.length === 3 ? `${partes[2]}/${partes[1]}/${partes[0]}` : iso
}

const etiquetaEstadoAsistencia = (estado) => {
  const est = String(estado || '').toUpperCase()
  if (est === 'PRESENTE') return 'Presente'
  if (est === 'FALTA' || est === 'AUSENTE') return 'Falta'
  if (est === 'JUSTIFICADO') return 'Justificado'
  if (est === 'TARDANZA') return 'Tardanza'
  return estado || ''
}

const claseAsistencia = (estado) => {
  const est = String(estado || '').toUpperCase()
  if (est === 'PRESENTE') return 'badge-activo'
  if (est === 'FALTA' || est === 'AUSENTE') return 'badge-inactivo'
  if (est === 'TARDANZA') return 'badge-tardanza'
  return 'badge-justificado'
}

const cargarHistorial = async () => {
  historial.value = await asistenciaService.obtenerHistorialVoluntario(
    idVoluntario,
    filtroDesde.value || undefined,
    filtroHasta.value || undefined
  )
}

const cargarTodo = async () => {
  cargando.value = true
  error.value = ''
  try {
    const [datosVol, listaHorarios] = await Promise.all([
      voluntarioService.obtenerVoluntario(idVoluntario),
      horarioService.listarPorVoluntario(idVoluntario)
    ])
    voluntario.value = datosVol
    horarios.value = Array.isArray(listaHorarios) ? listaHorarios : []
    await cargarHistorial()
  } catch (err) {
    error.value = err.message
  } finally {
    cargando.value = false
  }
}

watch([filtroDesde, filtroHasta], async () => {
  if (cargando.value) return
  try {
    error.value = ''
    await cargarHistorial()
  } catch (err) {
    error.value = err.message
  }
})

const abrirNuevoHorario = () => {
  horarioSeleccionado.value = null
  modalHorarioVisible.value = true
}

const abrirEditarHorario = (h) => {
  if (esHorarioHistorico(h)) return
  horarioSeleccionado.value = { ...h }
  modalHorarioVisible.value = true
}

const cerrarModalHorario = () => {
  modalHorarioVisible.value = false
  horarioSeleccionado.value = null
}

const alternarEstadoHorario = async (h) => {
  if (esHorarioHistorico(h)) return
  error.value = ''
  try {
    await horarioService.cambiarEstado(h.idHorario, !h.activo)
    await cargarTodo()
  } catch (err) {
    error.value = err.message
  }
}

const abrirEditarAsistencia = (a) => {
  asistenciaSeleccionada.value = { ...a }
  modalAsistenciaVisible.value = true
}

const cerrarModalAsistencia = () => {
  modalAsistenciaVisible.value = false
  asistenciaSeleccionada.value = null
}

const limpiarFiltrosHistorial = () => {
  filtroDesde.value = ''
  filtroHasta.value = ''
}

const volver = () => router.push('/voluntarios')

onMounted(cargarTodo)
</script>

<style scoped>
.horv-pagina {
  min-height: calc(100vh - 94px);
  padding: 60px 24px 90px;
  background: radial-gradient(ellipse at 100% 0%, rgba(241, 205, 183, 0.25), transparent 42%), var(--crema-claro);
}

.horv-contenedor {
  width: min(1040px, 100%);
  margin: auto;
  padding: 46px min(5%, 56px);
  box-sizing: border-box;
  background: white;
  border-radius: 30px;
  box-shadow: 0 20px 60px rgba(81, 72, 62, 0.07);
}

.horv-volver {
  border: none;
  background: transparent;
  color: var(--texto-suave);
  font-size: 12px;
  cursor: pointer;
  padding: 0;
  margin-bottom: 14px;
}

.horv-volver:hover {
  color: var(--verde-oscuro);
}

.horv-etiqueta {
  font-size: 10px;
  letter-spacing: 2.5px;
  font-weight: 700;
  color: var(--verde-oscuro);
}

.horv-contenedor h1 {
  margin: 14px 0 10px;
  font-family: "DM Serif Display", serif;
  font-size: clamp(32px, 3.6vw, 44px);
  font-weight: 400;
  color: var(--texto);
}

.horv-contenedor h1 em {
  color: var(--verde-oscuro);
}

.horv-descripcion {
  color: var(--texto-suave);
  font-size: 13px;
  margin: 0 0 24px;
}

.horv-seccion {
  margin-top: 32px;
  padding-top: 24px;
  border-top: 1px solid var(--crema);
}

.horv-seccion-cabecera {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.horv-seccion-cabecera h2 {
  margin: 0;
  font-family: "DM Serif Display", serif;
  font-size: 24px;
  font-weight: 400;
  color: var(--texto);
}

.horv-seccion-cabecera p {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--texto-suave);
}

.horv-boton-nuevo {
  padding: 11px 20px;
  border: none;
  border-radius: 30px;
  background: var(--verde-oscuro);
  color: white;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.horv-boton-nuevo:hover {
  background: var(--salvia);
}

.horv-filtros-historial {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  align-items: flex-end;
  margin-bottom: 18px;
}

.horv-filtros-historial label {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 12px;
  color: var(--texto-suave);
}

.horv-filtros-historial input {
  padding: 9px 12px;
  border-radius: 10px;
  border: 1px solid var(--crema);
  background: var(--crema-claro);
  color: var(--texto);
  font-family: inherit;
  font-size: 13px;
}

.horv-tabla-contenedor {
  overflow-x: auto;
}

.horv-tabla {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}

.horv-tabla th {
  padding: 13px 14px;
  background: var(--crema-claro);
  color: var(--texto-suave);
  font-size: 11px;
  font-weight: 700;
}

.horv-tabla td {
  padding: 14px;
  border-bottom: 1px solid var(--crema);
  font-size: 13px;
  color: var(--texto);
}

.fila-historica td {
  color: var(--texto-suave);
  background: #F6F5F3;
}

.horv-periodo {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 12px;
}

.horv-sub {
  display: block;
  color: var(--texto-suave);
  font-size: 11px;
}

.horv-badge {
  display: inline-flex;
  padding: 5px 11px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 700;
}

.badge-activo {
  background: #E8F2E5;
  color: #50704B;
}

.badge-inactivo {
  background: #FFF0EB;
  color: #A34D41;
}

.badge-historico {
  background: #ECEAE6;
  color: #6E6A63;
}

.badge-tardanza {
  background: #FFF7EE;
  color: #8A5A36;
}

.badge-justificado {
  background: #D9E5F2;
  color: #4B6E91;
}

.horv-texto-finalizado {
  font-size: 12px;
  font-weight: 600;
  color: var(--texto-suave);
}

.horv-acciones {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.horv-btn {
  padding: 7px 12px;
  border-radius: 9px;
  border: 1px solid var(--salvia-claro);
  background: transparent;
  color: var(--texto);
  font-size: 12px;
  cursor: pointer;
}

.horv-btn:hover:not(:disabled) {
  background: var(--crema);
}

.horv-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.horv-mensaje,
.horv-vacio {
  padding: 28px 16px;
  text-align: center;
  color: var(--texto-suave);
  font-size: 13px;
}

.horv-error {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
  padding: 12px 16px;
  border-radius: 12px;
  border: 1px solid #E9B0A5;
  background: #FFF0EB;
  color: #A34D41;
  font-size: 12px;
}
</style>