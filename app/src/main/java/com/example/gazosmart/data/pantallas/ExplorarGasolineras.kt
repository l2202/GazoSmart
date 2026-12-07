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
import com.example.gazosmart.ubicacion.FiltroEstados
import com.example.gazosmart.ubicacion.EstadosMexico
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun ExplorarGasolineras(
    sincronizar: suspend (List<GasolineraApi>) -> Unit
) {

    val contexto = LocalContext.current

    val corrutina = rememberCoroutineScope()

    val repositorio = remember {
        RepositorioApi()
    }

    val ubicacionUsuario = remember {
        UbicacionUsuario(contexto)
    }

    val filtro = remember {
        FiltroGasolineras()
    }

    val filtroEstados = remember {
        FiltroEstados(contexto)
    }

    val verde = Color(0xFF166534)

    var gasolineras by remember {
        mutableStateOf<List<GasolineraApi>>(emptyList())
    }

    var resultados by remember {
        mutableStateOf<List<GasolineraApi>>(emptyList())
    }

    var ubicacion by remember {
        mutableStateOf<Location?>(null)
    }

    var cargando by remember {
        mutableStateOf(false)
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

    var sincronizando by remember {
        mutableStateOf(false)
    }

    var mensajeSincronizacion by remember {
        mutableStateOf("")
    }

    // CARGAR GASOLINERAS

    fun cargarGasolineras() {

        if (cargando) {
            return
        }

        corrutina.launch {

            cargando = true

            error = ""

            try {

                gasolineras =
                    repositorio.obtenerGasolinerasConPrecios()

                if (gasolineras.isEmpty()) {

                    error = "No se encontraron gasolineras."
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                error = "Error al consultar: ${e.message}"

            } finally {

                cargando = false
            }
        }
    }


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


    // CARGAR API AL ABRIR LA PANTALLA

    LaunchedEffect(Unit) {

        cargarGasolineras()
    }


    // FILTRAR SEGUN EL TIPO DE BUSQUEDA

    LaunchedEffect(
        gasolineras,
        ubicacion,
        radio,
        tipoBusqueda,
        estadoSeleccionado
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

                            filtroEstados.obtenerPorEstado(
                                lista,
                                estado
                            )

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


    // INTERFAZ PRINCIPAL

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "Explorar gasolineras",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = verde
        )

        Text(
            text = "Encuentra estaciones y compara precios.",
            color = Color.Gray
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

                                menuEstados = false
                            }
                        )
                    }
                }
            }

            if (estadoSeleccionado.isNotEmpty()) {

                Text(
                    text = "Gasolineras de $estadoSeleccionado",
                    color = verde,
                    fontWeight = FontWeight.Medium
                )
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

        // SINCRONIZAR CON ROOM

        Button(
            onClick = {

                corrutina.launch {

                    sincronizando = true
                    mensajeSincronizacion = ""

                    try {

                        sincronizar(resultados)

                        mensajeSincronizacion =
                            "Gasolineras sincronizadas correctamente."

                    } catch (e: CancellationException) {

                        throw e

                    } catch (e: Exception) {

                        mensajeSincronizacion =
                            "Error al sincronizar: ${e.message}"

                    } finally {

                        sincronizando = false
                    }
                }
            },
            enabled = resultados.isNotEmpty() &&
                    !sincronizando &&
                    !cargando &&
                    !filtrando,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = verde
            )
        ) {

            Icon(
                Icons.Default.Sync,
                contentDescription = null
            )

            Spacer(Modifier.width(8.dp))

            Text(
                if (sincronizando)
                    "Sincronizando..."
                else
                    "Sincronizar gasolineras"
            )
        }

        if (mensajeSincronizacion.isNotEmpty()) {

            Text(
                text = mensajeSincronizacion,
                color = if (
                    mensajeSincronizacion.startsWith("Error")
                ) Color.Red else verde,
                fontSize = 13.sp
            )
        }

        // CANTIDAD Y ACTUALIZACION

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = if (cargando || filtrando)
                    "Buscando gasolineras..."
                else
                    "${resultados.size} gasolineras encontradas",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = {
                    cargarGasolineras()
                },
                enabled = !cargando
            ) {

                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Actualizar",
                    tint = verde
                )
            }
        }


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

        if (cargando || filtrando) {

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
                        if (cargando)
                            "Consultando las API..."
                        else
                            "Filtrando gasolineras..."
                    )
                }
            }

        } else if (resultados.isEmpty()) {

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
                gasolineras = resultados,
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

                items(resultados) { gasolinera ->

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
                        text = gasolinera.estado,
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