package cl.ucm.autopartes

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import cl.ucm.autopartes.datos.RepositorioAutoPartes
import cl.ucm.autopartes.factory.RepuestoFactory
import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.RepuestoAlternativo
import cl.ucm.autopartes.modelo.RepuestoOriginal
import cl.ucm.autopartes.modelo.Venta
import cl.ucm.autopartes.servicio.AutoPartesConexion
import java.io.File

/**
 * Implementación JVM del repositorio usando java.io.File.
 * Vive en desktopApp porque commonMain es multiplataforma y no accede directamente a java.io.File.
 */
private class RepositorioArchivoAutoPartes(
    private val carpetaDatos: File
) : RepositorioAutoPartes() {

    private val archivoRepuestos = File(carpetaDatos, "repuestos.txt")
    private val archivoClientes = File(carpetaDatos, "clientes.txt")
    private val archivoVentas = File(carpetaDatos, "ventas.txt")

    override fun cargarRepuestos(): MutableList<Repuesto> {
        val lista = mutableListOf<Repuesto>()
        if (!archivoRepuestos.exists()) return lista

        archivoRepuestos.forEachLine { linea ->
            try {
                if (linea.isNotBlank()) {
                    val partes = linea.split(";")
                    if (partes.size >= 8) {
                        val repuesto = RepuestoFactory.crearRepuesto(
                            tipo = partes[0].trim(),
                            sku = partes[1].trim(),
                            nombre = partes[2].trim(),
                            marca = partes[3].trim(),
                            costo = partes[4].trim().toDouble(),
                            stock = partes[5].trim().toInt(),
                            extra1 = partes[6].trim(),
                            extra2 = partes[7].trim().toBoolean()
                        )
                        lista.add(repuesto)
                    }
                }
            } catch (e: Exception) {
                println("[AVISO] Línea de repuesto descartada: ${e.message}")
            }
        }
        return lista
    }

    override fun cargarClientes(): MutableList<Cliente> {
        val lista = mutableListOf<Cliente>()
        if (!archivoClientes.exists()) return lista

        archivoClientes.forEachLine { linea ->
            try {
                if (linea.isNotBlank()) {
                    val partes = linea.split(";")
                    if (partes.size >= 4) {
                        val cliente = Cliente(
                            rut = partes[0].trim(),
                            nombre = partes[1].trim(),
                            telefono = partes[2].trim(),
                            esTallerMecanico = partes[3].trim().toBoolean()
                        )
                        lista.add(cliente)
                    }
                }
            } catch (e: Exception) {
                println("[AVISO] Línea de cliente descartada: ${e.message}")
            }
        }
        return lista
    }

    override fun cargarVentas(
        mapaClientes: Map<String, Cliente>,
        mapaRepuestos: Map<String, Repuesto>
    ): MutableList<Venta> {
        val lista = mutableListOf<Venta>()
        if (!archivoVentas.exists()) return lista

        archivoVentas.forEachLine { linea ->
            try {
                if (linea.isNotBlank()) {
                    val partes = linea.split(";")
                    if (partes.size >= 7) {
                        val idVenta = partes[0].trim().toInt()
                        val fecha = partes[1].trim()
                        val rutCliente = partes[2].trim()
                        val skuRepuesto = partes[3].trim()
                        val cantidad = partes[4].trim().toInt()
                        val completada = partes[6].trim().toBoolean()

                        val cliente = mapaClientes[Cliente.normalizarRut(rutCliente)]
                            ?: mapaClientes[rutCliente]
                        val repuesto = mapaRepuestos[skuRepuesto]

                        if (cliente != null && repuesto != null) {
                            lista.add(
                                Venta(
                                    idVenta = idVenta,
                                    fecha = fecha,
                                    cliente = cliente,
                                    repuesto = repuesto,
                                    cantidad = cantidad,
                                    completadaInicial = completada
                                )
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                println("[AVISO] Línea de venta descartada: ${e.message}")
            }
        }
        return lista
    }

    override fun guardarRepuestos(repuestos: List<Repuesto>) {
        carpetaDatos.mkdirs()
        val contenido = repuestos.joinToString("\n") { r ->
            when (r) {
                is RepuestoOriginal ->
                    "ORIGINAL;${r.codigoSKU};${r.nombre};${r.marca};${r.costoBase};${r.stock};${r.garantiaMeses};${r.certificadoOEM}"
                is RepuestoAlternativo ->
                    "ALTERNATIVO;${r.codigoSKU};${r.nombre};${r.marca};${r.costoBase};${r.stock};${r.fabricanteGenerico};${r.incluyeKitInstalacion}"
                else ->
                    "ALTERNATIVO;${r.codigoSKU};${r.nombre};${r.marca};${r.costoBase};${r.stock};Genérico;false"
            }
        }
        archivoRepuestos.writeText(contenido)
    }

    override fun guardarClientes(clientes: List<Cliente>) {
        carpetaDatos.mkdirs()
        val contenido = clientes.joinToString("\n") { c ->
            "${c.rut};${c.nombre};${c.telefono};${c.esTallerMecanico}"
        }
        archivoClientes.writeText(contenido)
    }

    override fun guardarVentas(ventas: List<Venta>) {
        carpetaDatos.mkdirs()
        val contenido = ventas.joinToString("\n") { v ->
            "${v.idVenta};${v.fecha};${v.cliente.rut};${v.repuesto.codigoSKU};${v.cantidad};${v.montoTotal};${v.completada}"
        }
        archivoVentas.writeText(contenido)
    }
}

/**
 * Busca la carpeta 'datos' ya sea ejecutando desde la raíz del proyecto
 * o desde el submódulo desktopApp (../datos).
 */
private fun resolverCarpetaDatos(): File {
    val directa = File(System.getProperty("user.dir"), "datos")
    if (directa.exists()) return directa
    return File(System.getProperty("user.dir"), "../datos")
}

fun main() = application {
    // 1. Crea el repositorio de archivos JVM y la fachada de conexión (Patrón Facade)
    val repositorio = RepositorioArchivoAutoPartes(resolverCarpetaDatos())
    val conexion = AutoPartesConexion(repositorio)

    // 2. La fachada coordina la carga inicial de repuestos, clientes y ventas desde datos/*.txt
    conexion.cargarDatosIniciales()

    val windowState = rememberWindowState(width = 1080.dp, height = 740.dp)
    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "AutoPartesPro",
        icon = logoPainter()
    ) {
        // La UI recibe únicamente la fachada AutoPartesConexion, desacoplada de archivos y fábrica
        App(
            conexion = conexion,
            onSalir = ::exitApplication
        )
    }
}
