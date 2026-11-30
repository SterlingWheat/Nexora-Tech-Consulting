import { describe, it, expect, vi, afterEach } from 'vitest'
import { voluntarioService } from '../services/voluntarioService'

const respuesta = (ok, cuerpo, texto = cuerpo ? JSON.stringify(cuerpo) : '') => ({
  ok,
  status: ok ? 200 : 400,
  json: async () => cuerpo,
  text: async () => texto
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('voluntarioService', () => {
  it('registrarVoluntario envía POST y excluye fechaConclusion del payload inicial', async () => {
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, { idVoluntario: 1, estado: 'ACTIVO' }))
    vi.stubGlobal('fetch', fetchMock)

    const datosEntrada = {
      nombre: 'Ana',
      apellido: 'Quispe',
      documento: '1234567',
      email: 'ana@correo.com',
      telefono: '70012345',
      institucion: 'UCB',
      carrera: 'Ingeniería de Sistemas',
      fechaIngreso: '2026-03-01',
      fechaConclusion: '2026-12-31',
      tipoVinculacion: 'VOLUNTARIO'
    }

    const resultado = await voluntarioService.registrarVoluntario(datosEntrada)

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/voluntarios$/)
    expect(opciones.method).toBe('POST')

    const bodyEnviado = JSON.parse(opciones.body)
    expect(bodyEnviado.fechaConclusion).toBeUndefined()
    expect(bodyEnviado.institucion).toBe('UCB')
    expect(bodyEnviado.tipoVinculacion).toBe('VOLUNTARIO')
    expect(resultado).toEqual({ idVoluntario: 1, estado: 'ACTIVO' })
  })

  it('actualizarVoluntario envía PUT con los datos actualizados y casillas de documentación', async () => {
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, { idVoluntario: 4 }))
    vi.stubGlobal('fetch', fetchMock)

    const datosActualizados = {
      nombre: 'Ana',
      apellido: 'Quispe',
      documento: '1234567',
      email: 'ana@correo.com',
      telefono: '70012345',
      institucion: 'UCB',
      carrera: 'Ingeniería de Sistemas',
      fechaIngreso: '2026-03-01',
      tipoVinculacion: 'PASANTE',
      copiaCarnetEntregada: true,
      actaCompromisoFirmada: true
    }

    await voluntarioService.actualizarVoluntario(4, datosActualizados)

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/voluntarios\/4$/)
    expect(opciones.method).toBe('PUT')
    expect(JSON.parse(opciones.body)).toEqual(datosActualizados)
  })

  it('cambiarEstado envía PATCH a /api/voluntarios/{id}/estado con fechaConclusion cuando es FINALIZADO', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      respuesta(true, { idVoluntario: 4, estado: 'FINALIZADO', fechaConclusion: '2026-11-30' })
    )
    vi.stubGlobal('fetch', fetchMock)

    const resultado = await voluntarioService.cambiarEstado(4, {
      nuevoEstado: 'FINALIZADO',
      fechaConclusion: '2026-11-30'
    })

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/voluntarios\/4\/estado$/)
    expect(opciones.method).toBe('PATCH')
    expect(JSON.parse(opciones.body)).toEqual({
      nuevoEstado: 'FINALIZADO',
      fechaConclusion: '2026-11-30'
    })
    expect(resultado.estado).toBe('FINALIZADO')
  })

  it('cambiarEstado envía fechaConclusion en null al reactivar o pasar a INACTIVO', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      respuesta(true, { idVoluntario: 4, estado: 'ACTIVO', fechaConclusion: null })
    )
    vi.stubGlobal('fetch', fetchMock)

    await voluntarioService.cambiarEstado(4, {
      nuevoEstado: 'ACTIVO',
      fechaConclusion: '2026-06-30'
    })

    const [, opciones] = fetchMock.mock.calls[0]
    expect(opciones.method).toBe('PATCH')
    expect(JSON.parse(opciones.body)).toEqual({
      nuevoEstado: 'ACTIVO',
      fechaConclusion: null
    })
  })

  it('buscarVoluntarios envía el parámetro estado en mayúsculas y demás filtros', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      respuesta(true, { content: [], number: 0, totalPages: 0, totalElements: 0 })
    )
    vi.stubGlobal('fetch', fetchMock)

    await voluntarioService.buscarVoluntarios({
      texto: 'ana',
      estado: 'finalizado',
      diaSemana: 'LUNES',
      habilidadId: 2,
      page: 1,
      size: 10
    })

    const url = fetchMock.mock.calls[0][0]
    expect(url).toMatch(/\/api\/voluntarios\/filtrar\?/)
    expect(url).toMatch(/texto=ana/)
    expect(url).toMatch(/estado=FINALIZADO/)
    expect(url).toMatch(/diaSemana=LUNES/)
    expect(url).toMatch(/habilidadId=2/)
    expect(url).toMatch(/page=1/)
    expect(url).toMatch(/size=10/)
  })

  it('propaga el error devuelto por el backend al cambiar estado', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(respuesta(false, null, 'Debes ingresar la fecha de salida/conclusión'))
    )

    await expect(
      voluntarioService.cambiarEstado(4, { nuevoEstado: 'FINALIZADO', fechaConclusion: null })
    ).rejects.toThrow('Debes ingresar la fecha de salida/conclusión')
  })
})