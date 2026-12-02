package cl.ucm.autopartes.datos

import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.Venta

/**
 * Contrato abstracto para cargar y guardar los datos de AutoPartesPro.
 * Al igual que RepositorioEstudiantes en el proyecto de referencia, se define en shared/commonMain
 * para que la interfaz gráfica no dependa directamente de java.io.File.
 */
abstract class RepositorioAutoPartes {
    abstract fun cargarRepuestos(): MutableList<Repuesto>
    abstract fun cargarClientes(): MutableList<Cliente>
    abstract fun cargarVentas(
        mapaClientes: Map<String, Cliente>,
        mapaRepuestos: Map<String, Repuesto>
    ): MutableList<Venta>

    abstract fun guardarRepuestos(repuestos: List<Repuesto>)
    abstract fun guardarClientes(clientes: List<Cliente>)
    abstract fun guardarVentas(ventas: List<Venta>)
}
