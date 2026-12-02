package cl.ucm.autopartes.modelo

/**
 * Clase base abstracta que representa una pieza o componente automotriz en el catálogo.
 *
 * codigoSKU Identificador único alfanumérico del repuesto (ej. OEM-101).
 * nombre Nombre descriptivo de la pieza (ej. Pastillas de Freno).
 * marca Marca del fabricante o marca comercial (ej. Brembo).
 * costoBase Valor de compra/adquisición de la pieza en bodega.
 * stockInicial Cantidad inicial de unidades disponibles al crear el objeto.
 */
abstract class Repuesto(
    val codigoSKU: String,
    nombre: String,
    marca: String,
    costoBase: Double,
    stockInicial: Int
) {
    init {
        require(codigoSKU.isNotBlank()) { "El código SKU no puede estar vacío." }
        require(nombre.isNotBlank()) { "El nombre del repuesto no puede estar vacío." }
        require(marca.isNotBlank()) { "La marca del repuesto no puede estar vacía." }
        require(costoBase > 0.0) { "El costo base debe ser mayor a 0: $costoBase" }
        require(stockInicial >= 0) { "El stock inicial no puede ser negativo: $stockInicial" }
    }

    /** Nombre descriptivo de la pieza (editable con validación). */
    var nombre: String = nombre
        set(value) {
            require(value.isNotBlank()) { "El nombre del repuesto no puede estar vacío." }
            field = value
        }

    /** Marca comercial de la pieza (editable con validación). */
    var marca: String = marca
        set(value) {
            require(value.isNotBlank()) { "La marca del repuesto no puede estar vacía." }
            field = value
        }

    var costoBase: Double = costoBase
        set(value) {
            require(value > 0.0) { "El costo base debe ser estrictamente mayor a 0: $value" }
            field = value
        }

    /**
     * Stock disponible en la bodega.
     */
    var stock: Int = stockInicial
        private set

    /**
     * Indica si el repuesto cuenta con unidades disponibles para la venta.
     */
    val enStock: Boolean
        get() = stock > 0

    /**
     * Constructor para repuestos sin marca ni stock inicial (marca Genérica, stock 0).
     */
    constructor(codigoSKU: String, nombre: String, costoBase: Double) : this(
        codigoSKU = codigoSKU,
        nombre = nombre,
        marca = "Genérica",
        costoBase = costoBase,
        stockInicial = 0
    )

    /**
     * Actualiza el stock sumando o restando.
     * return true si la operación fue exitosa, false si no había stock suficiente.
     */
    fun actualizarStock(cantidad: Int): Boolean {
        if (stock + cantidad < 0) return false
        stock += cantidad
        return true
    }

    /**
     * Verifica si hay stock para satisfacer un pedido.
     */
    fun tieneStockSuficiente(cantidad: Int): Boolean = stock >= cantidad

    /**
     * Calcula de forma polimórfica el precio final de venta al público según las reglas del tipo de repuesto.
     */
    abstract fun calcularPrecioVenta(): Double

    /**
     * Retorna una cadena con la información detallada y técnica de la pieza.
     */
    abstract fun obtenerFichaTecnica(): String
}
