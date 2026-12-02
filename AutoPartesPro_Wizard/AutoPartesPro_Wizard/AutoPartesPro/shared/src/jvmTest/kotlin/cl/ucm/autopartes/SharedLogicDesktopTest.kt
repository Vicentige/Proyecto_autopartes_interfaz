package cl.ucm.autopartes

import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.modelo.RepuestoOriginal
import cl.ucm.autopartes.modelo.Venta
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Pruebas unitarias específicas de la plataforma JVM (Desktop).
 */
class SharedLogicDesktopTest {

    @Test
    fun obtenerFechaActualRetornaFormatoIsoValido() {
        val fecha = obtenerFechaActual()
        assertTrue(Regex("""^\d{4}-\d{2}-\d{2}$""").matches(fecha))
    }

    @Test
    fun constructorSecundarioVentaAsignaFechaDelSistemaJvm() {
        val cliente = Cliente("11.111.111-1", "Carlos", "87654321")
        val repuesto = RepuestoOriginal("SKU-901", "Amortiguador", "Monroe", 30000.0, 4)
        val venta = Venta(1001, cliente, repuesto, 1)

        assertTrue(Regex("""^\d{4}-\d{2}-\d{2}$""").matches(venta.fecha))
    }
}
