import { describe, it, expect, vi, afterEach } from 'vitest'
import { horarioService, DIAS_SEMANA, DIAS_HABILITADOS } from '../services/horarioService'

const respuesta = (ok, cuerpo, texto = cuerpo ? JSON.stringify(cuerpo) : '') => ({
  ok,
  status: ok ? 200 : 400,
  json: async () => cuerpo,
  text: async () => texto
})

afterEach(() => vi.unstubAllGlobals())

describe('horarioService', () => {
  it('obtenerCalendarioMensual envia anio, mes y filtros opcionales', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      respuesta(true, {
        desde: '2026-11-01',
        hasta: '2026-11-30',
        ocurrencias: [],
        diasConAsistenciaFinalizada: []
      })
    )
    vi.stubGlobal('fetch', fetchMock)

    await horarioService.obtenerCalendarioMensual({
      anio: 2026,
      mes: 11,
      idVoluntario: 1,
      habilidadId: 3
    })

    const url = fetchMock.mock.calls[0][0]
    expect(url).toMatch(/\/api\/horarios\/calendario\/mensual\?/)
    expect(url).toMatch(/anio=2026/)
    expect(url).toMatch(/mes=11/)
    expect(url).toMatch(/idVoluntario=1/)
    expect(url).toMatch(/habilidadId=3/)
  })

  it('listarPorVoluntario consulta el endpoint y conserva fechas de inicio y fin de vigencia', async () => {
    const horarios = [
      {
        idHorario: 10,
        idVoluntario: 4,
        diaSemana: 'SABADO',
        horaInicio: '09:30:00',
        horaFin: '12:00:00',
        activo: false,
        fechaInicioVigencia: '2026-03-01',
        fechaFinVigencia: '2026-11-25'
      }
    ]
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, horarios))
    vi.stubGlobal('fetch', fetchMock)

    const res = await horarioService.listarPorVoluntario(4)

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/horarios\/voluntario\/4$/)
    expect(res[0].fechaInicioVigencia).toBe('2026-03-01')
    expect(res[0].fechaFinVigencia).toBe('2026-11-25')
  })

  it('crear envia POST con el cuerpo del horario', async () => {
    const payload = {
      idVoluntario: 1,
      diaSemana: 'SABADO',
      horaInicio: '09:30',
      horaFin: '12:00',
      activo: true,
      observaciones: null
    }
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, { idHorario: 10, ...payload }))
    vi.stubGlobal('fetch', fetchMock)

    const creado = await horarioService.crear(payload)

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/horarios$/)
    expect(opciones.method).toBe('POST')
    expect(JSON.parse(opciones.body)).toEqual(payload)
    expect(creado.idHorario).toBe(10)
  })

  it('actualizar envia PUT al id del horario', async () => {
    const payload = {
      idVoluntario: 1,
      diaSemana: 'SABADO',
      horaInicio: '09:30',
      horaFin: '12:30',
      activo: true,
      observaciones: 'Ajuste'
    }
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, { idHorario: 10, ...payload }))
    vi.stubGlobal('fetch', fetchMock)

    await horarioService.actualizar(10, payload)

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/horarios\/10$/)
    expect(opciones.method).toBe('PUT')
    expect(JSON.parse(opciones.body)).toEqual(payload)
  })

  it('cambiarEstado envia PATCH con parametro activo', async () => {
    const fetchMock = vi.fn().mockResolvedValue(respuesta(true, { idHorario: 10, activo: false }))
    vi.stubGlobal('fetch', fetchMock)

    await horarioService.cambiarEstado(10, false)

    const [url, opciones] = fetchMock.mock.calls[0]
    expect(url).toMatch(/\/api\/horarios\/10\/estado\?activo=false$/)
    expect(opciones.method).toBe('PATCH')
  })

  it('propaga el mensaje de error del backend', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      respuesta(false, null, 'El voluntario ya tiene un horario activo que se cruza.')
    ))

    await expect(horarioService.crear({})).rejects.toThrow('El voluntario ya tiene un horario activo que se cruza.')
  })

  it('expone los siete dias de la semana y excluye DOMINGO en DIAS_HABILITADOS', () => {
    expect(DIAS_SEMANA.map((d) => d.valor)).toEqual([
      'LUNES', 'MARTES', 'MIERCOLES', 'JUEVES', 'VIERNES', 'SABADO', 'DOMINGO'
    ])
    expect(DIAS_HABILITADOS.map((d) => d.valor)).toEqual([
      'LUNES', 'MARTES', 'MIERCOLES', 'JUEVES', 'VIERNES', 'SABADO'
    ])
  })
})