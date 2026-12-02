package cl.ucm.autopartes.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.Venta
import cl.ucm.autopartes.servicio.AutoPartesConexion
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToLong

@Composable
fun PantallaVentas(
    conexion: AutoPartesConexion,
    repuestos: List<Repuesto>,
    clientes: List<Cliente>,
    ventas: List<Venta>,
    onDatosActualizados: () -> Unit
) {
    // --- 1. Estados principales de la pantalla ---
    // Alterna entre la vista del punto de venta (false) y el historial de Venta (true)
    var verHistorial by remember { mutableStateOf(false) }

    // Estados de búsqueda para repuestos, clientes e historial
    var busquedaRepuesto by remember { mutableStateOf("") }
    var busquedaCliente by remember { mutableStateOf("") }
    var busquedaHistorial by remember { mutableStateOf("") }

    // Cliente elegido para la compra actual y mapa inmutable del carrito (Repuesto -> Cantidad)
    var clienteSeleccionado by remember { mutableStateOf<Cliente?>(null) }
    var carrito by remember { mutableStateOf<Map<Repuesto, Int>>(emptyMap()) }
    // Texto editable de cantidad por SKU para permitir escribir manualmente sin perder foco ni romper límites
    var textosCantidad by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    // Estados para popups: boleta generada, venta a anular y mensajes de advertencia
    var boletaAMostrar by remember { mutableStateOf<String?>(null) }
    var ventaAAnular by remember { mutableStateOf<Venta?>(null) }
    var mensajeError by remember { mutableStateOf<String?>(null) }

    // --- 2. Barra superior: título y botón para cambiar entre Nueva Venta e Historial ---
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (verHistorial) "Historial de Venta" else "Punto de Venta",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!verHistorial) {
                Button(onClick = { verHistorial = false }) { Text("Nueva Venta") }
                OutlinedButton(onClick = { verHistorial = true }) { Text("Historial (${ventas.size})") }
            } else {
                OutlinedButton(onClick = { verHistorial = false }) { Text("Nueva Venta") }
                Button(onClick = { verHistorial = true }) { Text("Historial (${ventas.size})") }
            }
        }
    }

    HorizontalDivider()

    // --- 3. Contenido principal según la vista elegida ---
    if (!verHistorial) {
        // ==================== VISTA A: NUEVA VENTA (2 COLUMNAS) ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // ---------- COLUMNA IZQUIERDA: Buscador y listado de repuestos ----------
            Column(
                modifier = Modifier.weight(1.3f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = busquedaRepuesto,
                    onValueChange = { busquedaRepuesto = it },
                    label = { Text("Buscar repuesto (SKU, nombre o marca)...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Filtra el catálogo real en tiempo real
                val repuestosFiltrados = repuestos.filter { r ->
                    val q = busquedaRepuesto.trim()
                    q.isEmpty() ||
                        r.codigoSKU.contains(q, ignoreCase = true) ||
                        r.nombre.contains(q, ignoreCase = true) ||
                        r.marca.contains(q, ignoreCase = true)
                }

                if (repuestosFiltrados.isEmpty()) {
                    Text("No se encontraron repuestos.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    repuestosFiltrados.forEach { r ->
                        // Calcula cuánto stock queda disponible restando lo que ya está en el carrito
                        val enCarrito = carrito[r] ?: 0
                        val disponibles = r.stock - enCarrito

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("[${r.codigoSKU}] ${r.nombre}", fontWeight = FontWeight.Bold)
                                    Text(
                                        "${r.marca} | Venta: $${r.calcularPrecioVenta().roundToLong()} | Disponibles: $disponibles",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                // Botón rápido que suma +1 unidad al carrito respetando el límite de stock
                                Button(
                                    onClick = {
                                        if (disponibles > 0) {
                                            val nuevaCantidad = enCarrito + 1
                                            carrito = carrito + (r to nuevaCantidad)
                                            textosCantidad = textosCantidad + (r.codigoSKU to nuevaCantidad.toString())
                                        }
                                    },
                                    enabled = disponibles > 0
                                ) {
                                    Text(if (disponibles > 0) "+ Agregar" else "Sin stock")
                                }
                            }
                        }
                    }
                }
            }

            // ---------- COLUMNA DERECHA: Cliente (arriba), Carrito (medio), Confirmar/Cancelar (abajo) ----------
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 3.1 Tarjeta de buscador y selección de Cliente
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Cliente Comprador", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                        val cliActual = clienteSeleccionado
                        if (cliActual != null) {
                            // Muestra el cliente ya elegido y su convenio (Patrón Strategy)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cliActual.nombre, fontWeight = FontWeight.Bold)
                                    Text(
                                        "RUT: ${cliActual.rut} | ${cliActual.estrategiaDescuento.descripcion}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OutlinedButton(onClick = { clienteSeleccionado = null }) {
                                    Text("Cambiar")
                                }
                            }
                        } else {
                            // Buscador por RUT (normalizado con o sin puntos) o por nombre
                            val clientesFiltrados = if(busquedaCliente.isBlank()){
                                emptyList()
                            } else {
                                clientes.filter { c ->
                                    val q = busquedaCliente.trim()
                                    val qRut = Cliente.normalizarRut(q)
                                    Cliente.normalizarRut(c.rut).contains(qRut, ignoreCase = true) ||
                                    c.nombre.contains(q, ignoreCase = true) ||
                                    c.rut.contains(q, ignoreCase = true)
                                }
                            }

                            // box ancla el menu flotante exactamente debajo del cuadro de texto
                            Box (modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = busquedaCliente,
                                    onValueChange = { busquedaCliente = it },
                                    label = { Text("Buscar cliente (RUT o nombre)...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                // Muestra un menú flotante con los clientes filtrados y solo se abre cuando se escribe algo
                                DropdownMenu(
                                    expanded = busquedaCliente.isNotBlank(),
                                    onDismissRequest = {busquedaCliente = "" },
                                    modifier = Modifier.heightIn(max = 220.dp),
                                    properties = PopupProperties(focusable = false)
                                ) {
                                    if(clientesFiltrados.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("No se encontraron clientes") },
                                            onClick = { /* No hace nada */ },
                                            enabled = false
                                        )
                                    }else {
                                        clientesFiltrados.forEach { c ->
                                            DropdownMenuItem(
                                                text = { Text("${c.nombre} (${c.rut})") },
                                                onClick = {
                                                    clienteSeleccionado = c
                                                    busquedaCliente = ""
                                                }
                                            )
                                        }
                                    }
                                }
                            }    
                        }
                    }
                }

                // 3.2 Tarjeta del Carrito de Compras
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Carrito (${carrito.values.sum()} un.)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                        if (carrito.isEmpty()) {
                            Text(
                                "El carrito está vacío. Agrega repuestos desde el listado de la izquierda.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            carrito.forEach { (repuesto, cantidad) ->
                                val subtotalItem = (repuesto.calcularPrecioVenta() * cantidad).roundToLong()
                                val textoCantidad = textosCantidad[repuesto.codigoSKU] ?: cantidad.toString()
                                val numeroEscrito = textoCantidad.toIntOrNull()
                                val cantidadFueraDeLimite = numeroEscrito == null || numeroEscrito !in 1..repuesto.stock

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(repuesto.nombre, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                            Text("[${repuesto.codigoSKU}] $$subtotalItem", style = MaterialTheme.typography.bodySmall)
                                        }
                                        // Botón para restar 1 unidad (si llega a 0, lo quita del carrito)
                                        OutlinedButton(
                                            onClick = {
                                                if (cantidad > 1) {
                                                    val nueva = cantidad - 1
                                                    carrito = carrito + (repuesto to nueva)
                                                    textosCantidad = textosCantidad + (repuesto.codigoSKU to nueva.toString())
                                                } else {
                                                    carrito = carrito - repuesto
                                                    textosCantidad = textosCantidad - repuesto.codigoSKU
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                        ) { Text("-") }

                                        // Campo numérico editable: permite escribir la cantidad validando 1..stock
                                        OutlinedTextField(
                                            value = textoCantidad,
                                            onValueChange = { entrada ->
                                                val soloDigitos = entrada.filter { it.isDigit() }
                                                textosCantidad = textosCantidad + (repuesto.codigoSKU to soloDigitos)
                                                val valor = soloDigitos.toIntOrNull()
                                                if (valor != null && valor in 1..repuesto.stock) {
                                                    carrito = carrito + (repuesto to valor)
                                                }
                                            },
                                            singleLine = true,
                                            isError = cantidadFueraDeLimite,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                textAlign = TextAlign.Center,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.width(68.dp)
                                        )

                                        // Botón para sumar 1 unidad (solo si hay stock disponible)
                                        OutlinedButton(
                                            onClick = {
                                                if (repuesto.tieneStockSuficiente(cantidad + 1)) {
                                                    val nueva = cantidad + 1
                                                    carrito = carrito + (repuesto to nueva)
                                                    textosCantidad = textosCantidad + (repuesto.codigoSKU to nueva.toString())
                                                }
                                            },
                                            enabled = repuesto.tieneStockSuficiente(cantidad + 1),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                        ) { Text("+") }
                                    }

                                    // Aviso contextual inmediato si el número escrito excede el stock o es 0/vacío
                                    if (cantidadFueraDeLimite) {
                                        Text(
                                            text = "Cantidad inválida (disponible: 1 a ${repuesto.stock} en stock)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        // Cálculo de totales en vivo delegando el descuento al cliente (Strategy)
                        val subtotalBruto = carrito.entries.sumOf { (r, c) -> r.calcularPrecioVenta() * c }
                        val totalFinal = clienteSeleccionado?.calcularTotalConDescuento(subtotalBruto) ?: subtotalBruto
                        val montoDescuento = (subtotalBruto - totalFinal).roundToLong()

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal bruto:", style = MaterialTheme.typography.bodySmall)
                            Text("$${subtotalBruto.roundToLong()}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Descuento:", style = MaterialTheme.typography.bodySmall)
                            Text("-$$montoDescuento", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TOTAL:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("$${totalFinal.roundToLong()}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                // 3.3 Botones Confirmar y Cancelar abajo del carrito
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val cli = clienteSeleccionado
                            val hayCantidadesInvalidas = carrito.any { (rep, cant) ->
                                val n = (textosCantidad[rep.codigoSKU] ?: cant.toString()).toIntOrNull()
                                n == null || n !in 1..rep.stock
                            }
                            if (cli == null) {
                                mensajeError = "Debes seleccionar un cliente antes de confirmar la compra."
                            } else if (carrito.isEmpty()) {
                                mensajeError = "El carrito está vacío. Agrega al menos un repuesto."
                            } else if (hayCantidadesInvalidas) {
                                mensajeError = "Revisa las cantidades del carrito: cada producto debe tener entre 1 y su stock disponible."
                            } else {
                                try {
                                    // La fachada procesa el carrito, descuenta stock y guarda ventas.txt + repuestos.txt
                                    val ventasCreadas = conexion.registrarVentaCarrito(cli, carrito)
                                    // Solicita a App.kt refrescar las pantallas con el nuevo estado
                                    onDatosActualizados()
                                    // Genera una única boleta unificada con todos los productos del carrito
                                    boletaAMostrar = Venta.generarBoletaConjunta(ventasCreadas)
                                    // Limpia el punto de venta para la siguiente compra
                                    carrito = emptyMap()
                                    textosCantidad = emptyMap()
                                    clienteSeleccionado = null
                                } catch (e: Exception) {
                                    mensajeError = e.message
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Confirmar")
                    }

                    OutlinedButton(
                        onClick = {
                            carrito = emptyMap()
                            textosCantidad = emptyMap()
                            clienteSeleccionado = null
                            busquedaCliente = ""
                        },
                        enabled = carrito.isNotEmpty() || clienteSeleccionado != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    } else {
        // ==================== VISTA B: HISTORIAL DE VENTAS ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Total recaudado: $${conexion.montoTotalRecaudado().roundToLong()}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = busquedaHistorial,
                onValueChange = { busquedaHistorial = it },
                label = { Text("Buscar por ID, cliente o repuesto...") },
                singleLine = true,
                modifier = Modifier.width(320.dp)
            )
        }

        // Filtra y muestra las ventas más recientes primero
        val ventasFiltradas = ventas.reversed().filter { v ->
            val q = busquedaHistorial.trim()
            q.isEmpty() ||
                v.idVenta.toString().contains(q, ignoreCase = true) ||
                v.cliente.nombre.contains(q, ignoreCase = true) ||
                Cliente.normalizarRut(v.cliente.rut).contains(Cliente.normalizarRut(q), ignoreCase = true) ||
                v.repuesto.codigoSKU.contains(q, ignoreCase = true) ||
                v.repuesto.nombre.contains(q, ignoreCase = true)
        }

        if (ventasFiltradas.isEmpty()) {
            Text("No hay ventas registradas que coincidan con la búsqueda.")
        } else {
            ventasFiltradas.forEach { v ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Venta #${v.idVenta} (${v.fecha}) — $${v.montoTotal.roundToLong()}", fontWeight = FontWeight.Bold)
                            Text(
                                "Cliente: ${v.cliente.nombre} (${v.cliente.rut}) | [${v.repuesto.codigoSKU}] ${v.repuesto.nombre} x${v.cantidad}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Abre el comprobante individual de esta venta
                            OutlinedButton(onClick = { boletaAMostrar = v.generarComprobante() }) {
                                Text("Ver Boleta")
                            }
                            // Abre el popup de confirmación para anular y devolver stock
                            OutlinedButton(onClick = { ventaAAnular = v }) {
                                Text("Anular")
                            }
                        }
                    }
                }
            }
        }
    }

    // --- 4. Popup para visualizar la Boleta unificada o individual ---
    val textoBoleta = boletaAMostrar
    if (textoBoleta != null) {
        AlertDialog(
            onDismissRequest = { boletaAMostrar = null },
            title = { Text("Comprobante / Boleta") },
            text = {
                Text(
                    text = textoBoleta,
                    fontFamily = FontFamily.Monospace, // Fuente de ancho fijo para alinear los bordes
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(onClick = { boletaAMostrar = null }) {
                    Text("Cerrar")
                }
            }
        )
    }

    // --- 5. Popup de confirmación para anular una venta y devolver el stock ---
    val objetivoAnular = ventaAAnular
    if (objetivoAnular != null) {
        AlertDialog(
            onDismissRequest = { ventaAAnular = null },
            title = { Text("Confirmar anulación") },
            text = {
                Text(
                    "¿Deseas anular la Venta #${objetivoAnular.idVenta}?\n" +
                        "Se devolverán ${objetivoAnular.cantidad} unidad(es) de '${objetivoAnular.repuesto.nombre}' al stock."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            // La fachada anula la venta, devuelve stock y guarda ventas.txt + repuestos.txt
                            val ok = conexion.anularVenta(objetivoAnular.idVenta)
                            if (ok) {
                                onDatosActualizados()
                            } else {
                                mensajeError = "No se pudo anular la venta #${objetivoAnular.idVenta}."
                            }
                        } catch (e: Exception) {
                            mensajeError = e.message
                        }
                        ventaAAnular = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Sí, anular")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { ventaAAnular = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- 6. Popup emergente para advertencias y errores ---
    if (mensajeError != null) {
        AlertDialog(
            onDismissRequest = { mensajeError = null },
            title = { Text("Advertencia", color = MaterialTheme.colorScheme.error) },
            text = { Text(mensajeError!!) },
            confirmButton = {
                Button(onClick = { mensajeError = null }) {
                    Text("Entendido")
                }
            }
        )
    }
}
