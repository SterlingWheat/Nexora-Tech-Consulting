<template>
  <div v-if="visible" class="modal-overlay" @click.self="cerrar">
    <div class="modal-contenido" role="dialog" aria-modal="true" aria-labelledby="horario-modal-titulo">
      <div class="modal-encabezado">
        <h2 id="horario-modal-titulo">{{ esEdicion ? 'Editar Horario' : 'Registrar Horario' }}</h2>
        <button class="btn-cerrar" type="button" aria-label="Cerrar" @click="cerrar">&times;</button>
      </div>

      <p class="modal-descripcion">
        Define el día de la semana (lunes a sábado) y la franja horaria recurrente en la que el voluntario realizará sus actividades.
      </p>

      <div v-if="error" class="modal-error" role="alert">{{ error }}</div>

      <form class="modal-formulario" novalidate @submit.prevent="guardar">
        <div class="modal-campo">
          <label for="horarioVoluntario">Voluntario activo *</label>
          <select
            id="horarioVoluntario"
            v-model="formulario.idVoluntario"
            :disabled="Boolean(idVoluntarioFijo) || esEdicion"
          >
            <option value="" disabled>Selecciona un voluntario...</option>
            <option
              v-for="v in voluntarios"
              :key="v.idVoluntario"
              :value="v.idVoluntario"
            >
              {{ v.nombre }} {{ v.apellido }}
            </option>
          </select>
        </div>

        <div class="modal-campo">
          <label for="horarioDiaSemana">Día de la semana *</label>
          <select id="horarioDiaSemana" v-model="formulario.diaSemana">
            <option value="" disabled>Selecciona un día...</option>
            <option v-for="d in DIAS_HABILITADOS" :key="d.valor" :value="d.valor">
              {{ d.etiqueta }}
            </option>
          </select>
        </div>

        <div class="modal-fila">
          <div class="modal-campo">
            <label for="horarioHoraInicio">Hora de inicio *</label>
            <input id="horarioHoraInicio" v-model="formulario.horaInicio" type="time" />
          </div>

          <div class="modal-campo">
            <label for="horarioHoraFin">Hora de fin *</label>
            <input id="horarioHoraFin" v-model="formulario.horaFin" type="time" />
          </div>
        </div>

        <div class="modal-campo">
          <label for="horarioObservaciones">Observaciones (opcional)</label>
          <textarea
            id="horarioObservaciones"
            v-model="formulario.observaciones"
            rows="3"
            maxlength="1000"
            placeholder="Ej. Apoyo en comedor o actividades de sábado por la mañana..."
          ></textarea>
        </div>

        <div class="modal-acciones">
          <button class="btn-cancelar" type="button" :disabled="guardando" @click="cerrar">
            Cancelar
          </button>
          <button class="btn-guardar" type="submit" :disabled="guardando">
            {{ guardando ? 'Guardando...' : (esEdicion ? 'Guardar Cambios' : 'Registrar Horario') }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { horarioService, DIAS_HABILITADOS } from '../services/horarioService'

const props = defineProps({
  visible: { type: Boolean, default: false },
  horario: { type: Object, default: null },
  voluntarios: { type: Array, default: () => [] },
  idVoluntarioFijo: { type: Number, default: null },
  diaPorDefecto: { type: String, default: '' }
})

const emit = defineEmits(['close', 'guardado'])

const guardando = ref(false)
const error = ref('')

const formulario = reactive({
  idVoluntario: '',
  diaSemana: '',
  horaInicio: '09:30',
  horaFin: '12:00',
  activo: true,
  observaciones: ''
})

const esEdicion = computed(() => Boolean(props.horario?.idHorario))

const recortarHora = (h) => (h ? String(h).slice(0, 5) : '')

const resolverDiaInicial = (diaCandidato) => {
  const normalizado = String(diaCandidato || '').trim().toUpperCase()
  if (!normalizado || normalizado === 'DOMINGO') return 'SABADO'
  return normalizado
}

const inicializar = () => {
  error.value = ''
  if (props.horario) {
    formulario.idVoluntario = props.horario.idVoluntario ?? props.idVoluntarioFijo ?? ''
    formulario.diaSemana = resolverDiaInicial(props.horario.diaSemana)
    formulario.horaInicio = recortarHora(props.horario.horaInicio) || '09:30'
    formulario.horaFin = recortarHora(props.horario.horaFin) || '12:00'
    formulario.activo = props.horario.activo !== undefined ? Boolean(props.horario.activo) : true
    formulario.observaciones = props.horario.observaciones || ''
  } else {
    formulario.idVoluntario = props.idVoluntarioFijo ?? ''
    formulario.diaSemana = resolverDiaInicial(props.diaPorDefecto)
    formulario.horaInicio = '09:30'
    formulario.horaFin = '12:00'
    formulario.activo = true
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
  if (!formulario.idVoluntario) return 'Debes seleccionar un voluntario activo.'
  if (!formulario.diaSemana) return 'Debes seleccionar el día de la semana.'
  if (formulario.diaSemana === 'DOMINGO') return 'No se permiten asignar horarios los días domingo.'
  if (!formulario.horaInicio || !formulario.horaFin) {
    return 'Debes completar la hora de inicio y la hora de fin.'
  }
  if (formulario.horaFin <= formulario.horaInicio) {
    return 'La hora de fin debe ser posterior a la hora de inicio.'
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
      diaSemana: formulario.diaSemana,
      horaInicio: formulario.horaInicio,
      horaFin: formulario.horaFin,
      activo: formulario.activo,
      observaciones: formulario.observaciones.trim() || null
    }

    if (esEdicion.value) {
      await horarioService.actualizar(props.horario.idHorario, payload)
    } else {
      await horarioService.crear(payload)
    }

    emit('guardado')
    emit('close')
  } catch (err) {
    error.value = err.message || 'No se pudo guardar el horario.'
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
  margin-bottom: 10px;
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

.modal-descripcion {
  margin: 0 0 20px;
  font-size: 13px;
  line-height: 1.5;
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

.modal-campo select:disabled {
  opacity: 0.7;
  cursor: not-allowed;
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