package cl.ucm.autopartes

/**
 * Obtiene la fecha actual del sistema en formato ISO (`AAAA-MM-DD`).
 *
 * Declarada como `expect` en `commonMain` para mantener la lógica de negocio
 * independiente de la plataforma y delegar su implementación concreta a cada target KMP.
 */
expect fun obtenerFechaActual(): String
