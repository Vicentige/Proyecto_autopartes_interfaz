package cl.ucm.autopartes.modelo

/**
 * Interfaz del patrón de diseño de comportamiento Strategy.
 * Define el contrato para aplicar distintas políticas de descuento según el tipo de cliente.
 */
interface EstrategiaDescuento {
    /** Descripción legible del tipo de cliente y su beneficio comercial. */
    val descripcion: String

    /** Porcentaje de descuento expresado como decimal (ej. 0.10 equivale a 10%). */
    val porcentaje: Double

    /**
     * Calcula el monto final tras aplicar la política de descuento correspondiente.
     * @param totalBruto Monto total antes de descuentos.
     * @return Monto final a pagar.
     */
    fun aplicarDescuento(totalBruto: Double): Double
}

/**
 * Estrategia concreta para clientes particulares (sin descuento comercial).
 */
class DescuentoParticular : EstrategiaDescuento {
    override val descripcion: String = "Cliente Particular"
    override val porcentaje: Double = 0.0

    override fun aplicarDescuento(totalBruto: Double): Double = totalBruto
}

/**
 * Estrategia concreta para talleres mecánicos con convenio (10% de descuento).
 */
class DescuentoTaller : EstrategiaDescuento {
    override val descripcion: String = "Taller Mecánico (Convenio 10%)"
    override val porcentaje: Double = 0.10

    override fun aplicarDescuento(totalBruto: Double): Double = totalBruto * (1.0 - porcentaje)
}
