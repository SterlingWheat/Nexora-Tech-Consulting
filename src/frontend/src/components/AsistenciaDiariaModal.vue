<template>
  <div v-if="visible" class="modal-overlay" @click.self="cerrar">
    <div class="modal-contenido modal-ancho" role="dialog" aria-modal="true" aria-labelledby="asistencia-diaria-titulo">
      <div class="modal-encabezado">
        <div>
          <h2 id="asistencia-diaria-titulo">Asistencia del Día</h2>
          <p class="modal-subtitulo">
            Fecha: <strong>{{ formatearFecha(fechaEfectiva) }}</strong>
            <span v-if="diaFinalizado" class="badge-finalizada">Asistencia Finalizada</span>
            <span v-else-if="hayBorradorGuardado" class="badge-borrador">Borrador guardado</span>
          </p>
        </div>
        <button class="btn-cerrar" type="button" aria-label="Cerrar" @click="cerrar">&times;</button>
      </div>

      <div v-if="diaFinalizado" class="aviso-bloqueado" role="status">
        La asistencia de este día ya fue registrada y finalizada. Los registros son definitivos y no pueden modificarse.
      </div>

      <div v-if="error" class="modal-error" role="alert">{{ error }}</div>

      <div v-if="cargando" class="modal-mensaje">Cargando voluntarios programados para el día...</div>

      <div v-else-if="filas.length === 0" class="modal-mensaje">
        No hay voluntarios programados en el horario para esta fecha dentro de su periodo de participación.
      </div>

      <div v-else class="tabla-asistencia-contenedor">
        <table class="tabla-asistencia">
          <thead>
            <tr>
              <th>Voluntario</th>
              <th>Horario</th>
              <th>Estado</th>
              <th>Entrada / Salida</th>
              <th>Observaciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(fila, idx) in filas" :key="`${fila.idVoluntario}-${fila.idHorario}`">
              <td>
                <strong>{{ fila.nombreVoluntario }} {{ fila.apellidoVoluntario }}</strong>
                <small v-if="fila.fechaConclusion" class="vol-salida-tag">
                  Salida: {{ formatearFecha(fila.fechaConclusion) }}
                </small>
              </td>
              <td>
                <span>{{ recortarHora(fila.horaInicioProgramada) }} &ndash; {{ recortarHora(fila.horaFinProgramada) }}</span>
              </td>
              <td>
                <select
                  :id="`estado-asistencia-${idx}`"
                  v-model="fila.estadoAsistencia"
                  :disabled="diaFinalizado || guardando"
                  aria-label="Estado de asistencia"
                >
                  <option
                    v-for="est in ESTADOS_ASISTENCIA_DIARIA"
                    :key="est.valor"
                    :value="est.valor"
                  >
                    {{ est.etiqueta }}
                  </option>
                </select>
              </td>
              <td>
                <div class="horas-grupo">
                  <input
                    v-model="fila.horaEntrada"
                    type="time"
                    :disabled="diaFinalizado || guardando"
                    aria-label="Hora de entrada"
                  />
                  <span>&ndash;</span>
                  <input
                    v-model="fila.horaSalida"
                    type="time"
                    :disabled="diaFinalizado || guardando"
                    aria-label="Hora de salida"
                  />
                </div>
              </td>
              <td>
                <input
                  v-model="fila.observaciones"
                  type="text"
                  maxlength="1000"
                  placeholder="Observación..."
                  :disabled="diaFinalizado || guardando"
                  aria-label="Observaciones"
                />
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="modal-acciones">
        <button class="btn-cancelar" type="button" :disabled="guardando" @click="cerrar">
          Cerrar
        </button>

        <template v-if="!diaFinalizado && filas.length > 0">
          <button
            class="btn-borrador"
            type="button"
            :disabled="guardando"
            @click="guardarBorrador"
          >
            {{ guardando ? 'Guardando...' : 'Guardar borrador' }}
          </button>

          <button
            class="btn-guardar"
            type="button"
            :disabled="guardando"
            @click="solicitarConfirmacionFinalizar"
          >
            {{ guardando ? 'Registrando...' : 'Registrar asistencia' }}
          </button>
        </template>
      </div>
    </div>

    <!-- Modal de confirmación irreversible previo a finalizar -->
    <div
      v-if="confirmacionVisible"
      class="confirm-overlay"
      @click.self="cancelarConfirmacion"
    >
      <div class="confirm-contenido" role="alertdialog" aria-modal="true" aria-labelledby="confirm-asistencia-titulo">
        <h3 id="confirm-asistencia-titulo">¿Confirmar registro definitivo?</h3>
        <p>
          Una vez que registres y finalices la asistencia del día
          <strong>{{ formatearFecha(fechaEfectiva) }}</strong>, los cambios serán definitivos y no podrán revertirse ni modificarse posteriormente.
        </p>
        <div class="modal-acciones">
          <button class="btn-cancelar" type="button" :disabled="guardando" @click="cancelarConfirmacion">
            Cancelar
          </button>
          <button class="btn-guardar" type="button" :disabled="guardando" @click="confirmarYFinalizar">
            {{ guardando ? 'Registrando...' : 'Confirmar y finalizar' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { asistenciaService, ESTADOS_ASISTENCIA_DIARIA } from '../services/asistenciaService'

const props = defineProps({
  visible: { type: Boolean, default: false },
  fecha: { type: String, default: '' }
})

const emit = defineEmits(['close', 'guardada'])

const filas = ref([])
const cargando = ref(false)
const guardando = ref(false)
const error = ref('')
const confirmacionVisible = ref(false)

const hoyLocalISO = () => {
  const d = new Date()
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

const fechaEfectiva = computed(() => props.fecha || hoyLocalISO())

const recortarHora = (h) => (h ? String(h).slice(0, 5) : '')

const formatearFecha = (iso) => {
  if (!iso) return ''
  const partes = String(iso).slice(0, 10).split('-')
  return partes.length === 3 ? `${partes[2]}/${partes[1]}/${partes[0]}` : iso
}

const diaFinalizado = computed(() =>
  filas.value.length > 0 && filas.value.every((f) => Boolean(f.finalizada))
)

const hayBorradorGuardado = computed(() =>
  !diaFinalizado.value && filas.value.some((f) => Boolean(f.idAsistencia))
)

const normalizarEstadoValido = (estado) => {
  const est = String(estado || '').trim().toUpperCase()
  const permitidos = ESTADOS_ASISTENCIA_DIARIA.map((e) => e.valor)
  return permitidos.includes(est) ? est : 'PRESENTE'
}

const cargarAsistenciaDia = async () => {
  cargando.value = true
  error.value = ''
  confirmacionVisible.value = false
  try {
    const data = await asistenciaService.obtenerPorDia(fechaEfectiva.value)
    const lista = Array.isArray(data) ? data : []
    filas.value = lista.map((item) => ({
      idAsistencia: item.idAsistencia ?? null,
      idVoluntario: item.idVoluntario,
      nombreVoluntario: item.nombreVoluntario || '',
      apellidoVoluntario: item.apellidoVoluntario || '',
      fechaConclusion: item.fechaConclusion || null,
      idHorario: item.idHorario,
      horaInicioProgramada: item.horaInicioProgramada || item.horaInicio || '',
      horaFinProgramada: item.horaFinProgramada || item.horaFin || '',
      estadoAsistencia: normalizarEstadoValido(item.estadoAsistencia),
      horaEntrada: recortarHora(item.horaEntrada),
      horaSalida: recortarHora(item.horaSalida),
      observaciones: item.observaciones || '',
      finalizada: Boolean(item.finalizada)
    }))
  } catch (err) {
    error.value = err.message || 'Error al cargar la asistencia del día.'
    filas.value = []
  } finally {
    cargando.value = false
  }
}

watch(
  () => props.visible,
  async (abierto) => {
    if (abierto) {
      await cargarAsistenciaDia()
    } else {
      confirmacionVisible.value = false
      error.value = ''
    }
  },
  { immediate: true }
)

const validarFilas = () => {
  for (const fila of filas.value) {
    if (!fila.estadoAsistencia) {
      return 'Debes seleccionar un estado para cada voluntario.'
    }
    if (fila.horaEntrada && fila.horaSalida && fila.horaSalida <= fila.horaEntrada) {
      return `La hora de salida debe ser posterior a la hora de entrada para ${fila.nombreVoluntario} ${fila.apellidoVoluntario}.`.trim()
    }
  }
  return ''
}

const persistirAsistencia = async (finalizar) => {
  error.value = validarFilas()
  if (error.value) {
    confirmacionVisible.value = false
    return
  }

  guardando.value = true
  error.value = ''
  try {
    const payload = {
      fecha: fechaEfectiva.value,
      finalizar: Boolean(finalizar),
      registros: filas.value.map((f) => ({
        idVoluntario: Number(f.idVoluntario),
        idHorario: Number(f.idHorario),
        estadoAsistencia: f.estadoAsistencia,
        horaEntrada: f.horaEntrada || null,
        horaSalida: f.horaSalida || null,
        observaciones: f.observaciones ? f.observaciones.trim() || null : null
      }))
    }

    await asistenciaService.guardarDiaria(payload)
    confirmacionVisible.value = false
    emit('guardada', { fecha: fechaEfectiva.value, finalizada: Boolean(finalizar) })
    emit('close')
  } catch (err) {
    error.value = err.message || 'No se pudo guardar la asistencia del día.'
    confirmacionVisible.value = false
  } finally {
    guardando.value = false
  }
}

const guardarBorrador = () => persistirAsistencia(false)

const solicitarConfirmacionFinalizar = () => {
  error.value = validarFilas()
  if (error.value) return
  confirmacionVisible.value = true
}

const cancelarConfirmacion = () => {
  if (!guardando.value) {
    confirmacionVisible.value = false
  }
}

const confirmarYFinalizar = () => persistirAsistencia(true)

const cerrar = () => {
  if (!guardando.value) {
    confirmacionVisible.value = false
    emit('close')
  }
}
</script>

<style scoped>
.modal-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 18px;
  background: rgba(81, 72, 62, 0.4);
  backdrop-filter: blur(2px);
}

.modal-contenido {
  width: min(500px, 100%);
  max-height: 90vh;
  overflow-y: auto;
  padding: 28px 30px;
  border-radius: 24px;
  background: white;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.12);
}

.modal-ancho {
  width: min(920px, 96%);
}

.modal-encabezado {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 14px;
  margin-bottom: 16px;
}

.modal-encabezado h2 {
  margin: 0;
  font-family: "DM Serif Display", serif;
  font-size: 26px;
  font-weight: 400;
  color: var(--texto);
}

.modal-subtitulo {
  margin: 6px 0 0;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 13px;
  color: var(--texto-suave);
}

.vol-salida-tag {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: var(--texto-suave);
}

.badge-finalizada {
  padding: 3px 10px;
  border-radius: 20px;
  background: #E8F2E5;
  color: #50704B;
  font-size: 11px;
  font-weight: 700;
}

.badge-borrador {
  padding: 3px 10px;
  border-radius: 20px;
  background: #FFF7EE;
  color: #8A5A36;
  font-size: 11px;
  font-weight: 700;
}

.aviso-bloqueado {
  padding: 12px 14px;
  margin-bottom: 16px;
  border-radius: 12px;
  border: 1px solid var(--salvia-claro);
  background: #F1F5EC;
  color: #50704B;
  font-size: 12px;
  font-weight: 600;
}

.btn-cerrar {
  border: none;
  background: transparent;
  font-size: 28px;
  line-height: 1;
  color: var(--texto-suave);
  cursor: pointer;
}

.btn-cerrar:hover {
  color: var(--texto);
}

.modal-error {
  padding: 12px;
  margin-bottom: 16px;
  border-radius: 10px;
  border: 1px solid #E9B0A5;
  background: #FFF0EB;
  color: #A34D41;
  font-size: 12px;
}

.modal-mensaje {
  padding: 32px 16px;
  text-align: center;
  font-size: 13px;
  color: var(--texto-suave);
}

.tabla-asistencia-contenedor {
  overflow-x: auto;
  margin-bottom: 22px;
  border: 1px solid var(--crema);
  border-radius: 14px;
}

.tabla-asistencia {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}

.tabla-asistencia th {
  padding: 12px 14px;
  background: var(--crema-claro);
  color: var(--texto-suave);
  font-size: 11px;
  font-weight: 700;
  white-space: nowrap;
}

.tabla-asistencia td {
  padding: 12px 14px;
  border-top: 1px solid var(--crema);
  font-size: 13px;
  color: var(--texto);
  vertical-align: middle;
}

.tabla-asistencia select,
.tabla-asistencia input[type="time"],
.tabla-asistencia input[type="text"] {
  padding: 8px 10px;
  border: 1px solid var(--crema);
  border-radius: 10px;
  background: var(--crema-claro);
  font-family: inherit;
  font-size: 12px;
  color: var(--texto);
  outline: none;
}

.tabla-asistencia input[type="text"] {
  width: 100%;
  min-width: 150px;
  box-sizing: border-box;
}

.horas-grupo {
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}

.modal-acciones {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  flex-wrap: wrap;
}

.btn-cancelar {
  padding: 11px 18px;
  border: none;
  background: transparent;
  color: var(--texto-suave);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.btn-cancelar:hover {
  color: var(--texto);
}

.btn-borrador {
  padding: 11px 20px;
  border: 1px solid var(--verde-oscuro);
  border-radius: 30px;
  background: white;
  color: var(--verde-oscuro);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.btn-borrador:hover:not(:disabled) {
  background: #F1F5EC;
}

.btn-borrador:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-guardar {
  padding: 11px 22px;
  border: none;
  border-radius: 30px;
  background: var(--verde-oscuro);
  color: white;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.btn-guardar:hover:not(:disabled) {
  background: var(--salvia);
}

.btn-guardar:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.confirm-overlay {
  position: fixed;
  inset: 0;
  z-index: 1050;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 18px;
  background: rgba(81, 72, 62, 0.52);
}

.confirm-contenido {
  width: min(440px, 100%);
  padding: 26px 28px;
  border-radius: 20px;
  background: white;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.18);
}

.confirm-contenido h3 {
  margin: 0 0 10px;
  font-family: "DM Serif Display", serif;
  font-size: 22px;
  font-weight: 400;
  color: var(--texto);
}

.confirm-contenido p {
  margin: 0 0 20px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--texto-suave);
}
</style>