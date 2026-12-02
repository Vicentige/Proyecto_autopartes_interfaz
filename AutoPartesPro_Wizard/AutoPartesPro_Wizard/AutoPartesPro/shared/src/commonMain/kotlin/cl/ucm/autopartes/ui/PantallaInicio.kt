package cl.ucm.autopartes.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.ucm.autopartes.modelo.Repuesto
import cl.ucm.autopartes.servicio.AutoPartesPro

@Composable
fun PantallaInicio(
    totalRepuestos: Int,
    totalClientes: Int,
    totalVentas: Int,
    piezasVendidas: Int,
    totalRecaudado: Long,
    onNavegar: (String) -> Unit
) {
    Text(
        text = "Bienvenido a AutoPartesPro",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Text("Dashboard de gestión de repuestos, clientes y ventas", style = MaterialTheme.typography.bodyMedium)

    HorizontalDivider()

    // Tarjetas de resumen
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaInicio("Repuestos", totalRepuestos.toString(), "Piezas en catálogo", Modifier.weight(1f))
        TarjetaInicio("Clientes", totalClientes.toString(), "Particulares y talleres", Modifier.weight(1f))
        TarjetaInicio("Boletas", totalVentas.toString(), "$piezasVendidas piezas vendidas", Modifier.weight(1f))
        TarjetaInicio("Recaudado", "$$totalRecaudado", "Con descuentos", Modifier.weight(1f))
    }

    Text(
        text = "Accesos rápidos",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Aquí usamos onNavegar(...) para avisarle a App.kt que cambie de pestaña
        Button(onClick = { onNavegar("REPUESTOS") }, modifier = Modifier.weight(1f)) {
            Text("Gestionar Repuestos")
        }
        Button(onClick = { onNavegar("CLIENTES") }, modifier = Modifier.weight(1f)) {
            Text("Gestionar Clientes")
        }
        Button(onClick = { onNavegar("VENTAS") }, modifier = Modifier.weight(1f)) {
            Text("Registrar / Ver Ventas")
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(onClick = { /* Próxima sesión */ }, modifier = Modifier.weight(1f)) {
            Text("Buscar Repuesto por SKU (Nueva ventana)")
        }
        OutlinedButton(onClick = { /* Próxima sesión */ }, modifier = Modifier.weight(1f)) {
            Text("Buscar Cliente por RUT (Nueva ventana)")
        }
    }
}

@Composable
private fun TarjetaInicio(
    titulo: String,
    valor: String,
    detalle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(titulo, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(detalle, style = MaterialTheme.typography.bodySmall)
        }
    }
}