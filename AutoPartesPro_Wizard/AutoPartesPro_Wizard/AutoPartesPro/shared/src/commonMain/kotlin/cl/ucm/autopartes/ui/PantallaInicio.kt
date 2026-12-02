package cl.ucm.autopartes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.ucm.autopartes.modelo.Repuesto

@Composable
fun PantallaInicio(
    totalRepuestos: Int,
    totalClientes: Int,
    totalVentas: Int,
    piezasVendidas: Int,
    totalRecaudado: Long,
    topRepuestos: List<Pair<Repuesto, Int>> = emptyList(),
    onNavegar: (String) -> Unit = {}
) {
    Text(
        text = "Bienvenido a AutoPartesPro",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Text("Dashboard de gestión de repuestos, clientes y ventas", style = MaterialTheme.typography.bodyMedium)

    HorizontalDivider()

    // 1. Tarjetas de resumen (KPIs principales)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaInicio("Repuestos", totalRepuestos.toString(), "Piezas en catálogo", Modifier.weight(1f))
        TarjetaInicio("Clientes", totalClientes.toString(), "Particulares y talleres", Modifier.weight(1f))
        TarjetaInicio("Boletas", totalVentas.toString(), "$piezasVendidas piezas vendidas", Modifier.weight(1f))
        TarjetaInicio("Recaudado", "$$totalRecaudado", "Con descuentos", Modifier.weight(1f))
    }

    // 2. Gráfico de barras horizontales: Top 5 Repuestos Más Vendidos
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Top Repuestos Más Vendidos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Ranking por unidades vendidas",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            HorizontalDivider()

            if (topRepuestos.isEmpty()) {
                Text(
                    text = "Aún no hay ventas completadas para mostrar el ranking.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                // El #1 del ranking define el 100% del ancho de la barra; el resto se escala proporcionalmente
                val maxUnidades = topRepuestos.maxOf { it.second }.coerceAtLeast(1)

                topRepuestos.forEachIndexed { indice, (repuesto, unidades) ->
                    val fraccionBarra = unidades.toFloat() / maxUnidades.toFloat()
                    val etiquetaUnidades = if (unidades == 1) "1 vendida" else "$unidades vendidas"

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Fila de texto: posición + nombre/SKU a la izquierda, total vendido a la derecha
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${indice + 1}. ${repuesto.nombre} [${repuesto.codigoSKU} · ${repuesto.marca}]",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = etiquetaUnidades,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Pista de fondo + barra de progreso horizontal redondeada
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraccionBarra)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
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