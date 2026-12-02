package cl.ucm.autopartes

/**
 * Implementación JVM (Desktop) de [obtenerFechaActual] utilizando `java.time.LocalDate`.
 */
actual fun obtenerFechaActual(): String = java.time.LocalDate.now().toString()
