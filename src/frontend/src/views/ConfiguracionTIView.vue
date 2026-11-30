<template>
  <section class="config-pagina">
    <div class="config-contenedor">
      <div class="config-encabezado">
        <span class="config-etiqueta">ADMINISTRACIÓN TÉCNICA · ROL TI</span>
        <h1>Parámetros y <em>credenciales.</em></h1>
        <p>
          Gestiona los parámetros técnicos y credenciales de servicios externos sin modificar código.
          Cada cambio queda registrado en la auditoría del sistema.
        </p>
      </div>

      <div class="config-tarjeta">
        <div class="config-tarjeta-encabezado">
          <div>
            <h2>Configuración del sistema</h2>
            <p>Las credenciales sensibles se muestran enmascaradas; ingresa un nuevo valor solo si deseas reemplazarlo.</p>
          </div>
          <button
            type="button"
            class="config-boton-recargar"
            :disabled="cargando || guardandoClave !== null"
            @click="cargarConfiguraciones"
          >
            {{ cargando ? 'Cargando...' : 'Actualizar lista' }}
          </button>
        </div>

        <div v-if="errorGeneral" class="config-alerta config-error" role="alert">
          {{ errorGeneral }}
        </div>

        <div v-if="mensajeExito" class="config-alerta config-exito" role="status">
          {{ mensajeExito }}
        </div>

        <div v-if="cargando" class="config-mensaje">Cargando parámetros de configuración...</div>

        <div v-else-if="parametros.length === 0" class="config-mensaje">
          No hay parámetros de configuración registrados.
        </div>

        <div v-else class="config-lista">
          <form
            v-for="item in parametros"
            :key="item.clave"
            class="config-item"
            @submit.prevent="guardarParametro(item)"
          >
            <div class="config-item-info">
              <div class="config-item-cabecera">
                <code class="config-clave">{{ item.clave }}</code>
                <span v-if="item.sensible" class="config-badge config-badge-sensible">Sensible</span>
                <span v-if="!item.editable" class="config-badge config-badge-bloqueado">Solo lectura</span>
              </div>
              <p class="config-descripcion">{{ item.descripcion || 'Parámetro técnico del sistema' }}</p>
              <small v-if="item.fechaModificacion" class="config-fecha">
                Última modificación: {{ formatearFecha(item.fechaModificacion) }}
              </small>
            </div>

            <div class="config-item-controles">
              <div class="config-input-grupo">
                <input
                  :id="`param-${item.clave}`"
                  v-model="valoresEdicion[item.clave]"
                  :type="esCampoOculto(item) ? 'password' : 'text'"
                  :disabled="!item.editable || guardandoClave === item.clave"
                  :aria-label="`Valor de ${item.clave}`"
                  autocomplete="off"
                />
                <button
                  v-if="item.sensible"
                  type="button"
                  class="config-boton-visibilidad"
                  :disabled="!item.editable"
                  @click="alternarVisibilidad(item.clave)"
                >
                  {{ visibles[item.clave] ? 'Ocultar' : 'Mostrar' }}
                </button>
              </div>

              <button
                type="submit"
                class="config-boton-guardar"
                :disabled="!item.editable || guardandoClave === item.clave || !haCambiado(item)"
              >
                {{ guardandoClave === item.clave ? 'Guardando...' : 'Guardar' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { configuracionService } from '../services/configuracionService'

const parametros = ref([])
const valoresEdicion = reactive({})
const visibles = reactive({})
const cargando = ref(true)
const guardandoClave = ref(null)
const errorGeneral = ref('')
const mensajeExito = ref('')

const sincronizarEstadoLocal = (lista) => {
  for (const item of lista) {
    valoresEdicion[item.clave] = item.valor ?? ''
    if (visibles[item.clave] === undefined) {
      visibles[item.clave] = false
    }
  }
}

const cargarConfiguraciones = async () => {
  cargando.value = true
  errorGeneral.value = ''
  try {
    const data = await configuracionService.obtenerConfiguraciones()
    parametros.value = Array.isArray(data) ? data : []
    sincronizarEstadoLocal(parametros.value)
  } catch (err) {
    errorGeneral.value = err.message || 'No se pudieron cargar los parámetros.'
  } finally {
    cargando.value = false
  }
}

const esCampoOculto = (item) => Boolean(item.sensible) && !visibles[item.clave]

const alternarVisibilidad = (clave) => {
  visibles[clave] = !visibles[clave]
}

const haCambiado = (item) => {
  const actual = valoresEdicion[item.clave] ?? ''
  const original = item.valor ?? ''
  return actual !== original
}

const guardarParametro = async (item) => {
  if (!item.editable || !haCambiado(item)) return

  errorGeneral.value = ''
  mensajeExito.value = ''
  guardandoClave.value = item.clave

  try {
    const actualizado = await configuracionService.actualizarParametro(
      item.clave,
      valoresEdicion[item.clave] ?? ''
    )

    const idx = parametros.value.findIndex((p) => p.clave === item.clave)
    if (idx !== -1 && actualizado) {
      parametros.value[idx] = actualizado
      valoresEdicion[item.clave] = actualizado.valor ?? ''
    } else {
      valoresEdicion[item.clave] = item.valor ?? ''
    }

    visibles[item.clave] = false
    mensajeExito.value = `Parámetro "${item.clave}" actualizado y auditado correctamente.`
  } catch (err) {
    errorGeneral.value = err.message || `No se pudo actualizar "${item.clave}".`
  } finally {
    guardandoClave.value = null
  }
}

const formatearFecha = (valor) => {
  if (!valor) return ''
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) return String(valor)
  return fecha.toLocaleString('es-BO', {
    dateStyle: 'short',
    timeStyle: 'short'
  })
}

onMounted(cargarConfiguraciones)
</script>

<style scoped>
.config-pagina {
  min-height: calc(100vh - 94px);
  padding: 75px 24px 100px;
  background: radial-gradient(ellipse at 100% 0%, rgba(241, 205, 183, 0.25), transparent 42%), var(--crema-claro);
}

.config-contenedor {
  width: min(1050px, 100%);
  margin: auto;
}

.config-encabezado {
  max-width: 720px;
  margin-bottom: 36px;
}

.config-etiqueta {
  font-size: 10px;
  font-weight: 700;
  color: var(--verde-oscuro);
  letter-spacing: 2px;
}

.config-encabezado h1 {
  margin: 16px 0;
  font-family: "DM Serif Display", serif;
  font-weight: 400;
  font-size: clamp(36px, 4.5vw, 56px);
  color: var(--texto);
}

.config-encabezado h1 em {
  color: var(--verde-oscuro);
}

.config-encabezado p {
  color: var(--texto-suave);
  font-size: 14px;
  line-height: 1.8;
}

.config-tarjeta {
  padding: 30px;
  background: white;
  border: 1px solid var(--crema);
  border-radius: 23px;
  box-shadow: 0 15px 50px rgba(81, 72, 62, 0.04);
}

.config-tarjeta-encabezado {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.config-tarjeta-encabezado h2 {
  margin: 0;
  font-family: "DM Serif Display", serif;
  font-size: 26px;
  font-weight: 400;
  color: var(--texto);
}

.config-tarjeta-encabezado p {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--texto-suave);
}

.config-boton-recargar {
  padding: 10px 18px;
  border-radius: 24px;
  border: 1px solid var(--salvia-claro);
  background: var(--crema-claro);
  color: var(--texto);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.config-boton-recargar:hover:not(:disabled) {
  background: var(--crema);
}

.config-alerta {
  padding: 13px 16px;
  border-radius: 12px;
  font-size: 13px;
  margin-bottom: 18px;
}

.config-error {
  background: #FFF0EB;
  border: 1px solid #E9B0A5;
  color: #A34D41;
}

.config-exito {
  background: #E8F2E5;
  border: 1px solid var(--salvia-claro);
  color: #50704B;
}

.config-mensaje {
  text-align: center;
  padding: 36px 16px;
  color: var(--texto-suave);
  font-size: 14px;
}

.config-lista {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.config-item {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 18px;
  align-items: center;
  padding: 18px 20px;
  border: 1px solid var(--crema);
  border-radius: 16px;
  background: #fcfaf7;
}

.config-item-cabecera {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.config-clave {
  font-size: 13px;
  font-weight: 700;
  color: var(--texto);
  background: var(--crema-claro);
  padding: 3px 8px;
  border-radius: 6px;
}

.config-badge {
  font-size: 10px;
  font-weight: 700;
  padding: 3px 9px;
  border-radius: 20px;
}

.config-badge-sensible {
  background: #FFF7EE;
  color: #8A5A36;
  border: 1px solid var(--durazno);
}

.config-badge-bloqueado {
  background: #EFECE6;
  color: #5B5247;
}

.config-descripcion {
  margin: 6px 0;
  font-size: 12.5px;
  color: var(--texto-suave);
  line-height: 1.5;
}

.config-fecha {
  font-size: 11px;
  color: var(--texto-suave);
}

.config-item-controles {
  display: flex;
  align-items: center;
  gap: 10px;
}

.config-input-grupo {
  display: flex;
  flex: 1;
  gap: 6px;
  align-items: center;
}

.config-input-grupo input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #dfd3c3;
  border-radius: 10px;
  background: white;
  color: var(--texto);
  font-size: 13px;
  font-family: inherit;
}

.config-input-grupo input:disabled {
  background: #f3efe9;
  color: var(--texto-suave);
}

.config-boton-visibilidad {
  padding: 9px 12px;
  border: 1px solid var(--crema);
  border-radius: 10px;
  background: white;
  color: var(--texto-suave);
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
}

.config-boton-guardar {
  padding: 10px 18px;
  border: none;
  border-radius: 24px;
  background: var(--verde-oscuro);
  color: white;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
}

.config-boton-guardar:hover:not(:disabled) {
  background: var(--salvia);
}

.config-boton-guardar:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

@media (max-width: 820px) {
  .config-item {
    grid-template-columns: 1fr;
  }

  .config-item-controles {
    flex-wrap: wrap;
  }
}
</style>