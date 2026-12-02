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
 * Administra las colecciones en memoria y coordina las reglas de negocio del sistema AutoPartesPro.
 *
 * Encapsula las listas internas de repuestos, clientes y ventas devolviendo copias inmutables
 * en las consultas (`toList()`) y aplicando validaciones de integridad referencial antes de eliminar.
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

    /**
     * Registra un nuevo repuesto en el catálogo verificando que su SKU no exista previamente.
     * @throws IllegalArgumentException si ya existe un repuesto con el mismo código SKU.
     */
    fun agregarRepuesto(r: Repuesto): Boolean {
        if (buscarRepuesto(r.codigoSKU) != null) {
            throw IllegalArgumentException("Ya existe un repuesto con el SKU: ${r.codigoSKU}")
        }
        return repuestos.add(r)
    }

    /** Busca un repuesto por su código SKU sin distinguir entre mayúsculas y minúsculas. */
    fun buscarRepuesto(sku: String): Repuesto? =
        repuestos.find { it.codigoSKU.equals(sku, ignoreCase = true) }

    /**
     * Elimina un repuesto del catálogo siempre que no tenga ventas registradas.
     * @throws NoSuchElementException si el SKU no existe.
     * @throws IllegalStateException si el repuesto posee ventas asociadas.
     */
    fun eliminarRepuesto(sku: String): Boolean {
        val rep = buscarRepuesto(sku) ?: throw NoSuchElementException("Repuesto no encontrado.")
        val enUso = ventas.any { it.repuesto.codigoSKU.equals(sku, ignoreCase = true) }
        if (enUso) {
            throw IllegalStateException("No se puede eliminar el repuesto porque tiene ventas asociadas.")
        }
        return repuestos.remove(rep)
    }

    /**
     * Modifica el stock de un repuesto existente sumando o restando [cantidad].
     * @return `true` si el nuevo stock quedó mayor o igual a 0; `false` en caso contrario.
     * @throws NoSuchElementException si el SKU no existe.
     */
    fun actualizarStockRepuesto(sku: String, cantidad: Int): Boolean {
        val rep = buscarRepuesto(sku) ?: throw NoSuchElementException("Repuesto con SKU '$sku' no encontrado.")
        return rep.actualizarStock(cantidad)
    }

    /**
     * Actualiza los atributos básicos (nombre, marca y costo base) de un repuesto existente.
     * @throws NoSuchElementException si el SKU no existe.
     */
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
     * @throws NoSuchElementException si el SKU no existe.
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

    /** Retorna una copia inmutable de la lista de repuestos registrados. */
    fun listarRepuestos(): List<Repuesto> = repuestos.toList()

    // --- Operaciones de Clientes ---

    /**
     * Registra un cliente validando que su RUT (normalizado con o sin puntos) no esté duplicado.
     * @throws IllegalArgumentException si ya existe un cliente con el mismo RUT.
     */
    fun agregarCliente(c: Cliente): Boolean {
        if (buscarCliente(c.rut) != null) {
            throw IllegalArgumentException("Ya existe un cliente con el RUT: ${c.rut}")
        }
        return clientes.add(c)
    }

    /** Busca un cliente comparando su RUT normalizado (sin puntos y en mayúsculas). */
    fun buscarCliente(rut: String): Cliente? {
        val rutNormalizado = Cliente.normalizarRut(rut)
        return clientes.find { Cliente.normalizarRut(it.rut) == rutNormalizado }
    }

    /**
     * Elimina un cliente siempre que no tenga historial de compras asociado.
     * @throws NoSuchElementException si el cliente no existe.
     * @throws IllegalStateException si el cliente posee ventas registradas.
     */
    fun eliminarCliente(rut: String): Boolean {
        val cli = buscarCliente(rut) ?: throw NoSuchElementException("Cliente no encontrado.")
        val rutNormalizado = Cliente.normalizarRut(rut)
        val enUso = ventas.any { Cliente.normalizarRut(it.cliente.rut) == rutNormalizado }
        if (enUso) {
            throw IllegalStateException("No se puede eliminar el cliente porque tiene historial de compras.")
        }
        return clientes.remove(cli)
    }

    /**
     * Actualiza nombre, teléfono y [EstrategiaDescuento] de un cliente existente.
     * @throws NoSuchElementException si el RUT no existe.
     */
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

    /**
     * Sobrecarga de conveniencia para actualizar un cliente indicando mediante booleano
     * si posee convenio de taller mecánico (`DescuentoTaller`) o es particular (`DescuentoParticular`).
     */
    fun actualizarCliente(
        rut: String,
        nuevoNombre: String,
        nuevoTelefono: String,
        esTallerMecanico: Boolean
    ): Boolean {
        val estrategia = if (esTallerMecanico) DescuentoTaller() else DescuentoParticular()
        return actualizarCliente(rut, nuevoNombre, nuevoTelefono, estrategia)
    }

    /** Retorna una copia inmutable de la lista de clientes registrados. */
    fun listarClientes(): List<Cliente> = clientes.toList()

    /** Busca un cliente por su número telefónico exacto (8 dígitos). */
    fun buscarClientePorTelefono(telefono: String): Cliente? =
        clientes.find { it.telefono == telefono }

    // --- Operaciones de Ventas ---

    /**
     * Incorpora una venta ya procesada desde persistencia inicial sin volver a descontar stock.
     * @return `true` si se añadió; `false` si ya existía una venta con el mismo ID.
     */
    fun cargarVentaInicial(v: Venta): Boolean {
        if (ventas.none { it.idVenta == v.idVenta }) {
            return ventas.add(v)
        }
        return false
    }

    /**
     * Procesa y registra una venta individual descontando el stock del repuesto correspondiente.
     * @throws IllegalArgumentException si el ID de venta ya existe.
     * @throws IllegalStateException si no hay stock suficiente.
     */
    fun registrarVenta(v: Venta): Boolean {
        if (ventas.any { it.idVenta == v.idVenta }) {
            throw IllegalArgumentException("Ya existe una venta con el ID: ${v.idVenta}")
        }
        if (!v.procesarVenta()) {
            throw IllegalStateException("Stock insuficiente. Disponibles: ${v.repuesto.stock}, solicitados: ${v.cantidad}")
        }
        return ventas.add(v)
    }

    /**
     * Valida el stock completo de un carrito de compras y registra todas sus ventas de forma atómica.
     * @throws IllegalStateException si algún repuesto del carrito no posee stock suficiente.
     */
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

    /** Genera el siguiente identificador numérico correlativo para una nueva venta (desde 1001). */
    fun generarSiguienteIdVenta(): Int {
        val ultimoId = ventas.maxOfOrNull { it.idVenta } ?: 1000
        return ultimoId + 1
    }

    /** Busca una venta registrada por su identificador numérico. */
    fun buscarVenta(idVenta: Int): Venta? = ventas.find { it.idVenta == idVenta }

    /**
     * Anula una venta completada, restituye las unidades vendidas al stock y la remueve del historial.
     * @return `true` si la venta fue encontrada y anulada; `false` en caso contrario.
     */
    fun anularVenta(idVenta: Int): Boolean {
        val venta = buscarVenta(idVenta) ?: return false
        val fueAnulada = venta.anularVenta()
        if (fueAnulada) {
            // Si el repuesto fue editado (instancia reemplazada), también devuelve el stock al objeto vigente
            val repuestoVigente = buscarRepuesto(venta.repuesto.codigoSKU)
            if (repuestoVigente != null && repuestoVigente !== venta.repuesto) {
                repuestoVigente.actualizarStock(venta.cantidad)
            }
            ventas.remove(venta)
        }
        return fueAnulada
    }

    /** Retorna una copia inmutable del historial de ventas registradas. */
    fun listarVentas(): List<Venta> = ventas.toList()

    /** Retorna la cantidad total de ventas en estado completado. */
    fun cantidadTotalVentas(): Int = ventas.count { it.completada }

    /** Retorna la suma de unidades vendidas entre todas las ventas completadas. */
    fun cantidadTotalPiezasVendidas(): Int = ventas.filter { it.completada }.sumOf { it.cantidad }

    /** Retorna el monto total recaudado (con descuentos aplicados) de todas las ventas completadas. */
    fun montoTotalRecaudado(): Double = ventas.filter { it.completada }.sumOf { it.montoTotal }

    /**
     * Retorna el ranking de los repuestos con mayor cantidad de unidades vendidas.
     * Agrupa por SKU para sumar todas las ventas completadas de una misma pieza.
     */
    fun topRepuestosMasVendidos(limite: Int = 5): List<Pair<Repuesto, Int>> {
        return ventas
            .filter { it.completada }
            .groupBy { it.repuesto.codigoSKU.uppercase() }
            .map { (sku, ventasDelSku) ->
                // Toma la versión vigente del catálogo si existe para mostrar nombre/marca actualizados
                val repuestoVigente = buscarRepuesto(sku) ?: ventasDelSku.first().repuesto
                val totalUnidades = ventasDelSku.sumOf { it.cantidad }
                repuestoVigente to totalUnidades
            }
            .sortedByDescending { it.second }
            .take(limite)
    }

    /** Genera un resumen textual con las métricas agregadas de ventas completadas. */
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
