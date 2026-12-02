package cl.ucm.autopartes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.BitmapPainter
import cl.ucm.autopartes.servicio.AutoPartesPro
import cl.ucm.autopartes.datos.RepositorioAutoPartes
import cl.ucm.autopartes.ui.*
import cl.ucm.autopartes.resources.Res
import cl.ucm.autopartes.resources.logo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.imageResource

private val ColoresClaros = lightColorScheme(
    primary = Color(0xFF355C7D),
    onPrimary = Color.White,
    background = Color(0xFFCED8F3),
    surface = Color(0xFFB2C0C9),
    surfaceContainerHigh = Color.White,
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val ColoresOscuros = darkColorScheme(
    primary = Color(0xFFAAC7E8),
    onPrimary = Color(0xFF17324A),
    background = Color(0xFF121820),
    surface = Color(0xFF202A35),
    surfaceContainerHigh = Color(0xFF202A35),
    error = Color(0xFFD64545),
    onError = Color.White
)

@Composable
fun App(
    manager: AutoPartesPro,
    repositorio: RepositorioAutoPartes? = null,
    onSalir: () -> Unit = {}
) {
    
    // Tema oscuro por defecto
    var usarTemaOscuro by remember { mutableStateOf(true) }
    // Controla qué botón de la barra se ve activo
    var seccionActual by remember { mutableStateOf("INICIO") }

    var versionDatos by remember { mutableStateOf(0) }

    val guardarYRefrescar: () -> Unit = {
        repositorio?.guardarRepuestos(manager.listarRepuestos())
        repositorio?.guardarClientes(manager.listarClientes())
        repositorio?.guardarVentas(manager.listarVentas())
        versionDatos++ 
    }

    val repuestos = remember(versionDatos) { manager.listarRepuestos() }
    val clientes = remember(versionDatos) { manager.listarClientes() }
    val ventas = remember(versionDatos) { manager.listarVentas() }
    
    MaterialTheme(
        colorScheme = if (usarTemaOscuro) ColoresOscuros else ColoresClaros
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Encabezado superior
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = logoPainter(),
                            contentDescription = "Logo de AutoPartesPro",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )

                        Spacer(Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "AutoPartesPro",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Gestión de Repuestos, Clientes y Ventas",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Spacer(Modifier.weight(1f))
                        if (usarTemaOscuro){
                            Text("Tema oscuro")
                        } else Text("Tema claro")
                        
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = usarTemaOscuro,
                            onCheckedChange = { usarTemaOscuro = it }
                        )

                        Spacer(Modifier.width(14.dp))

                        Button(
                            onClick = onSalir,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text("Salir")
                        }
                    }
                }

                // 2. Barra de navegación
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val secciones = listOf(
                        "INICIO" to "Inicio y Resumen",
                        "REPUESTOS" to "Repuestos",
                        "CLIENTES" to "Clientes",
                        "VENTAS" to "Ventas"
                    )
                    secciones.forEach { (clave, etiqueta) ->
                        if (seccionActual == clave) {
                            Button(onClick = { seccionActual = clave }, modifier = Modifier.weight(1f)) {
                                Text(etiqueta)
                            }
                        } else {
                            OutlinedButton(onClick = { seccionActual = clave }, modifier = Modifier.weight(1f)) {
                                Text(etiqueta)
                            }
                        }
                    }
                }

                // 3. Contenido principal (maqueta de Inicio)
                Card(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        when (seccionActual) {
                            "INICIO" -> PantallaInicio(
                                totalRepuestos = repuestos.size,
                                totalClientes = clientes.size,
                                totalVentas = manager.cantidadTotalVentas(),
                                piezasVendidas = manager.cantidadTotalPiezasVendidas(),
                                totalRecaudado = manager.montoTotalRecaudado().toLong(),
                                onNavegar = { nuevaSeccion -> seccionActual = nuevaSeccion }
                            )
                            "REPUESTOS" -> PantallaRepuestos(
                                    manager = manager,
                                    repuestos = repuestos,
                                    onDatosActualizados = guardarYRefrescar
                                )
                            "CLIENTES" -> PantallaClientes(
                                manager = manager,
                                clientes = clientes,
                                onDatosActualizados = guardarYRefrescar
                            )
                            "VENTAS" -> PantallaVentas(
                                manager = manager,
                                repuestos = repuestos,
                                clientes = clientes,
                                ventas = ventas,
                                onDatosActualizados = guardarYRefrescar
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun logoPainter(): Painter {
    val bitmap = imageResource(Res.drawable.logo)
    return remember(bitmap) { BitmapPainter(bitmap, filterQuality = FilterQuality.High) }
}