<template>
  <div v-if="visible" class="modal-overlay" @click.self="cerrar">
    <div class="modal-contenido" role="dialog" aria-modal="true" aria-labelledby="cambiar-estado-vol-titulo">
      <div class="modal-encabezado">
        <h2 id="cambiar-estado-vol-titulo">Cambiar Estado</h2>
        <button class="btn-cerrar" type="button" aria-label="Cerrar" @click="cerrar">&times;</button>
      </div>

      <p class="modal-descripcion">
        Actualiza el estado de <strong>{{ voluntario?.nombre }} {{ voluntario?.apellido }}</strong>.
        Estado actual: <span class="estado-actual">{{ etiquetaEstado(estadoActual) }}</span>.
      </p>

      <div v-if="error" class="modal-error" role="alert">{{ error }}</div>

      <form class="modal-formulario" novalidate @submit.prevent="confirmarCambio">
        <div class="modal-campo">
          <label for="nuevoEstadoVoluntario">Nuevo Estado *</label>
          <select id="nuevoEstadoVoluntario" v-model="nuevoEstado">
            <option value="" disabled>Selecciona un estado...</option>
            <option
              v-for="opcion in opcionesEstado"
              :key="opcion.valor"
              :value="opcion.valor"
            >
              {{ opcion.etiqueta }} — {{ opcion.descripcion }}
            </option>
          </select>
        </div>

        <div v-if="esFinalizado" class="modal-campo">
          <label for="fechaConclusionVoluntario">Fecha de conclusión / salida *</label>
          <input
            id="fechaConclusionVoluntario"
            v-model="fechaConclusion"
            type="date"
            :min="voluntario?.fechaIngreso || undefined"
          />
          <small v-if="voluntario?.fechaIngreso" class="modal-ayuda">
            Fecha de ingreso registrada: {{ formatearFecha(voluntario.fechaIngreso) }}.
          </small>
        </div>

        <div v-else-if="esReactivacion" class="modal-aviso-reactivacion" role="status">
          Se reactivará al voluntario conservando su historial y registros anteriores sin duplicar su información.
        </div>

        <div class="modal-acciones">
          <button class="btn-cancelar" type="button" @click="cerrar" :disabled="guardando">
            Cancelar
          </button>
          <button
            class="btn-guardar"
            type="submit"
            :disabled="guardando || !puedeGuardar"
          >
            {{ guardando ? 'Guardando...' : textoBotonGuardar }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { voluntarioService } from '../services/voluntarioService'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  voluntario: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['close', 'estadoCambiado'])

const nuevoEstado = ref('')
const fechaConclusion = ref('')
const guardando = ref(false)
const error = ref('')

const opcionesEstado = [
  {
    valor: 'ACTIVO',
    etiqueta: 'Activo',
    descripcion: 'Continúa participando en la fundación'
  },
  {
    valor: 'INACTIVO',
    etiqueta: 'Inactivo',
    descripcion: 'Ausencia temporal, vinculación vigente'
  },
  {
    valor: 'FINALIZADO',
    etiqueta: 'Finalizado',
    descripcion: 'Concluyó su periodo de voluntariado'
  }
]

const estadoActual = computed(() => {
  if (!props.voluntario) return 'ACTIVO'
  if (props.voluntario.estado) return String(props.voluntario.estado).toUpperCase()
  return props.voluntario.activo ? 'ACTIVO' : 'INACTIVO'
})

const esFinalizado = computed(() => nuevoEstado.value === 'FINALIZADO')

const esReactivacion = computed(() =>
  nuevoEstado.value === 'ACTIVO' && estadoActual.value !== 'ACTIVO'
)

const textoBotonGuardar = computed(() => {
  if (esReactivacion.value) return 'Reactivar Voluntario'
  if (esFinalizado.value) return 'Finalizar Voluntariado'
  return 'Confirmar Cambio'
})

const puedeGuardar = computed(() => {
  if (!nuevoEstado.value || nuevoEstado.value === estadoActual.value) return false
  if (esFinalizado.value && !fechaConclusion.value) return false
  return true
})

watch(
  () => props.visible,
  (isVisible) => {
    if (isVisible) {
      nuevoEstado.value = ''
      fechaConclusion.value = props.voluntario?.fechaConclusion
        ? String(props.voluntario.fechaConclusion).slice(0, 10)
        : ''
      error.value = ''
    }
  }
)

watch(nuevoEstado, (estadoSeleccionado) => {
  error.value = ''
  if (estadoSeleccionado !== 'FINALIZADO') {
    fechaConclusion.value = ''
  }
})

const etiquetaEstado = (estado) => {
  const normalizado = String(estado || '').toUpperCase()
  if (normalizado === 'ACTIVO') return 'Activo'
  if (normalizado === 'INACTIVO') return 'Inactivo'
  if (normalizado === 'FINALIZADO') return 'Finalizado'
  return estado || 'Activo'
}

const formatearFecha = (fechaIso) => {
  if (!fechaIso) return ''
  const limpio = String(fechaIso).slice(0, 10)
  const partes = limpio.split('-')
  return partes.length === 3 ? `${partes[2]}/${partes[1]}/${partes[0]}` : limpio
}

const cerrar = () => {
  if (!guardando.value) {
    emit('close')
  }
}

const confirmarCambio = async () => {
  if (!props.voluntario || !puedeGuardar.value) return

  if (esFinalizado.value && !fechaConclusion.value) {
    error.value = 'Debes ingresar la fecha de salida para marcar el voluntariado como Finalizado.'
    return
  }

  if (
    esFinalizado.value &&
    props.voluntario.fechaIngreso &&
    fechaConclusion.value < String(props.voluntario.fechaIngreso).slice(0, 10)
  ) {
    error.value = 'La fecha de salida no puede ser anterior a la fecha de ingreso.'
    return
  }

  guardando.value = true
  error.value = ''

  try {
    const payload = {
      nuevoEstado: nuevoEstado.value,
      fechaConclusion: esFinalizado.value ? fechaConclusion.value : null
    }
    const actualizado = await voluntarioService.cambiarEstado(props.voluntario.idVoluntario, payload)
    emit('estadoCambiado', actualizado)
    emit('close')
  } catch (err) {
    error.value = err.message || 'No se pudo actualizar el estado del voluntario.'
  } finally {
    guardando.value = false
  }
}
</script>

<style scoped>
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background: rgba(81, 72, 62, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  backdrop-filter: blur(2px);
}
.modal-contenido {
  background: white;
  width: min(480px, 92%);
  border-radius: 24px;
  padding: 30px;
  display: flex;
  flex-direction: column;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.1);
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
  color: var(--texto);
}
.btn-cerrar {
  background: transparent;
  border: none;
  font-size: 28px;
  line-height: 1;
  color: var(--texto-suave);
  cursor: pointer;
}
.btn-cerrar:hover {
  color: var(--texto);
}
.modal-descripcion {
  font-size: 13px;
  color: var(--texto-suave);
  margin-bottom: 20px;
  line-height: 1.5;
}
.estado-actual {
  font-weight: 700;
  color: var(--texto);
}
.modal-formulario {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.modal-campo {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.modal-campo label {
  font-size: 12px;
  font-weight: 700;
  color: var(--texto);
}
.modal-campo select,
.modal-campo input {
  padding: 12px 16px;
  border: 1px solid var(--crema);
  border-radius: 12px;
  background: var(--crema-claro);
  font-size: 13px;
  font-family: inherit;
  color: var(--texto);
  outline: none;
}
.modal-campo select:focus,
.modal-campo input:focus {
  border-color: var(--salvia);
}
.modal-ayuda {
  font-size: 11px;
  color: var(--texto-suave);
}
.modal-aviso-reactivacion {
  padding: 12px 14px;
  border-radius: 12px;
  background: #F1F5EC;
  border: 1px solid var(--salvia-claro);
  color: #50704B;
  font-size: 12px;
  line-height: 1.5;
}
.modal-error {
  padding: 12px;
  background: #FFF0EB;
  color: #A34D41;
  border-radius: 10px;
  font-size: 12px;
  margin-bottom: 16px;
  border: 1px solid #E9B0A5;
}
.modal-acciones {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 8px;
}
.btn-cancelar {
  padding: 12px 20px;
  background: transparent;
  border: none;
  color: var(--texto-suave);
  font-weight: 600;
  font-size: 13px;
  cursor: pointer;
}
.btn-cancelar:hover {
  color: var(--texto);
}
.btn-guardar {
  padding: 12px 24px;
  background: var(--verde-oscuro);
  color: white;
  border: none;
  border-radius: 30px;
  font-weight: 600;
  font-size: 13px;
  cursor: pointer;
}
.btn-guardar:hover:not(:disabled) {
  background: var(--salvia);
}
.btn-guardar:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>