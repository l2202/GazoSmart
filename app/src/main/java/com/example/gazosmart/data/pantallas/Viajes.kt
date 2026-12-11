package com.example.gazosmart.pantallas

import android.location.Geocoder
import android.location.Location
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.gazosmart.modelo.GasolineraApi
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.math.*

private data class Parada(val estacion: GasolineraApi, val extra: Double, val ruta: RutaCarretera)
private fun precioViaje(e: GasolineraApi, tipo: String) = when(tipo) { "Premium" -> e.premium; "Diésel" -> e.diesel; else -> e.regular }
// Distancia aproximada a un segmento de la ruta, utilizada únicamente para preseleccionar estaciones.
private fun distanciaSegmento(p: PuntoRuta, a: PuntoRuta, b: PuntoRuta): Double {
    val escala = cos(Math.toRadians(p.lat)) * 111.32
    val ax = (a.lon-p.lon)*escala; val ay = (a.lat-p.lat)*111.32
    val bx = (b.lon-p.lon)*escala; val by = (b.lat-p.lat)*111.32
    val dx = bx-ax; val dy = by-ay; val largo = dx*dx+dy*dy
    val t = if(largo == 0.0) 0.0 else (-(ax*dx+ay*dy)/largo).coerceIn(0.0,1.0)
    return hypot(ax+t*dx, ay+t*dy)
}
@Suppress("DEPRECATION")
private suspend fun buscarLugar(geocoder: Geocoder, texto: String): List<Pair<String,PuntoRuta>> = withContext(Dispatchers.IO) {
    geocoder.getFromLocationName("$texto, México", 5)?.map { (it.getAddressLine(0) ?: texto) to PuntoRuta(it.latitude,it.longitude) }.orEmpty()
}
@Composable
fun Viajes(estaciones: List<GasolineraApi>, ubicacion: Location?) {
    val contexto = LocalContext.current
    val corrutina = rememberCoroutineScope()
    var origenTexto by remember { mutableStateOf("") }
    var destinoTexto by remember { mutableStateOf("") }
    var usarUbicacion by remember(ubicacion != null) { mutableStateOf(ubicacion != null) }
    var tipo by remember { mutableStateOf("Regular") }
    var maxDesvio by remember { mutableStateOf("5") }
    var origen by remember { mutableStateOf<PuntoRuta?>(null) }
    var destino by remember { mutableStateOf<PuntoRuta?>(null) }
    var opcionesOrigen by remember { mutableStateOf<List<Pair<String,PuntoRuta>>>(emptyList()) }
    var opcionesDestino by remember { mutableStateOf<List<Pair<String,PuntoRuta>>>(emptyList()) }
    var ruta by remember { mutableStateOf<RutaCarretera?>(null) }
    var paradas by remember { mutableStateOf<List<Parada>>(emptyList()) }
    var mensaje by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    fun limpiar() { ruta = null; paradas = emptyList() }
    var buscandoOrigen by remember { mutableStateOf(false) }
    var buscandoDestino by remember { mutableStateOf(false) }
    var avisoOrigen by remember { mutableStateOf("") }
    var avisoDestino by remember { mutableStateOf("") }
    LaunchedEffect(origenTexto, origen, usarUbicacion) {
        buscandoOrigen = false; avisoOrigen = ""
        if (usarUbicacion || origen != null || origenTexto.trim().length < 3) return@LaunchedEffect
        delay(500)
        buscandoOrigen = true
        try {
            opcionesOrigen = buscarLugar(Geocoder(contexto, Locale("es", "MX")), origenTexto.trim()).distinctBy { it.first }
            if (opcionesOrigen.isEmpty()) avisoOrigen = "Sin resultados. Agrega el estado."
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { avisoOrigen = "No se pudieron consultar lugares. Revisa tu conexión." }
        finally { buscandoOrigen = false }
    }
    LaunchedEffect(destinoTexto, destino) {
        buscandoDestino = false; avisoDestino = ""
        if (destino != null || destinoTexto.trim().length < 3) return@LaunchedEffect
        delay(500)
        buscandoDestino = true
        try {
            opcionesDestino = buscarLugar(Geocoder(contexto, Locale("es", "MX")), destinoTexto.trim()).distinctBy { it.first }
            if (opcionesDestino.isEmpty()) avisoDestino = "Sin resultados. Agrega el estado."
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { avisoDestino = "No se pudieron consultar lugares. Revisa tu conexión." }
        finally { buscandoDestino = false }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("GazoSmart Viajes", style = MaterialTheme.typography.headlineSmall)
        Row { Checkbox(usarUbicacion, { usarUbicacion = it; limpiar() }, enabled = ubicacion != null && !ocupado); Text("Salir desde mi ubicación", Modifier.padding(top=12.dp)) }
        if(!usarUbicacion) {
            OutlinedTextField(origenTexto, { origenTexto=it; origen=null; opcionesOrigen=emptyList(); limpiar() }, label={Text("Origen")}, placeholder={Text("Ej. Morelia, Michoacán")}, singleLine=true, enabled=!ocupado, modifier=Modifier.fillMaxWidth())
            if (buscandoOrigen) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (avisoOrigen.isNotBlank()) Text(avisoOrigen)
            if (opcionesOrigen.isNotEmpty()) Text("Selecciona tu origen")
            opcionesOrigen.forEach { (nombre,punto) -> TextButton(onClick={origen=punto; origenTexto=nombre; opcionesOrigen=emptyList(); limpiar()}, enabled=!ocupado) { Text(nombre) } }
        }
        OutlinedTextField(destinoTexto, { destinoTexto=it; destino=null; opcionesDestino=emptyList(); limpiar() }, label={Text("Destino")}, placeholder={Text("Ej. Guadalajara, Jalisco")}, singleLine=true, enabled=!ocupado, modifier=Modifier.fillMaxWidth())
        if (buscandoDestino) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (avisoDestino.isNotBlank()) Text(avisoDestino)
        if (opcionesDestino.isNotEmpty()) Text("Selecciona tu destino")
        opcionesDestino.forEach { (nombre,punto) -> TextButton(onClick={destino=punto; destinoTexto=nombre; opcionesDestino=emptyList(); limpiar()}, enabled=!ocupado) { Text(nombre) } }
        if(!ocupado) {
            MenuExplorar("Combustible",tipo,listOf("Regular","Premium","Diésel")) { tipo=it; limpiar() }
            MenuExplorar("Tiempo adicional permitido", "$maxDesvio min", listOf("3 min","5 min","10 min","15 min")) { maxDesvio=it.substringBefore(" "); limpiar() }
            Text("Tiempo extra de recorrido para pasar por una gasolinera. No incluye la carga de combustible.", style=MaterialTheme.typography.bodySmall)
        }
        Button(onClick={
            val a = (if(usarUbicacion) ubicacion?.puntoRuta() else origen) ?: return@Button
            val b = destino ?: return@Button
            ocupado=true; limpiar(); mensaje="Calculando recorrido…"
            corrutina.launch {
                try {
                    val base=ServicioRutas.ruta(a,b); ruta=base
                    mensaje="Buscando estaciones próximas al recorrido…"
                    val candidatos=withContext(Dispatchers.Default) {
                        val puntos=base.puntos
                        // Simplificar solo para la preselección; la desviación final se calcula por carretera.
                        val paso=(puntos.size/1500).coerceAtLeast(1)
                        val muestra=puntos.filterIndexed { i,_ -> i%paso==0 }.let { if(it.lastOrNull()!=puntos.lastOrNull()) it+puntos.last() else it }
                        val segmentos = muestra.zipWithNext()
                        val minLat = muestra.minOf { it.lat } - 0.03
                        val maxLat = muestra.maxOf { it.lat } + 0.03
                        val minLon = muestra.minOf { it.lon } - 0.04
                        val maxLon = muestra.maxOf { it.lon } + 0.04
                        estaciones.asSequence().filter { it.latitud in minLat..maxLat && it.longitud in minLon..maxLon }.filter { (precioViaje(it,tipo) ?: 0.0)>0 }.mapNotNull { e ->
                            val p=PuntoRuta(e.latitud,e.longitud)
                            val d=segmentos.minOfOrNull { (x,y) -> distanciaSegmento(p,x,y) } ?: Double.MAX_VALUE
                            if(d<=2.0) e to d else null
                        }.sortedBy { precioViaje(it.first,tipo) }.take(5).map { it.first }.toList()
                    }
                    val lista=mutableListOf<Parada>()
                    for(e in candidatos) {
                        try {
                            val alternativa=ServicioRutas.ruta(a,PuntoRuta(e.latitud,e.longitud),b)
                            val extra=(alternativa.minutos-base.minutos).coerceAtLeast(0.0)
                            if(extra<=maxDesvio.toDouble()) lista.add(Parada(e,extra,alternativa))
                        } catch(ex: CancellationException) { throw ex } catch(ex: Exception) { }
                    }
                    paradas=lista.sortedWith(compareBy({precioViaje(it.estacion,tipo)},{it.extra}))
                    mensaje="${paradas.size} paradas encontradas entre ${candidatos.size} opciones consultadas. Tiempo sin tráfico en vivo ni parada de carga."
                } catch(e: CancellationException) { throw e } catch(e: Exception) { mensaje="No se pudo calcular el viaje. Revisa tu conexión." }
                finally { ocupado=false }
            }
        }, enabled=!ocupado && destino!=null && (if(usarUbicacion) ubicacion!=null else origen!=null), modifier=Modifier.fillMaxWidth()) { Text("Planificar viaje") }
        if(ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
        if(mensaje.isNotBlank()) Text(mensaje)
        ruta?.let { r ->
            Text(resumenRuta(r), style=MaterialTheme.typography.titleMedium)
            MapaGasolineras(paradas.map { it.estacion }, null, Modifier.fillMaxWidth().height(280.dp), recorrido=r.puntos)
        }
        paradas.forEachIndexed { i,p -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(if(i==0) "Parada recomendada" else "Otra opción", color=MaterialTheme.colorScheme.primary)
            Text(p.estacion.nombre, style=MaterialTheme.typography.titleMedium)
            Text(String.format(Locale.US,"$%.2f/L · %d min adicionales",precioViaje(p.estacion,tipo),ceil(p.extra).toInt()))
            Text("Recorrido con parada: ${resumenRuta(p.ruta)}")
            BotonComoLlegar(p.estacion.latitud,p.estacion.longitud)
        } } }
    }
}
