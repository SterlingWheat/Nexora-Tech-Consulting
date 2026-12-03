<template>
  <section class="calh-pagina">
    <div class="calh-contenedor">
      <div class="calh-encabezado-superior">
        <div>
          <span class="calh-etiqueta">CALENDARIO DE HORARIOS DE VOLUNTARIOS</span>
          <h1>Visualiza y gestiona los <em>horarios mensuales.</em></h1>
          <p class="calh-descripcion">
            Consulta los patrones recurrentes de voluntarios activos y el historial de finalizados a lo largo del mes,
            registra o modifica horarios y controla la asistencia de los voluntarios.
          </p>
        </div>

        <div class="calh-acciones-principales">
          <button
            v-if="esAdministrador"
            type="button"
            class="calh-boton-asistencia-hoy"
            @click="abrirAsistenciaHoy"
          >
            Tomar asistencia de hoy
          </button>

          <button
            v-if="puedeGestionarHorarios"
            type="button"
            class="calh-boton-primario"
            @click="abrirNuevoHorario()"
          >
            + Registrar Horario
          </button>
        </div>
      </div>

      <div class="calh-filtros">
        <label class="calh-filtro">
          <span>Voluntario activo</span>
          <select v-model="idVoluntario">
            <option value="">Todos los activos</option>
            <option
              v-for="v in voluntariosActivos"
              :key="v.idVoluntario"
              :value="v.idVoluntario"
            >
              {{ v.nombre }} {{ v.apellido }}
            </option>
          </select>
        </label>

        <label class="calh-filtro">
          <span>Habilidad</span>
          <select v-model="habilidadId">
            <option value="">Todas</option>
            <option v-for="h in habilidades" :key="h.id" :value="h.id">
              {{ h.nombre }}
            </option>
          </select>
        </label>

        <label class="calh-filtro">
          <span>Día de la semana</span>
          <select v-model="diaFiltro">
            <option value="">Todos los días</option>
            <option v-for="d in DIAS_SEMANA" :key="d.valor" :value="d.valor">
              {{ d.etiqueta }}
            </option>
          </select>
        </label>
      </div>

      <div class="calh-navegacion">
        <button
          type="button"
          class="calh-nav-boton"
          aria-label="Mes anterior"
          @click="mesAnterior"
        >
          &larr;
        </button>
        <strong class="calh-mes-titulo">{{ etiquetaMes }}</strong>
        <button
          type="button"
          class="calh-nav-boton"
          aria-label="Mes siguiente"
          @click="mesSiguiente"
        >
          &rarr;
        </button>
        <button type="button" class="calh-hoy" @click="irAMesActual">
          Mes actual
        </button>
      </div>

      <div v-if="error" class="calh-error" role="alert">
        <span aria-hidden="true">&#9888;</span> {{ error }}
      </div>

      <div v-if="cargando" class="calh-mensaje">Cargando calendario mensual...</div>

      <div v-else class="calh-calendario-wrapper">
        <div class="calh-cabecera-semana" aria-hidden="true">
          <div v-for="nombreDia in CABECERA_DIAS" :key="nombreDia" class="calh-columna-dia">
            {{ nombreDia }}
          </div>
        </div>

        <div class="calh-grilla">
          <div
            v-for="n in espaciosInicialesMes"
            :key="`vacio-ini-${n}`"
            class="calh-dia calh-dia-vacio"
            aria-hidden="true"
          ></div>

          <div
            v-for="dia in diasMes"
            :key="aISO(dia)"
            class="calh-dia"
            :class="{
              'calh-dia-hoy': aISO(dia) === hoyISO,
              'calh-dia-asistencia-finalizada': tieneAsistenciaFinalizada(aISO(dia))
            }"
          >
            <div class="calh-dia-encabezado">
              <div class="calh-dia-titulo-grupo">
                <span>{{ etiquetaDiaCorto(dia) }}</span>
                <span
                  v-if="tieneAsistenciaFinalizada(aISO(dia))"
                  class="calh-badge-asistencia-dia"
                  title="Asistencia registrada y finalizada"
                >
                  &#10003; Asistencia
                </span>
              </div>

              <button
                v-if="puedeGestionarHorarios && !esDomingo(dia)"
                type="button"
                class="calh-btn-mini"
                :title="`Agregar horario para ${etiquetaDiaCorto(dia)}`"
                @click="abrirNuevoHorario(dia)"
              >
                +
              </button>
            </div>

            <p v-if="ocurrenciasDelDia(dia).length === 0" class="calh-sin-horarios">
              Sin horarios
            </p>

            <div
              v-for="occ in ocurrenciasDelDia(dia)"
              :key="`${occ.idHorario}-${occ.fecha}`"
              class="calh-tarjeta-horario"
              :class="{ 'calh-tarjeta-historica': Boolean(occ.historico) }"
            >
              <div class="calh-tarjeta-info">
                <div class="calh-tarjeta-nombre-fila">
                  <strong>{{ occ.nombreVoluntario }} {{ occ.apellidoVoluntario }}</strong>
                  <span v-if="occ.historico" class="calh-badge-historico">Anterior</span>
                </div>
                <span>{{ recortarHora(occ.horaInicio) }} &ndash; {{ recortarHora(occ.horaFin) }}</span>
                <small v-if="occ.observaciones" class="calh-obs">{{ occ.observaciones }}</small>
              </div>

              <div class="calh-tarjeta-acciones" v-if="!occ.historico">
                <button
                  v-if="puedeGestionarHorarios"
                  type="button"
                  class="calh-accion-btn"
                  @click="abrirEditarHorario(occ)"
                >
                  Editar
                </button>
                <button
                  v-if="esAdministrador && !esFechaFutura(occ.fecha)"
                  type="button"
                  class="calh-accion-btn calh-accion-asistencia"
                  @click="abrirAsistencia(occ)"
                >
                  Asistencia
                </button>
              </div>
            </div>
          </div>

          <div
            v-for="n in espaciosFinalesMes"
            :key="`vacio-fin-${n}`"
            class="calh-dia calh-dia-vacio"
            aria-hidden="true"
          ></div>
        </div>
      </div>
    </div>

    <HorarioFormModal
      :visible="modalHorarioVisible"
      :horario="horarioEnEdicion"
      :voluntarios="voluntariosActivos"
      :dia-por-defecto="diaPorDefectoModal"
      @close="cerrarModalHorario"
      @guardado="cargarCalendario"
    />

    <AsistenciaFormModal
      :visible="modalAsistenciaVisible"
      :ocurrencia="ocurrenciaParaAsistencia"
      @close="cerrarModalAsistencia"
      @guardada="cargarCalendario"
    />

    <AsistenciaDiariaModal
      :visible="modalAsistenciaDiariaVisible"
      :fecha="fechaAsistenciaDiaria"
      @close="cerrarModalAsistenciaDiaria"
      @guardada="cargarCalendario"
    />
  </section>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useAuthStore } from '../stores/authStore'
import { horarioService, DIAS_SEMANA } from '../services/horarioService'
import { voluntarioService } from '../services/voluntarioService'
import { habilidadService } from '../services/habilidadService'
import HorarioFormModal from '../components/HorarioFormModal.vue'
import AsistenciaFormModal from '../components/AsistenciaFormModal.vue'
import AsistenciaDiariaModal from '../components/AsistenciaDiariaModal.vue'

const CABECERA_DIAS = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom']

const authStore = useAuthStore()

const puedeGestionarHorarios = computed(() =>
  ['ADMINISTRADOR', 'GESTOR_TAREAS'].includes(authStore.rol)
)
const esAdministrador = computed(() => authStore.rol === 'ADMINISTRADOR')

const fechaActual = new Date()
const anio = ref(fechaActual.getFullYear())
const mes = ref(fechaActual.getMonth() + 1)

const voluntarios = ref([])
const habilidades = ref([])
const idVoluntario = ref('')
const habilidadId = ref('')
const diaFiltro = ref('')

const ocurrencias = ref([])
const diasConAsistenciaFinalizada = ref([])
const cargando = ref(true)
const error = ref('')

const modalHorarioVisible = ref(false)
const horarioEnEdicion = ref(null)
const diaPorDefectoModal = ref('')

const modalAsistenciaVisible = ref(false)
const ocurrenciaParaAsistencia = ref(null)

const modalAsistenciaDiariaVisible = ref(false)
const fechaAsistenciaDiaria = ref('')

const aISO = (d) => {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

const hoyISO = aISO(new Date())

const recortarHora = (h) => (h ? String(h).slice(0, 5) : '')

const esFechaFutura = (fechaIso) => fechaIso > hoyISO

const esDomingo = (d) => d.getDay() === 0

const tieneAsistenciaFinalizada = (iso) => diasConAsistenciaFinalizada.value.includes(iso)

const voluntariosActivos = computed(() =>
  voluntarios.value.filter((v) => {
    if (v.estado) return String(v.estado).toUpperCase() === 'ACTIVO' && v.activo !== false
    return Boolean(v.activo)
  })
)

const etiquetaMes = computed(() => {
  const d = new Date(anio.value, mes.value - 1, 1)
  return new Intl.DateTimeFormat('es-ES', { month: 'long', year: 'numeric' }).format(d)
})

const diasMes = computed(() => {
  const ultimoDia = new Date(anio.value, mes.value, 0).getDate()
  const lista = []
  for (let diaNum = 1; diaNum <= ultimoDia; diaNum++) {
    lista.push(new Date(anio.value, mes.value - 1, diaNum))
  }
  return lista
})

const espaciosInicialesMes = computed(() => {
  const primerDia = new Date(anio.value, mes.value - 1, 1).getDay()
  return primerDia === 0 ? 6 : primerDia - 1
})

const espaciosFinalesMes = computed(() => {
  const totalCeldas = espaciosInicialesMes.value + diasMes.value.length
  const resto = totalCeldas % 7
  return resto === 0 ? 0 : 7 - resto
})

const formateadorDia = new Intl.DateTimeFormat('es-ES', {
  weekday: 'short',
  day: 'numeric'
})

const etiquetaDiaCorto = (d) => formateadorDia.format(d)

const ocurrenciasDelDia = (dia) => {
  const iso = aISO(dia)
  return ocurrencias.value.filter((occ) => {
    if (occ.fecha !== iso) return false
    if (diaFiltro.value && occ.diaSemana !== diaFiltro.value) return false
    return true
  })
}

const mesAnterior = () => {
  if (mes.value === 1) {
    mes.value = 12
    anio.value -= 1
  } else {
    mes.value -= 1
  }
}

const mesSiguiente = () => {
  if (mes.value === 12) {
    mes.value = 1
    anio.value += 1
  } else {
    mes.value += 1
  }
}

const irAMesActual = () => {
  const ahora = new Date()
  anio.value = ahora.getFullYear()
  mes.value = ahora.getMonth() + 1
}

const diaSemanaDesdeFecha = (d) => {
  const jsDay = d.getDay()
  const mapa = ['DOMINGO', 'LUNES', 'MARTES', 'MIERCOLES', 'JUEVES', 'VIERNES', 'SABADO']
  return mapa[jsDay]
}

const abrirNuevoHorario = (dia = null) => {
  if (dia && esDomingo(dia)) return
  horarioEnEdicion.value = null
  const candidato = dia ? diaSemanaDesdeFecha(dia) : 'SABADO'
  diaPorDefectoModal.value = candidato === 'DOMINGO' ? 'SABADO' : candidato
  modalHorarioVisible.value = true
}

const abrirEditarHorario = (occ) => {
  horarioEnEdicion.value = {
    idHorario: occ.idHorario,
    idVoluntario: occ.idVoluntario,
    diaSemana: occ.diaSemana,
    horaInicio: occ.horaInicio,
    horaFin: occ.horaFin,
    activo: true,
    observaciones: occ.observaciones || ''
  }
  diaPorDefectoModal.value = ''
  modalHorarioVisible.value = true
}

const cerrarModalHorario = () => {
  modalHorarioVisible.value = false
  horarioEnEdicion.value = null
}

const abrirAsistencia = (occ) => {
  ocurrenciaParaAsistencia.value = occ
  modalAsistenciaVisible.value = true
}

const cerrarModalAsistencia = () => {
  modalAsistenciaVisible.value = false
  ocurrenciaParaAsistencia.value = null
}

const abrirAsistenciaHoy = () => {
  fechaAsistenciaDiaria.value = hoyISO
  modalAsistenciaDiariaVisible.value = true
}

const cerrarModalAsistenciaDiaria = () => {
  modalAsistenciaDiariaVisible.value = false
}

const cargarCatalogos = async () => {
  try {
    voluntarios.value = await voluntarioService.obtenerVoluntarios()
  } catch (err) {
    error.value = err.message
  }

  try {
    habilidades.value = await habilidadService.obtenerHabilidades()
  } catch {
    habilidades.value = []
  }
}

const cargarCalendario = async () => {
  cargando.value = true
  error.value = ''
  try {
    const respuesta = await horarioService.obtenerCalendarioMensual({
      anio: anio.value,
      mes: mes.value,
      idVoluntario: idVoluntario.value || undefined,
      habilidadId: habilidadId.value || undefined
    })
    ocurrencias.value = Array.isArray(respuesta?.ocurrencias) ? respuesta.ocurrencias : []
    diasConAsistenciaFinalizada.value = Array.isArray(respuesta?.diasConAsistenciaFinalizada)
      ? respuesta.diasConAsistenciaFinalizada.map((d) => String(d).slice(0, 10))
      : []
  } catch (err) {
    error.value = err.message
    ocurrencias.value = []
    diasConAsistenciaFinalizada.value = []
  } finally {
    cargando.value = false
  }
}

watch([anio, mes, idVoluntario, habilidadId], cargarCalendario)

onMounted(async () => {
  await cargarCatalogos()
  await cargarCalendario()
})
</script>

<style scoped>
.calh-pagina {
  min-height: calc(100vh - 94px);
  padding: 60px 24px 90px;
  background: radial-gradient(ellipse at 100% 0%, rgba(241, 205, 183, 0.25), transparent 42%), var(--crema-claro);
}

.calh-contenedor {
  width: min(1240px, 100%);
  margin: auto;
  padding: 46px min(4%, 56px);
  box-sizing: border-box;
  background: white;
  border-radius: 30px;
  box-shadow: 0 20px 60px rgba(81, 72, 62, 0.07);
}

.calh-encabezado-superior {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
  flex-wrap: wrap;
}

.calh-etiqueta {
  font-size: 10px;
  letter-spacing: 2.5px;
  font-weight: 700;
  color: var(--verde-oscuro);
}

.calh-contenedor h1 {
  margin: 14px 0 10px;
  font-family: "DM Serif Display", serif;
  font-size: clamp(32px, 3.6vw, 46px);
  font-weight: 400;
  color: var(--texto);
}

.calh-contenedor h1 em {
  color: var(--verde-oscuro);
}

.calh-descripcion {
  margin: 0;
  max-width: 680px;
  color: var(--texto-suave);
  font-size: 13px;
  line-height: 1.75;
}

.calh-acciones-principales {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
}

.calh-boton-asistencia-hoy {
  padding: 12px 20px;
  border: 1px solid var(--verde-oscuro);
  border-radius: 30px;
  background: #F1F5EC;
  color: var(--verde-oscuro);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, background 0.2s;
}

.calh-boton-asistencia-hoy:hover {
  transform: translateY(-2px);
  background: #E8F2E5;
}

.calh-boton-primario {
  padding: 12px 22px;
  border: none;
  border-radius: 30px;
  background: var(--verde-oscuro);
  color: white;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, background 0.2s;
}

.calh-boton-primario:hover {
  transform: translateY(-2px);
  background: var(--salvia);
}

.calh-filtros {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 24px;
}

.calh-filtro {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 190px;
  font-size: 12px;
  color: var(--texto-suave);
}

.calh-filtro select {
  padding: 10px 12px;
  background: var(--crema-claro);
  border: 1px solid var(--crema);
  border-radius: 10px;
  color: var(--texto);
  font-family: inherit;
  font-size: 13px;
}

.calh-navegacion {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-top: 26px;
}

.calh-nav-boton {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 1px solid var(--crema);
  background: var(--crema-claro);
  color: var(--verde-oscuro);
  cursor: pointer;
  font-size: 14px;
}

.calh-nav-boton:hover {
  background: var(--crema);
}

.calh-mes-titulo {
  min-width: 190px;
  text-align: center;
  text-transform: capitalize;
  color: var(--texto);
  font-size: 15px;
}

.calh-hoy {
  padding: 7px 14px;
  border-radius: 20px;
  border: 1px solid var(--crema);
  background: white;
  color: var(--texto-suave);
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
}

.calh-mensaje {
  padding: 40px;
  text-align: center;
  color: var(--texto-suave);
  font-size: 14px;
}

.calh-error {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 18px;
  padding: 12px 16px;
  border-radius: 12px;
  border: 1px solid #E9B0A5;
  background: #FFF0EB;
  color: #A34D41;
  font-size: 12px;
}

.calh-calendario-wrapper {
  margin-top: 24px;
}

.calh-cabecera-semana {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 8px;
}

.calh-columna-dia {
  text-align: center;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.6px;
  text-transform: uppercase;
  color: var(--texto-suave);
  padding: 6px 0;
}

.calh-grilla {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 10px;
}

.calh-dia {
  min-height: 145px;
  padding: 10px;
  border-radius: 14px;
  background: var(--crema-claro);
  border: 1px solid var(--crema);
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.calh-dia-vacio {
  background: rgba(252, 248, 243, 0.45);
  border: 1px dashed var(--crema);
}

.calh-dia-hoy {
  border-color: var(--verde-oscuro);
  background: #fbfdf9;
}

.calh-dia-asistencia-finalizada {
  border-color: #6B8E5E;
  box-shadow: inset 0 3px 0 #50704B;
}

.calh-dia-encabezado {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  font-weight: 700;
  color: var(--verde-oscuro);
  text-transform: capitalize;
}

.calh-dia-titulo-grupo {
  display: flex;
  align-items: center;
  gap: 5px;
  flex-wrap: wrap;
}

.calh-badge-asistencia-dia {
  padding: 2px 6px;
  border-radius: 999px;
  background: #E8F2E5;
  color: #50704B;
  font-size: 9px;
  font-weight: 700;
  text-transform: none;
}

.calh-btn-mini {
  width: 20px;
  height: 20px;
  flex-shrink: 0;
  border-radius: 50%;
  border: 1px solid var(--salvia-claro);
  background: white;
  color: var(--verde-oscuro);
  font-size: 12px;
  font-weight: 700;
  line-height: 1;
  cursor: pointer;
}

.calh-btn-mini:hover {
  background: var(--crema);
}

.calh-sin-horarios {
  margin: 4px 0 0;
  font-size: 11px;
  color: var(--texto-suave);
}

.calh-tarjeta-horario {
  padding: 8px;
  border-radius: 10px;
  background: white;
  border: 1px solid var(--crema);
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.calh-tarjeta-historica {
  background: #EFEFED;
  border-color: #D6D4D0;
  color: var(--texto-suave);
}

.calh-tarjeta-nombre-fila {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 4px;
}

.calh-badge-historico {
  padding: 1px 6px;
  border-radius: 8px;
  background: #DCDAD5;
  color: #5E5B55;
  font-size: 9px;
  font-weight: 700;
  flex-shrink: 0;
}

.calh-tarjeta-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 11px;
  color: var(--texto);
}

.calh-tarjeta-historica .calh-tarjeta-info {
  color: var(--texto-suave);
}

.calh-tarjeta-info span {
  color: var(--texto-suave);
}

.calh-obs {
  color: var(--texto-suave);
  font-size: 10px;
}

.calh-tarjeta-acciones {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
}

.calh-accion-btn {
  padding: 3px 7px;
  border-radius: 6px;
  border: 1px solid var(--salvia-claro);
  background: transparent;
  color: var(--texto);
  font-size: 10px;
  font-weight: 600;
  cursor: pointer;
}

.calh-accion-btn:hover {
  background: var(--crema);
}

.calh-accion-asistencia {
  border-color: #50704B;
  color: #50704B;
}

.calh-accion-asistencia:hover {
  background: #E8F2E5;
}

@media (max-width: 960px) {
  .calh-cabecera-semana,
  .calh-dia-vacio {
    display: none;
  }

  .calh-grilla {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 600px) {
  .calh-contenedor {
    padding: 32px 18px;
  }
  .calh-grilla {
    grid-template-columns: 1fr;
  }
}
</style>