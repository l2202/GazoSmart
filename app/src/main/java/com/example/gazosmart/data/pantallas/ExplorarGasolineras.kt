package com.example.gazosmart.pantallas

import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gazosmart.data.api.RepositorioApi
import com.example.gazosmart.modelo.GasolineraApi
import com.example.gazosmart.ubicacion.UbicacionUsuario
import com.example.gazosmart.ubicacion.FiltroGasolineras
import com.example.gazosmart.ubicacion.FiltroMunicipios
import com.example.gazosmart.ubicacion.EstadosMexico
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// Los filtros se conservan al cambiar de pantalla.
class FiltrosZona {
    var modo by mutableStateOf("Automática")
    var estado by mutableStateOf("")
    var municipio by mutableStateOf("Todos")
    var radio by mutableStateOf(5.0)
    var estadoDetectado by mutableStateOf("")
    var municipioDetectado by mutableStateOf("")
    var municipios by mutableStateOf<List<String>>(emptyList())
    var cargandoMunicipios by mutableStateOf(false)
    var avisoMunicipios by mutableStateOf("")
    var reintento by mutableIntStateOf(0)

    fun usaRadio(ubicacion: Location?) = modo == "Automática" && ubicacion != null
    fun estadoActual() = if (modo == "Automática") estadoDetectado.ifBlank { estado } else estado
    fun municipioActual() = if (modo == "Automática" && estadoDetectado.isNotBlank()) municipioDetectado.ifBlank { "Todos" } else municipio
    fun resumen(ubicacion: Location?): String {
        val zona = listOf(municipioActual().takeUnless { it == "Todos" }.orEmpty(), estadoActual())
            .filter { it.isNotBlank() }.joinToString(", ")
        return when {
            usaRadio(ubicacion) -> (zona.ifBlank { "Cerca de ti" }) + " · ${radio.toInt()} km"
            modo == "Todas" -> "Todo México"
            else -> zona.ifBlank { "Selecciona tu estado" }
        }
    }
}

@Composable
fun DialogoZona(filtros: FiltrosZona, ubicacion: Location?, buscando: Boolean,
                solicitar: () -> Unit, cerrar: () -> Unit) {
    AlertDialog(onDismissRequest = cerrar, title = { Text("Zona de búsqueda") }, text = {
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuExplorar("Buscar por", when (filtros.modo) {
                "Automática" -> if (ubicacion != null) "Mi ubicación" else "Estado y municipio"
                "Estado" -> "Estado y municipio"
                else -> "Todo México"
            }, listOf("Mi ubicación", "Estado y municipio", "Todo México")) { opcion ->
                when (opcion) {
                    "Mi ubicación" -> { filtros.modo = "Automática"; if (ubicacion == null) solicitar() }
                    "Estado y municipio" -> {
                        if (filtros.modo == "Automática" && filtros.estadoDetectado.isNotBlank()) {
                            filtros.estado = filtros.estadoDetectado
                            filtros.municipio = filtros.municipioDetectado.ifBlank { "Todos" }
                        }
                        filtros.modo = "Estado"
                    }
                    else -> filtros.modo = "Todas"
                }
            }
            if (filtros.usaRadio(ubicacion)) {
                Text(filtros.resumen(ubicacion))
                MenuExplorar("Radio de distancia", "${filtros.radio.toInt()} km", listOf("1 km", "3 km", "5 km", "10 km", "20 km", "50 km")) {
                    filtros.radio = it.substringBefore(" ").toDouble()
                }
            } else if (filtros.modo != "Todas") {
                MenuExplorar("Estado", filtros.estadoActual().ifBlank { "Seleccionar" }, EstadosMexico.estados) {
                    val cambio = filtros.estadoActual() != it
                    filtros.modo = "Estado"; filtros.estado = it; filtros.municipio = "Todos"
                    if (cambio) { filtros.municipios = emptyList(); filtros.avisoMunicipios = "" }
                }
                if (filtros.estadoActual().isNotBlank()) {
                    MenuExplorar("Municipio", filtros.municipioActual(), (listOf("Todos") + filtros.municipios).distinct()) {
                        filtros.estado = filtros.estadoActual(); filtros.modo = "Estado"; filtros.municipio = it
                    }
                    if (filtros.cargandoMunicipios) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (filtros.avisoMunicipios.isNotBlank()) {
                        Text(filtros.avisoMunicipios, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { filtros.reintento++ }) { Text("Reintentar") }
                    }
                }
            }
            TextButton(onClick = { filtros.modo = "Automática"; solicitar() }, enabled = !buscando) {
                Text(if (buscando) "Obteniendo ubicación…" else "Usar mi ubicación")
            }
        }
    }, confirmButton = { Button(onClick = cerrar) { Text("Aplicar") } })
}

@Composable
fun BarraZona(filtros: FiltrosZona, ubicacion: Location?, buscando: Boolean,
              solicitar: () -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(if (buscando && filtros.modo == "Automática") "Obteniendo ubicación…" else filtros.resumen(ubicacion),
                Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { filtros.modo = "Automática"; solicitar() }, enabled = !buscando) {
                Icon(Icons.Default.MyLocation, "Usar mi ubicación")
            }
            OutlinedButton(onClick = { abierto = true }) { Text("Filtros") }
        }
        if (filtros.usaRadio(ubicacion)) {
            MenuExplorar("Distancia", "${filtros.radio.toInt()} km", listOf("1 km", "3 km", "5 km", "10 km", "20 km", "50 km")) {
                filtros.radio = it.substringBefore(" ").toDouble()
            }
        } else if (filtros.modo != "Todas" && filtros.estadoActual().isBlank() && !buscando) {
            Text("Puedes buscar por estado y municipio sin activar la ubicación.", style = MaterialTheme.typography.bodySmall)
        }
    }
    if (abierto) DialogoZona(filtros, ubicacion, buscando, solicitar) { abierto = false }
}

@Composable
fun ExplorarGasolineras(
    gasolineras: List<GasolineraApi>,
    ubicacion: Location?,
    buscandoUbicacion: Boolean,
    solicitarUbicacion: () -> Unit,
    filtros: FiltrosZona
) {
    var mostrarMapa by remember { mutableStateOf(true) }
    var combustible by remember { mutableStateOf("Todos") }
    var orden by remember { mutableStateOf("Distancia") }
    var texto by remember { mutableStateOf("") }
    var opciones by remember { mutableStateOf(false) }
    val cerca = filtros.usaRadio(ubicacion)
    val ordenActual = if (!cerca && orden == "Distancia") "Nombre" else orden
    val visibles = remember(gasolineras, texto, combustible, ordenActual) {
        val lista = gasolineras.filter {
            (it.nombre.contains(texto, true) || it.permiso.contains(texto, true)) && when (combustible) {
                "Regular" -> it.regular != null
                "Premium" -> it.premium != null
                "Diésel" -> it.diesel != null
                else -> true
            }
        }
        when (ordenActual) {
            "Distancia" -> lista.sortedBy { it.distancia }
            "Precio regular" -> lista.sortedBy { it.regular ?: Double.MAX_VALUE }
            "Precio premium" -> lista.sortedBy { it.premium ?: Double.MAX_VALUE }
            "Precio diésel" -> lista.sortedBy { it.diesel ?: Double.MAX_VALUE }
            else -> lista.sortedBy { it.nombre }
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BarraZona(filtros, ubicacion, buscandoUbicacion, solicitarUbicacion)
        OutlinedTextField(value = texto, onValueChange = { texto = it },
            placeholder = { Text("Nombre de gasolinera") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { IconButton(onClick = { opciones = true }) { Icon(Icons.Default.Settings, "Orden y combustible") } },
            shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        if (mostrarMapa) {
            MapaGasolineras(visibles.take(100), if (cerca) ubicacion else null,
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)), filtros.radio, origenCalculo = ubicacion)
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibles, key = { it.id }) { estacion -> TarjetaGasolineraApi(estacion, cerca, ubicacion) }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${visibles.size} estaciones", fontWeight = FontWeight.Bold)
                if (mostrarMapa && visibles.size > 100) Text("100 en mapa · consulta la lista", fontSize = 11.sp)
                if (visibles.isEmpty()) Text("Sin resultados con estos filtros", fontSize = 12.sp)
            }
            TextButton(onClick = { mostrarMapa = !mostrarMapa }) { Text(if (mostrarMapa) "Ver lista" else "Ver mapa") }
        }
    }
    if (opciones) AlertDialog(onDismissRequest = { opciones = false }, title = { Text("Combustible y orden") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuExplorar("Combustible", combustible, listOf("Todos", "Regular", "Premium", "Diésel")) { combustible = it }
            MenuExplorar("Orden", ordenActual, listOf("Nombre", "Precio regular", "Precio premium", "Precio diésel") +
                    if (cerca) listOf("Distancia") else emptyList()) { orden = it }
        }
    }, confirmButton = { Button(onClick = { opciones = false }) { Text("Aplicar") } })
}

// TARJETA DE GASOLINERA

@Composable
fun TarjetaGasolineraApi(
    gasolinera: GasolineraApi,
    mostrarDistancia: Boolean,
    ubicacion: Location? = null
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFF5F8F5)
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Icon(
                    Icons.Default.LocalGasStation,
                    contentDescription = null,
                    tint = Color(0xFF166534),
                    modifier = Modifier.size(32.dp)
                )

                Spacer(Modifier.width(10.dp))

                Text(
                    text = gasolinera.nombre,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color(0xFF14532D)
                )
            }

            Text(
                text = "Permiso: ${gasolinera.permiso}",
                fontSize = 12.sp,
                color = Color.DarkGray
            )

            if (gasolinera.estado.isNotEmpty()) {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFF15803D)
                    )

                    Text(
                        text = listOf(gasolinera.municipio, gasolinera.estado).filter { it.isNotBlank() && it != "No disponible" }.joinToString(", "),
                        color = Color(0xFF15803D)
                    )
                }
            }

            if (mostrarDistancia) {

                Text(
                    text = "A ${String.format(
                        Locale.US,
                        "%.2f",
                        gasolinera.distancia
                    )} km en línea recta",
                    color = Color(0xFF15803D),
                    fontWeight = FontWeight.Medium
                )
            }

            HorizontalDivider(
                color = Color(0xFFCBDDCC)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween
            ) {

                PrecioCombustible(
                    "Regular",
                    gasolinera.regular,
                    Color(0xFF15803D)
                )

                PrecioCombustible(
                    "Premium",
                    gasolinera.premium,
                    Color(0xFFDC2626)
                )

                PrecioCombustible(
                    "Diésel",
                    gasolinera.diesel,
                    Color(0xFF374151)
                )
            }
            TiempoCarretera(ubicacion, gasolinera.latitud, gasolinera.longitud)
            BotonComoLlegar(gasolinera.latitud, gasolinera.longitud)
        }
    }
}


// MOSTRAR PRECIOS

@Composable
fun PrecioCombustible(
    nombre: String,
    precio: Double?,
    color: Color
) {

    Column {

        Text(
            text = nombre,
            fontSize = 13.sp,
            color = Color.DarkGray
        )

        Text(
            text = if (precio != null) {

                "$" + String.format(
                    Locale.US,
                    "%.2f",
                    precio
                )

            } else {

                "Sin precio"
            },
            fontWeight = FontWeight.Bold,
            color = color,
            fontSize = 16.sp
        )
    }
}

@Composable
fun MenuExplorar(titulo: String, valor: String, opciones: List<String>, seleccionar: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Column {
        Text(titulo, fontSize = 12.sp)
        Box {
            OutlinedButton(onClick = { abierto = true }, modifier = Modifier.fillMaxWidth()) {
                Text(valor, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ArrowDropDown, null)
            }
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, modifier = Modifier.heightIn(max = 350.dp)) {
                for (opcion in opciones) {
                    DropdownMenuItem(text = { Text(opcion) }, onClick = { seleccionar(opcion); abierto = false })
                }
            }
        }
    }
}
