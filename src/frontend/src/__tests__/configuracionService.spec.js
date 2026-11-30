import { describe, it, expect, vi, afterEach } from 'vitest'
import { configuracionService } from '../services/configuracionService'

const respuesta = (ok, cuerpo, texto = cuerpo ? JSON.stringify(cuerpo) : '') => ({
  ok,
  status: ok ? 200 : 400,
  json: async () => cuerpo,
  text: async () => texto
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('configuracionService', () => {
  it('obtenerConfiguraciones envía GET a /api/configuracion y devuelve el JSON', async () => {
    const mockData = [
      { clave: 'smtp.host', valor: 'smtp.gmail.com', sensible: false, editable: true },
      { clave: 'smtp.password', valor: '********', sensible: true, editable: true }
    ]
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, mockData))
    vi.stubGlobal('fetch', fetchMock)

    const resultado = await configuracionService.obtenerConfiguraciones()

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/configuracion$/)
    expect(opciones.method).toBe('GET')
    expect(resultado).toHaveLength(2)
    expect(resultado[1].valor).toBe('********')
  })

  it('actualizarParametro envía PUT al endpoint con la clave url-codificada', async () => {
    const mockData = { clave: 'smtp.host', valor: 'mail.nuevo.com' }
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, mockData))
    vi.stubGlobal('fetch', fetchMock)

    const resultado = await configuracionService.actualizarParametro('smtp.host', 'mail.nuevo.com')

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/configuracion\/smtp\.host$/)
    expect(opciones.method).toBe('PUT')
    expect(JSON.parse(opciones.body)).toEqual({ valor: 'mail.nuevo.com' })
    expect(resultado.valor).toBe('mail.nuevo.com')
  })

  it('propaga el error si el backend rechaza la actualización', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      respuesta(false, null, 'El parámetro no está habilitado para edición.')
    ))

    await expect(configuracionService.actualizarParametro('sis.core', 'nuevo'))
      .rejects.toThrow('El parámetro no está habilitado para edición.')
  })
})