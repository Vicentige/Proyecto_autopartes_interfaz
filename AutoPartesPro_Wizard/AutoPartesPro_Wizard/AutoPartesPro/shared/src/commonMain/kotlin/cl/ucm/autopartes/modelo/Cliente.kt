package cl.ucm.autopartes.modelo

/**
 * Representa a un cliente del mesón de venta (persona particular o taller mecánico).
 * Utiliza el patrón Strategy mediante [estrategiaDescuento] para delegar el cálculo
 * de beneficios comerciales sin acoplar lógica condicional rígida.
 *
 * @property rut Rol Único Tributario o identificador oficial del cliente.
 * @property nombre Nombre de la persona o razón social del taller.
 * @property telefono Teléfono de contacto (8 dígitos).
 * @property estrategiaDescuento Política de descuento asociada al tipo de cliente.
 */
class Cliente(
    val rut: String,
    nombre: String,
    telefono: String,
    var estrategiaDescuento: EstrategiaDescuento = DescuentoParticular()
) {
    init {
        require(rut.isNotBlank()) { "El RUT del cliente no puede estar vacío." }
        require(nombre.isNotBlank()) { "El nombre del cliente no puede estar vacío." }
        require(telefono.isNotBlank()) { "El teléfono no puede estar vacío." }
    }

    /** Nombre o razón social del cliente (editable con validación). */
    var nombre: String = nombre
        set(value) {
            require(value.isNotBlank()) { "El nombre del cliente no puede estar vacío." }
            field = value
        }

    /** Teléfono de contacto del cliente (editable con validación). */
    var telefono: String = telefono
        set(value) {
            require(value.isNotBlank()) { "El teléfono no puede estar vacío." }
            field = value
        }

    /**
     * Propiedad calculada que indica si el cliente posee convenio de taller mecánico.
     * Mantiene compatibilidad con serialización y consultas existentes.
     */
    val esTallerMecanico: Boolean
        get() = estrategiaDescuento is DescuentoTaller

    /**
     * Constructor secundario que recibe un indicador booleano de taller mecánico
     * y asigna automáticamente la estrategia de descuento correspondiente.
     */
    constructor(
        rut: String,
        nombre: String,
        telefono: String,
        esTallerMecanico: Boolean
    ) : this(
        rut = rut,
        nombre = nombre,
        telefono = telefono,
        estrategiaDescuento = if (esTallerMecanico) DescuentoTaller() else DescuentoParticular()
    )

    /**
     * Constructor secundario para clientes particulares sin convenio.
     */
    constructor(rut: String, nombre: String, telefono: String) : this(
        rut = rut,
        nombre = nombre,
        telefono = telefono,
        estrategiaDescuento = DescuentoParticular()
    )

    /**
     * Delega en la estrategia de descuento el cálculo del total final de una compra.
     * @param totalBruto Monto total antes de descuentos.
     * @return Monto final con el descuento del cliente aplicado.
     */
    fun calcularTotalConDescuento(totalBruto: Double): Double {
        return estrategiaDescuento.aplicarDescuento(totalBruto)
    }

    /**
     * Retorna una ficha formateada con los datos del cliente y su tipo de convenio.
     */
    fun obtenerFicha(): String {
        return "RUT: $rut | Nombre: $nombre | Tel: +56 9 $telefono | Tipo: ${estrategiaDescuento.descripcion}"
    }


    companion object {
        /**
         * Normaliza un RUT eliminando espacios, puntos y convirtiendo la letra K a mayúscula.
         * Permite comparar "12.345.678-k" y "12345678-K" como equivalentes ("12345678-K").
         */
        fun normalizarRut(rut: String): String {
            return rut.trim().replace(".", "").uppercase()
        }

        /**
         * Verifica que el RUT tenga el formato chileno correcto y sea válido según el algoritmo Módulo 11.
         * Formatos aceptados:
         * - Con puntos y guión (ej: 22.273.039-2 o 7.654.321-K)
         * - Sin puntos y con guión (ej: 2273039-2 o 22273039-2)
         */
        fun validarRut(rut: String): Boolean {
            val rutTrim = rut.trim()
            val patronRut = Regex("""^(\d{1,2}\.\d{3}\.\d{3}|\d{7,8})-[\dkK]$""")
            if (!patronRut.matches(rutTrim)) {
                return false
            }
            val limpio = rutTrim.replace(".", "").replace("-", "").uppercase()
            val cuerpo = limpio.dropLast(1)
            val digito = limpio.last().toString()
            var suma = 0
            var factor = 2
            for (numero in cuerpo.reversed()) {
                suma += numero.digitToInt() * factor
                factor++
                if (factor > 7) {
                    factor = 2
                }
            }
            val resultado = 11 - (suma % 11)
            val verificador = when (resultado) {
                11 -> "0"
                10 -> "K"
                else -> resultado.toString()
            }
            return digito == verificador
        }

        /**
         * Verifica que el teléfono ingresado contenga exactamente 8 dígitos numéricos
         * (el prefijo `+56 9` se agrega automáticamente en la interfaz y fichas).
         *
         * @param telefono Cadena con el número telefónico sin prefijo.
         * @return `true` si cumple el formato de 8 dígitos; `false` en caso contrario.
         */
        fun validarTelefono(telefono: String): Boolean = Regex("""^\d{8}$""").matches(telefono.trim())

    }
}
