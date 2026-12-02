import { describe, it, expect, vi, afterEach } from 'vitest'
import { reporteService, TIPOS_REPORTE } from '../services/reporteService'

const respuesta = (ok, cuerpo, texto = cuerpo ? JSON.stringify(cuerpo) : '') => ({
  ok,
  status: ok ? 200 : 400,
  json: async () => cuerpo,
  text: async () => texto
})

const respuestaBlob = (ok, blob, texto = '') => ({
  ok,
  status: ok ? 200 : 400,
  blob: async () => blob,
  text: async () => texto
})

afterEach(() => vi.unstubAllGlobals())

describe('reporteService', () => {
  it('expone los tipos de reporte vigentes del dominio', () => {
    expect(TIPOS_REPORTE.map((r) => r.valor)).toEqual(['voluntarios', 'tareas'])
  })

  it('obtenerReporte envía GET al tipo de reporte indicado y devuelve el JSON', async () => {
    const payload = { titulo: 'Reporte de tareas', resumen: {}, encabezados: [], filas: [] }
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, payload))
    vi.stubGlobal('fetch', fetchMock)

    const resultado = await reporteService.obtenerReporte('tareas')

    expect(resultado).toEqual(payload)
    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/reportes\/tareas$/)
  })

  it('propaga el error cuando el backend responde con un tipo de reporte inválido', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      respuesta(false, null, 'Tipo de reporte no soportado: inexistente')
    ))

    await expect(reporteService.obtenerReporte('inexistente'))
      .rejects.toThrow('Tipo de reporte no soportado: inexistente')
  })

  it('descarga el PDF del tipo de reporte indicado', async () => {
    const createObjectURL = vi.fn(() => 'blob:http://localhost/pdf')
    const revokeObjectURL = vi.fn()
    vi.stubGlobal('URL', { createObjectURL, revokeObjectURL })
    const clickSpy = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    const fetchMock = vi.fn().mockResolvedValue(respuestaBlob(true, new Blob(['pdf'])))
    vi.stubGlobal('fetch', fetchMock)

    await reporteService.exportarPdf('voluntarios')

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/reportes\/voluntarios\/pdf$/)
    expect(createObjectURL).toHaveBeenCalled()
    expect(revokeObjectURL).toHaveBeenCalled()
    clickSpy.mockRestore()
  })

  it('propaga el error cuando la exportación falla', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      respuestaBlob(false, null, 'No se pudo generar el reporte')
    ))

    await expect(reporteService.exportarPdf('voluntarios'))
      .rejects.toThrow('No se pudo generar el reporte')
  })

  it('descarga el Excel del tipo de reporte indicado', async () => {
    const createObjectURL = vi.fn(() => 'blob:http://localhost/xlsx')
    const revokeObjectURL = vi.fn()
    vi.stubGlobal('URL', { createObjectURL, revokeObjectURL })
    const clickSpy = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    const fetchMock = vi.fn().mockResolvedValue(respuestaBlob(true, new Blob(['xlsx'])))
    vi.stubGlobal('fetch', fetchMock)

    await reporteService.exportarExcel('tareas')

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/reportes\/tareas\/excel$/)
    expect(createObjectURL).toHaveBeenCalled()
    expect(revokeObjectURL).toHaveBeenCalled()
    clickSpy.mockRestore()
  })
})