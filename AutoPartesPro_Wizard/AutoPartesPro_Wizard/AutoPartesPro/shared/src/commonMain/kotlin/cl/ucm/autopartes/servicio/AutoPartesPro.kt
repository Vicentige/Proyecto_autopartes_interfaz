package cl.ucm.autopartes.servicio

import cl.ucm.autopartes.factory.RepuestoFactory
import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.modelo.DescuentoParticular
import cl.ucm.autopartes.modelo.DescuentoTaller
import cl.ucm.autopartes.modelo.EstrategiaDescuento
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.Venta
import kotlin.math.roundToLong

/**
 * Administra las colecciones en memoria y coordina la lógica comercial del sistema.
 */
class AutoPartesPro(
    private val repuestosIniciales: MutableList<Repuesto> = mutableListOf(),
    private val clientesIniciales: MutableList<Cliente> = mutableListOf(),
    private val ventasIniciales: MutableList<Venta> = mutableListOf()
) {
    private val repuestos: MutableList<Repuesto> = repuestosIniciales
    private val clientes: MutableList<Cliente> = clientesIniciales
    private val ventas: MutableList<Venta> = ventasIniciales

    // --- Operaciones de Repuestos ---

    fun agregarRepuesto(r: Repuesto): Boolean {
        if (buscarRepuesto(r.codigoSKU) != null) {
            throw IllegalArgumentException("Ya existe un repuesto con el SKU: ${r.codigoSKU}")
        }
        return repuestos.add(r)
    }

    fun buscarRepuesto(sku: String): Repuesto? =
        repuestos.find { it.codigoSKU.equals(sku, ignoreCase = true) }

    fun eliminarRepuesto(sku: String): Boolean {
        val rep = buscarRepuesto(sku) ?: throw NoSuchElementException("Repuesto no encontrado.")
        val enUso = ventas.any { it.repuesto.codigoSKU.equals(sku, ignoreCase = true) }
        if (enUso) {
            throw IllegalStateException("No se puede eliminar el repuesto porque tiene ventas asociadas.")
        }
        return repuestos.remove(rep)
    }

    fun actualizarStockRepuesto(sku: String, cantidad: Int): Boolean {
        val rep = buscarRepuesto(sku) ?: throw NoSuchElementException("Repuesto con SKU '$sku' no encontrado.")
        return rep.actualizarStock(cantidad)
    }

    fun actualizarRepuesto(sku: String, nuevoNombre: String, nuevaMarca: String, nuevoCostoBase: Double): Boolean {
        val rep = buscarRepuesto(sku) ?: throw NoSuchElementException("Repuesto con SKU '$sku' no encontrado.")
        rep.nombre = nuevoNombre
        rep.marca = nuevaMarca
        rep.costoBase = nuevoCostoBase
        return true
    }

    /**
     * Actualiza toda la información de un repuesto (incluyendo cambio entre ORIGINAL y ALTERNATIVO,
     * garantía/OEM o fabricante/kit) conservando intactos su código SKU y su stock actual.
     */
    fun actualizarRepuesto(
        sku: String,
        nuevoTipo: String,
        nuevoNombre: String,
        nuevaMarca: String,
        nuevoCostoBase: Double,
        extra1: String,
        extra2: Boolean
    ): Boolean {
        val idx = repuestos.indexOfFirst { it.codigoSKU.equals(sku, ignoreCase = true) }
        if (idx == -1) {
            throw NoSuchElementException("Repuesto con SKU '$sku' no encontrado.")
        }
        val actual = repuestos[idx]
        val actualizado = RepuestoFactory.crearRepuesto(
            tipo = nuevoTipo,
            sku = actual.codigoSKU,
            nombre = nuevoNombre,
            marca = nuevaMarca,
            costo = nuevoCostoBase,
            stock = actual.stock,
            extra1 = extra1,
            extra2 = extra2
        )
        repuestos[idx] = actualizado
        return true
    }

    fun listarRepuestos(): List<Repuesto> = repuestos.toList()

    // --- Operaciones de Clientes ---

    fun agregarCliente(c: Cliente): Boolean {
        if (buscarCliente(c.rut) != null) {
            throw IllegalArgumentException("Ya existe un cliente con el RUT: ${c.rut}")
        }
        return clientes.add(c)
    }

    fun buscarCliente(rut: String): Cliente? {
        val rutNormalizado = Cliente.normalizarRut(rut)
        return clientes.find { Cliente.normalizarRut(it.rut) == rutNormalizado }
    }

    fun eliminarCliente(rut: String): Boolean {
        val cli = buscarCliente(rut) ?: throw NoSuchElementException("Cliente no encontrado.")
        val rutNormalizado = Cliente.normalizarRut(rut)
        val enUso = ventas.any { Cliente.normalizarRut(it.cliente.rut) == rutNormalizado }
        if (enUso) {
            throw IllegalStateException("No se puede eliminar el cliente porque tiene historial de compras.")
        }
        return clientes.remove(cli)
    }

    fun actualizarCliente(
        rut: String,
        nuevoNombre: String,
        nuevoTelefono: String,
        nuevaEstrategia: EstrategiaDescuento
    ): Boolean {
        val cli = buscarCliente(rut) ?: throw NoSuchElementException("Cliente con RUT '$rut' no encontrado.")
        cli.nombre = nuevoNombre
        cli.telefono = nuevoTelefono
        cli.estrategiaDescuento = nuevaEstrategia
        return true
    }

    fun actualizarCliente(
        rut: String,
        nuevoNombre: String,
        nuevoTelefono: String,
        esTallerMecanico: Boolean
    ): Boolean {
        val estrategia = if (esTallerMecanico) DescuentoTaller() else DescuentoParticular()
        return actualizarCliente(rut, nuevoNombre, nuevoTelefono, estrategia)
    }

    fun listarClientes(): List<Cliente> = clientes.toList()

    fun buscarClientePorTelefono(telefono: String): Cliente? =
        clientes.find { it.telefono == telefono }

    // --- Operaciones de Ventas ---

    fun cargarVentaInicial(v: Venta): Boolean {
        if (ventas.none { it.idVenta == v.idVenta }) {
            return ventas.add(v)
        }
        return false
    }

    fun registrarVenta(v: Venta): Boolean {
        if (ventas.any { it.idVenta == v.idVenta }) {
            throw IllegalArgumentException("Ya existe una venta con el ID: ${v.idVenta}")
        }
        if (!v.procesarVenta()) {
            throw IllegalStateException("Stock insuficiente. Disponibles: ${v.repuesto.stock}, solicitados: ${v.cantidad}")
        }
        return ventas.add(v)
    }

    fun registrarVenta(cliente: Cliente, carrito: Map<Repuesto, Int>): List<Venta> {
        for ((repuesto, cantidad) in carrito) {
            if (!repuesto.tieneStockSuficiente(cantidad)) {
                throw IllegalStateException("Stock insuficiente para ${repuesto.nombre}. Disponibles: ${repuesto.stock}, solicitados: $cantidad")
            }
        }

        val ventasRealizadas = mutableListOf<Venta>()
        for ((repuesto, cantidad) in carrito) {
            val id = generarSiguienteIdVenta()
            val nuevaVenta = Venta(id, cliente, repuesto, cantidad)
            registrarVenta(nuevaVenta)
            ventasRealizadas.add(nuevaVenta)
        }
        return ventasRealizadas
    }

    fun generarSiguienteIdVenta(): Int {
        val ultimoId = ventas.maxOfOrNull { it.idVenta } ?: 1000
        return ultimoId + 1
    }

    fun buscarVenta(idVenta: Int): Venta? = ventas.find { it.idVenta == idVenta }

    fun anularVenta(idVenta: Int): Boolean {
        val venta = buscarVenta(idVenta) ?: return false
        val fueAnulada = venta.anularVenta()
        if (fueAnulada) {
            ventas.remove(venta)
        }
        return fueAnulada
    }

    fun listarVentas(): List<Venta> = ventas.toList()

    fun cantidadTotalVentas(): Int = ventas.count { it.completada }

    fun cantidadTotalPiezasVendidas(): Int = ventas.filter { it.completada }.sumOf { it.cantidad }

    fun montoTotalRecaudado(): Double = ventas.filter { it.completada }.sumOf { it.montoTotal }

    fun resumenVentas(): String {
        val totalVentas = cantidadTotalVentas()
        val totalPiezas = cantidadTotalPiezasVendidas()
        val totalRecaudado = montoTotalRecaudado().roundToLong()
        return """
            Resumen de Ventas:
            ------------------
            Total de ventas completadas: $totalVentas
            Total de piezas vendidas: $totalPiezas
            Monto total recaudado: $$totalRecaudado
        """.trimIndent()
    }
}
