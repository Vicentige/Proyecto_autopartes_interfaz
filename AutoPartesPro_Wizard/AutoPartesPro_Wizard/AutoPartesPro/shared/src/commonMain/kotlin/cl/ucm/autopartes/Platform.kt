package cl.ucm.autopartes

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun obtenerFechaActual(): String