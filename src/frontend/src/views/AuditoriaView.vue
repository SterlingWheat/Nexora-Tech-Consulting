<template>
  <section class="auditoria-pagina">
    <div class="auditoria-contenedor">
      <header class="auditoria-encabezado">
        <div>
          <h1>Registro de Auditoría</h1>
          <p class="auditoria-subtitulo">
            Consulta de inicios de sesión y operaciones sensibles (Solo Administrador)
          </p>
        </div>
      </header>

      <form class="filtros-card" @submit.prevent="buscar(0)">
        <div class="filtros-grid">
          <div class="campo">
            <label for="filtro-usuario">Usuario</label>
            <input
              id="filtro-usuario"
              v-model.trim="filtros.usuario"
              type="text"
              placeholder="Ej. admin@test.com"
              autocomplete="off"
            />
          </div>

          <div class="campo">
            <label for="filtro-desde">Desde</label>
            <input
              id="filtro-desde"
              v-model="filtros.fechaInicio"
              type="datetime-local"
            />
          </div>

          <div class="campo">
            <label for="filtro-hasta">Hasta</label>
            <input
              id="filtro-hasta"
              v-model="filtros.fechaFin"
              type="datetime-local"
            />
          </div>
        </div>

        <div class="filtros-acciones">
          <button type="submit" class="btn-primario" :disabled="cargando">
            {{ cargando ? 'Buscando...' : 'Buscar' }}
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
          <table class="tabla-auditoria">
            <thead>
              <tr>
                <th>ID</th>
                <th>Fecha / Hora</th>
                <th>Usuario</th>
                <th>Acción</th>
                <th>Dirección IP</th>
                <th>Detalle</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="cargando">
                <td colspan="6" class="celda-estado">Cargando registros de auditoría...</td>
              </tr>
              <tr v-else-if="registros.length === 0">
                <td colspan="6" class="celda-estado">No se encontraron registros de auditoría.</td>
              </tr>
              <tr v-for="item in registros" :key="item.id">
                <td class="col-id">#{{ item.id }}</td>
                <td class="col-fecha">{{ formatearFecha(item.fechaHora) }}</td>
                <td class="col-usuario">{{ item.usuario || '—' }}</td>
                <td>
                  <span :class="['badge-accion', claseAccion(item.accion)]">
                    {{ item.accion }}
                  </span>
                </td>
                <td class="col-ip">{{ item.ip || '—' }}</td>
                <td class="col-detalle" :title="item.detalle || ''">
                  {{ item.detalle || '—' }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <footer v-if="totalPaginas > 0" class="paginacion">
          <span class="paginacion-info">
            Página {{ paginaActual + 1 }} de {{ totalPaginas }} ({{ totalElementos }} registros)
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
import { auditoriaService } from '../services/auditoria.service'

const filtros = reactive({
  usuario: '',
  fechaInicio: '',
  fechaFin: '',
})

const registros = ref([])
const paginaActual = ref(0)
const tamanoPagina = ref(15)
const totalPaginas = ref(0)
const totalElementos = ref(0)
const cargando = ref(false)
const errorMensaje = ref('')

const aIsoConZona = (valorLocal) => {
  if (!valorLocal) return undefined
  const fecha = new Date(valorLocal)
  return Number.isNaN(fecha.getTime()) ? undefined : fecha.toISOString()
}

const formatearFecha = (valor) => {
  if (!valor) return '—'
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) return String(valor)
  return fecha.toLocaleString('es-BO', {
    dateStyle: 'short',
    timeStyle: 'medium',
  })
}

const claseAccion = (accion = '') => {
  const texto = String(accion).toUpperCase()
  if (texto.includes('ERROR') || texto.includes('FALLO') || texto.includes('DENEGADO')) {
    return 'badge-error'
  }
  if (texto.includes('ELIMIN') || texto.includes('DELETE') || texto.includes('CANCEL')) {
    return 'badge-alerta'
  }
  return 'badge-ok'
}

const extraerMensajeError = (err) => {
  const raw = err?.message || ''
  try {
    const parsed = JSON.parse(raw)
    if (parsed?.message) {
      return String(parsed.message).split('\n')[0]
    }
  } catch {
    // Respuesta no JSON
  }
  return raw || 'Ocurrió un error al cargar los registros de auditoría.'
}

const buscar = async (pagina = 0) => {
  cargando.value = true
  errorMensaje.value = ''

  try {
    const params = {
      usuario: filtros.usuario || undefined,
      fechaInicio: aIsoConZona(filtros.fechaInicio),
      fechaFin: aIsoConZona(filtros.fechaFin),
      page: pagina,
      size: tamanoPagina.value,
    }

    const respuesta = await auditoriaService.obtenerAuditorias(params)
    const contenido = Array.isArray(respuesta?.content)
      ? respuesta.content
      : Array.isArray(respuesta)
        ? respuesta
        : []

    registros.value = contenido
    paginaActual.value = typeof respuesta?.number === 'number' ? respuesta.number : pagina
    totalPaginas.value = typeof respuesta?.totalPages === 'number'
      ? respuesta.totalPages
      : contenido.length > 0 ? 1 : 0
    totalElementos.value = typeof respuesta?.totalElements === 'number'
      ? respuesta.totalElements
      : contenido.length
  } catch (err) {
    registros.value = []
    totalPaginas.value = 0
    totalElementos.value = 0
    errorMensaje.value = extraerMensajeError(err)
  } finally {
    cargando.value = false
  }
}

const limpiarFiltros = () => {
  filtros.usuario = ''
  filtros.fechaInicio = ''
  filtros.fechaFin = ''
  buscar(0)
}

onMounted(() => {
  buscar(0)
})
</script>

<style scoped>
.auditoria-pagina {
  padding: 28px 24px 48px;
}

.auditoria-contenedor {
  width: min(1240px, 100%);
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.auditoria-encabezado h1 {
  margin: 0 0 4px;
  font-size: 26px;
  font-weight: 700;
  color: var(--texto);
}

.auditoria-subtitulo {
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
  grid-template-columns: repeat(3, minmax(0, 1fr));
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

.campo input:focus {
  outline: none;
  background: #ffffff;
  border-color: var(--verde-oscuro);
  box-shadow: 0 0 0 3px rgba(115, 125, 97, 0.16);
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

.tabla-auditoria {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}

.tabla-auditoria thead {
  background: var(--crema-claro);
  border-bottom: 1px solid var(--crema);
}

.tabla-auditoria th {
  padding: 13px 16px;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  color: var(--texto-suave);
  white-space: nowrap;
}

.tabla-auditoria td {
  padding: 13px 16px;
  font-size: 14px;
  color: var(--texto);
  border-bottom: 1px solid #f3ebe0;
  vertical-align: middle;
}

.tabla-auditoria tbody tr:last-child td {
  border-bottom: none;
}

.tabla-auditoria tbody tr:hover:not(:has(.celda-estado)) {
  background: #fcf9f5;
}

.celda-estado {
  text-align: center;
  padding: 28px 16px !important;
  color: var(--texto-suave) !important;
}

.col-id {
  font-weight: 600;
  color: var(--texto-suave);
  white-space: nowrap;
}

.col-fecha,
.col-ip {
  white-space: nowrap;
}

.col-usuario {
  font-weight: 500;
}

.col-detalle {
  max-width: 340px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.badge-accion {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.badge-ok {
  background: #edf2e6;
  color: var(--verde-oscuro);
}

.badge-alerta {
  background: #fdf1e6;
  color: #9a5b13;
}

.badge-error {
  background: #fff0eb;
  color: #a34d41;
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