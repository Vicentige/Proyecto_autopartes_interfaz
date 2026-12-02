package cl.ucm.autopartes.servicio

import cl.ucm.autopartes.datos.RepositorioAutoPartes
import cl.ucm.autopartes.factory.RepuestoFactory
import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.Venta

/**
 * Fachada principal del sistema (Patrón de diseño Estructural: Facade).
 *
 * Actúa como único punto de entrada entre la interfaz gráfica (Compose) y los subsistemas internos:
 * - [AutoPartesPro]: lógica de negocio y colecciones en memoria.
 * - [RepositorioAutoPartes]: persistencia permanente en disco.
 * - [RepuestoFactory]: creación polimórfica de repuestos.
 *
 * Gracias a esta clase, las pantallas UI no instancian entidades del dominio ni manipulan
 * archivos directamente: cada operación CRUD delega la creación/validación y persiste
 * automáticamente solo los archivos afectados.
 *
 * @property manager Gestor de negocio en memoria que administra repuestos, clientes y ventas.
 * @property repositorio Contrato de persistencia opcional para cargar y guardar los datos.
 */
class AutoPartesConexion(
    private val manager: AutoPartesPro = AutoPartesPro(),
    private val repositorio: RepositorioAutoPartes? = null
) {

    /**
     * Constructor secundario que recibe solo el repositorio de persistencia
     * e inicializa internamente el gestor de negocio [AutoPartesPro].
     */
    constructor(repositorio: RepositorioAutoPartes) : this(
        manager = AutoPartesPro(),
        repositorio = repositorio
    )

    // --- Carga Inicial ---

    /**
     * Coordina la carga ordenada de repuestos, clientes y ventas desde el repositorio
     * hacia la memoria de [AutoPartesPro].
     */
    fun cargarDatosIniciales() {
        val repo = repositorio ?: return

        // 1. Carga repuestos desde repuestos.txt hacia memoria
        for (r in repo.cargarRepuestos()) {
            try {
                manager.agregarRepuesto(r)
            } catch (_: IllegalArgumentException) {
                // Ignora SKU duplicados si existieran en el archivo
            }
        }

        // 2. Carga clientes desde clientes.txt hacia memoria
        for (c in repo.cargarClientes()) {
            try {
                manager.agregarCliente(c)
            } catch (_: IllegalArgumentException) {
                // Ignora RUT duplicados si existieran en el archivo
            }
        }

        // 3. Reconstruye referencias de clientes (RUT normalizado) y repuestos para cargar ventas
        val mapaClientes = manager.listarClientes().associateBy { Cliente.normalizarRut(it.rut) }
        val mapaRepuestos = manager.listarRepuestos().associateBy { it.codigoSKU }
        for (v in repo.cargarVentas(mapaClientes, mapaRepuestos)) {
            manager.cargarVentaInicial(v)
        }
    }

    // --- Operaciones CRUD de Repuestos ---

    /**
     * Fabrica un [Repuesto] usando [RepuestoFactory], lo registra en memoria y guarda repuestos.txt.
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
        // Persiste únicamente el archivo de repuestos
        repositorio?.guardarRepuestos(manager.listarRepuestos())
        return nuevo
    }

    /** Retorna una copia inmutable del catálogo actual de repuestos. */
    fun listarRepuestos(): List<Repuesto> = manager.listarRepuestos()

    /** Busca un repuesto por su código SKU sin distinguir mayúsculas. */
    fun buscarRepuesto(sku: String): Repuesto? = manager.buscarRepuesto(sku)

    /**
     * Ajusta el stock de un repuesto (+N o -N) y guarda los cambios en repuestos.txt.
     */
    fun actualizarStockRepuesto(sku: String, cantidad: Int): Boolean {
        val actualizado = manager.actualizarStockRepuesto(sku, cantidad)
        if (actualizado) {
            repositorio?.guardarRepuestos(manager.listarRepuestos())
        }
        return actualizado
    }

    /**
     * Actualiza la información, precio y tipo (ORIGINAL/ALTERNATIVO) de un repuesto
     * conservando su SKU y stock, y persiste el cambio en repuestos.txt.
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
            repositorio?.guardarRepuestos(manager.listarRepuestos())
        }
        return actualizado
    }

    /**
     * Elimina un repuesto (si no tiene ventas asociadas) y sincroniza repuestos.txt.
     */
    fun eliminarRepuesto(sku: String): Boolean {
        val eliminado = manager.eliminarRepuesto(sku)
        if (eliminado) {
            repositorio?.guardarRepuestos(manager.listarRepuestos())
        }
        return eliminado
    }

    // --- Operaciones CRUD de Clientes ---

    /**
     * Crea un [Cliente] asignando su estrategia de descuento (Patrón Strategy),
     * lo registra en memoria y guarda clientes.txt.
     */
    fun registrarCliente(
        rut: String,
        nombre: String,
        telefono: String,
        esTallerMecanico: Boolean
    ): Cliente {
        // Instancia el cliente aquí para que la UI no cree entidades del modelo
        val nuevoCliente = Cliente(
            rut = rut.trim(),
            nombre = nombre.trim(),
            telefono = telefono.trim(),
            esTallerMecanico = esTallerMecanico
        )
        manager.agregarCliente(nuevoCliente)
        // Persiste únicamente el archivo de clientes
        repositorio?.guardarClientes(manager.listarClientes())
        return nuevoCliente
    }

    /** Retorna una copia inmutable de la lista de clientes registrados. */
    fun listarClientes(): List<Cliente> = manager.listarClientes()

    /** Busca un cliente por RUT normalizado (con o sin puntos). */
    fun buscarCliente(rut: String): Cliente? = manager.buscarCliente(rut)

    /**
     * Edita nombre, teléfono y tipo de convenio de un cliente existente y guarda clientes.txt.
     */
    fun actualizarCliente(
        rut: String,
        nuevoNombre: String,
        nuevoTelefono: String,
        esTallerMecanico: Boolean
    ): Boolean {
        val actualizado = manager.actualizarCliente(
            rut = rut,
            nuevoNombre = nuevoNombre.trim(),
            nuevoTelefono = nuevoTelefono.trim(),
            esTallerMecanico = esTallerMecanico
        )
        if (actualizado) {
            repositorio?.guardarClientes(manager.listarClientes())
        }
        return actualizado
    }

    /**
     * Elimina un cliente (si no posee historial de compras) y sincroniza clientes.txt.
     */
    fun eliminarCliente(rut: String): Boolean {
        val eliminado = manager.eliminarCliente(rut)
        if (eliminado) {
            repositorio?.guardarClientes(manager.listarClientes())
        }
        return eliminado
    }

    // --- Operaciones de Ventas y Resumen ---

    /**
     * Procesa todas las compras de un carrito, descuenta stock y persiste
     * tanto ventas.txt como repuestos.txt en una sola operación atómica de cara a la UI.
     */
    fun registrarVentaCarrito(cliente: Cliente, carrito: Map<Repuesto, Int>): List<Venta> {
        val ventasCreadas = manager.registrarVenta(cliente, carrito)
        // Como la venta afecta historial y stock, guarda ambos archivos automáticamente
        repositorio?.guardarVentas(manager.listarVentas())
        repositorio?.guardarRepuestos(manager.listarRepuestos())
        return ventasCreadas
    }

    /**
     * Anula una venta existente, restituye el stock al catálogo y guarda ventas.txt y repuestos.txt.
     */
    fun anularVenta(idVenta: Int): Boolean {
        val anulada = manager.anularVenta(idVenta)
        if (anulada) {
            repositorio?.guardarVentas(manager.listarVentas())
            repositorio?.guardarRepuestos(manager.listarRepuestos())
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
}
