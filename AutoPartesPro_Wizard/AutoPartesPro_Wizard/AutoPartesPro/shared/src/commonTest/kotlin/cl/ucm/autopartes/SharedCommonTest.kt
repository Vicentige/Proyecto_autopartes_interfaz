package cl.ucm.autopartes

import cl.ucm.autopartes.datos.RepositorioAutoPartes
import cl.ucm.autopartes.factory.RepuestoFactory
import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.modelo.DescuentoParticular
import cl.ucm.autopartes.modelo.DescuentoTaller
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.RepuestoAlternativo
import cl.ucm.autopartes.modelo.RepuestoOriginal
import cl.ucm.autopartes.modelo.Venta
import cl.ucm.autopartes.servicio.AutoPartesConexion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Pruebas unitarias multiplataforma para validar los 3 patrones de diseño,
 * validaciones del dominio, ranking Top 5 y rollback transaccional RAM ↔ Disco.
 */
class SharedCommonTest {

    @Test
    fun factoryCreaSubclasesYCalculaPrecioPolimorfico() {
        val original = RepuestoFactory.crearRepuesto("ORIGINAL", "SKU-101", "Freno", "Brembo", 10000.0, 5, "24", true)
        val alternativo = RepuestoFactory.crearRepuesto("ALTERNATIVO", "SKU-102", "Filtro", "Mann", 10000.0, 5, "GenX", true)

        assertIs<RepuestoOriginal>(original)
        assertIs<RepuestoAlternativo>(alternativo)
        // Original: 10000 * 1.45 + 15000 (OEM) = 29500
        assertEquals(29500.0, original.calcularPrecioVenta())
        // Alternativo: 10000 * 1.25 + 4500 (Kit) = 17000
        assertEquals(17000.0, alternativo.calcularPrecioVenta())
    }

    @Test
    fun strategyAplicaDescuentoYPermiteCambiarEnEjecucion() {
        val cliente = Cliente("11.111.111-1", "Juan Pérez", "87654321", esTallerMecanico = false)
        assertIs<DescuentoParticular>(cliente.estrategiaDescuento)
        assertEquals(10000.0, cliente.calcularTotalConDescuento(10000.0))

        // Cambia la estrategia sin recrear al cliente
        cliente.estrategiaDescuento = DescuentoTaller()
        assertTrue(cliente.esTallerMecanico)
        assertEquals(9000.0, cliente.calcularTotalConDescuento(10000.0))
    }

    @Test
    fun validacionRutYTelefonoFuncionaCorrectamente() {
        assertTrue(Cliente.validarRut("11.111.111-1"))
        assertTrue(Cliente.validarRut("11111111-1"))
        assertFalse(Cliente.validarRut("11111111-9"))
        assertEquals("11111111-1", Cliente.normalizarRut(" 11.111.111-1 "))
        assertTrue(Cliente.validarTelefono("87654321"))
        assertFalse(Cliente.validarTelefono("1234"))
    }

    @Test
    fun facadeBloqueaPuntoYComaYHaceRollbackSiFallaDisco() {
        // Repositorio simulado que falla al escribir en disco
        val repoConFallo = object : RepositorioAutoPartes() {
            override fun cargarRepuestos() = mutableListOf<Repuesto>()
            override fun cargarClientes() = mutableListOf<Cliente>()
            override fun cargarVentas(mapaClientes: Map<String, Cliente>, mapaRepuestos: Map<String, Repuesto>) = mutableListOf<Venta>()
            override fun guardarRepuestos(repuestos: List<Repuesto>) = throw IllegalStateException("Disco protegido")
            override fun guardarClientes(clientes: List<Cliente>) = throw IllegalStateException("Disco protegido")
            override fun guardarVentas(ventas: List<Venta>) = throw IllegalStateException("Disco protegido")
        }

        val conexion = AutoPartesConexion(repoConFallo)

        // Bloqueo del delimitador ';'
        assertFailsWith<IllegalArgumentException> {
            conexion.registrarRepuesto("ORIGINAL", "SKU-200", "Pastilla;Rota", "Bosch", 10000.0, 3, "12", false)
        }

        // Si falla escribir en disco, el repuesto no debe quedar colgado en RAM (rollback)
        assertFailsWith<IllegalStateException> {
            conexion.registrarRepuesto("ORIGINAL", "SKU-201", "Bujía", "NGK", 5000.0, 10, "12", false)
        }
        assertEquals(0, conexion.listarRepuestos().size)
    }

    @Test
    fun topRepuestosMasVendidosOrdenaPorUnidades() {
        val conexion = AutoPartesConexion()
        val r1 = conexion.registrarRepuesto("ORIGINAL", "SKU-301", "Bujía", "NGK", 5000.0, 20, "12", false)
        val r2 = conexion.registrarRepuesto("ALTERNATIVO", "SKU-302", "Filtro Aire", "Mann", 8000.0, 20, "Gen", false)
        val cli = conexion.registrarCliente("11.111.111-1", "Taller Sur", "87654321", true)

        conexion.registrarVentaCarrito(cli, mapOf(r1 to 2, r2 to 7))
        val top = conexion.topRepuestosMasVendidos(5)

        assertEquals(2, top.size)
        assertEquals("SKU-302", top[0].first.codigoSKU)
        assertEquals(7, top[0].second)
        assertEquals("SKU-301", top[1].first.codigoSKU)
        assertEquals(2, top[1].second)
    }
}
