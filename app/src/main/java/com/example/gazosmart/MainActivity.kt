package com.example.gazosmart

import android.os.Bundle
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
            GazoSmartApp(repositorio)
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
    "Explorar gasolineras"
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
            val id = e.idApi ?: return@mapNotNull null
            val lat = e.latitud ?: return@mapNotNull null
            val lon = e.longitud ?: return@mapNotNull null
            GasolineraApi(id, e.nombre, e.permiso.orEmpty(), lat, lon,
                estado = e.estado.orEmpty(), municipio = e.municipio,
                regular = e.regular, premium = e.premium, diesel = e.diesel)
        }
    }

    var pantalla by remember { mutableStateOf("Inicio") }
    var drawer by remember { mutableStateOf(false) }
    var editId by remember { mutableIntStateOf(0) }
    var combustible by remember { mutableStateOf("Regular") }
    var litros by remember { mutableStateOf("20") }
    var rendimiento by remember { mutableStateOf("12") }
    var criterio by remember { mutableStateOf("Menor costo estimado") }
    var mensaje by remember { mutableStateOf("") }
    var borrarId by remember { mutableIntStateOf(0) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    LaunchedEffect(drawer) { if (drawer) drawerState.open() else drawerState.close() }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "GazoSmart",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(20.dp),
                    fontWeight = FontWeight.Bold
                )
                pantallas.forEach { item ->
                    NavigationDrawerItem(
                        label = { Text(item) },
                        selected = pantalla == item,
                        onClick = { pantalla = item; drawer = false },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        icon = { Icon(icono(item), null) })
                }

            }
        }
    ) {
        Scaffold(topBar = {
            TopAppBar(
                title = { Text(" $pantalla") },
                navigationIcon = {
                    IconButton(onClick = { drawer = true }) {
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
                if (pantalla == "Inicio" || pantalla == "Explorar gasolineras") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(estadoApi, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { corrutina.launch { actualizarApi() } }, enabled = !actualizandoApi) {
                            Icon(Icons.Default.Refresh, "Actualizar datos de API")
                        }
                    }
                    if (actualizandoApi) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                when (pantalla) {
                    "Explorar gasolineras" -> ExplorarGasolineras(
                        gasolineras = estacionesApi,
                        guardarMunicipios = { lista ->
                            repositorio.guardarMunicipios(lista)
                            cargarDatos()
                        }
                    )
                    "Inicio" -> Inicio(estaciones, evaluaciones, reportes)
                    "Catálogo" -> {
                        var estadoCatalogo by remember { mutableStateOf("Todos") }
                        var buscarCatalogo by remember { mutableStateOf("") }
                        SelectorEstado(estadoCatalogo) { estadoCatalogo = it }
                        Campo("Buscar por nombre, municipio o permiso", buscarCatalogo) { buscarCatalogo = it }
                        val visibles = filtrarEstaciones(estaciones, estadoCatalogo, buscarCatalogo)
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

                            corrutina.launch {

                                try {

                                    repositorio.registrarReporte(reporte)

                                    cargarDatos()

                                    mensaje = "Reporte registrado correctamente."

                                    Toast.makeText(
                                        contexto,
                                        mensaje,
                                        Toast.LENGTH_SHORT
                                    ).show()

                                } catch (error: CancellationException) {

                                    throw error

                                } catch (error: Exception) {

                                    mensaje = error.message
                                        ?: "Error al registrar el reporte."

                                    Toast.makeText(
                                        contexto,
                                        mensaje,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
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

                    "Recomendaciones" -> Recomendaciones(
                        estaciones,
                        evaluaciones,
                        reportes,
                        combustible,
                        { combustible = it },
                        criterio,
                        { criterio = it },
                        litros,
                        rendimiento
                    )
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
    var municipio by remember(id) { mutableStateOf(actual?.municipio ?: "Zitacuaro") }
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
    SelectorEstado(estado) { estado = it }
    Campo("Buscar gasolinera", busqueda) { busqueda = it }
    val activos = filtrarEstaciones(es, estado, busqueda).filter { it.activa && it.precio(tipo) != null }
    val orden = activos.sortedBy { it.precio(tipo) }
    val precios = activos.mapNotNull { it.precio(tipo) }
    if (precios.isEmpty()) Text("No hay precios disponibles.") else {
        Text("Mínimo: ${precio(precios.minOrNull())} · Máximo: ${precio(precios.maxOrNull())}")
        Text("Promedio: ${precio(precios.average())}")
        LazyColumn {
            items(orden) { e ->
                ListItem(
                    headlineContent = { Text(e.nombre) },
                    supportingContent = { Text("${e.estado ?: e.municipio} · ${precio(e.precio(tipo))} por litro") },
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
fun Saturacion(es: List<Gasolinera>, rep: List<Reporte>, aviso: (String) -> Unit,  registrar: (Reporte) -> Unit) {
    var id by remember { mutableStateOf(es.firstOrNull()?.id?.toString() ?: "") };
    var veh by remember { mutableStateOf("0") };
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

                    registrar(reporte)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrar reporte")
        }
    }
    Spacer(Modifier.height(8.dp)); LazyColumn(Modifier.heightIn(max = 220.dp)) { items(es.filter { e -> rep.any { it.gasolineraId == e.id } }) { e ->
        val r = rep.lastOrNull { it.gasolineraId == e.id }; Text(
        "${e.nombre}: ${
            if (r == null) "Sin reporte" else "${
                nivel(
                    r.vehiculos
                )
            } · ${r.vehiculos} vehículos · ${r.espera} min · ${r.fecha}"
        }"
    )
    } }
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
    Text(
        "Calculadora de carga y desvío",
        style = MaterialTheme.typography.titleLarge
    ); SelectorCombustible(tipo, setTipo)
    if (es.isEmpty()) Text("No hay estaciones registradas.") else SelectorEstacion(es, id) {
        id = it
    }
    Campo("Litros", litros, setLitros)
    val e = es.firstOrNull { it.id == id.toIntOrNull() }
    if (e != null && e.idApi == null) {
        Campo("Rendimiento del vehículo (km/L)", rendimiento, setRendimiento)
    }
    val p = e?.precio(tipo);
    val l = litros.toDoubleOrNull();
    val kmL = rendimiento.toDoubleOrNull()
    if (e != null && p != null && l != null && l.isFinite() && l > 0) {
        val carga = l * p; Text("Costo de carga: ${dinero(carga)}")
        if (e.idApi != null) {
            Text("El costo del desvío no está disponible para esta gasolinera.")
        } else if (kmL != null && kmL.isFinite() && kmL > 0) {
            val extra =
                (e.desvio * 2 / kmL) * p; Text("Costo extra por desvío: ${dinero(extra)}"); Text(
                "Costo total estimado: ${
                    dinero(
                        carga + extra
                    )
                }", fontWeight = FontWeight.Bold
            )
        } else Text("Ingresa un rendimiento mayor que cero para calcular el desvío.")
    } else Text("Selecciona una estación con ese combustible e ingresa litros mayores que cero.")
    Text(
        "Estimación: considera desvío de ida y vuelta y rendimiento constante. No incluye desgaste, peajes ni valor del tiempo.",
        style = MaterialTheme.typography.bodySmall
    )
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
    rendimiento: String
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
    var busqueda by remember { mutableStateOf("") }
    Campo("Buscar por estado o municipio", busqueda) { busqueda = it }
    val candidatos = es.filter { it.activa && it.precio(tipo) != null &&
            (it.municipio.contains(busqueda, true) || (it.estado ?: "").contains(busqueda, true)) }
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
    val seleccionada = es.find { it.id.toString() == id }
    OutlinedButton(onClick = { busqueda = ""; mostrarDialogo = true },
        modifier = Modifier.fillMaxWidth()) {
        Text(seleccionada?.nombre ?: "Seleccionar gasolinera", Modifier.weight(1f))
        Icon(Icons.Default.ArrowDropDown, "Seleccionar")
    }
    if (mostrarDialogo) {
        val filtradas = filtrarEstaciones(es, estadoSelector, busqueda).sortedBy { it.nombre }
        AlertDialog(onDismissRequest = { mostrarDialogo = false },
            title = { Text("Seleccionar gasolinera") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = busqueda, onValueChange = { busqueda = it },
                        label = { Text("Buscar gasolinera") },
                        placeholder = { Text("Nombre, estado o municipio") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    SelectorEstado(estadoSelector) { estadoSelector = it }
                    Text("${filtradas.size} gasolineras encontradas")
                    if (filtradas.isEmpty()) Text("No se encontraron gasolineras.")
                    else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 350.dp)) {
                        items(filtradas) { gasolinera ->
                            TextButton(onClick = {
                                set(gasolinera.id.toString()); mostrarDialogo = false
                            }, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(gasolinera.nombre, fontWeight = FontWeight.Bold)
                                    Text(gasolinera.estado ?: gasolinera.municipio)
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
    "Inicio" -> Icons.Default.Home; "Catálogo" -> Icons.Default.LocalGasStation; "Registro / edición" -> Icons.Default.Edit; "Comparador" -> Icons.Default.CompareArrows; "Servicio" -> Icons.Default.Star; "Saturación" -> Icons.Default.Traffic; "Calculadora" -> Icons.Default.Calculate; "Explorar gasolineras" -> Icons.Default.Explore; else -> Icons.Default.Recommend
}


// Filtro compartido por catálogo, comparador y selector de estaciones.
private fun filtrarEstaciones(lista: List<Gasolinera>, estado: String, texto: String): List<Gasolinera> {
    val consulta = texto.trim()
    return lista.filter { e ->
        val coincideEstado = when (estado) {
            "Todos" -> true
            "Sin estado" -> e.estado.isNullOrBlank()
            else -> e.estado == estado
        }
        coincideEstado && listOf(e.nombre, e.municipio, e.marca, e.estado.orEmpty(), e.permiso.orEmpty())
            .any { it.contains(consulta, ignoreCase = true) }
    }
}

@Composable
fun SelectorEstado(estado: String, seleccionar: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { abierto = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Estado: $estado", Modifier.weight(1f))
            Icon(Icons.Default.ArrowDropDown, "Estados")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, modifier = Modifier.heightIn(max = 350.dp)) {
            for (opcion in listOf("Todos", "Sin estado") + EstadosMexico.estados) {
                DropdownMenuItem(text = { Text(opcion) }, onClick = { seleccionar(opcion); abierto = false })
            }
        }
    }
}
