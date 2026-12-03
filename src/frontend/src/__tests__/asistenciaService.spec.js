import { describe, it, expect, vi, afterEach } from 'vitest'
import { asistenciaService, ESTADOS_ASISTENCIA, ESTADOS_ASISTENCIA_DIARIA } from '../services/asistenciaService'

const respuesta = (ok, cuerpo, texto = cuerpo ? JSON.stringify(cuerpo) : '') => ({
  ok,
  status: ok ? 200 : 400,
  json: async () => cuerpo,
  text: async () => texto
})

afterEach(() => vi.unstubAllGlobals())

describe('asistenciaService', () => {
  it('obtenerPorDia consulta GET /api/asistencias/dia/{fecha}', async () => {
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, []))
    vi.stubGlobal('fetch', fetchMock)

    await asistenciaService.obtenerPorDia('2026-11-28')

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/asistencias\/dia\/2026-11-28$/)
    expect(opciones.method).toBe('GET')
  })

  it('guardarDiaria envia POST a /api/asistencias/diaria con el payload', async () => {
    const payload = {
      fecha: '2026-11-28',
      finalizar: true,
      registros: [
        {
          idVoluntario: 1,
          idHorario: 10,
          estadoAsistencia: 'PRESENTE',
          horaEntrada: '09:30',
          horaSalida: '12:00',
          observaciones: null
        }
      ]
    }
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, []))
    vi.stubGlobal('fetch', fetchMock)

    await asistenciaService.guardarDiaria(payload)

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/asistencias\/diaria$/)
    expect(opciones.method).toBe('POST')
    expect(JSON.parse(opciones.body)).toEqual(payload)
  })

  it('registrar envia POST a /api/asistencias con el payload', async () => {
    const payload = {
      idVoluntario: 1,
      idHorario: 10,
      fechaAsistencia: '2026-11-28',
      estadoAsistencia: 'PRESENTE',
      horaEntrada: '09:30',
      horaSalida: '12:00',
      observaciones: null
    }
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, { idAsistencia: 50, ...payload }))
    vi.stubGlobal('fetch', fetchMock)

    const creada = await asistenciaService.registrar(payload)

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/asistencias$/)
    expect(opciones.method).toBe('POST')
    expect(JSON.parse(opciones.body)).toEqual(payload)
    expect(creada.idAsistencia).toBe(50)
  })

  it('actualizar envia PUT a /api/asistencias/{id}', async () => {
    const payload = {
      idVoluntario: 1,
      idHorario: 10,
      fechaAsistencia: '2026-11-28',
      estadoAsistencia: 'FALTA'
    }
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, { idAsistencia: 50, ...payload }))
    vi.stubGlobal('fetch', fetchMock)

    await asistenciaService.actualizar(50, payload)

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/asistencias\/50$/)
    expect(opciones.method).toBe('PUT')
    expect(JSON.parse(opciones.body)).toEqual(payload)
  })

  it('obtenerHistorialVoluntario consulta el historial con filtros opcionales de fecha', async () => {
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, []))
    vi.stubGlobal('fetch', fetchMock)

    await asistenciaService.obtenerHistorialVoluntario(1, '2026-11-01', '2026-11-30')

    const url = fetchMock.mock.calls[0][0]
    expect(url).toMatch(/\/api\/asistencias\/voluntario\/1\/historial\?/)
    expect(url).toMatch(/desde=2026-11-01/)
    expect(url).toMatch(/hasta=2026-11-30/)
  })

  it('consultarPorRango envia desde, hasta e idVoluntario opcional', async () => {
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, []))
    vi.stubGlobal('fetch', fetchMock)

    await asistenciaService.consultarPorRango({
      desde: '2026-11-01',
      hasta: '2026-11-30',
      idVoluntario: 2
    })

    const url = fetchMock.mock.calls[0][0]
    expect(url).toMatch(/\/api\/asistencias\?/)
    expect(url).toMatch(/desde=2026-11-01/)
    expect(url).toMatch(/hasta=2026-11-30/)
    expect(url).toMatch(/idVoluntario=2/)
  })

  it('propaga el mensaje de error del backend', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      respuesta(false, null, 'Ya existe un registro de asistencia para este voluntario, horario y fecha.')
    ))

    await expect(asistenciaService.registrar({})).rejects.toThrow('Ya existe un registro de asistencia')
  })

  it('expone los estados de asistencia diaria esperados', () => {
    expect(ESTADOS_ASISTENCIA_DIARIA.map((e) => e.valor)).toEqual([
      'PRESENTE', 'FALTA', 'JUSTIFICADO'
    ])
    expect(ESTADOS_ASISTENCIA.map((e) => e.valor)).toEqual([
      'PRESENTE', 'FALTA', 'JUSTIFICADO', 'TARDANZA', 'AUSENTE'
    ])
  })
})