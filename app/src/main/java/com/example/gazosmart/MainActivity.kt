package com.example.gazosmart

import android.os.Bundle
import com.example.gazosmart.pantallas.AsistenteVoz
import com.example.gazosmart.pantallas.VozGazo
import com.example.gazosmart.pantallas.Viajes
import com.example.gazosmart.pantallas.TiempoCarretera
import com.example.gazosmart.pantallas.normalizarVoz
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.delay
import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.example.gazosmart.pantallas.MapaGasolineras
import com.example.gazosmart.pantallas.FiltrosZona
import com.example.gazosmart.pantallas.MenuExplorar
import com.example.gazosmart.pantallas.BarraZona
import com.example.gazosmart.ubicacion.FiltroMunicipios
import androidx.activity.compose.BackHandler
import com.example.gazosmart.pantallas.TarjetaGasolineraApi
import com.example.gazosmart.ubicacion.UbicacionUsuario
import com.example.gazosmart.ubicacion.FiltroGasolineras
import com.example.gazosmart.pantallas.ExplorarGasolineras
import com.example.gazosmart.pantallas.BotonComoLlegar
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale
import com.example.gazosmart.model.Gasolinera
import com.example.gazosmart.model.Evaluacion
import com.example.gazosmart.model.Reporte
import android.widget.Toast
import androidx.room.Room
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import com.example.gazosmart.data.GazoSmartRepository
import com.example.gazosmart.data.room.GazoSmartDatabase
import java.text.SimpleDateFormat
import java.util.Date
import com.example.gazosmart.data.api.RepositorioApi
import com.example.gazosmart.modelo.GasolineraApi
import com.example.gazosmart.ubicacion.FiltroEstados
import com.example.gazosmart.ubicacion.EstadosMexico
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val ZonaFiltrosListas = compositionLocalOf<FiltrosZona?> { null }

class MainActivity : ComponentActivity() {

    companion object {
        private var baseDatos: GazoSmartDatabase? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (baseDatos == null) {

            baseDatos = Room.databaseBuilder(
                applicationContext,
                GazoSmartDatabase::class.java,
                "gazosmart.db"
            ).addMigrations(GazoSmartDatabase.MIGRACION_1_2).build()
        }

        val bd = requireNotNull(baseDatos)

        val repositorio = GazoSmartRepository(
            bd.gasolineraDao(),
            bd.evaluacionDao(),
            bd.reporteDao()
        )

        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF166534), secondary = Color(0xFF42705A),
                background = Color(0xFFF7F9F7), surface = Color(0xFFFFFFFF)
            )) { GazoSmartApp(repositorio) }
        }
    }
}

private val pantallas = listOf(
    "Inicio",
    "Catálogo",
    "Registro / edición",
    "Comparador",
    "Servicio",
    "Saturación",
    "Calculadora",
    "Recomendaciones",
    "Asistente de voz",
    "Viajes"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GazoSmartApp(repositorio: GazoSmartRepository) {
    val estaciones = remember {
        mutableStateListOf<Gasolinera>()
    }
    val evaluaciones = remember {
        mutableStateListOf<Evaluacion>()
    }
    val reportes = remember {
        mutableStateListOf<Reporte>()
    }

    val corrutina = rememberCoroutineScope()
    val contexto = LocalContext.current
    val voz = remember { VozGazo(contexto) }
    DisposableEffect(voz) { onDispose { voz.cerrar() } }
    var avisosVoz by remember { mutableStateOf(true) }
    val ciclo = LocalLifecycleOwner.current.lifecycle
    val servicioUbicacion = remember { UbicacionUsuario(contexto) }
    var ubicacion by remember { mutableStateOf<Location?>(null) }
    var buscandoUbicacion by remember { mutableStateOf(false) }
    var avisoUbicacion by remember { mutableStateOf("") }
    fun obtenerUbicacion() {
        if (buscandoUbicacion) return
        buscandoUbicacion = true
        avisoUbicacion = ""
        servicioUbicacion.obtenerUbicacion { resultado ->
            buscandoUbicacion = false
            if (resultado != null) {
                val anterior = ubicacion
                if (anterior == null || anterior.distanceTo(resultado) >= 200f) ubicacion = resultado
            }
            else avisoUbicacion = "Activa la ubicación del dispositivo e inténtalo de nuevo."
        }
    }
    val permisos = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (servicioUbicacion.tienePermiso()) obtenerUbicacion()
        else avisoUbicacion = "Puedes buscar por estado y municipio sin compartir tu ubicación."
    }
    fun solicitarUbicacion() {
        if (servicioUbicacion.tienePermiso()) obtenerUbicacion()
        else permisos.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    LaunchedEffect(Unit) { solicitarUbicacion() }
    LaunchedEffect(ciclo) {
        while (true) {
            delay(30000)
            if (ciclo.currentState.isAtLeast(Lifecycle.State.RESUMED) && servicioUbicacion.tienePermiso()) obtenerUbicacion()
        }
    }
    val bloqueoDatos = remember { Mutex() }
    suspend fun cargarDatos() = bloqueoDatos.withLock {

        val listaGasolineras = repositorio.listarGasolineras()
        val listaEvaluaciones = repositorio.listarEvaluaciones()
        val listaReportes = repositorio.listarReportes()

        estaciones.clear()
        estaciones.addAll(listaGasolineras)

        evaluaciones.clear()
        evaluaciones.addAll(listaEvaluaciones)

        reportes.clear()
        reportes.addAll(listaReportes.sortedBy { it.id })
    }

    val api = remember { RepositorioApi() }
    val filtroEstados = remember { FiltroEstados(contexto.applicationContext) }
    var actualizandoApi by remember { mutableStateOf(false) }
    var estadoApi by remember { mutableStateOf("Cargando datos guardados...") }

    suspend fun actualizarApi() {
        if (actualizandoApi) return
        actualizandoApi = true
        estadoApi = "Actualizando gasolineras y precios..."
        try {
            val nuevas = api.obtenerGasolinerasConPrecios()
            require(nuevas.isNotEmpty()) { "La API no devolvió estaciones" }
            val clasificadas = withContext(Dispatchers.Default) {
                filtroEstados.asignarEstados(nuevas)
            }
            repositorio.sincronizarGasolinerasApi(clasificadas)
            cargarDatos()
            estadoApi = "${clasificadas.size} estaciones de API actualizadas"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            estadoApi = "No se pudo actualizar. Se conservan los datos guardados."
            android.util.Log.e("GazoSmart", "Error de actualización", e)
        } finally {
            actualizandoApi = false
        }
    }

    // Room se consulta primero; después se actualizan las dos API.
    LaunchedEffect(Unit) {
        cargarDatos()
        actualizarApi()
    }

    val estacionesApi = remember(estaciones.toList()) {
        estaciones.mapNotNull { e ->
            if (!e.activa) return@mapNotNull null
            val id = e.idApi ?: return@mapNotNull null
            val lat = e.latitud ?: return@mapNotNull null
            val lon = e.longitud ?: return@mapNotNull null
            GasolineraApi(id, e.nombre, e.permiso.orEmpty(), lat, lon,
                estado = e.estado.orEmpty(), municipio = e.municipio,
                regular = e.regular, premium = e.premium, diesel = e.diesel)
        }
    }

    val filtros = remember { FiltrosZona() }
    val filtroMunicipios = remember { FiltroMunicipios() }
    val filtroDistancia = remember { FiltroGasolineras() }
    // Detectar el estado mediante los límites locales; no depende del geocodificador.
    LaunchedEffect(ubicacion) {
        filtros.estadoDetectado = ""
        filtros.municipioDetectado = ""
        val posicion = ubicacion ?: return@LaunchedEffect
        try {
            val punto = GasolineraApi("__usuario__", "", "", posicion.latitude, posicion.longitude)
            filtros.estadoDetectado = withContext(Dispatchers.Default) {
                filtroEstados.asignarEstados(listOf(punto)).first().estado
            }
            // Obtener un nombre rápidamente mientras se cargan los límites municipales.
            val nombre = withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    val direccion = android.location.Geocoder(contexto, Locale("es", "MX"))
                        .getFromLocation(posicion.latitude, posicion.longitude, 1)?.firstOrNull()
                    direccion?.subAdminArea.orEmpty()
                } catch (e: Exception) { "" }
            }
            if (filtros.municipioDetectado.isBlank() && nombre.isNotBlank()) filtros.municipioDetectado = nombre
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { android.util.Log.w("GazoSmart", "No se detectó el estado", e) }
    }
    var ultimaZona by remember { mutableStateOf<Pair<String,String>?>(null) }
    var avisoZona by remember { mutableStateOf("") }
    LaunchedEffect(filtros.estadoDetectado, filtros.municipioDetectado) {
        val estado = filtros.estadoDetectado
        val municipio = filtros.municipioDetectado
        if (estado.isBlank() || municipio.isBlank()) return@LaunchedEffect
        delay(2000)
        val anterior = ultimaZona
        if (anterior != null && (normalizarVoz(anterior.first) != normalizarVoz(estado) || normalizarVoz(anterior.second) != normalizarVoz(municipio))) {
            avisoZona = "Has llegado a $municipio, $estado"
            if (avisosVoz) voz.hablar(avisoZona)
        }
        ultimaZona = estado to municipio
    }
    val estadoZona = filtros.estadoActual()
    val posicionMunicipio = if (filtros.modo == "Automática" && estadoZona == filtros.estadoDetectado) ubicacion else null
    // Actualizar municipios al elegir un estado o al detectar la ubicación.
    LaunchedEffect(estadoZona, posicionMunicipio, filtros.modo, estacionesApi.size, actualizandoApi, filtros.reintento) {
        filtros.municipios = estaciones.filter { it.estado == estadoZona }.map { it.municipio }
            .filter { it.isNotBlank() && it != "No disponible" }.distinct().sorted()
        filtros.avisoMunicipios = ""
        filtros.cargandoMunicipios = false
        if (estadoZona.isBlank() || filtros.modo == "Todas" || actualizandoApi) return@LaunchedEffect
        filtros.cargandoMunicipios = true
        try {
            val punto = posicionMunicipio?.let { GasolineraApi("__usuario__", "", "", it.latitude, it.longitude, estado = estadoZona) }
            val lista = estacionesApi.filter { it.estado == estadoZona } + listOfNotNull(punto)
            val resultado = filtroMunicipios.clasificar(estadoZona, lista)
            filtros.municipios = (resultado.nombres + filtros.municipios).distinct().sorted()
            if (punto != null) {
                val nombre = resultado.gasolineras.firstOrNull { it.id == "__usuario__" }?.municipio.orEmpty()
                if (nombre.isNotBlank()) filtros.municipioDetectado = nombre
            }
            val clasificadas = resultado.gasolineras.filter { it.id != "__usuario__" && it.municipio.isNotBlank() }
            if (clasificadas.isNotEmpty()) {
                repositorio.guardarMunicipios(clasificadas)
                cargarDatos()
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            filtros.avisoMunicipios = "No se pudieron actualizar los municipios. Puedes usar los datos guardados o buscar por estado."
            // Alternativa para identificar la localidad cuando el servicio de límites no responde.
            if (posicionMunicipio != null) {
                val nombre = withContext(Dispatchers.IO) {
                    try {
                        @Suppress("DEPRECATION")
                        val direccion = android.location.Geocoder(contexto, Locale("es", "MX"))
                            .getFromLocation(posicionMunicipio.latitude, posicionMunicipio.longitude, 1)?.firstOrNull()
                        direccion?.subAdminArea.orEmpty()
                    } catch (e: Exception) { "" }
                }
                if (nombre.isNotBlank()) filtros.municipioDetectado = nombre
            }
        } finally { filtros.cargandoMunicipios = false }
    }
    val cerca = filtros.usaRadio(ubicacion)
    val municipioZona = filtros.municipioActual()
    val modoZona = filtros.modo
    val radioZona = filtros.radio
    var estacionesZona by remember { mutableStateOf<List<GasolineraApi>>(emptyList()) }
    LaunchedEffect(estacionesApi, ubicacion, cerca, estadoZona, municipioZona, modoZona, radioZona) {
        val posicion = ubicacion
        estacionesZona = withContext(Dispatchers.Default) {
            when {
                cerca && posicion != null -> filtroDistancia.obtenerCercanas(estacionesApi, posicion.latitude, posicion.longitude, radioZona)
                modoZona == "Todas" -> estacionesApi.sortedBy { it.nombre }
                estadoZona.isNotBlank() -> estacionesApi.filter { it.estado == estadoZona && (municipioZona == "Todos" || it.municipio == municipioZona) }.sortedBy { it.nombre }
                else -> emptyList()
            }
        }
    }
    val idsZona = remember(estacionesZona) { estacionesZona.map { it.id }.toSet() }
    val estacionesRecomendadas = estaciones.filter { e ->
        when {
            e.idApi != null -> e.idApi in idsZona
            cerca && ubicacion != null -> {
                val lat = e.latitud; val lon = e.longitud
                lat != null && lon != null && filtroDistancia.calcularDistancia(ubicacion!!.latitude, ubicacion!!.longitude, lat, lon) <= radioZona
            }
            modoZona == "Todas" -> true
            estadoZona.isNotBlank() -> e.estado == estadoZona && (municipioZona == "Todos" || e.municipio == municipioZona)
            else -> false
        }
    }
    var pantalla by remember { mutableStateOf("Inicio") }
    var editId by remember { mutableIntStateOf(0) }
    var combustible by remember { mutableStateOf("Regular") }
    var litros by remember { mutableStateOf("20") }
    var rendimiento by remember { mutableStateOf("12") }
    var criterio by remember { mutableStateOf("Menor precio") }
    var mensaje by remember { mutableStateOf("") }
    var borrarId by remember { mutableIntStateOf(0) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    BackHandler(enabled = drawerState.isOpen) { corrutina.launch { drawerState.close() } }
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 320.dp).fillMaxHeight()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("GazoSmart", style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { corrutina.launch { drawerState.close() } }) {
                            Icon(Icons.Default.Close, "Cerrar menú")
                        }
                    }
                    pantallas.forEach { item ->
                        NavigationDrawerItem(
                            label = { Text(item) },
                            selected = pantalla == item,
                            onClick = { pantalla = item; mensaje = ""; corrutina.launch { drawerState.close() } },
                            modifier = Modifier.padding(horizontal = 10.dp),
                            icon = { Icon(icono(item), null) })
                    }
                }
            }
        }
    ) {
        Scaffold(topBar = {
            TopAppBar(
                title = { Text(" $pantalla") },
                actions = {
                    IconButton(onClick = { pantalla = "Asistente de voz"; mensaje = "" }) { Icon(Icons.Default.Mic, "Asistente de voz") }
                    IconButton(onClick = { avisosVoz = !avisosVoz }) { Icon(if (avisosVoz) Icons.Default.VolumeUp else Icons.Default.VolumeOff, "Avisos de voz") }
                },
                navigationIcon = {
                    IconButton(onClick = { corrutina.launch { if (drawerState.isOpen) drawerState.close() else drawerState.open() } }) {
                        Icon(Icons.Default.Menu, "Menú")
                    }
                }
            )
        }, floatingActionButton = {
            if (pantalla == "Catálogo") FloatingActionButton(onClick = {
                editId = 0; pantalla = "Registro / edición"
            }) { Icon(Icons.Default.Add, "Agregar") }
        }) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                if (pantalla == "Inicio" || pantalla == "Recomendaciones") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(estadoApi, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { corrutina.launch { actualizarApi() } }, enabled = !actualizandoApi) {
                            Icon(Icons.Default.Refresh, "Actualizar datos de API")
                        }
                    }
                    if (actualizandoApi) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                if (avisoZona.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(avisoZona, Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = { avisoZona = "" }) { Text("Cerrar") }
                    }
                }
                CompositionLocalProvider(ZonaFiltrosListas provides filtros) {
                    when (pantalla) {
                        "Asistente de voz" -> AsistenteVoz(estaciones.toList(), estacionesRecomendadas, evaluaciones.toList(), ubicacion, filtros, voz) { pantalla = it; mensaje = "" }
                        "Viajes" -> Viajes(estacionesApi, ubicacion)
                        "Inicio" -> InicioMapa(estacionesZona, ubicacion, buscandoUbicacion, filtros,
                            { solicitarUbicacion() }, { pantalla = "Recomendaciones" }, estaciones, evaluaciones, reportes)
                        "Catálogo" -> {
                            var estadoCatalogo by remember { mutableStateOf("Todos") }
                            var buscarCatalogo by remember { mutableStateOf("") }
                            var municipioCatalogo by remember { mutableStateOf("Todos") }
                            FiltrosEstadoMunicipio(estaciones, estadoCatalogo, municipioCatalogo, { estadoCatalogo = it; municipioCatalogo = "Todos" }, { municipioCatalogo = it })
                            Campo("Buscar por nombre, municipio o permiso", buscarCatalogo) { buscarCatalogo = it }
                            val visibles = filtrarEstaciones(estaciones, estadoCatalogo, buscarCatalogo, municipioCatalogo)
                            Text("${visibles.size} gasolineras")
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(visibles, key = { it.id }) { e ->
                                    Card(Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(14.dp)) {
                                            Text(e.nombre, fontWeight = FontWeight.Bold)
                                            Text("${e.marca} · ${e.municipio} · ${if (e.activa) "Activa" else "Inactiva"}")
                                            Text(
                                                "Regular: ${precio(e.regular)} | Premium: ${precio(e.premium)} | Diesel: ${
                                                    precio(
                                                        e.diesel
                                                    )
                                                }"
                                            )
                                            if (e.idApi == null) {
                                                Text("Desvío: ${e.desvio} km")
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    TextButton(onClick = {
                                                        editId = e.id; pantalla = "Registro / edición"
                                                    }) { Text("Editar") }
                                                    TextButton(onClick = { borrarId = e.id }) { Text("Eliminar") }
                                                }
                                            } else {
                                                Text("Gasolinera obtenida de la API")
                                                Text("Estado: ${e.estado ?: "No disponible"}")
                                                Text("Permiso: ${e.permiso ?: "No disponible"}")
                                                Text("Desvío: No disponible")
                                                val lat = e.latitud
                                                val lon = e.longitud
                                                if (lat != null && lon != null) BotonComoLlegar(lat, lon)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "Registro / edición" -> Formulario(
                            estaciones,
                            editId,

                            onSave = {
                                mensaje = it
                            },
                            onCancel = {
                                pantalla = "Catálogo"
                            },

                            guardar = { gasolinera ->
                                corrutina.launch {
                                    try {
                                        if (gasolinera.id == 0) {
                                            repositorio.registrarGasolinera(gasolinera)
                                            mensaje = "Gasolinera registrada correctamente."
                                        } else {
                                            val actualizado =
                                                repositorio.actualizarGasolinera(gasolinera)
                                            if (!actualizado) {
                                                throw IllegalStateException(
                                                    "No se encontró la gasolinera."
                                                )
                                            }

                                            mensaje = "Gasolinera actualizada correctamente."
                                        }

                                        cargarDatos()

                                        pantalla = "Catálogo"

                                        Toast.makeText(
                                            contexto,
                                            mensaje,
                                            Toast.LENGTH_SHORT
                                        ).show()

                                    } catch (error: CancellationException) {

                                        throw error

                                    } catch (error: Exception) {

                                        mensaje = error.message ?: "Error al guardar."

                                        Toast.makeText(
                                            contexto,
                                            mensaje,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )

                        "Comparador" -> Comparador(estaciones, combustible, { combustible = it })
                        "Servicio" -> Servicio(
                            estaciones,
                            evaluaciones,
                            aviso = {

                                mensaje = it

                                Toast.makeText(
                                    contexto,
                                    mensaje,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },

                            registrar = { evaluacion ->

                                corrutina.launch {

                                    try {

                                        repositorio.registrarEvaluacion(evaluacion)

                                        cargarDatos()

                                        mensaje = "Evaluación registrada correctamente."

                                        Toast.makeText(
                                            contexto,
                                            mensaje,
                                            Toast.LENGTH_SHORT
                                        ).show()

                                    } catch (error: CancellationException) {

                                        throw error

                                    } catch (error: Exception) {

                                        mensaje = error.message
                                            ?: "Error al registrar la evaluación."

                                        Toast.makeText(
                                            contexto,
                                            mensaje,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                        "Saturación" -> Saturacion(
                            estaciones,
                            reportes,

                            aviso = {

                                mensaje = it

                                Toast.makeText(
                                    contexto,
                                    mensaje,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },

                            registrar = { reporte ->
                                try {
                                    repositorio.registrarReporte(reporte)
                                    cargarDatos()
                                    mensaje = "Reporte registrado correctamente."
                                    Toast.makeText(contexto, mensaje, Toast.LENGTH_SHORT).show()
                                    true
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    mensaje = error.message ?: "Error al registrar el reporte."
                                    Toast.makeText(contexto, mensaje, Toast.LENGTH_SHORT).show()
                                    false
                                }
                            }
                        )
                        "Calculadora" -> Calculadora(
                            estaciones,
                            combustible,
                            { combustible = it },
                            litros,
                            { litros = it },
                            rendimiento,
                            { rendimiento = it })

                        "Recomendaciones" -> {
                            var buscar by remember { mutableStateOf(true) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (buscar) Button(onClick = { buscar = true }, modifier = Modifier.weight(1f)) { Text("Buscar") }
                                else OutlinedButton(onClick = { buscar = true }, modifier = Modifier.weight(1f)) { Text("Buscar") }
                                if (!buscar) Button(onClick = { buscar = false }, modifier = Modifier.weight(1f)) { Text("Sugerencias") }
                                else OutlinedButton(onClick = { buscar = false }, modifier = Modifier.weight(1f)) { Text("Sugerencias") }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (buscar) ExplorarGasolineras(estacionesZona, ubicacion, buscandoUbicacion,
                                { solicitarUbicacion() }, filtros)
                            else Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                BarraZona(filtros, ubicacion, buscandoUbicacion, { solicitarUbicacion() })
                                Recomendaciones(estacionesRecomendadas, evaluaciones, reportes, combustible,
                                    { combustible = it }, criterio, { criterio = it }, litros, rendimiento, ubicacion)
                            }
                        }
                    }
                }
                if (mensaje.isNotBlank()) {
                    Spacer(Modifier.height(8.dp)); Text(
                        mensaje,
                        color = MaterialTheme.colorScheme.primary
                    ); }
            }
        }
    }
    if (borrarId != 0) {

        AlertDialog(

            onDismissRequest = {
                borrarId = 0
            },

            title = {
                Text("Eliminar gasolinera")
            },

            text = {
                Text(
                    "¿Estás seguro de eliminar esta gasolinera? " +
                            "También se eliminarán sus evaluaciones y reportes."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        val idEliminar = borrarId
                        borrarId = 0

                        corrutina.launch {

                            try {

                                val gasolinera =
                                    repositorio.buscarGasolinera(idEliminar)

                                if (gasolinera != null) {

                                    val eliminado =
                                        repositorio.eliminarGasolinera(gasolinera)

                                    if (eliminado) {

                                        cargarDatos()

                                        mensaje = "Gasolinera eliminada correctamente."

                                    } else {

                                        mensaje = "No se pudo eliminar la gasolinera."
                                    }

                                } else {

                                    mensaje = "Gasolinera no encontrada."
                                }

                                Toast.makeText(
                                    contexto,
                                    mensaje,
                                    Toast.LENGTH_SHORT
                                ).show()

                            } catch (error: CancellationException) {

                                throw error

                            } catch (error: Exception) {

                                Toast.makeText(
                                    contexto,
                                    "Error al eliminar la gasolinera.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                ) {
                    Text("Eliminar")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        borrarId = 0
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun InicioMapa(estaciones: List<GasolineraApi>, ubicacion: Location?, buscando: Boolean,
               filtros: FiltrosZona, solicitar: () -> Unit, explorar: () -> Unit,
               todas: List<Gasolinera>, evaluaciones: List<Evaluacion>, reportes: List<Reporte>) {
    val cerca = filtros.usaRadio(ubicacion)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Encuentra tu próxima gasolinera", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        BarraZona(filtros, ubicacion, buscando, solicitar)
        MapaGasolineras(estaciones.take(100), if (cerca) ubicacion else null,
            Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(20.dp)), filtros.radio, origenCalculo = ubicacion)
        Text("${estaciones.size} estaciones" + if (estaciones.size > 100) " · 100 en el mapa" else "", fontWeight = FontWeight.Bold)
        if (cerca) estaciones.firstOrNull()?.let { estacion ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("La más cercana", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    Text(estacion.nombre, maxLines = 2, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.US, "%.1f km en línea recta · Regular %s/L", estacion.distancia, precio(estacion.regular)))
                    TiempoCarretera(ubicacion, estacion.latitud, estacion.longitud)
                    BotonComoLlegar(estacion.latitud, estacion.longitud)
                }
            }
        }
        Button(onClick = explorar, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Search, null); Spacer(Modifier.width(8.dp)); Text("Buscar gasolineras")
        }
        Text("Resumen general", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Inicio(todas, evaluaciones, reportes)
    }
}

@Composable
fun Inicio(
    es: List<Gasolinera>,
    ev: List<Evaluacion>,
    rep: List<Reporte>,
) {

    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Indicador("Estaciones", es.size.toString(), Modifier.weight(1f)); Indicador(
        "Activas",
        es.count { it.activa }.toString(),
        Modifier.weight(1f)
    )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Indicador("Evaluaciones", ev.size.toString(), Modifier.weight(1f)); Indicador(
        "Reportes",
        rep.size.toString(),
        Modifier.weight(1f)
    )
    }

}

@Composable
fun Indicador(t: String, v: String, m: Modifier = Modifier) {
    Card(m.padding(bottom = 8.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(t); Text(
            v,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        }
    }
}

@Composable
fun Formulario(
    es: List<Gasolinera>,
    id: Int,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
    guardar: (Gasolinera) -> Unit
) {
    val actual = es.firstOrNull { it.id == id }
    var nombre by remember(id) { mutableStateOf(actual?.nombre ?: "") };
    var marca by remember(id) { mutableStateOf(actual?.marca ?: "") }
    var direccion by remember(id) { mutableStateOf(actual?.direccion ?: "") };
    var municipio by remember(id) { mutableStateOf(actual?.municipio ?: "") }
    var estadoRegistro by remember(id) { mutableStateOf(actual?.estado ?: "Sin estado") }
    var regular by remember(id) { mutableStateOf(actual?.regular?.toString() ?: "") };
    var premium by remember(id) { mutableStateOf(actual?.premium?.toString() ?: "") }
    var diesel by remember(id) { mutableStateOf(actual?.diesel?.toString() ?: "") };
    var desvio by remember(id) { mutableStateOf(actual?.desvio?.toString() ?: "0") }
    var activa by remember(id) { mutableStateOf(actual?.activa ?: true) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            if (id == 0) "Nueva gasolinera" else "Editar gasolinera",
            style = MaterialTheme.typography.titleLarge
        )
        Campo("Nombre *", nombre) { nombre = it };
        Campo("Marca", marca) { marca = it };
        Campo("Direccion *", direccion) { direccion = it };
        MenuExplorar("Estado", estadoRegistro, listOf("Sin estado") + EstadosMexico.estados) { estadoRegistro = it }
        Campo("Municipio *", municipio) { municipio = it }
        Campo("Precio regular ($/L)", regular) { regular = it };
        Campo("Precio premium ($/L)", premium) { premium = it };
        Campo("Precio diesel ($/L)", diesel) { diesel = it };
        Campo("Desvío de ida (km)", desvio) { desvio = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(activa, { activa = it });
            Text("Estación activa")
        }
        Button(
            onClick = {

                val precioRegular = regular.toDoubleOrNull()
                val precioPremium = premium.toDoubleOrNull()
                val precioDiesel = diesel.toDoubleOrNull()
                val kilometros = desvio.toDoubleOrNull()

                when {

                    nombre.isBlank() ||
                            marca.isBlank() ||
                            direccion.isBlank() ||
                            municipio.isBlank() -> {

                        onSave("Completa los campos obligatorios.")
                    }

                    kilometros == null ||
                            !kilometros.isFinite() ||
                            kilometros < 0 -> {

                        onSave("Ingresa un desvío válido.")
                    }

                    regular.isNotBlank() &&
                            (precioRegular == null ||
                                    !precioRegular.isFinite() ||
                                    precioRegular <= 0) -> {

                        onSave("El precio regular no es válido.")
                    }

                    premium.isNotBlank() &&
                            (precioPremium == null ||
                                    !precioPremium.isFinite() ||
                                    precioPremium <= 0) -> {

                        onSave("El precio premium no es válido.")
                    }

                    diesel.isNotBlank() &&
                            (precioDiesel == null ||
                                    !precioDiesel.isFinite() ||
                                    precioDiesel <= 0) -> {

                        onSave("El precio del diésel no es válido.")
                    }

                    precioRegular == null &&
                            precioPremium == null &&
                            precioDiesel == null -> {

                        onSave("Registra al menos un combustible.")
                    }

                    id == 0 && es.count { it.idApi == null } >= 30 -> {

                        onSave("Capacidad máxima de 30 estaciones manuales.")
                    }

                    else -> {

                        val gasolinera = Gasolinera(
                            id = id,
                            nombre = nombre.trim(),
                            marca = marca.trim(),
                            direccion = direccion.trim(),
                            municipio = municipio.trim(),
                            estado = estadoRegistro.takeUnless { it == "Sin estado" },
                            regular = precioRegular,
                            premium = precioPremium,
                            diesel = precioDiesel,
                            desvio = kilometros,
                            activa = activa
                        )

                        guardar(gasolinera)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar")
        }
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
    }
}

@Composable
fun Campo(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(
        value,
        change,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
}

@Composable
fun Comparador(es: List<Gasolinera>, tipo: String, setTipo: (String) -> Unit) {
    SelectorCombustible(tipo, setTipo)
    var estado by remember { mutableStateOf("Todos") }
    var busqueda by remember { mutableStateOf("") }
    var municipio by remember { mutableStateOf("Todos") }
    FiltrosEstadoMunicipio(es, estado, municipio, { estado = it; municipio = "Todos" }, { municipio = it })
    Campo("Buscar gasolinera", busqueda) { busqueda = it }
    val activos = filtrarEstaciones(es, estado, busqueda, municipio).filter { it.activa && it.precio(tipo) != null }
    val orden = activos.sortedBy { it.precio(tipo) }
    val precios = activos.mapNotNull { it.precio(tipo) }
    if (precios.isEmpty()) Text("No hay precios disponibles.") else {
        Text("Mínimo: ${precio(precios.minOrNull())} · Máximo: ${precio(precios.maxOrNull())}")
        Text("Promedio: ${precio(precios.average())}")
        LazyColumn {
            items(orden) { e ->
                ListItem(
                    headlineContent = { Text(e.nombre) },
                    supportingContent = { Text("${listOfNotNull(e.estado, e.municipio).filter { it.isNotBlank() }.joinToString(" · ")} · ${precio(e.precio(tipo))} por litro") },
                    trailingContent = {
                        if (e.precio(tipo) == precios.minOrNull()) Text(
                            "MÍNIMO",
                            color = MaterialTheme.colorScheme.primary
                        )
                    })
            }
        }
    }
}

@Composable
fun Servicio(es: List<Gasolinera>, ev: List<Evaluacion>, aviso: (String) -> Unit, registrar: (Evaluacion) -> Unit) {
    var id by remember { mutableStateOf(es.firstOrNull()?.id?.toString() ?: "") };
    var at by remember { mutableStateOf("5") };
    var lim by remember { mutableStateOf("5") };
    var rap by remember { mutableStateOf("5") };
    var comentario by remember { mutableStateOf("") }
    Text("Evaluaciones de servicio", style = MaterialTheme.typography.titleLarge)
    if (es.isEmpty()) Text("Registra una estación primero.") else {
        SelectorEstacion(es, id) { id = it }
        Campo("Atención (1 a 5)", at) { at = it }; Campo("Limpieza (1 a 5)", lim) {
            lim = it
        }; Campo("Rapidez (1 a 5)", rap) { rap = it }; Campo(
            "Comentario (opcional)",
            comentario
        ) { comentario = it }
        Button(
            onClick = {

                val atencion = at.toIntOrNull()
                val limpieza = lim.toIntOrNull()
                val rapidez = rap.toIntOrNull()
                val idGasolinera = id.toIntOrNull()

                if (
                    atencion == null || atencion !in 1..5 ||
                    limpieza == null || limpieza !in 1..5 ||
                    rapidez == null || rapidez !in 1..5 ||
                    idGasolinera == null ||
                    es.none { it.id == idGasolinera }
                ) {

                    aviso(
                        "Selecciona una gasolinera e ingresa " +
                                "calificaciones entre 1 y 5."
                    )

                } else {

                    val evaluacion = Evaluacion(
                        gasolineraId = idGasolinera,
                        atencion = atencion,
                        limpieza = limpieza,
                        rapidez = rapidez,
                        comentario = comentario
                    )

                    registrar(evaluacion)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrar evaluación")
        }
    }
    Spacer(Modifier.height(8.dp)); LazyColumn(Modifier.heightIn(max = 220.dp)) { items(es.filter { e -> ev.any { it.gasolineraId == e.id } }) { e ->
        val lista = ev.filter { it.gasolineraId == e.id }; Text(
        "${e.nombre}: ${
            if (lista.isEmpty()) "Sin evaluaciones" else "${
                String.format(
                    Locale.US,
                    "%.2f",
                    lista.map { it.promedio }.average()
                )
            }/5 (${lista.size})"
        }"
    )
    } }
}

@Composable
fun Saturacion(es: List<Gasolinera>, rep: List<Reporte>, aviso: (String) -> Unit,  registrar: suspend (Reporte) -> Boolean) {
    var id by remember { mutableStateOf(es.firstOrNull()?.id?.toString() ?: "") };
    var veh by remember { mutableStateOf("0") };
    var guardando by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()
    var soloSeleccionada by remember { mutableStateOf(false) }
    var espera by remember { mutableStateOf("0") }
    Text("Reporte manual de saturación", style = MaterialTheme.typography.titleLarge)
    if (es.isEmpty()) Text("Registra una estación primero.") else {
        SelectorEstacion(es, id) { id = it }; Campo("Vehículos en espera", veh) { veh = it }; Campo(
            "Espera estimada (minutos)",
            espera
        ) { espera = it }
        Button(
            onClick = {

                val vehiculos = veh.toIntOrNull()
                val minutos = espera.toIntOrNull()
                val idGasolinera = id.toIntOrNull()

                if (
                    vehiculos == null || vehiculos < 0 ||
                    minutos == null || minutos < 0 ||
                    idGasolinera == null ||
                    es.none { it.id == idGasolinera }
                ) {

                    aviso("Selecciona una gasolinera e ingresa cantidades válidas.")

                } else {

                    val formato = SimpleDateFormat(
                        "dd/MM/yyyy HH:mm",
                        Locale.getDefault()
                    )

                    val fechaActual = formato.format(Date())

                    val reporte = Reporte(
                        gasolineraId = idGasolinera,
                        vehiculos = vehiculos,
                        espera = minutos,
                        fecha = fechaActual
                    )

                    guardando = true
                    alcance.launch {
                        try { if (registrar(reporte)) { veh = "0"; espera = "0" } }
                        finally { guardando = false }
                    }
                }
            },
            enabled = !guardando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (guardando) "Guardando…" else "Registrar reporte")
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("Historial de reportes (${rep.size})", fontWeight = FontWeight.Bold)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(soloSeleccionada, { soloSeleccionada = it })
        Text("Solo gasolinera seleccionada")
    }
    val nombres = remember(es.toList()) { es.associateBy { it.id } }
    val historial = rep.filter { !soloSeleccionada || it.gasolineraId.toString() == id }.sortedByDescending { it.id }
    if (historial.isEmpty()) Text("No hay reportes registrados.")
    LazyColumn(Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(historial, key = { it.id }) { r ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(nombres[r.gasolineraId]?.nombre ?: "Gasolinera ${r.gasolineraId}", fontWeight = FontWeight.Bold)
                    Text("${nivel(r.vehiculos)} · ${r.vehiculos} vehículos · ${r.espera} min")
                    Text("${r.fecha} · Reporte #${r.id}")
                }
            }
        }
    }
    Text(
        "Los reportes son observaciones manuales, no mediciones en vivo.",
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
fun Calculadora(
    es: List<Gasolinera>,
    tipo: String,
    setTipo: (String) -> Unit,
    litros: String,
    setLitros: (String) -> Unit,
    rendimiento: String,
    setRendimiento: (String) -> Unit
) {
    var id by remember { mutableStateOf(es.firstOrNull()?.id?.toString() ?: "") }
    Text("Calculadora de carga", style = MaterialTheme.typography.titleLarge)
    SelectorCombustible(tipo, setTipo)
    if (es.isEmpty()) Text("No hay estaciones registradas.") else SelectorEstacion(es, id) { id = it }
    Campo("Litros", litros, setLitros)
    val p = es.firstOrNull { it.id == id.toIntOrNull() }?.precio(tipo)
    val l = litros.toDoubleOrNull()
    if (p != null && l != null && l.isFinite() && l > 0) {
        Text("Costo total de carga: ${dinero(l * p)}", fontWeight = FontWeight.Bold)
    } else Text("Selecciona una estación con ese combustible e ingresa litros mayores que cero.")
}

@Composable
fun Recomendaciones(
    es: List<Gasolinera>,
    ev: List<Evaluacion>,
    rep: List<Reporte>,
    tipo: String,
    setTipo: (String) -> Unit,
    criterio: String,
    setCriterio: (String) -> Unit,
    litros: String,
    rendimiento: String,
    ubicacion: Location? = null
) {
    SelectorCombustible(tipo, setTipo)
    var criterioLocal by remember { mutableStateOf(criterio) }
    Text("Criterio", fontWeight = FontWeight.Bold)
    listOf(
        "Menor precio",
        "Menor costo estimado",
        "Mejor atención",
        "Menor espera"
    ).forEach { item ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                criterioLocal == item,
                { criterioLocal = item; setCriterio(item) }); Text(item)
        }
    }
    val l = litros.toDoubleOrNull() ?: 20.0;
    val r = rendimiento.toDoubleOrNull() ?: 12.0
    val candidatos = es.filter { it.activa &&
            (criterioLocal == "Mejor atención" || criterioLocal == "Menor espera" || it.precio(tipo) != null) }
    val elegido = when (criterioLocal) {
        "Menor precio" -> candidatos.minByOrNull { it.precio(tipo)!! }
        "Menor costo estimado" -> if (r.isFinite() && r > 0 && l.isFinite() && l > 0) candidatos.filter { it.idApi == null }.minByOrNull {
            l * it.precio(tipo)!! + (it.desvio * 2 / r) * it.precio(
                tipo
            )!!
        } else null

        "Mejor atención" -> candidatos.filter { e -> ev.any { it.gasolineraId == e.id } }.maxByOrNull { e ->
            ev.filter { it.gasolineraId == e.id }.map { it.promedio }.average()
                .takeIf { it.isFinite() } ?: -1.0
        }

        "Menor espera" -> candidatos.filter { e -> rep.any { it.gasolineraId == e.id } }.minByOrNull { e ->
            rep.lastOrNull { it.gasolineraId == e.id }?.espera ?: Int.MAX_VALUE
        }
        else -> null
    }
    if (elegido == null || (criterioLocal == "Mejor atención" && ev.none { it.gasolineraId == elegido.id }) || (criterioLocal == "Menor espera" && rep.none { it.gasolineraId == elegido.id })) Text(
        "No hay datos suficientes para recomendar una estacion con este criterio."
    )
    else {
        Text(
            "Estacion sugerida: ${elegido.nombre}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        ); Text(
            when (criterioLocal) {
                "Menor precio" -> "Tiene el menor precio de ${tipo.lowercase()}: ${
                    precio(
                        elegido.precio(
                            tipo
                        )
                    )
                }/L."; "Menor costo estimado" -> "Su costo estimado de carga y desvío es ${
                dinero(
                    l * elegido.precio(
                        tipo
                    )!! + (elegido.desvio * 2 / r) * elegido.precio(tipo)!!
                )
            }."; "Mejor atención" -> "Su promedio de servicio es ${
                String.format(
                    Locale.US,
                    "%.2f",
                    ev.filter { it.gasolineraId == elegido.id }.map { it.promedio }.average()
                )
            }/5."; else -> "Su ultimo reporte indica ${rep.last { it.gasolineraId == elegido.id }.espera} minutos de espera."
            }
        )
        val calificaciones = ev.filter { it.gasolineraId == elegido.id }
        if (calificaciones.isNotEmpty()) Text(String.format(Locale.US, "%.1f estrellas · %d evaluaciones", calificaciones.map { it.promedio }.average(), calificaciones.size))
        if (elegido.latitud != null && elegido.longitud != null) {
            TiempoCarretera(ubicacion, elegido.latitud, elegido.longitud)
            BotonComoLlegar(elegido.latitud, elegido.longitud)
        }
    }
}

@Composable
fun SelectorCombustible(tipo: String, set: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(
            "Regular",
            "Premium",
            "Diésel"
        ).forEach { FilterChip(selected = tipo == it, onClick = { set(it) }, label = { Text(it) }) }
    }
}

@Composable
fun SelectorEstacion(es: List<Gasolinera>, id: String, set: (String) -> Unit) {
    var mostrarDialogo by remember { mutableStateOf(false) }
    var busqueda by remember { mutableStateOf("") }
    var estadoSelector by remember { mutableStateOf("Todos") }
    var municipioSelector by remember { mutableStateOf("Todos") }
    val seleccionada = es.find { it.id.toString() == id }
    OutlinedButton(onClick = { busqueda = ""; mostrarDialogo = true },
        modifier = Modifier.fillMaxWidth()) {
        Text(seleccionada?.nombre ?: "Seleccionar gasolinera", Modifier.weight(1f))
        Icon(Icons.Default.ArrowDropDown, "Seleccionar")
    }
    if (mostrarDialogo) {
        val filtradas = filtrarEstaciones(es, estadoSelector, busqueda, municipioSelector).sortedBy { it.nombre }
        AlertDialog(onDismissRequest = { mostrarDialogo = false },
            title = { Text("Seleccionar gasolinera") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = busqueda, onValueChange = { busqueda = it },
                        label = { Text("Buscar gasolinera") },
                        placeholder = { Text("Nombre, estado o municipio") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    FiltrosEstadoMunicipio(es, estadoSelector, municipioSelector, { estadoSelector = it; municipioSelector = "Todos" }, { municipioSelector = it })
                    Text("${filtradas.size} gasolineras encontradas")
                    if (filtradas.isEmpty()) Text("No se encontraron gasolineras.")
                    else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 350.dp)) {
                        items(filtradas) { gasolinera ->
                            TextButton(onClick = {
                                set(gasolinera.id.toString()); mostrarDialogo = false
                            }, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(gasolinera.nombre, fontWeight = FontWeight.Bold)
                                    Text(listOfNotNull(gasolinera.estado, gasolinera.municipio).filter { it.isNotBlank() }.joinToString(" · "))
                                    Text("Regular: ${precio(gasolinera.regular)}")
                                    Text(if (gasolinera.idApi != null) "Registro de API" else "Registro manual")
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }, confirmButton = {
                TextButton(onClick = { mostrarDialogo = false }) { Text("Cerrar") }
            })
    }
}

fun Gasolinera.precio(tipo: String): Double? = when (tipo) {
    "Regular" -> regular; "Premium" -> premium; else -> diesel
}

fun precio(v: Double?): String = v?.let { "$" + String.format(Locale.US, "%.2f", it) } ?: "—"
fun dinero(v: Double) = "$" + String.format(Locale.US, "%.2f MXN", v)
fun nivel(v: Int) = when (v) {
    in 0..2 -> "Baja"; in 3..5 -> "Media"; else -> "Alta"
}

fun icono(s: String) = when (s) {
    "Asistente de voz" -> Icons.Default.Mic; "Viajes" -> Icons.Default.Navigation; "Inicio" -> Icons.Default.Home; "Catálogo" -> Icons.Default.LocalGasStation; "Registro / edición" -> Icons.Default.Edit; "Comparador" -> Icons.Default.CompareArrows; "Servicio" -> Icons.Default.Star; "Saturación" -> Icons.Default.Traffic; "Calculadora" -> Icons.Default.Calculate; "Explorar gasolineras" -> Icons.Default.Explore; else -> Icons.Default.Recommend
}


// Filtro compartido por catálogo, comparador y selector de estaciones.
private fun filtrarEstaciones(lista: List<Gasolinera>, estado: String, texto: String, municipio: String = "Todos"): List<Gasolinera> {
    val consulta = texto.trim()
    return lista.filter { e ->
        val coincideEstado = when (estado) {
            "Todos" -> true
            "Sin estado" -> e.estado.isNullOrBlank()
            else -> normalizarVoz(e.estado.orEmpty()) == normalizarVoz(estado)
        }
        coincideEstado && (municipio == "Todos" || normalizarVoz(e.municipio) == normalizarVoz(municipio)) && listOf(e.nombre, e.municipio, e.marca, e.estado.orEmpty(), e.permiso.orEmpty())
            .any { it.contains(consulta, ignoreCase = true) }
    }
}

@Composable
fun SelectorEstado(estado: String, seleccionar: (String) -> Unit) {
    MenuExplorar("Estado", estado, listOf("Todos") + EstadosMexico.estados + listOf("Sin estado"), seleccionar)
}

@Composable
private fun FiltrosEstadoMunicipio(es: List<Gasolinera>, estado: String, municipio: String,
                                   cambiarEstado: (String) -> Unit, cambiarMunicipio: (String) -> Unit) {
    val zona = ZonaFiltrosListas.current
    SelectorEstado(estado) { nuevo ->
        cambiarEstado(nuevo)
        if (zona != null && nuevo in EstadosMexico.estados) {
            if (zona.estadoActual() != nuevo) {
                zona.municipios = emptyList()
                zona.avisoMunicipios = ""
            }
            zona.modo = "Estado"
            zona.estado = nuevo
            zona.municipio = "Todos"
        }
    }
    if (estado != "Todos") {
        val guardados = filtrarEstaciones(es, estado, "").map { it.municipio }
        val delEstado = if (zona != null && zona.estadoActual() == estado) zona.municipios else emptyList()
        val nombres = (guardados + delEstado)
            .filter { it.isNotBlank() && it != "No disponible" }.distinct().sorted()
        MenuExplorar("Municipio", municipio, (listOf("Todos") + nombres).distinct()) {
            cambiarMunicipio(it)
        }
        if (zona != null && zona.estadoActual() == estado && zona.cargandoMunicipios) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Actualizando municipios…", style = MaterialTheme.typography.bodySmall)
        } else if (zona != null && zona.estadoActual() == estado && zona.avisoMunicipios.isNotBlank()) {
            Text(zona.avisoMunicipios, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { zona.reintento++ }) { Text("Reintentar") }
        } else if (nombres.isEmpty() && estado in EstadosMexico.estados) {
            Text("Todavía no hay municipios disponibles para este estado.", style = MaterialTheme.typography.bodySmall)
            if (zona != null) TextButton(onClick = {
                zona.modo = "Estado"
                zona.estado = estado
                zona.reintento++
            }) { Text("Cargar municipios") }
        }
    } else {
        Text("Selecciona un estado para filtrar por municipio.", style = MaterialTheme.typography.bodySmall)
    }
}
