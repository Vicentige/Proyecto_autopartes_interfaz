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
import cl.ucm.autopartes.modelo.Cliente
import cl.ucm.autopartes.servicio.AutoPartesConexion

@Composable
fun PantallaClientes(
    conexion: AutoPartesConexion,
    clientes: List<Cliente>,
    onDatosActualizados: () -> Unit
) {
    // --- 1. Estados del buscador y del formulario de creación ---
    var busqueda by remember { mutableStateOf("") }
    var rut by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var esTallerMecanico by remember { mutableStateOf(false) }
    var mostrarFormulario by remember { mutableStateOf(false) }

    // Guarda mensajes de error para mostrarlos en el popup de advertencia
    var mensajeError by remember { mutableStateOf<String?>(null) }

    // Guarda el cliente elegido al presionar "Eliminar" (en null el popup está cerrado)
    var clienteAEliminar by remember { mutableStateOf<Cliente?>(null) }

    // Estados propios del diálogo "Editar Cliente" (separados para no mezclar con crear)
    var clienteAEditar by remember { mutableStateOf<Cliente?>(null) }
    var editNombre by remember { mutableStateOf("") }
    var editTelefono by remember { mutableStateOf("") }
    var editEsTaller by remember { mutableStateOf(false) }

    // Validaciones en vivo: solo marcan rojo si el usuario ya escribió algo inválido (bloquea ';')
    val rutInvalido = rut.isNotEmpty() && !Cliente.validarRut(rut)
    val nombreContienePuntoYComa = nombre.contains(";")
    val nombreInvalido = nombre.isNotEmpty() && (nombre.trim().isEmpty() || nombreContienePuntoYComa)
    val telefonoInvalido = telefono.isNotEmpty() && !Cliente.validarTelefono(telefono)

    // --- 2. Barra superior (Título a la izquierda + Botón a la derecha) ---
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Gestión de Clientes",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Button(onClick = { mostrarFormulario = true }) {
            Text("Agregar Cliente")
        }
    }

    // --- 3. Ventana flotante para crear un nuevo cliente ---
    if (mostrarFormulario) {
        Dialog(
            onDismissRequest = { mostrarFormulario = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false, // Permite darle un ancho personalizado en PC
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Card(
                modifier = Modifier.width(700.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Nuevo Cliente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                    // Selector de tipo de cliente (define qué EstrategiaDescuento se usará)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!esTallerMecanico) {
                            Button(onClick = { esTallerMecanico = false }) { Text("Particular") }
                            OutlinedButton(onClick = { esTallerMecanico = true }) { Text("Taller Mecánico (10% Dcto)") }
                        } else {
                            OutlinedButton(onClick = { esTallerMecanico = false }) { Text("Particular") }
                            Button(onClick = { esTallerMecanico = true }) { Text("Taller Mecánico (10% Dcto)") }
                        }
                    }

                    // Fila 1: RUT y Nombre alineados por el borde superior (Alignment.Top)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        OutlinedTextField(
                            value = rut,
                            onValueChange = { rut = it },
                            label = { Text("RUT (ej. 12.345.678-9 o 12345678-9)") },
                            singleLine = true,
                            isError = rutInvalido,
                            supportingText = if (rutInvalido) {
                                { Text("RUT o dígito verificador inválido") }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it },
                            label = { Text("Nombre del cliente") },
                            singleLine = true,
                            isError = nombreInvalido,
                            supportingText = if (nombreContienePuntoYComa) {
                                { Text("No se permite el carácter ';'") }
                            } else if (nombreInvalido) {
                                { Text("El nombre no puede estar vacío") }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Fila 2: Teléfono con prefijo visual +56 9 (solo se guardan los 8 dígitos)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        OutlinedTextField(
                            value = telefono,
                            onValueChange = { telefono = it },
                            label = { Text("Teléfono (8 dígitos, ej. 87654321)") },
                            prefix = { Text("+56 9 ") },
                            singleLine = true,
                            isError = telefonoInvalido,
                            supportingText = if (telefonoInvalido) {
                                { Text("Debe ingresar exactamente 8 dígitos numéricos") }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Botones de acción del formulario
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            // Comprueba que no falten campos y que todos pasen las validaciones
                            val formularioOk = rut.isNotBlank() && Cliente.validarRut(rut) &&
                                nombre.isNotBlank() && !nombreContienePuntoYComa &&
                                telefono.isNotBlank() && Cliente.validarTelefono(telefono)

                            if (!formularioOk) {
                                mensajeError = "Revisa los campos: RUT válido (con guión), nombre sin ';' y teléfono de 8 dígitos son obligatorios."
                            } else {
                                try {
                                    // La fachada crea el cliente (con su Strategy), valida RUT único y guarda clientes.txt
                                    conexion.registrarCliente(
                                        rut = rut,
                                        nombre = nombre,
                                        telefono = telefono,
                                        esTallerMecanico = esTallerMecanico
                                    )
                                    // Avisa a App.kt para que redibuje las pantallas con los nuevos datos
                                    onDatosActualizados()
                                    // Limpia el formulario y cierra el diálogo
                                    rut = ""; nombre = ""; telefono = ""; esTallerMecanico = false
                                    mostrarFormulario = false
                                } catch (e: Exception) {
                                    mensajeError = e.message
                                }
                            }
                        }) {
                            Text("Guardar Cliente")
                        }
                        OutlinedButton(onClick = {
                            rut = ""; nombre = ""; telefono = ""; esTallerMecanico = false
                        }) {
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

    // --- 4. Buscador y listado real de clientes ---
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Clientes Registrados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            label = { Text("Buscar por RUT, nombre o teléfono...") },
            singleLine = true,
            modifier = Modifier.width(320.dp)
        )
    }

    // Filtra la lista en vivo; normaliza el RUT para encontrarlo escribas con o sin puntos
    val clientesFiltrados = clientes.filter { c ->
        val q = busqueda.trim()
        val qRut = Cliente.normalizarRut(q)
        q.isEmpty() ||
            Cliente.normalizarRut(c.rut).contains(qRut, ignoreCase = true) ||
            c.rut.contains(q, ignoreCase = true) ||
            c.nombre.contains(q, ignoreCase = true) ||
            c.telefono.contains(q, ignoreCase = true)
    }

    // Dibuja una tarjeta por cada cliente encontrado
    clientesFiltrados.forEach { c ->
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
                    Text("[${c.rut}] ${c.nombre}", fontWeight = FontWeight.Bold)
                    // Muestra teléfono y la descripción del cliente
                    Text(
                        "Tel: +56 9 ${c.telefono} | ${c.estrategiaDescuento.descripcion}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Precarga los datos actuales del cliente y abre el diálogo de edición
                    OutlinedButton(onClick = {
                        editNombre = c.nombre
                        editTelefono = c.telefono
                        editEsTaller = c.esTallerMecanico
                        clienteAEditar = c
                    }) {
                        Text("Editar")
                    }
                    // Guarda el cliente seleccionado para abrir el popup de confirmación
                    OutlinedButton(onClick = { clienteAEliminar = c }) {
                        Text("Eliminar")
                    }
                }
            }
        }
    }

    // --- 5. Diálogo para editar un cliente existente (RUT se mantiene fijo) ---
    val objetivoEditar = clienteAEditar
    if (objetivoEditar != null) {
        val editNombrePuntoYComa = editNombre.contains(";")
        val editNombreInvalido = editNombre.isBlank() || editNombrePuntoYComa
        val editTelefonoInvalido = !Cliente.validarTelefono(editTelefono)
        val editValido = !editNombreInvalido && !editTelefonoInvalido

        Dialog(
            onDismissRequest = { clienteAEditar = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Card(
                modifier = Modifier.width(640.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Editar Cliente [${objetivoEditar.rut}]", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "El RUT es el identificador único y no se modifica.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    // Permite cambiar la estrategia de descuento (Particular <-> Taller 10%)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!editEsTaller) {
                            Button(onClick = { editEsTaller = false }) { Text("Particular") }
                            OutlinedButton(onClick = { editEsTaller = true }) { Text("Taller Mecánico (10% Dcto)") }
                        } else {
                            OutlinedButton(onClick = { editEsTaller = false }) { Text("Particular") }
                            Button(onClick = { editEsTaller = true }) { Text("Taller Mecánico (10% Dcto)") }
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
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = editTelefono,
                            onValueChange = { editTelefono = it },
                            label = { Text("Teléfono (8 dígitos)") },
                            prefix = { Text("+56 9 ") },
                            singleLine = true,
                            isError = editTelefonoInvalido,
                            supportingText = if (editTelefonoInvalido) {
                                { Text("Debe tener 8 dígitos") }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                try {
                                    // La fachada actualiza datos/estrategia y persiste clientes.txt
                                    conexion.actualizarCliente(
                                        rut = objetivoEditar.rut,
                                        nuevoNombre = editNombre,
                                        nuevoTelefono = editTelefono,
                                        esTallerMecanico = editEsTaller
                                    )
                                    onDatosActualizados()
                                    clienteAEditar = null
                                } catch (e: Exception) {
                                    mensajeError = e.message
                                }
                            },
                            enabled = editValido
                        ) {
                            Text("Guardar Cambios")
                        }
                        OutlinedButton(onClick = { clienteAEditar = null }) {
                            Text("Cancelar")
                        }
                    }
                }
            }
        }
    }

    // --- 6. Popup de confirmación antes de eliminar un cliente ---
    val objetivoEliminar = clienteAEliminar
    if (objetivoEliminar != null) {
        AlertDialog(
            onDismissRequest = { clienteAEliminar = null },
            title = { Text("Confirmar eliminación") },
            text = {
                Text("¿Estás seguro de eliminar a [${objetivoEliminar.rut}] ${objetivoEliminar.nombre}? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            // La fachada valida historial, elimina al cliente y sincroniza clientes.txt
                            conexion.eliminarCliente(objetivoEliminar.rut)
                            onDatosActualizados()
                        } catch (e: Exception) {
                            mensajeError = e.message
                        }
                        clienteAEliminar = null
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
                OutlinedButton(onClick = { clienteAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- 7. Popup emergente para advertencias y errores ---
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
