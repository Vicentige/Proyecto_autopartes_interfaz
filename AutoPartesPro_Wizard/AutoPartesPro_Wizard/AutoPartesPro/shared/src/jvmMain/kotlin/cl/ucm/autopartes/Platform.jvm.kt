package cl.ucm.autopartes

class JVMPlatform : Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()

actual fun obtenerFechaActual(): String = java.time.LocalDate.now().toString()