describe('HU1: Flujo completo de turnos (E2E)', () => {
  beforeEach(() => {
    // Iniciar sesión como Gestor de Tareas antes de cada prueba
    cy.visit('/login')
    cy.get('#email').type('gestor@example.com')
    cy.get('#password').type('password-seguro')
    cy.get('button[type="submit"]').click()
    cy.url().should('include', '/tareas')
    
    // Navegar a la gestión de turnos
    cy.contains('Turnos').click()
    cy.url().should('include', '/turnos')
  })

  it('CA1: Crea un turno, asigna un voluntario disponible, descuenta el cupo y verifica estado', () => {
    // 1. Crear turno
    cy.contains('Crear Turno').click()
    cy.get('#fecha').type('2026-12-01')
    cy.get('#horaInicio').type('08:00')
    cy.get('#horaFin').type('12:00')
    cy.get('#actividad').type('Jornada de Empaquetado E2E')
    cy.get('#cuposTotales').clear().type('2')
    cy.get('button[type="submit"]').click()

    // Verificar redirección y presencia en la tabla con cupos correctos
    cy.url().should('include', '/turnos')
    cy.contains('Jornada de Empaquetado E2E').parents('tr').as('filaTurno')
    cy.get('@filaTurno').contains('0 ocupados / 2 libres')

    // 2. Asignar voluntario
    cy.get('@filaTurno').contains('Asignaciones').click()
    cy.get('.modal-contenido').should('be.visible')
    
    // Seleccionar voluntario (simulando Ana Quispe) y asignar
    cy.get('.voluntario-opcion').first().click()
    cy.contains('button', 'Asignar seleccionados').click()

    // 3. Verificar descuento de cupos y visibilidad
    cy.contains('button', 'Cerrar').click()
    cy.get('@filaTurno').contains('1 ocupados / 1 libres')

    // Verificar en el calendario general
    cy.contains('Calendario turnos').click()
    cy.url().should('include', '/turnos/calendario')
    cy.contains('Jornada de Empaquetado E2E').parents('.calt-turno-tarjeta').as('tarjetaTurno')
    cy.get('@tarjetaTurno').contains('1/2 cupos ocupados')
  })

  it('CA2: Bloquea cruce de horarios al intentar asignar un turno solapado', () => {
    // 1. Crear turno superpuesto al anterior (mismo día, cruce de horas)
    cy.contains('Turnos').click()
    cy.contains('Crear Turno').click()
    cy.get('#fecha').type('2026-12-01')
    cy.get('#horaInicio').type('10:00') // Cruza con el de 08:00 a 12:00
    cy.get('#horaFin').type('14:00')
    cy.get('#actividad').type('Turno Solapado E2E')
    cy.get('#cuposTotales').clear().type('1')
    cy.get('button[type="submit"]').click()

    // 2. Intentar asignar al mismo voluntario
    cy.contains('Turno Solapado E2E').parents('tr').contains('Asignaciones').click()
    cy.get('.modal-contenido').should('be.visible')
    
    // Suponiendo que Ana Quispe es el primer elemento, lo seleccionamos
    cy.get('.voluntario-opcion').first().click()
    cy.contains('button', 'Asignar seleccionados').click()

    // 3. Verificar el bloqueo y el mensaje de conflicto (CA2)
    cy.get('.modal-error').should('be.visible')
    cy.get('.modal-error').should('contain.text', 'Cruce de horarios')
    cy.get('.modal-error').should('contain.text', 'Jornada de Empaquetado E2E') // Menciona el turno en conflicto
  })

  it('CA3: Reprogramación que resuelve el conflicto (Corrección de defecto y re-prueba)', () => {
    // 1. Corregir el defecto de horario reprogramando el turno solapado a la tarde
    cy.contains('Turno Solapado E2E').parents('tr').contains('Editar').click()
    cy.get('#horaInicio').type('13:00') // Ya no choca con 08:00 - 12:00
    cy.get('#horaFin').type('17:00')
    cy.get('button[type="submit"]').click()
    
    // 2. Re-prueba de asignación
    cy.contains('Turno Solapado E2E').parents('tr').contains('Asignaciones').click()
    cy.get('.modal-contenido').should('be.visible')
    
    cy.get('.voluntario-opcion').first().click()
    cy.contains('button', 'Asignar seleccionados').click()

    // 3. Verificamos que ahora sí pasa exitosamente sin error de conflicto
    cy.get('.modal-error').should('not.exist')
    cy.get('.historial-asignaciones').should('contain.text', 'Pendiente')
  })
})