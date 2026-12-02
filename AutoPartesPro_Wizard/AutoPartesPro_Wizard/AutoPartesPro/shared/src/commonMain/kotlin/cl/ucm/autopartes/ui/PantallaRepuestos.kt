package cl.ucm.autopartes.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.modelo.RepuestoAlternativo
import cl.ucm.autopartes.modelo.RepuestoOriginal
import cl.ucm.autopartes.servicio.AutoPartesConexion

private val PATRON_SKU = Regex("""^SKU-\d{3,}$""")

@Composable
fun PantallaRepuestos(
    conexion: AutoPartesConexion,
    repuestos: List<Repuesto>,
    onDatosActualizados: () -> Unit
) {
    // 1. Estados del buscador, filtro por tipo y del formulario
    var busqueda by remember { mutableStateOf("") }
    // Alterna entre "CUALQUIERA", "ORIGINAL" y "ALTERNATIVO"
    var filtroTipo by remember { mutableStateOf("CUALQUIERA") }
    var tipoSeleccionado by remember { mutableStateOf("ORIGINAL") }
    var sku by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var marca by remember { mutableStateOf("") }
    var costo by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var mensajeError by remember { mutableStateOf<String?>(null) }
    var repuestoAEliminar by remember { mutableStateOf<Repuesto?>(null) }

    // Estados para el diálogo de Actualizar Stock
    var repuestoParaStock by remember { mutableStateOf<Repuesto?>(null) }
    var variacionStock by remember { mutableStateOf("") }

    // Estados para el diálogo de Editar Repuesto (todo excepto stock)
    var repuestoAEditar by remember { mutableStateOf<Repuesto?>(null) }
    var editTipo by remember { mutableStateOf("ORIGINAL") }
    var editNombre by remember { mutableStateOf("") }
    var editMarca by remember { mutableStateOf("") }
    var editCosto by remember { mutableStateOf("") }
    var editGarantia by remember { mutableStateOf("12") }
    var editFabricante by remember { mutableStateOf("") }
    var editKit by remember { mutableStateOf(false) }

    // Campos que cambian según si es ORIGINAL (siempre OEM) o ALTERNATIVO
    var garantiaMeses by remember { mutableStateOf("12") }
    var fabricanteGenerico by remember { mutableStateOf("") }
    var incluyeKit by remember { mutableStateOf(false) }
    var mostrarFormulario by remember { mutableStateOf(false) }

    // Validaciones de los campos del formulario (incluye bloqueo del delimitador ';')
    val skuInvalido = sku.isNotEmpty() && !PATRON_SKU.matches(sku.trim().uppercase())
    val costoNumero = costo.trim().toDoubleOrNull()
    val CostoBaseInvalido = costo.isNotEmpty() && (costoNumero == null || costoNumero <= 0.0)
    val stockNumero = stock.trim().toIntOrNull()
    val StockInvalido = stock.isNotEmpty() && (stockNumero == null || stockNumero < 0)
    val garantiaNumero = garantiaMeses.trim().toIntOrNull()
    val garantiaInvalida = garantiaMeses.isNotEmpty() && (garantiaNumero == null || garantiaNumero <= 0)
    val nombreContienePuntoYComa = nombre.contains(";")
    val nombreInvalido = nombre.isNotEmpty() && (nombre.trim().isEmpty() || nombreContienePuntoYComa)
    val marcaContienePuntoYComa = marca.contains(";")
    val marcaInvalida = marca.isNotEmpty() && (marca.trim().isEmpty() || marcaContienePuntoYComa)
    val fabricanteContienePuntoYComa = fabricanteGenerico.contains(";")
    val fabricanteInvalido = fabricanteGenerico.isNotEmpty() && (fabricanteGenerico.trim().isEmpty() || fabricanteContienePuntoYComa)

    // Restablece todos los campos del formulario de creación (incluyendo tipo y campos específicos)
    val limpiarFormulario = {
        tipoSeleccionado = "ORIGINAL"
        sku = ""
        nombre = ""
        marca = ""
        costo = ""
        stock = ""
        garantiaMeses = "12"
        fabricanteGenerico = ""
        incluyeKit = false
    }

    

   
    // Título de la sección
    Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ){
            Text(
                text = "Gestión de Repuestos",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Button(onClick = { mostrarFormulario = true }) {
                Text("Agregar Repuesto")
            }
    }


    // 2. Tarjeta con el Formulario de Creación
    if(mostrarFormulario) {
        Dialog(
            onDismissRequest = { mostrarFormulario = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ){
            Card(
            modifier = Modifier.width(780.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
        ){
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ){
                Text("Nuevo Repuesto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                // Selector de tipo (ORIGINAL / ALTERNATIVO)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (tipoSeleccionado == "ORIGINAL") {
                        Button(onClick = { tipoSeleccionado = "ORIGINAL" }) { Text("Original") }
                        OutlinedButton(onClick = { tipoSeleccionado = "ALTERNATIVO" }) { Text("Alternativo") }
                    } else {
                        OutlinedButton(onClick = { tipoSeleccionado = "ORIGINAL" }) { Text("Original") }
                        Button(onClick = { tipoSeleccionado = "ALTERNATIVO" }) { Text("Alternativo") }
                    }
                }
            // Fila 1 de campos: SKU (fillMaxWidth respeta el padding de la Card sin desbordarse)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU (ej. SKU-101)") },
                        singleLine = true,
                        isError = skuInvalido,
                        supportingText = {
                            if (skuInvalido) {
                                Text("Formato inválido. Ej: SKU-101")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Fila 2 de campos: Nombre y Marca
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                        isError = nombreInvalido,
                        supportingText = {
                            if (nombreContienePuntoYComa) {
                                Text("No se permite el carácter ';'")
                            } else if (nombreInvalido) {
                                Text("El nombre no puede estar vacío")
                            }
                        },
                        modifier = Modifier.weight(1.5f)
                    )
                    OutlinedTextField(
                        value = marca,
                        onValueChange = { marca = it },
                        label = { Text("Marca") },
                        singleLine = true,
                        isError = marcaInvalida,
                        supportingText = {
                            if (marcaContienePuntoYComa) {
                                Text("No se permite el carácter ';'")
                            } else if (marcaInvalida) {
                                Text("La marca no puede estar vacía")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Fila 3 de campos: Costo y Stock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = costo,
                        onValueChange = { costo = it },
                        label = { Text("Costo Base ($)") },
                        singleLine = true,
                        isError = CostoBaseInvalido,
                        supportingText = {
                            if (CostoBaseInvalido) {
                                Text("Ingrese un valor válido mayor a 0")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it },
                        label = { Text("Stock") },
                        singleLine = true,
                        isError = StockInvalido,
                        supportingText = {
                            if (StockInvalido) {
                                Text("El valor debe ser >= 0")
                            }
                        },
                        modifier = Modifier.weight(0.7f)
                    )
                }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        // Campos que cambian dinámicamente según el botón elegido arriba
                        if (tipoSeleccionado == "ORIGINAL") {
                            // Un repuesto ORIGINAL ya implica certificación OEM automáticamente
                            OutlinedTextField(
                                value = garantiaMeses,
                                onValueChange = { garantiaMeses = it },
                                label = { Text("Garantía (meses)") },
                                singleLine = true,
                                isError = garantiaInvalida,
                                supportingText = {
                                    if (garantiaInvalida) {
                                        Text("El valor debe ser > 0")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            OutlinedTextField(
                                value = fabricanteGenerico,
                                onValueChange = { fabricanteGenerico = it },
                                label = { Text("Fabricante genérico") },
                                singleLine = true,
                                isError = fabricanteInvalido,
                                supportingText = {
                                    if (fabricanteContienePuntoYComa) {
                                        Text("No se permite el carácter ';'")
                                    } else if (fabricanteInvalido) {
                                        Text("El fabricante no puede estar vacío")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = incluyeKit, onCheckedChange = { incluyeKit = it })
                                Text("Kit")
                            }
                        }
                    }

                // Botones del formulario
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        val formularioOK = !skuInvalido && sku.isNotEmpty() &&
                            nombre.isNotBlank() && !nombreContienePuntoYComa &&
                            marca.isNotBlank() && !marcaContienePuntoYComa &&
                            costoNumero != null && costoNumero > 0.0 &&
                            stockNumero != null && stockNumero >= 0 &&
                            (if (tipoSeleccionado == "ORIGINAL") {
                                garantiaNumero != null && garantiaNumero > 0
                            } else {
                                fabricanteGenerico.isNotBlank() && !fabricanteContienePuntoYComa
                            })

                        if (!formularioOK) {
                            mensajeError = "Corrija los errores del formulario antes de guardar (no se permite ';' en textos)."
                        } else {
                            try {
                                // La fachada fabrica el repuesto, lo registra y guarda repuestos.txt
                                conexion.registrarRepuesto(
                                    tipo = tipoSeleccionado,
                                    sku = sku,
                                    nombre = nombre,
                                    marca = marca,
                                    costo = costoNumero,
                                    stock = stockNumero,
                                    extra1 = if (tipoSeleccionado == "ORIGINAL") garantiaMeses else fabricanteGenerico,
                                    extra2 = if (tipoSeleccionado == "ORIGINAL") true else incluyeKit
                                )
                                onDatosActualizados() // Solicita a App.kt refrescar la vista
                                limpiarFormulario()
                                mensajeError = null
                                mostrarFormulario = false
                            } catch (e: Exception) {
                                mensajeError = e.message
                            }
                        }
                    }) {
                        Text("Guardar Repuesto")
                    }
                    OutlinedButton(onClick = { limpiarFormulario() }) {
                        Text("Limpiar")
                    }
                    OutlinedButton(onClick = { mostrarFormulario = false }) {
                        Text("Cancelar")
                    }
                }
            }
        }   
    }
}

    
HorizontalDivider()

    // 3. Barra del catálogo: título + botón filtro cíclico (Cualquiera / Original / Alternativo) + buscador
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Catálogo Actual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            // Alterna el filtro en ciclo: CUALQUIERA -> ORIGINAL -> ALTERNATIVO -> CUALQUIERA
            val alternarFiltroTipo = {
                filtroTipo = when (filtroTipo) {
                    "CUALQUIERA" -> "ORIGINAL"
                    "ORIGINAL" -> "ALTERNATIVO"
                    else -> "CUALQUIERA"
                }
            }
            val etiquetaFiltro = when (filtroTipo) {
                "ORIGINAL" -> "Tipo: Original"
                "ALTERNATIVO" -> "Tipo: Alternativo"
                else -> "Tipo: Cualquiera"
            }
            if (filtroTipo == "CUALQUIERA") {
                OutlinedButton(onClick = alternarFiltroTipo) {
                    Text(etiquetaFiltro)
                }
            } else {
                Button(onClick = alternarFiltroTipo) {
                    Text(etiquetaFiltro)
                }
            }
        }
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            label = { Text("Buscar por SKU o nombre...") },
            singleLine = true,
            modifier = Modifier.width(300.dp)
        )
    }

    // Filtra simultáneamente por el tipo seleccionado y el texto de búsqueda
    val repuestosFiltrados = repuestos.filter { r ->
        val coincideTipo = when (filtroTipo) {
            "ORIGINAL" -> r is RepuestoOriginal
            "ALTERNATIVO" -> r is RepuestoAlternativo
            else -> true
        }
        val q = busqueda.trim()
        val coincideTexto = q.isEmpty() ||
            r.codigoSKU.contains(q, ignoreCase = true) ||
            r.nombre.contains(q, ignoreCase = true) ||
            r.marca.contains(q, ignoreCase = true)
        coincideTipo && coincideTexto
    }

    if (repuestosFiltrados.isEmpty()) {
        Text(
            text = "No se encontraron repuestos que coincidan con el filtro actual.",
            style = MaterialTheme.typography.bodyMedium
        )
    }

    repuestosFiltrados.forEach { r ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
        ){
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ){
                Column(modifier = Modifier.weight(1f)) {
                    Text("[${r.codigoSKU}] ${r.nombre} (${r.marca})", fontWeight = FontWeight.Bold)
                    // Muestra tipo y atributos propios de la subclase (polimorfismo visible en el catálogo)
                    val detalleTipo = when (r) {
                        is RepuestoOriginal ->
                            "ORIGINAL (OEM) · Garantía: ${r.garantiaMeses} meses"
                        is RepuestoAlternativo ->
                            "ALTERNATIVO · Fab.: ${r.fabricanteGenerico} · ${if (r.incluyeKitInstalacion) "Incluye Kit" else "Sin Kit"}"
                        else -> ""
                    }
                    if (detalleTipo.isNotEmpty()) {
                        Text(
                            text = detalleTipo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        "Stock: ${r.stock} | Venta: $${r.calcularPrecioVenta().toLong()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        variacionStock = ""
                        repuestoParaStock = r
                    }) { Text("Stock") }
                    OutlinedButton(onClick = {
                        editNombre = r.nombre
                        editMarca = r.marca
                        editCosto = r.costoBase.toString()
                        when (r) {
                            is RepuestoOriginal -> {
                                editTipo = "ORIGINAL"
                                editGarantia = r.garantiaMeses.toString()
                                editFabricante = ""
                                editKit = false
                            }
                            is RepuestoAlternativo -> {
                                editTipo = "ALTERNATIVO"
                                editFabricante = r.fabricanteGenerico
                                editKit = r.incluyeKitInstalacion
                                editGarantia = "12"
                            }
                        }
                        repuestoAEditar = r
                    }) { Text("Editar") }
                    OutlinedButton(onClick = { repuestoAEliminar = r }) {
                        Text("Eliminar")
                    }
                }
            }   
        }
    }
    val objetivo = repuestoAEliminar
    if (objetivo != null) {
        AlertDialog(
            onDismissRequest = { repuestoAEliminar = null },
            title = { Text("Confirmar eliminación") },
            text = {
                Text("¿Estás seguro de eliminar [${objetivo.codigoSKU}] ${objetivo.nombre}? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            // La fachada valida que no tenga ventas, lo elimina y actualiza repuestos.txt
                            conexion.eliminarRepuesto(objetivo.codigoSKU)
                            mensajeError = null
                            onDatosActualizados()
                        } catch (e: Exception) {
                            mensajeError = e.message
                        }
                        repuestoAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Sí, eliminar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { repuestoAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo para actualizar stock (+N o -N respetando el límite >= 0)
    val objetivoStock = repuestoParaStock
    if (objetivoStock != null) {
        val variacionInt = variacionStock.trim().toIntOrNull()
        val stockResultante = if (variacionInt != null) objetivoStock.stock + variacionInt else objetivoStock.stock
        val excedeLimite = variacionInt != null && stockResultante < 0
        val variacionInvalida = variacionStock.isNotEmpty() && (variacionInt == null || variacionInt == 0 || excedeLimite)

        AlertDialog(
            onDismissRequest = { repuestoParaStock = null },
            title = { Text("Actualizar Stock") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("[${objetivoStock.codigoSKU}] ${objetivoStock.nombre}", fontWeight = FontWeight.Bold)
                    Text("Stock actual: ${objetivoStock.stock} unidades")
                    OutlinedTextField(
                        value = variacionStock,
                        onValueChange = { variacionStock = it },
                        label = { Text("Variación (ej. +5 o -2)") },
                        singleLine = true,
                        isError = variacionInvalida,
                        supportingText = {
                            when {
                                excedeLimite -> Text("No puedes quitar más de ${objetivoStock.stock} unidades.")
                                variacionInvalida -> Text("Ingresa un entero distinto de 0 (ej. +1 o -2).")
                                variacionInt != null -> Text("Nuevo stock resultante: $stockResultante unidades")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (variacionInt == null || variacionInt == 0) {
                            mensajeError = "Ingresa un número entero válido distinto de 0 (ej. +1 o -2)."
                        } else if (objetivoStock.stock + variacionInt < 0) {
                            mensajeError = "No puedes quitar más unidades de las disponibles (stock actual: ${objetivoStock.stock})."
                        } else {
                            try {
                                // La fachada aplica la variación de stock y persiste repuestos.txt
                                val ok = conexion.actualizarStockRepuesto(objetivoStock.codigoSKU, variacionInt)
                                if (ok) {
                                    onDatosActualizados()
                                    repuestoParaStock = null
                                } else {
                                    mensajeError = "No se pudo actualizar el stock: el resultado no puede ser negativo."
                                }
                            } catch (e: Exception) {
                                mensajeError = e.message
                            }
                        }
                    },
                    enabled = variacionInt != null && variacionInt != 0 && !excedeLimite
                ) {
                    Text("Aplicar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { repuestoParaStock = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo para editar información, tipo y precio del repuesto (todo excepto stock)
    val objetivoEditar = repuestoAEditar
    if (objetivoEditar != null) {
        val editCostoNumero = editCosto.trim().toDoubleOrNull()
        val editGarantiaNumero = editGarantia.trim().toIntOrNull()
        val editNombrePuntoYComa = editNombre.contains(";")
        val editMarcaPuntoYComa = editMarca.contains(";")
        val editFabricantePuntoYComa = editTipo == "ALTERNATIVO" && editFabricante.contains(";")
        val editNombreInvalido = editNombre.isBlank() || editNombrePuntoYComa
        val editMarcaInvalida = editMarca.isBlank() || editMarcaPuntoYComa
        val editCostoInvalido = editCostoNumero == null || editCostoNumero <= 0.0
        val editGarantiaInvalida = editTipo == "ORIGINAL" && (editGarantiaNumero == null || editGarantiaNumero <= 0)
        val editFabricanteInvalido = editTipo == "ALTERNATIVO" && (editFabricante.isBlank() || editFabricantePuntoYComa)
        val editValido = !editNombreInvalido && !editMarcaInvalida && !editCostoInvalido && !editGarantiaInvalida && !editFabricanteInvalido

        Dialog(
            onDismissRequest = { repuestoAEditar = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = false
            )
        ) {
            Card(
                modifier = Modifier.width(680.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Editar Repuesto [${objetivoEditar.codigoSKU}]", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "El stock (${objetivoEditar.stock} un.) solo se modifica desde el botón Stock.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    // Selector para cambiar entre ORIGINAL y ALTERNATIVO
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (editTipo == "ORIGINAL") {
                            Button(onClick = { editTipo = "ORIGINAL" }) { Text("Original") }
                            OutlinedButton(onClick = { editTipo = "ALTERNATIVO" }) { Text("Alternativo") }
                        } else {
                            OutlinedButton(onClick = { editTipo = "ORIGINAL" }) { Text("Original") }
                            Button(onClick = { editTipo = "ALTERNATIVO" }) { Text("Alternativo") }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        OutlinedTextField(
                            value = editNombre,
                            onValueChange = { editNombre = it },
                            label = { Text("Nombre") },
                            singleLine = true,
                            isError = editNombreInvalido,
                            supportingText = if (editNombrePuntoYComa) {
                                { Text("No se permite el carácter ';'") }
                            } else if (editNombreInvalido) {
                                { Text("No puede estar vacío") }
                            } else null,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = editMarca,
                            onValueChange = { editMarca = it },
                            label = { Text("Marca") },
                            singleLine = true,
                            isError = editMarcaInvalida,
                            supportingText = if (editMarcaPuntoYComa) {
                                { Text("No se permite el carácter ';'") }
                            } else if (editMarcaInvalida) {
                                { Text("No puede estar vacía") }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        OutlinedTextField(
                            value = editCosto,
                            onValueChange = { editCosto = it },
                            label = { Text("Costo Base ($)") },
                            singleLine = true,
                            isError = editCostoInvalido,
                            supportingText = if (editCostoInvalido) { { Text("Debe ser mayor a 0") } } else null,
                            modifier = Modifier.weight(1f)
                        )

                        if (editTipo == "ORIGINAL") {
                            // Un repuesto ORIGINAL es OEM por definición (no requiere checkbox)
                            OutlinedTextField(
                                value = editGarantia,
                                onValueChange = { editGarantia = it },
                                label = { Text("Garantía (meses)") },
                                singleLine = true,
                                isError = editGarantiaInvalida,
                                supportingText = if (editGarantiaInvalida) { { Text("Debe ser > 0") } } else null,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            OutlinedTextField(
                                value = editFabricante,
                                onValueChange = { editFabricante = it },
                                label = { Text("Fabricante genérico") },
                                singleLine = true,
                                isError = editFabricanteInvalido,
                                supportingText = if (editFabricantePuntoYComa) {
                                    { Text("No se permite el carácter ';'") }
                                } else if (editFabricanteInvalido) {
                                    { Text("No puede estar vacío") }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Checkbox(checked = editKit, onCheckedChange = { editKit = it })
                                Text("Kit")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (editCostoNumero != null) {
                                    try {
                                        // La fachada actualiza el repuesto y guarda repuestos.txt
                                        conexion.actualizarRepuesto(
                                            sku = objetivoEditar.codigoSKU,
                                            nuevoTipo = editTipo,
                                            nuevoNombre = editNombre,
                                            nuevaMarca = editMarca,
                                            nuevoCostoBase = editCostoNumero,
                                            extra1 = if (editTipo == "ORIGINAL") editGarantia else editFabricante,
                                            extra2 = if (editTipo == "ORIGINAL") true else editKit
                                        )
                                        onDatosActualizados()
                                        repuestoAEditar = null
                                    } catch (e: Exception) {
                                        mensajeError = e.message
                                    }
                                }
                            },
                            enabled = editValido
                        ) {
                            Text("Guardar Cambios")
                        }
                        OutlinedButton(onClick = { repuestoAEditar = null }) {
                            Text("Cancelar")
                        }
                    }
                }
            }
        }
    }

    // Popup de advertencia al final del composable para renderizarse siempre encima de otros diálogos
    if (mensajeError != null) {
        AlertDialog(
            onDismissRequest = { mensajeError = null },
            title = {
                Text("Advertencia", color = MaterialTheme.colorScheme.error)
            },
            text = {
                Text(mensajeError!!)
            },
            confirmButton = {
                Button(onClick = { mensajeError = null }) {
                    Text("Entendido")
                }
            }
        )
    }
}