package cl.ucm.autopartes.factory

import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.RepuestoAlternativo
import cl.ucm.autopartes.modelo.RepuestoOriginal

/**
 * Implementa el patrón de diseño Factory como un objeto único (object).
 * Crea y retorna una instancia polimórfica de [Repuesto] según el [tipo] indicado.
 */
object RepuestoFactory {
    fun crearRepuesto(
        tipo: String,
        sku: String,
        nombre: String,
        marca: String,
        costo: Double,
        stock: Int,
        extra1: String,
        extra2: Boolean
    ): Repuesto {
        return when (tipo.uppercase().trim()) {
            "ORIGINAL" -> RepuestoOriginal(
                codigoSKU = sku,
                nombre = nombre,
                marca = marca,
                costoBase = costo,
                stock = stock,
                garantiaMeses = extra1.toIntOrNull() ?: 12,
                // Todo repuesto ORIGINAL es OEM por definición (Original Equipment Manufacturer)
                certificadoOEM = true
            )
            "ALTERNATIVO" -> RepuestoAlternativo(
                codigoSKU = sku,
                nombre = nombre,
                marca = marca,
                costoBase = costo,
                stock = stock,
                fabricanteGenerico = extra1.ifBlank { "Genérico Estándar" },
                incluyeKitInstalacion = extra2
            )
            else -> throw IllegalArgumentException("Tipo de repuesto desconocido: '$tipo'.")
        }
    }
}
