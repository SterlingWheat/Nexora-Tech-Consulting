<template>
  <section class="logs-pagina">
    <div class="logs-contenedor">
      <header class="logs-encabezado">
        <div>
          <h1>Logs Operativos y Errores</h1>
          <p class="logs-subtitulo">
            Diagnóstico de incidencias y monitoreo del sistema (Solo personal TI)
          </p>
        </div>
      </header>

      <form class="filtros-card" @submit.prevent="buscar(0)">
        <div class="filtros-grid">
          <div class="campo">
            <label for="filtro-nivel">Nivel de Log</label>
            <select id="filtro-nivel" v-model="filtros.nivel">
              <option value="">Todos los niveles</option>
              <option value="INFO">INFO</option>
              <option value="WARN">WARN</option>
              <option value="ERROR">ERROR</option>
              <option value="DEBUG">DEBUG</option>
            </select>
          </div>

          <div class="campo">
            <label for="filtro-fecha">Fecha del archivo</label>
            <input
              id="filtro-fecha"
              v-model="filtros.fecha"
              type="date"
            />
            <small class="ayuda-campo">
              Si está vacío, busca en el log actual (hoy).
            </small>
          </div>
        </div>

        <div class="filtros-acciones">
          <button type="submit" class="btn-primario" :disabled="cargando">
            {{ cargando ? 'Filtrando...' : 'Filtrar' }}
          </button>
          <button
            type="button"
            class="btn-secundario"
            :disabled="cargando"
            @click="limpiarFiltros"
          >
            Limpiar
          </button>
        </div>
      </form>

      <div v-if="errorMensaje" class="alerta-error" role="alert">
        {{ errorMensaje }}
      </div>

      <div class="tabla-card">
        <div class="tabla-responsive">
          <table class="tabla-logs">
            <thead>
              <tr>
                <th>Timestamp</th>
                <th>Nivel</th>
                <th>Hilo (Thread)</th>
                <th>Clase / Origen</th>
                <th>Mensaje</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="cargando">
                <td colspan="5" class="celda-estado">Cargando entradas de log...</td>
              </tr>
              <tr v-else-if="entradas.length === 0">
                <td colspan="5" class="celda-estado">
                  No se encontraron entradas de log para los filtros seleccionados.
                </td>
              </tr>
              <tr v-for="(log, idx) in entradas" :key="`${log.timestamp || 'log'}-${idx}`">
                <td class="col-timestamp">{{ log.timestamp || '—' }}</td>
                <td>
                  <span :class="['badge-nivel', claseNivel(log.level || log.nivel)]">
                    {{ log.level || log.nivel || 'INFO' }}
                  </span>
                </td>
                <td class="col-hilo">{{ log.thread || log.hilo || '—' }}</td>
                <td class="col-logger" :title="log.logger || log.clase || ''">
                  {{ log.logger || log.clase || '—' }}
                </td>
                <td class="col-mensaje" :title="log.message || log.mensaje || ''">
                  {{ log.message || log.mensaje || '—' }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <footer v-if="totalPaginas > 0" class="paginacion">
          <span class="paginacion-info">
            Página {{ paginaActual + 1 }} de {{ totalPaginas }} ({{ totalElementos }} entradas)
          </span>
          <div class="paginacion-controles">
            <button
              type="button"
              class="btn-paginacion"
              :disabled="cargando || paginaActual <= 0"
              @click="buscar(paginaActual - 1)"
            >
              Anterior
            </button>
            <button
              type="button"
              class="btn-paginacion"
              :disabled="cargando || paginaActual + 1 >= totalPaginas"
              @click="buscar(paginaActual + 1)"
            >
              Siguiente
            </button>
          </div>
        </footer>
      </div>
    </div>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { logService } from '../services/log.service'

const filtros = reactive({
  nivel: '',
  fecha: '',
})

const entradas = ref([])
const paginaActual = ref(0)
const tamanoPagina = ref(20)
const totalPaginas = ref(0)
const totalElementos = ref(0)
const cargando = ref(false)
const errorMensaje = ref('')

const claseNivel = (nivel = '') => {
  const n = String(nivel).toUpperCase()
  if (n === 'ERROR' || n === 'FATAL') return 'nivel-error'
  if (n === 'WARN' || n === 'WARNING') return 'nivel-warn'
  if (n === 'DEBUG' || n === 'TRACE') return 'nivel-debug'
  return 'nivel-info'
}

const extraerMensajeError = (err) => {
  const raw = err?.message || ''
  try {
    const parsed = JSON.parse(raw)
    if (parsed?.message) {
      return String(parsed.message).split('\n')[0]
    }
  } catch {
    // No era JSON
  }
  return raw || 'Error al comunicarse con el servidor o el archivo de log no existe para esa fecha.'
}

const buscar = async (pagina = 0) => {
  cargando.value = true
  errorMensaje.value = ''

  try {
    const params = {
      nivel: filtros.nivel || undefined,
      fecha: filtros.fecha || undefined,
      page: pagina,
      size: tamanoPagina.value,
    }

    const respuesta = await logService.getLogs(params)
    const contenido = Array.isArray(respuesta?.content)
      ? respuesta.content
      : Array.isArray(respuesta)
        ? respuesta
        : []

    entradas.value = contenido
    paginaActual.value = typeof respuesta?.number === 'number' ? respuesta.number : pagina
    totalPaginas.value = typeof respuesta?.totalPages === 'number'
      ? respuesta.totalPages
      : contenido.length > 0 ? 1 : 0
    totalElementos.value = typeof respuesta?.totalElements === 'number'
      ? respuesta.totalElements
      : contenido.length
  } catch (err) {
    entradas.value = []
    totalPaginas.value = 0
    totalElementos.value = 0
    errorMensaje.value = extraerMensajeError(err)
  } finally {
    cargando.value = false
  }
}

const limpiarFiltros = () => {
  filtros.nivel = ''
  filtros.fecha = ''
  buscar(0)
}

onMounted(() => {
  buscar(0)
})
</script>

<style scoped>
.logs-pagina {
  padding: 28px 24px 48px;
}

.logs-contenedor {
  width: min(1280px, 100%);
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.logs-encabezado h1 {
  margin: 0 0 4px;
  font-size: 26px;
  font-weight: 700;
  color: var(--texto);
}

.logs-subtitulo {
  margin: 0;
  font-size: 14px;
  color: var(--texto-suave);
}

.filtros-card,
.tabla-card {
  background: #ffffff;
  border: 1px solid var(--crema);
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(81, 72, 62, 0.05);
}

.filtros-card {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.filtros-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.campo {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.campo label {
  font-size: 13px;
  font-weight: 600;
  color: var(--texto);
}

.campo select,
.campo input {
  height: 40px;
  padding: 0 12px;
  border: 1px solid #dfd3c3;
  border-radius: 10px;
  background: var(--crema-claro);
  color: var(--texto);
  font: inherit;
  font-size: 14px;
  transition: border-color 0.2s, box-shadow 0.2s, background 0.2s;
}

.campo select:focus,
.campo input:focus {
  outline: none;
  background: #ffffff;
  border-color: var(--verde-oscuro);
  box-shadow: 0 0 0 3px rgba(115, 125, 97, 0.16);
}

.ayuda-campo {
  font-size: 12px;
  color: var(--texto-suave);
}

.filtros-acciones {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.btn-primario,
.btn-secundario,
.btn-paginacion {
  border-radius: 10px;
  font: inherit;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.2s, background 0.2s, transform 0.15s;
}

.btn-primario:disabled,
.btn-secundario:disabled,
.btn-paginacion:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.btn-primario {
  background: var(--verde-oscuro);
  color: #ffffff;
  border: none;
  padding: 9px 18px;
}

.btn-primario:hover:not(:disabled) {
  opacity: 0.92;
  transform: translateY(-1px);
}

.btn-secundario {
  background: var(--crema-claro);
  color: var(--texto);
  border: 1px solid var(--crema);
  padding: 9px 16px;
}

.btn-secundario:hover:not(:disabled) {
  background: var(--crema);
}

.alerta-error {
  padding: 12px 16px;
  border-radius: 12px;
  background: #fff1ed;
  border: 1px solid var(--coral);
  color: #963b2b;
  font-size: 14px;
  font-weight: 500;
}

.tabla-card {
  overflow: hidden;
}

.tabla-responsive {
  width: 100%;
  overflow-x: auto;
}

.tabla-logs {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}

.tabla-logs thead {
  background: var(--crema-claro);
  border-bottom: 1px solid var(--crema);
}

.tabla-logs th {
  padding: 13px 16px;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  color: var(--texto-suave);
  white-space: nowrap;
}

.tabla-logs td {
  padding: 12px 16px;
  font-size: 13.5px;
  color: var(--texto);
  border-bottom: 1px solid #f3ebe0;
  vertical-align: middle;
}

.tabla-logs tbody tr:last-child td {
  border-bottom: none;
}

.tabla-logs tbody tr:hover:not(:has(.celda-estado)) {
  background: #fcf9f5;
}

.celda-estado {
  text-align: center;
  padding: 28px 16px !important;
  color: var(--texto-suave) !important;
}

.col-timestamp,
.col-hilo {
  white-space: nowrap;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12.5px;
}

.col-logger {
  max-width: 240px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12.5px;
}

.col-mensaje {
  max-width: 420px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.badge-nivel {
  display: inline-block;
  padding: 3px 9px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 700;
  white-space: nowrap;
}

.nivel-info {
  background: #edf2e6;
  color: var(--verde-oscuro);
}

.nivel-warn {
  background: #fdf1e6;
  color: #9a5b13;
}

.nivel-error {
  background: #fff0eb;
  color: #a34d41;
}

.nivel-debug {
  background: #efece6;
  color: #5b5247;
}

.paginacion {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background: var(--crema-claro);
  border-top: 1px solid var(--crema);
  flex-wrap: wrap;
}

.paginacion-info {
  font-size: 13px;
  color: var(--texto-suave);
}

.paginacion-controles {
  display: flex;
  gap: 8px;
}

.btn-paginacion {
  padding: 7px 14px;
  background: #ffffff;
  color: var(--texto);
  border: 1px solid #dfd3c3;
}

.btn-paginacion:hover:not(:disabled) {
  background: var(--crema);
}

@media (max-width: 820px) {
  .filtros-grid {
    grid-template-columns: 1fr;
  }
}
</style>