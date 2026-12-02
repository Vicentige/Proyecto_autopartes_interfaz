package cl.ucm.autopartes.datos

import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.Venta

/**
 * Contrato abstracto para cargar y guardar los datos de AutoPartesPro.
 *
 * Se define en `shared/commonMain` para que la fachada y la interfaz gráfica no dependan
 * directamente de `java.io.File`, respetando el desacoplamiento multiplataforma de KMP.
 */
abstract class RepositorioAutoPartes {
    /** Lista interna de advertencias detectadas al leer archivos (líneas corruptas o errores I/O). */
    protected val avisosCargaInternos: MutableList<String> = mutableListOf()

    /** Retorna una copia inmutable de los avisos generados durante la última carga de datos. */
    fun obtenerAvisosCarga(): List<String> = avisosCargaInternos.toList()

    /** Limpia los avisos acumulados antes de ejecutar una nueva carga inicial. */
    fun limpiarAvisosCarga() {
        avisosCargaInternos.clear()
    }

    /** Carga la lista de repuestos almacenados de forma persistente. */
    abstract fun cargarRepuestos(): MutableList<Repuesto>

    /** Carga la lista de clientes almacenados de forma persistente. */
    abstract fun cargarClientes(): MutableList<Cliente>

    /**
     * Carga el historial de ventas vinculándolo con los clientes y repuestos ya cargados.
     *
     * @param mapaClientes Mapa indexado por RUT normalizado hacia instancias de [Cliente].
     * @param mapaRepuestos Mapa indexado por SKU hacia instancias de [Repuesto].
     */
    abstract fun cargarVentas(
        mapaClientes: Map<String, Cliente>,
        mapaRepuestos: Map<String, Repuesto>
    ): MutableList<Venta>

    /** Persiste el catálogo completo de repuestos en el medio de almacenamiento. */
    abstract fun guardarRepuestos(repuestos: List<Repuesto>)

    /** Persiste la lista completa de clientes en el medio de almacenamiento. */
    abstract fun guardarClientes(clientes: List<Cliente>)

    /** Persiste el historial completo de ventas en el medio de almacenamiento. */
    abstract fun guardarVentas(ventas: List<Venta>)
}
