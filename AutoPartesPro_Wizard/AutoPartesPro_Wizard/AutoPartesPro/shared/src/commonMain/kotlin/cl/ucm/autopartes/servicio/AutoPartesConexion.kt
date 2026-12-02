package cl.ucm.autopartes.servicio

import cl.ucm.autopartes.datos.RepositorioAutoPartes
import cl.ucm.autopartes.factory.RepuestoFactory
import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.RepuestoAlternativo
import cl.ucm.autopartes.modelo.RepuestoOriginal
import cl.ucm.autopartes.modelo.Venta

/**
 * Fachada principal del sistema (Patrón de diseño Estructural: Facade).
 *
 * Actúa como único punto de entrada entre la interfaz gráfica (Compose) y los subsistemas internos:
 * - [AutoPartesPro]: lógica de negocio y colecciones en memoria.
 * - [RepositorioAutoPartes]: persistencia permanente en disco.
 * - [RepuestoFactory]: creación polimórfica de repuestos.
 *
 * Garantiza consistencia transaccional entre memoria (RAM) y disco: si la escritura en archivo
 * falla, revierte automáticamente el cambio en memoria antes de propagar el error hacia la UI.
 *
 * @property manager Gestor de negocio en memoria que administra repuestos, clientes y ventas.
 * @property repositorio Contrato de persistencia opcional para cargar y guardar los datos.
 */
class AutoPartesConexion(
    private val manager: AutoPartesPro = AutoPartesPro(),
    private val repositorio: RepositorioAutoPartes? = null
) {
    /** Avisos acumulados durante la carga inicial (líneas corruptas, errores I/O o duplicados). */
    private val avisosIniciales: MutableList<String> = mutableListOf()

    /**
     * Constructor secundario que recibe solo el repositorio de persistencia
     * e inicializa internamente el gestor de negocio [AutoPartesPro].
     */
    constructor(repositorio: RepositorioAutoPartes) : this(
        manager = AutoPartesPro(),
        repositorio = repositorio
    )

    /** Valida que un texto de usuario no contenga ';' ni saltos de línea que rompan los archivos. */
    private fun validarTextoSeguro(valor: String, nombreCampo: String) {
        require(!valor.contains(";")) { "El campo '$nombreCampo' no puede contener el carácter ';'." }
        require(!valor.contains("\n") && !valor.contains("\r")) {
            "El campo '$nombreCampo' no puede contener saltos de línea."
        }
    }

    /** Retorna los avisos o errores no fatales detectados al cargar los archivos iniciales. */
    fun obtenerAvisosIniciales(): List<String> = avisosIniciales.toList()

    // --- Carga Inicial ---

    /**
     * Coordina la carga ordenada de repuestos, clientes y ventas desde el repositorio
     * hacia la memoria de [AutoPartesPro], capturando fallos de I/O sin cerrar la aplicación.
     *
     * @return Lista de advertencias detectadas para ser mostradas visualmente en la interfaz.
     */
    fun cargarDatosIniciales(): List<String> {
        avisosIniciales.clear()
        val repo = repositorio ?: return emptyList()
        repo.limpiarAvisosCarga()

        try {
            // 1. Carga repuestos desde repuestos.txt hacia memoria
            for (r in repo.cargarRepuestos()) {
                try {
                    manager.agregarRepuesto(r)
                } catch (e: IllegalArgumentException) {
                    avisosIniciales.add("Repuesto duplicado omitido (${r.codigoSKU}): ${e.message}")
                }
            }

            // 2. Carga clientes desde clientes.txt hacia memoria
            for (c in repo.cargarClientes()) {
                try {
                    manager.agregarCliente(c)
                } catch (e: IllegalArgumentException) {
                    avisosIniciales.add("Cliente duplicado omitido (${c.rut}): ${e.message}")
                }
            }

            // 3. Reconstruye referencias de clientes (RUT normalizado) y repuestos para cargar ventas
            val mapaClientes = manager.listarClientes().associateBy { Cliente.normalizarRut(it.rut) }
            val mapaRepuestos = manager.listarRepuestos().associateBy { it.codigoSKU }
            for (v in repo.cargarVentas(mapaClientes, mapaRepuestos)) {
                manager.cargarVentaInicial(v)
            }

            // 4. Incorpora los avisos de lectura reportados por el repositorio (líneas corruptas o I/O)
            avisosIniciales.addAll(0, repo.obtenerAvisosCarga())
        } catch (e: Exception) {
            avisosIniciales.add("Error inesperado durante la carga inicial: ${e.message}")
        }

        return avisosIniciales.toList()
    }

    // --- Operaciones CRUD de Repuestos ---

    /**
     * Fabrica un [Repuesto] usando [RepuestoFactory], lo registra en memoria y guarda `repuestos.txt`.
     * Si falla la escritura en disco, revierte el alta en memoria para evitar desincronización.
     */
    fun registrarRepuesto(
        tipo: String,
        sku: String,
        nombre: String,
        marca: String,
        costo: Double,
        stock: Int,
        extra1: String,
        extra2: Boolean
    ): Repuesto {
        validarTextoSeguro(sku, "SKU")
        validarTextoSeguro(nombre, "Nombre")
        validarTextoSeguro(marca, "Marca")
        validarTextoSeguro(extra1, if (tipo.equals("ORIGINAL", ignoreCase = true)) "Garantía" else "Fabricante")

        // Delega la instanciación polimórfica al patrón Creacional (Factory)
        val nuevo = RepuestoFactory.crearRepuesto(
            tipo = tipo,
            sku = sku.trim().uppercase(),
            nombre = nombre.trim(),
            marca = marca.trim(),
            costo = costo,
            stock = stock,
            extra1 = extra1.trim(),
            extra2 = extra2
        )
        manager.agregarRepuesto(nuevo)
        try {
            repositorio?.guardarRepuestos(manager.listarRepuestos())
        } catch (e: Exception) {
            // Rollback en RAM si falló el guardado en disco
            try {
                manager.eliminarRepuesto(nuevo.codigoSKU)
            } catch (_: Exception) { }
            throw e
        }
        return nuevo
    }

    /** Retorna una copia inmutable del catálogo actual de repuestos. */
    fun listarRepuestos(): List<Repuesto> = manager.listarRepuestos()

    /** Busca un repuesto por su código SKU sin distinguir mayúsculas. */
    fun buscarRepuesto(sku: String): Repuesto? = manager.buscarRepuesto(sku)

    /**
     * Ajusta el stock de un repuesto (`+N` o `-N`) y guarda `repuestos.txt`.
     * Si falla la escritura en disco, revierte la variación de stock en memoria.
     */
    fun actualizarStockRepuesto(sku: String, cantidad: Int): Boolean {
        val actualizado = manager.actualizarStockRepuesto(sku, cantidad)
        if (actualizado) {
            try {
                repositorio?.guardarRepuestos(manager.listarRepuestos())
            } catch (e: Exception) {
                // Rollback de la variación de stock en RAM
                manager.actualizarStockRepuesto(sku, -cantidad)
                throw e
            }
        }
        return actualizado
    }

    /**
     * Actualiza información, precio y tipo (`ORIGINAL`/`ALTERNATIVO`) de un repuesto conservando
     * SKU y stock, y persiste `repuestos.txt`. Si falla el guardado, restaura los valores previos.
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
        validarTextoSeguro(nuevoNombre, "Nombre")
        validarTextoSeguro(nuevaMarca, "Marca")
        validarTextoSeguro(extra1, if (nuevoTipo.equals("ORIGINAL", ignoreCase = true)) "Garantía" else "Fabricante")

        // Respaldo previo para rollback si falla la escritura en disco
        val previo = manager.buscarRepuesto(sku)
        val actualizado = manager.actualizarRepuesto(
            sku = sku,
            nuevoTipo = nuevoTipo,
            nuevoNombre = nuevoNombre.trim(),
            nuevaMarca = nuevaMarca.trim(),
            nuevoCostoBase = nuevoCostoBase,
            extra1 = extra1.trim(),
            extra2 = extra2
        )
        if (actualizado) {
            try {
                repositorio?.guardarRepuestos(manager.listarRepuestos())
            } catch (e: Exception) {
                if (previo != null) {
                    val tipoPrevio = if (previo is RepuestoOriginal) "ORIGINAL" else "ALTERNATIVO"
                    val extra1Previo = when (previo) {
                        is RepuestoOriginal -> previo.garantiaMeses.toString()
                        is RepuestoAlternativo -> previo.fabricanteGenerico
                        else -> ""
                    }
                    val extra2Previo = when (previo) {
                        is RepuestoOriginal -> previo.certificadoOEM
                        is RepuestoAlternativo -> previo.incluyeKitInstalacion
                        else -> false
                    }
                    manager.actualizarRepuesto(
                        sku = previo.codigoSKU,
                        nuevoTipo = tipoPrevio,
                        nuevoNombre = previo.nombre,
                        nuevaMarca = previo.marca,
                        nuevoCostoBase = previo.costoBase,
                        extra1 = extra1Previo,
                        extra2 = extra2Previo
                    )
                }
                throw e
            }
        }
        return actualizado
    }

    /**
     * Elimina un repuesto (si no tiene ventas asociadas) y sincroniza `repuestos.txt`.
     * Si falla la escritura en disco, restaura el repuesto en memoria.
     */
    fun eliminarRepuesto(sku: String): Boolean {
        val previo = manager.buscarRepuesto(sku)
        val eliminado = manager.eliminarRepuesto(sku)
        if (eliminado) {
            try {
                repositorio?.guardarRepuestos(manager.listarRepuestos())
            } catch (e: Exception) {
                if (previo != null) {
                    manager.agregarRepuesto(previo)
                }
                throw e
            }
        }
        return eliminado
    }

    // --- Operaciones CRUD de Clientes ---

    /**
     * Crea un [Cliente] asignando su estrategia de descuento (Patrón Strategy),
     * lo registra en memoria y guarda `clientes.txt` (con rollback si falla el disco).
     */
    fun registrarCliente(
        rut: String,
        nombre: String,
        telefono: String,
        esTallerMecanico: Boolean
    ): Cliente {
        validarTextoSeguro(rut, "RUT")
        validarTextoSeguro(nombre, "Nombre")
        validarTextoSeguro(telefono, "Teléfono")

        // Instancia el cliente aquí para que la UI no cree entidades del modelo
        val nuevoCliente = Cliente(
            rut = rut.trim(),
            nombre = nombre.trim(),
            telefono = telefono.trim(),
            esTallerMecanico = esTallerMecanico
        )
        manager.agregarCliente(nuevoCliente)
        try {
            repositorio?.guardarClientes(manager.listarClientes())
        } catch (e: Exception) {
            try {
                manager.eliminarCliente(nuevoCliente.rut)
            } catch (_: Exception) { }
            throw e
        }
        return nuevoCliente
    }

    /** Retorna una copia inmutable de la lista de clientes registrados. */
    fun listarClientes(): List<Cliente> = manager.listarClientes()

    /** Busca un cliente por RUT normalizado (con o sin puntos). */
    fun buscarCliente(rut: String): Cliente? = manager.buscarCliente(rut)

    /**
     * Edita nombre, teléfono y tipo de convenio de un cliente y guarda `clientes.txt`.
     * Si falla la escritura en disco, restaura los datos y la estrategia anteriores en memoria.
     */
    fun actualizarCliente(
        rut: String,
        nuevoNombre: String,
        nuevoTelefono: String,
        esTallerMecanico: Boolean
    ): Boolean {
        validarTextoSeguro(nuevoNombre, "Nombre")
        validarTextoSeguro(nuevoTelefono, "Teléfono")

        val previo = manager.buscarCliente(rut)
        val nombrePrevio = previo?.nombre
        val telefonoPrevio = previo?.telefono
        val estrategiaPrevia = previo?.estrategiaDescuento

        val actualizado = manager.actualizarCliente(
            rut = rut,
            nuevoNombre = nuevoNombre.trim(),
            nuevoTelefono = nuevoTelefono.trim(),
            esTallerMecanico = esTallerMecanico
        )
        if (actualizado) {
            try {
                repositorio?.guardarClientes(manager.listarClientes())
            } catch (e: Exception) {
                if (nombrePrevio != null && telefonoPrevio != null && estrategiaPrevia != null) {
                    manager.actualizarCliente(rut, nombrePrevio, telefonoPrevio, estrategiaPrevia)
                }
                throw e
            }
        }
        return actualizado
    }

    /**
     * Elimina un cliente (si no posee historial de compras) y sincroniza `clientes.txt`.
     * Si falla la escritura en disco, restaura el cliente en memoria.
     */
    fun eliminarCliente(rut: String): Boolean {
        val previo = manager.buscarCliente(rut)
        val eliminado = manager.eliminarCliente(rut)
        if (eliminado) {
            try {
                repositorio?.guardarClientes(manager.listarClientes())
            } catch (e: Exception) {
                if (previo != null) {
                    manager.agregarCliente(previo)
                }
                throw e
            }
        }
        return eliminado
    }

    // --- Operaciones de Ventas y Resumen ---

    /**
     * Procesa todas las compras de un carrito, descuenta stock y persiste `ventas.txt`
     * y `repuestos.txt`. Si falla la persistencia, anula las ventas recién creadas en RAM
     * para devolver el stock y mantener RAM y disco sincronizados.
     */
    fun registrarVentaCarrito(cliente: Cliente, carrito: Map<Repuesto, Int>): List<Venta> {
        val ventasCreadas = manager.registrarVenta(cliente, carrito)
        try {
            // Como la venta afecta historial y stock, guarda ambos archivos automáticamente
            repositorio?.guardarVentas(manager.listarVentas())
            repositorio?.guardarRepuestos(manager.listarRepuestos())
        } catch (e: Exception) {
            // Rollback completo en RAM: anula cada venta y devuelve el stock descontado
            ventasCreadas.forEach { manager.anularVenta(it.idVenta) }
            try {
                repositorio?.guardarVentas(manager.listarVentas())
            } catch (_: Exception) { }
            throw e
        }
        return ventasCreadas
    }

    /**
     * Anula una venta existente, restituye el stock y guarda `ventas.txt` y `repuestos.txt`.
     * Si falla el guardado en disco, vuelve a aplicar la venta en memoria.
     */
    fun anularVenta(idVenta: Int): Boolean {
        val ventaPrevia = manager.buscarVenta(idVenta)
        val anulada = manager.anularVenta(idVenta)
        if (anulada) {
            try {
                repositorio?.guardarVentas(manager.listarVentas())
                repositorio?.guardarRepuestos(manager.listarRepuestos())
            } catch (e: Exception) {
                if (ventaPrevia != null) {
                    ventaPrevia.procesarVenta()
                    // Si el repuesto vigente es otra instancia (por una edición previa), revierte también su stock
                    val repuestoVigente = manager.buscarRepuesto(ventaPrevia.repuesto.codigoSKU)
                    if (repuestoVigente != null && repuestoVigente !== ventaPrevia.repuesto) {
                        repuestoVigente.actualizarStock(-ventaPrevia.cantidad)
                    }
                    manager.cargarVentaInicial(ventaPrevia)
                }
                try {
                    repositorio?.guardarVentas(manager.listarVentas())
                } catch (_: Exception) { }
                throw e
            }
        }
        return anulada
    }

    /** Retorna una copia inmutable del historial de ventas registradas. */
    fun listarVentas(): List<Venta> = manager.listarVentas()

    /** Retorna la cantidad total de ventas completadas. */
    fun cantidadTotalVentas(): Int = manager.cantidadTotalVentas()

    /** Retorna el total acumulado de unidades vendidas. */
    fun cantidadTotalPiezasVendidas(): Int = manager.cantidadTotalPiezasVendidas()

    /** Retorna el monto total recaudado considerando los descuentos aplicados. */
    fun montoTotalRecaudado(): Double = manager.montoTotalRecaudado()

    /** Retorna el ranking (Top N) de repuestos con mayor cantidad de unidades vendidas. */
    fun topRepuestosMasVendidos(limite: Int = 5): List<Pair<Repuesto, Int>> =
        manager.topRepuestosMasVendidos(limite)
}
