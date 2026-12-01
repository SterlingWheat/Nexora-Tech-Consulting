<template>
  <div v-if="visible" class="modal-overlay" @click.self="cerrar">
    <div class="modal-contenido" role="dialog" aria-modal="true" aria-labelledby="asistencia-modal-titulo">
      <div class="modal-encabezado">
        <h2 id="asistencia-modal-titulo">
          {{ esEdicion ? 'Actualizar Asistencia' : 'Control de Asistencia' }}
        </h2>
        <button class="btn-cerrar" type="button" aria-label="Cerrar" @click="cerrar">&times;</button>
      </div>

      <div v-if="resumenContexto" class="modal-resumen">
        <strong>{{ resumenContexto.nombreVoluntario }}</strong>
        <span>
          Fecha: {{ formatearFecha(resumenContexto.fechaAsistencia) }}
          &middot; Horario programado:
          {{ recortarHora(resumenContexto.horaInicio) }} &ndash; {{ recortarHora(resumenContexto.horaFin) }}
        </span>
      </div>

      <div v-if="error" class="modal-error" role="alert">{{ error }}</div>

      <form class="modal-formulario" novalidate @submit.prevent="guardar">
        <div class="modal-campo">
          <label for="estadoAsistencia">Estado de asistencia *</label>
          <select id="estadoAsistencia" v-model="formulario.estadoAsistencia">
            <option
              v-for="est in ESTADOS_ASISTENCIA"
              :key="est.valor"
              :value="est.valor"
            >
              {{ est.etiqueta }}
            </option>
          </select>
        </div>

        <div class="modal-fila">
          <div class="modal-campo">
            <label for="horaEntrada">Hora real de entrada (opcional)</label>
            <input id="horaEntrada" v-model="formulario.horaEntrada" type="time" />
          </div>

          <div class="modal-campo">
            <label for="horaSalida">Hora real de salida (opcional)</label>
            <input id="horaSalida" v-model="formulario.horaSalida" type="time" />
          </div>
        </div>

        <div class="modal-campo">
          <label for="observacionesAsistencia">Observaciones (opcional)</label>
          <textarea
            id="observacionesAsistencia"
            v-model="formulario.observaciones"
            rows="3"
            maxlength="1000"
            placeholder="Notas sobre puntualidad, justificación o novedades..."
          ></textarea>
        </div>

        <div class="modal-acciones">
          <button class="btn-cancelar" type="button" :disabled="guardando" @click="cerrar">
            Cancelar
          </button>
          <button class="btn-guardar" type="submit" :disabled="guardando">
            {{ guardando ? 'Guardando...' : (esEdicion ? 'Actualizar Registro' : 'Registrar Asistencia') }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { asistenciaService, ESTADOS_ASISTENCIA } from '../services/asistenciaService'

const props = defineProps({
  visible: { type: Boolean, default: false },
  ocurrencia: { type: Object, default: null },
  asistencia: { type: Object, default: null }
})

const emit = defineEmits(['close', 'guardada'])

const guardando = ref(false)
const error = ref('')

const formulario = reactive({
  idVoluntario: null,
  idHorario: null,
  fechaAsistencia: '',
  estadoAsistencia: 'PRESENTE',
  horaEntrada: '',
  horaSalida: '',
  observaciones: ''
})

const esEdicion = computed(() => Boolean(props.asistencia?.idAsistencia))

const recortarHora = (h) => (h ? String(h).slice(0, 5) : '')

const formatearFecha = (iso) => {
  if (!iso) return ''
  const partes = String(iso).slice(0, 10).split('-')
  return partes.length === 3 ? `${partes[2]}/${partes[1]}/${partes[0]}` : iso
}

const resumenContexto = computed(() => {
  if (props.asistencia) {
    return {
      nombreVoluntario: `${props.asistencia.nombreVoluntario || ''} ${props.asistencia.apellidoVoluntario || ''}`.trim(),
      fechaAsistencia: props.asistencia.fechaAsistencia,
      horaInicio: props.asistencia.horaInicioProgramada,
      horaFin: props.asistencia.horaFinProgramada
    }
  }
  if (props.ocurrencia) {
    return {
      nombreVoluntario: `${props.ocurrencia.nombreVoluntario || ''} ${props.ocurrencia.apellidoVoluntario || ''}`.trim(),
      fechaAsistencia: props.ocurrencia.fecha,
      horaInicio: props.ocurrencia.horaInicio,
      horaFin: props.ocurrencia.horaFin
    }
  }
  return null
})

const inicializar = () => {
  error.value = ''
  if (props.asistencia) {
    formulario.idVoluntario = props.asistencia.idVoluntario
    formulario.idHorario = props.asistencia.idHorario
    formulario.fechaAsistencia = String(props.asistencia.fechaAsistencia || '').slice(0, 10)
    formulario.estadoAsistencia = props.asistencia.estadoAsistencia || 'PRESENTE'
    formulario.horaEntrada = recortarHora(props.asistencia.horaEntrada)
    formulario.horaSalida = recortarHora(props.asistencia.horaSalida)
    formulario.observaciones = props.asistencia.observaciones || ''
  } else if (props.ocurrencia) {
    formulario.idVoluntario = props.ocurrencia.idVoluntario
    formulario.idHorario = props.ocurrencia.idHorario
    formulario.fechaAsistencia = String(props.ocurrencia.fecha || '').slice(0, 10)
    formulario.estadoAsistencia = 'PRESENTE'
    formulario.horaEntrada = recortarHora(props.ocurrencia.horaInicio)
    formulario.horaSalida = recortarHora(props.ocurrencia.horaFin)
    formulario.observaciones = ''
  }
}

watch(
  () => props.visible,
  (abierto) => {
    if (abierto) inicializar()
  },
  { immediate: true }
)

const validar = () => {
  if (!formulario.idVoluntario || !formulario.idHorario || !formulario.fechaAsistencia) {
    return 'Faltan datos del horario o fecha de referencia.'
  }
  if (!formulario.estadoAsistencia) {
    return 'Debes seleccionar un estado de asistencia.'
  }
  if (formulario.horaEntrada && formulario.horaSalida && formulario.horaSalida <= formulario.horaEntrada) {
    return 'La hora de salida debe ser posterior a la hora de entrada.'
  }
  return ''
}

const cerrar = () => {
  if (!guardando.value) emit('close')
}

const guardar = async () => {
  error.value = validar()
  if (error.value) return

  guardando.value = true
  try {
    const payload = {
      idVoluntario: Number(formulario.idVoluntario),
      idHorario: Number(formulario.idHorario),
      fechaAsistencia: formulario.fechaAsistencia,
      estadoAsistencia: formulario.estadoAsistencia,
      horaEntrada: formulario.horaEntrada || null,
      horaSalida: formulario.horaSalida || null,
      observaciones: formulario.observaciones.trim() || null
    }

    if (esEdicion.value) {
      await asistenciaService.actualizar(props.asistencia.idAsistencia, payload)
    } else {
      await asistenciaService.registrar(payload)
    }

    emit('guardada')
    emit('close')
  } catch (err) {
    error.value = err.message || 'No se pudo registrar la asistencia.'
  } finally {
    guardando.value = false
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
  width: min(490px, 100%);
  max-height: 90vh;
  overflow-y: auto;
  padding: 30px;
  border-radius: 24px;
  background: white;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.12);
}

.modal-encabezado {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.modal-encabezado h2 {
  margin: 0;
  font-family: "DM Serif Display", serif;
  font-size: 26px;
  font-weight: 400;
  color: var(--texto);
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

.modal-resumen {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  margin-bottom: 18px;
  border-radius: 12px;
  background: var(--crema-claro);
  border: 1px solid var(--crema);
  font-size: 12px;
  color: var(--texto);
}

.modal-resumen span {
  color: var(--texto-suave);
}

.modal-formulario {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.modal-fila {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.modal-campo {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.modal-campo label {
  font-size: 12px;
  font-weight: 700;
  color: var(--texto);
}

.modal-campo select,
.modal-campo input,
.modal-campo textarea {
  padding: 11px 14px;
  border: 1px solid var(--crema);
  border-radius: 12px;
  background: var(--crema-claro);
  font-family: inherit;
  font-size: 13px;
  color: var(--texto);
  outline: none;
}

.modal-campo select:focus,
.modal-campo input:focus,
.modal-campo textarea:focus {
  border-color: var(--salvia);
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

.modal-acciones {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 8px;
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

@media (max-width: 520px) {
  .modal-fila {
    grid-template-columns: 1fr;
  }
}
</style>