package cl.ucm.autopartes.modelo

import cl.ucm.autopartes.obtenerFechaActual
import kotlin.math.roundToLong

/**
 * Representa una transacción u orden de compra procesada en la tienda.
 *
 * Asocia un [Cliente] con un [Repuesto], aplicando el cálculo polimórfico de precios
 * y gestionando el descuento para talleres mecánicos.
 */
class Venta(
    val idVenta: Int,
    val fecha: String,
    val cliente: Cliente,
    val repuesto: Repuesto,
    val cantidad: Int,
    completadaInicial: Boolean = false
) {
    init {
        require(idVenta > 0) { "El ID de venta debe ser positivo: $idVenta" }
        require(fecha.isNotBlank()) { "La fecha no puede estar vacía." }
        require(cantidad > 0) { "La cantidad a comprar debe ser mayor a 0: $cantidad" }
    }

    /**
     * Monto total liquidado. Delega el cálculo del descuento a la estrategia del cliente (Patrón Strategy).
     */
    val montoTotal: Double = run {
        val precioUnitario = repuesto.calcularPrecioVenta()
        val totalBruto = precioUnitario * cantidad
        cliente.calcularTotalConDescuento(totalBruto)
    }

    /**
     * Estado de la venta: indica si fue procesada y se rebajó el stock correctamente.
     */
    var completada: Boolean = completadaInicial
        private set

    /**
     * Constructor secundario para ventas nuevas que asigna automáticamente la fecha del sistema actual.
     */
    constructor(
        idVenta: Int,
        cliente: Cliente,
        repuesto: Repuesto,
        cantidad: Int
    ) : this(
        idVenta = idVenta,
        fecha = obtenerFechaActual(),
        cliente = cliente,
        repuesto = repuesto,
        cantidad = cantidad,
        completadaInicial = false
    )

    /**
     * Procesa la venta validando y descontando el stock del repuesto.
     */
    fun procesarVenta(): Boolean {
        if (completada) return false
        val exito = repuesto.actualizarStock(-cantidad)
        if (exito) {
            completada = true
        }
        return exito
    }

    /**
     * Anula la venta y restituye las unidades vendidas al inventario del repuesto.
     */
    fun anularVenta(): Boolean {
        if (!completada) return false
        repuesto.actualizarStock(cantidad)
        completada = false
        return true
    }

    /**
     * Genera un comprobante de compra detallado.
     */
    fun generarComprobante(): String {
        val estado = if (completada) "COMPLETADA" else "PENDIENTE/ANULADA"
        val descTaller = if (cliente.estrategiaDescuento.porcentaje > 0.0) {
            " (${cliente.estrategiaDescuento.descripcion} aplicado)"
        } else {
            ""
        }
        val precioUnitarioEntero = repuesto.calcularPrecioVenta().roundToLong()
        val totalEntero = montoTotal.roundToLong()
        return """
        =====================================================
        COMPROBANTE DE VENTA N° $idVenta - Fecha: $fecha
        Cliente: ${cliente.nombre} (RUT: ${cliente.rut})
        Producto: [${repuesto.codigoSKU}] ${repuesto.nombre}
        Cantidad: $cantidad unidades
        Precio unitario ref: $$precioUnitarioEntero
        Total liquidado: $$totalEntero$descTaller
        Estado: $estado
        =====================================================
        """.trimIndent()
    }

    companion object {
        /**
         * Genera una boleta unificada con los datos del cliente y el listado completo
         * de todos los repuestos comprados en una misma transacción de carrito.
         */
        fun generarBoletaConjunta(ventas: List<Venta>): String {
            if (ventas.isEmpty()) return "Sin ítems en la boleta."
            val primera = ventas.first()
            val cliente = primera.cliente
            val ids = ventas.joinToString(", ") { "#${it.idVenta}" }
            val linea = "============================================="
            val sep   = "---------------------------------------------"
            
            val totalBruto = ventas.sumOf { it.repuesto.calcularPrecioVenta() * it.cantidad }
            val totalFinal = ventas.sumOf { it.montoTotal }
            val descuento = (totalBruto - totalFinal).roundToLong()



            return buildString {
                appendLine(linea)
                appendLine("BOLETA AUTOPARTESPRO - Fecha: ${primera.fecha}")
                appendLine("Registros asociados: $ids")
                appendLine(sep)
                appendLine("Cliente: ${cliente.nombre}")
                appendLine("RUT: ${cliente.rut}")
                appendLine("Tipo: ${cliente.estrategiaDescuento.descripcion}")
                appendLine(sep)
                appendLine("Productos comprados:")
                ventas.forEach { v ->
                    val unitario = v.repuesto.calcularPrecioVenta().roundToLong()
                    val subtotalItem = (v.repuesto.calcularPrecioVenta() * v.cantidad).roundToLong()
                    appendLine("- [${v.repuesto.codigoSKU}] ${v.repuesto.nombre}")
                    appendLine("    ${v.cantidad} un. x $$unitario = $$subtotalItem")
                }
                appendLine(sep)
                appendLine("Subtotal bruto:     $${totalBruto.roundToLong()}")
                appendLine("Descuento aplicado: -$$descuento")
                appendLine("TOTAL A PAGAR:      $${totalFinal.roundToLong()}")
                append(linea)
            }
        }
    }
}
