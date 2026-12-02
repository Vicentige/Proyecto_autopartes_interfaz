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
 * Implementación JVM del repositorio usando `java.io.File`.
 *
 * Vive en `desktopApp` porque `commonMain` es multiplataforma y no accede directamente a `java.io.File`.
 * Protege toda operación de lectura/escritura con bloques `try-catch` y registra cualquier línea
 * corrupta en [avisosCargaInternos] para mostrarla visualmente en la interfaz gráfica.
 */
private class RepositorioArchivoAutoPartes(
    private val carpetaDatos: File
) : RepositorioAutoPartes() {

    private val archivoRepuestos = File(carpetaDatos, "repuestos.txt")
    private val archivoClientes = File(carpetaDatos, "clientes.txt")
    private val archivoVentas = File(carpetaDatos, "ventas.txt")

    /**
     * Limpia el delimitador ';' y saltos de línea antes de escribir en archivos de texto
     * para impedir que un campo corrompa las columnas al volver a leer el archivo.
     */
    private fun sanitizarCampo(valor: String): String =
        valor.replace(";", ",").replace("\r", " ").replace("\n", " ").trim()

    override fun cargarRepuestos(): MutableList<Repuesto> {
        val lista = mutableListOf<Repuesto>()
        if (!archivoRepuestos.exists()) return lista

        // Try-catch global: protege errores de apertura o permisos al leer repuestos.txt
        try {
            var numeroLinea = 0
            archivoRepuestos.forEachLine { linea ->
                numeroLinea++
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
                        } else {
                            avisosCargaInternos.add("repuestos.txt (línea $numeroLinea): formato incompleto, se omitió el registro.")
                        }
                    }
                } catch (e: Exception) {
                    avisosCargaInternos.add("repuestos.txt (línea $numeroLinea): registro inválido (${e.message}).")
                }
            }
        } catch (e: Exception) {
            avisosCargaInternos.add("No se pudo abrir o leer repuestos.txt: ${e.message}")
        }
        return lista
    }

    override fun cargarClientes(): MutableList<Cliente> {
        val lista = mutableListOf<Cliente>()
        if (!archivoClientes.exists()) return lista

        // Try-catch global: protege errores de I/O al abrir clientes.txt
        try {
            var numeroLinea = 0
            archivoClientes.forEachLine { linea ->
                numeroLinea++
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
                        } else {
                            avisosCargaInternos.add("clientes.txt (línea $numeroLinea): formato incompleto, se omitió el registro.")
                        }
                    }
                } catch (e: Exception) {
                    avisosCargaInternos.add("clientes.txt (línea $numeroLinea): registro inválido (${e.message}).")
                }
            }
        } catch (e: Exception) {
            avisosCargaInternos.add("No se pudo abrir o leer clientes.txt: ${e.message}")
        }
        return lista
    }

    override fun cargarVentas(
        mapaClientes: Map<String, Cliente>,
        mapaRepuestos: Map<String, Repuesto>
    ): MutableList<Venta> {
        val lista = mutableListOf<Venta>()
        if (!archivoVentas.exists()) return lista

        // Try-catch global: protege errores de I/O al abrir ventas.txt
        try {
            var numeroLinea = 0
            archivoVentas.forEachLine { linea ->
                numeroLinea++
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
                            } else {
                                avisosCargaInternos.add("ventas.txt (línea $numeroLinea): cliente ($rutCliente) o SKU ($skuRepuesto) no encontrado.")
                            }
                        } else {
                            avisosCargaInternos.add("ventas.txt (línea $numeroLinea): formato incompleto, se omitió el registro.")
                        }
                    }
                } catch (e: Exception) {
                    avisosCargaInternos.add("ventas.txt (línea $numeroLinea): registro inválido (${e.message}).")
                }
            }
        } catch (e: Exception) {
            avisosCargaInternos.add("No se pudo abrir o leer ventas.txt: ${e.message}")
        }
        return lista
    }

    override fun guardarRepuestos(repuestos: List<Repuesto>) {
        try {
            carpetaDatos.mkdirs()
            val contenido = repuestos.joinToString("\n") { r ->
                val sku = sanitizarCampo(r.codigoSKU)
                val nombre = sanitizarCampo(r.nombre)
                val marca = sanitizarCampo(r.marca)
                when (r) {
                    is RepuestoOriginal ->
                        "ORIGINAL;$sku;$nombre;$marca;${r.costoBase};${r.stock};${r.garantiaMeses};${r.certificadoOEM}"
                    is RepuestoAlternativo ->
                        "ALTERNATIVO;$sku;$nombre;$marca;${r.costoBase};${r.stock};${sanitizarCampo(r.fabricanteGenerico)};${r.incluyeKitInstalacion}"
                    else ->
                        "ALTERNATIVO;$sku;$nombre;$marca;${r.costoBase};${r.stock};Genérico;false"
                }
            }
            archivoRepuestos.writeText(contenido)
        } catch (e: Exception) {
            throw IllegalStateException("No se pudo guardar repuestos.txt: ${e.message}", e)
        }
    }

    override fun guardarClientes(clientes: List<Cliente>) {
        try {
            carpetaDatos.mkdirs()
            val contenido = clientes.joinToString("\n") { c ->
                "${sanitizarCampo(c.rut)};${sanitizarCampo(c.nombre)};${sanitizarCampo(c.telefono)};${c.esTallerMecanico}"
            }
            archivoClientes.writeText(contenido)
        } catch (e: Exception) {
            throw IllegalStateException("No se pudo guardar clientes.txt: ${e.message}", e)
        }
    }

    override fun guardarVentas(ventas: List<Venta>) {
        try {
            carpetaDatos.mkdirs()
            val contenido = ventas.joinToString("\n") { v ->
                "${v.idVenta};${sanitizarCampo(v.fecha)};${sanitizarCampo(v.cliente.rut)};${sanitizarCampo(v.repuesto.codigoSKU)};${v.cantidad};${v.montoTotal};${v.completada}"
            }
            archivoVentas.writeText(contenido)
        } catch (e: Exception) {
            throw IllegalStateException("No se pudo guardar ventas.txt: ${e.message}", e)
        }
    }
}

/**
 * Localiza la carpeta `datos` de forma robusta sin importar desde qué subcarpeta se inicie el proceso.
 *
 * Busca primero desde el directorio de trabajo (`user.dir`) subiendo hasta 4 niveles y revisando
 * subrutas conocidas del proyecto; si no existe, busca respecto a la ubicación del `.jar`/clases
 * y, en último caso, crea `./datos`.
 */
private fun resolverCarpetaDatos(): File {
    val puntoInicio = File(System.getProperty("user.dir")).canonicalFile
    val rutasCandidatas = mutableListOf<File>()

    // 1. Subir hasta 4 niveles buscando ./datos o subcarpetas del proyecto
    var actual: File? = puntoInicio
    repeat(4) {
        val dir = actual
        if (dir != null) {
            rutasCandidatas.add(File(dir, "datos"))
            rutasCandidatas.add(File(dir, "AutoPartesPro/datos"))
            rutasCandidatas.add(File(dir, "AutoPartesPro_Wizard/AutoPartesPro_Wizard/AutoPartesPro/datos"))
            actual = dir.parentFile
        }
    }

    // 2. También inspecciona desde la carpeta de clases compiladas (build/classes/...) hacia arriba
    try {
        val ubicacionCodigo = RepositorioArchivoAutoPartes::class.java.protectionDomain?.codeSource?.location
        if (ubicacionCodigo != null) {
            var dirClases: File? = File(ubicacionCodigo.toURI()).canonicalFile
            repeat(6) {
                val dir = dirClases
                if (dir != null) {
                    rutasCandidatas.add(File(dir, "datos"))
                    dirClases = dir.parentFile
                }
            }
        }
    } catch (_: Exception) {
        // Si no se puede resolver la URI del bytecode, continúa con los candidatos de user.dir
    }

    val encontrada = rutasCandidatas.firstOrNull { it.exists() && it.isDirectory }
    return encontrada ?: File(puntoInicio, "datos")
}

fun main() = application {
    // 1. Crea el repositorio de archivos JVM y la fachada de conexión (Patrón Facade)
    val repositorio = RepositorioArchivoAutoPartes(resolverCarpetaDatos())
    val conexion = AutoPartesConexion(repositorio)

    // 2. Carga inicial protegida: nunca cierra la app antes de mostrar la ventana
    try {
        conexion.cargarDatosIniciales()
    } catch (_: Exception) {
        // Los avisos quedan almacenados dentro de AutoPartesConexion para mostrarse en la GUI
    }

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
