package com.example.gazosmart.pantallas

import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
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

@Composable
fun ExplorarGasolineras(
    gasolineras: List<GasolineraApi>,
    guardarMunicipios: suspend (List<GasolineraApi>) -> Unit
) {

    val contexto = LocalContext.current
    val filtroMunicipios = remember { FiltroMunicipios() }
    val corrutina = rememberCoroutineScope()
    var municipioSeleccionado by remember { mutableStateOf("Todos") }
    var nombresMunicipios by remember { mutableStateOf<List<String>>(emptyList()) }
    var cargandoMunicipios by remember { mutableStateOf(false) }
    var errorMunicipios by remember { mutableStateOf("") }



    val ubicacionUsuario = remember {
        UbicacionUsuario(contexto)
    }

    val filtro = remember {
        FiltroGasolineras()
    }


    val verde = Color(0xFF166534)


    var resultados by remember {
        mutableStateOf<List<GasolineraApi>>(emptyList())
    }

    var ubicacion by remember {
        mutableStateOf<Location?>(null)
    }


    var buscandoUbicacion by remember {
        mutableStateOf(false)
    }

    var filtrando by remember {
        mutableStateOf(false)
    }

    var error by remember {
        mutableStateOf("")
    }

    var errorFiltro by remember {
        mutableStateOf("")
    }

    var radio by remember {
        mutableStateOf(5.0)
    }

    var menuRadio by remember {
        mutableStateOf(false)
    }

    var menuEstados by remember {
        mutableStateOf(false)
    }

    var estadoSeleccionado by remember {
        mutableStateOf("")
    }

    var tipoBusqueda by remember {
        mutableStateOf("Ubicación")
    }
    var mostrarMapa by remember {
        mutableStateOf(false)
    }

    var combustible by remember { mutableStateOf("Todos") }
    var orden by remember { mutableStateOf("Nombre") }

    val municipiosGuardados = remember(gasolineras, estadoSeleccionado) {
        gasolineras.filter { it.estado == estadoSeleccionado }
            .map { it.municipio }.filter { it.isNotBlank() && it != "No disponible" }.distinct().sorted()
    }
    val municipiosDisponibles = (nombresMunicipios + municipiosGuardados).distinct().sorted()

    // BUSCAR UBICACION

    fun buscarUbicacion() {

        buscandoUbicacion = true

        error = ""

        ubicacionUsuario.obtenerUbicacion { resultado ->

            buscandoUbicacion = false

            if (resultado != null) {

                ubicacion = resultado

            } else {

                error = "No se pudo obtener tu ubicación. " +
                        "Verifica que el GPS esté activado."
            }
        }
    }


    // PERMISOS

    val permisos = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {

        if (ubicacionUsuario.tienePermiso()) {

            buscarUbicacion()

        } else {

            error = "Debes permitir el acceso a tu ubicación."
        }
    }


    // FILTRAR SEGUN EL TIPO DE BUSQUEDA

    LaunchedEffect(
        gasolineras,
        ubicacion,
        radio,
        tipoBusqueda,
        estadoSeleccionado,
        municipioSeleccionado
    ) {

        val lista = gasolineras

        val posicion = ubicacion

        val estado = estadoSeleccionado

        val modo = tipoBusqueda

        val radioActual = radio

        filtrando = true

        errorFiltro = ""

        resultados = emptyList()

        try {

            resultados = withContext(Dispatchers.Default) {

                when (modo) {

                    "Estado" -> {

                        if (estado.isNotBlank()) {

                            lista.filter { it.estado == estado &&
                                    (municipioSeleccionado == "Todos" || it.municipio == municipioSeleccionado) }

                        } else {

                            emptyList()
                        }
                    }

                    "Ubicación" -> {

                        if (posicion != null) {

                            filtro.obtenerCercanas(
                                lista,
                                posicion.latitude,
                                posicion.longitude,
                                radioActual
                            )

                        } else {

                            emptyList()
                        }
                    }

                    else -> lista
                }
            }

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            errorFiltro = "Error al filtrar: ${e.message}"

        } finally {

            filtrando = false
        }
    }


    val ordenActual = if (orden == "Distancia" && tipoBusqueda != "Ubicación") "Nombre" else orden
    val resultadosFinales = remember(resultados, combustible, ordenActual) {
        val filtrados = resultados.filter {
            when (combustible) {
                "Regular" -> it.regular != null
                "Premium" -> it.premium != null
                "Diésel" -> it.diesel != null
                else -> true
            }
        }
        when (ordenActual) {
            "Precio regular" -> filtrados.sortedBy { it.regular ?: Double.MAX_VALUE }
            "Precio premium" -> filtrados.sortedBy { it.premium ?: Double.MAX_VALUE }
            "Precio diésel" -> filtrados.sortedBy { it.diesel ?: Double.MAX_VALUE }
            "Distancia" -> filtrados.sortedBy { it.distancia }
            else -> filtrados.sortedBy { it.nombre }
        }
    }

    // INTERFAZ PRINCIPAL

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {

        Text(
            text = "Explorar gasolineras",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = verde
        )




        // TIPO DE BUSQUEDA

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Button(
                onClick = {

                    tipoBusqueda = "Ubicación"

                    error = ""
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor =
                        if (tipoBusqueda == "Ubicación")
                            verde
                        else
                            Color.Gray
                )
            ) {

                Icon(
                    Icons.Default.MyLocation,
                    contentDescription = null
                )

                Spacer(Modifier.width(5.dp))

                Text("Ubicación")
            }


            Button(
                onClick = {

                    tipoBusqueda = "Estado"

                    error = ""
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor =
                        if (tipoBusqueda == "Estado")
                            verde
                        else
                            Color.Gray
                )
            ) {

                Icon(
                    Icons.Default.Map,
                    contentDescription = null
                )

                Spacer(Modifier.width(5.dp))

                Text("Por estado")
            }
        }


        // BUSQUEDA POR UBICACION

        if (tipoBusqueda == "Ubicación") {

            OutlinedButton(
                onClick = {

                    if (ubicacionUsuario.tienePermiso()) {

                        buscarUbicacion()

                    } else {

                        permisos.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !buscandoUbicacion
            ) {

                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = verde
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    if (buscandoUbicacion)
                        "Obteniendo ubicación..."
                    else
                        "Usar mi ubicación",
                    color = verde
                )
            }

            if (ubicacion != null) {

                Text(
                    text = "Ubicación obtenida correctamente",
                    color = verde
                )

                Box {

                    OutlinedButton(
                        onClick = {
                            menuRadio = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Text(
                            "Radio de búsqueda: ${radio.toInt()} km"
                        )

                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = null
                        )
                    }

                    DropdownMenu(
                        expanded = menuRadio,
                        onDismissRequest = {
                            menuRadio = false
                        }
                    ) {

                        for (distancia in listOf(5, 10, 20, 50)) {

                            DropdownMenuItem(
                                text = {
                                    Text("$distancia kilómetros")
                                },
                                onClick = {

                                    radio = distancia.toDouble()

                                    menuRadio = false
                                }
                            )
                        }
                    }
                }
            }
        }


        // BUSQUEDA POR ESTADO

        if (tipoBusqueda == "Estado") {

            Text(
                text = "Selecciona un estado",
                fontWeight = FontWeight.Medium
            )

            Box {

                OutlinedButton(
                    onClick = {
                        menuEstados = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Icon(
                        Icons.Default.Place,
                        contentDescription = null,
                        tint = verde
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        text = if (estadoSeleccionado.isEmpty())
                            "Seleccionar estado"
                        else
                            estadoSeleccionado,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = null
                    )
                }

                DropdownMenu(
                    expanded = menuEstados,
                    onDismissRequest = {
                        menuEstados = false
                    },
                    modifier = Modifier.heightIn(
                        max = 350.dp
                    )
                ) {

                    for (estado in EstadosMexico.estados) {

                        DropdownMenuItem(
                            text = {
                                Text(estado)
                            },
                            onClick = {

                                estadoSeleccionado = estado
                                municipioSeleccionado = "Todos"
                                nombresMunicipios = emptyList()
                                errorMunicipios = ""

                                menuEstados = false
                            }
                        )
                    }
                }
            }

            if (estadoSeleccionado.isNotEmpty()) {

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        MenuExplorar("Municipio", municipioSeleccionado,
                            listOf("Todos") + municipiosDisponibles) { municipioSeleccionado = it }
                    }
                    TextButton(enabled = !cargandoMunicipios, onClick = {
                        val estado = estadoSeleccionado
                        val lista = gasolineras
                        cargandoMunicipios = true
                        errorMunicipios = ""
                        corrutina.launch {
                            try {
                                val resultado = filtroMunicipios.clasificar(estado, lista)
                                guardarMunicipios(resultado.gasolineras)
                                if (estadoSeleccionado == estado) nombresMunicipios = resultado.nombres
                            } catch (e: CancellationException) { throw e }
                            catch (e: Exception) {
                                if (estadoSeleccionado == estado) errorMunicipios = "No se pudieron cargar municipios: ${e.message}"
                            } finally { cargandoMunicipios = false }
                        }
                    }) { Text(if (cargandoMunicipios) "Cargando..." else "Cargar municipios") }
                }
                if (errorMunicipios.isNotBlank()) Text(errorMunicipios, color = Color.Red, fontSize = 12.sp)
            }
        }


        // MOSTRAR TODAS

        TextButton(
            onClick = {

                tipoBusqueda = "Todas"

                error = ""
            }
        ) {

            Text("Mostrar todas las gasolineras")
        }

        // SELECCIONAR LISTA O MAPA

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Button(
                onClick = {

                    mostrarMapa = false
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor =
                        if (!mostrarMapa)
                            verde
                        else
                            Color.Gray
                )
            ) {

                Icon(
                    Icons.Default.List,
                    contentDescription = null
                )

                Spacer(Modifier.width(6.dp))

                Text("Ver lista")
            }


            Button(
                onClick = {

                    mostrarMapa = true
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor =
                        if (mostrarMapa)
                            verde
                        else
                            Color.Gray
                )
            ) {

                Icon(
                    Icons.Default.Map,
                    contentDescription = null
                )

                Spacer(Modifier.width(6.dp))

                Text("Ver mapa")
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                MenuExplorar("Combustible", combustible, listOf("Todos", "Regular", "Premium", "Diésel")) { combustible = it }
            }
            Box(Modifier.weight(1f)) {
                val opciones = listOf("Nombre", "Precio regular", "Precio premium", "Precio diésel") +
                        if (tipoBusqueda == "Ubicación" && ubicacion != null) listOf("Distancia") else emptyList()
                MenuExplorar("Orden", ordenActual, opciones) { orden = it }
            }
        }
        Text(if (filtrando) "Buscando gasolineras..." else "${resultadosFinales.size} gasolineras encontradas", fontWeight = FontWeight.Bold)

        // ERRORES

        if (error.isNotEmpty()) {

            Text(
                text = error,
                color = Color.Red
            )
        }

        if (errorFiltro.isNotEmpty()) {

            Text(
                text = errorFiltro,
                color = Color.Red
            )
        }


        // MOSTRAR RESULTADOS

        if (filtrando) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {

                Column(
                    horizontalAlignment =
                        Alignment.CenterHorizontally
                ) {

                    CircularProgressIndicator(
                        color = verde
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "Filtrando gasolineras..."
                    )
                }
            }

        } else if (resultadosFinales.isEmpty()) {

            Text(
                text = when {

                    tipoBusqueda == "Ubicación" &&
                            ubicacion == null ->
                        "Presiona Usar mi ubicación."

                    tipoBusqueda == "Estado" &&
                            estadoSeleccionado.isEmpty() ->
                        "Selecciona un estado para comenzar."

                    else ->
                        "No se encontraron gasolineras."
                },
                color = Color.Gray
            )

        } else {

            if (mostrarMapa) {

                MapaGasolineras(
                    gasolineras = resultadosFinales,
                    ubicacion =
                        if (tipoBusqueda == "Ubicación")
                            ubicacion
                        else
                            null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

            } else {

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {

                    items(resultadosFinales) { gasolinera ->

                        TarjetaGasolineraApi(
                            gasolinera = gasolinera,
                            mostrarDistancia =
                                tipoBusqueda == "Ubicación"
                        )
                    }
                }
            }
        }
    }
}


// TARJETA DE GASOLINERA

@Composable
fun TarjetaGasolineraApi(
    gasolinera: GasolineraApi,
    mostrarDistancia: Boolean
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFF0F7F0)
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
                    )} km de tu ubicación",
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
private fun MenuExplorar(titulo: String, valor: String, opciones: List<String>, seleccionar: (String) -> Unit) {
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
