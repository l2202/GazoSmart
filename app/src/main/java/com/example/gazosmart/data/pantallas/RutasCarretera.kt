package com.example.gazosmart.pantallas

import android.location.Location
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection
import java.util.Locale
import kotlin.math.*

data class PuntoRuta(val lat: Double, val lon: Double)
data class RutaCarretera(val km: Double, val minutos: Double, val puntos: List<PuntoRuta>)

object ServicioRutas {
    // Servidor de demostración: cambiar por una instancia propia para producción.
    private const val BASE = "https://router.project-osrm.org/route/v1/driving/"
    private val bloqueo = Mutex()
    private val cache = mutableMapOf<String, Pair<Long, RutaCarretera>>()
    suspend fun ruta(vararg puntos: PuntoRuta): RutaCarretera = bloqueo.withLock {
        val coordenadas = puntos.joinToString(";") { String.format(Locale.US, "%.5f,%.5f", it.lon, it.lat) }
        cache[coordenadas]?.let { if (System.currentTimeMillis() - it.first < 300000) return@withLock it.second }
        val ruta = withContext(Dispatchers.IO) {
            val conexion = URL(BASE + coordenadas + "?overview=full&geometries=geojson&steps=false").openConnection() as HttpURLConnection
            conexion.connectTimeout = 12000; conexion.readTimeout = 15000
            try {
                val json = JSONObject(conexion.inputStream.bufferedReader().use { it.readText() })
                require(json.optString("code") == "Ok") { "Ruta no disponible" }
                val r = json.getJSONArray("routes").getJSONObject(0)
                val coords = r.getJSONObject("geometry").getJSONArray("coordinates")
                RutaCarretera(r.getDouble("distance") / 1000, r.getDouble("duration") / 60,
                    (0 until coords.length()).map { val p = coords.getJSONArray(it); PuntoRuta(p.getDouble(1), p.getDouble(0)) })
            } finally { conexion.disconnect() }
        }
        if (cache.size >= 100) cache.clear()
        cache[coordenadas] = System.currentTimeMillis() to ruta
        delay(1100)
        ruta
    }
}
fun Location.puntoRuta() = PuntoRuta(latitude, longitude)
fun distanciaDirecta(a: PuntoRuta, b: PuntoRuta): Double {
    val resultado = FloatArray(1)
    Location.distanceBetween(a.lat, a.lon, b.lat, b.lon, resultado)
    return resultado[0] / 1000.0
}
fun resumenRuta(r: RutaCarretera) = String.format(Locale.US, "%.1f km por carretera · %d min · Auto", r.km, ceil(r.minutos).toInt())

@Composable
fun TiempoCarretera(ubicacion: Location?, lat: Double, lon: Double) {
    if (ubicacion == null) { Text("Activa tu ubicación para calcular el tiempo de llegada.", style = MaterialTheme.typography.bodySmall); return }
    var consultar by remember(lat, lon, ubicacion.latitude, ubicacion.longitude) { mutableStateOf(false) }
    var texto by remember(lat, lon, ubicacion.latitude, ubicacion.longitude) { mutableStateOf("") }
    var intento by remember { mutableIntStateOf(0) }
    LaunchedEffect(consultar, intento, lat, lon, ubicacion.latitude, ubicacion.longitude) {
        if (!consultar) return@LaunchedEffect
        texto = "Calculando ruta…"
        try { texto = resumenRuta(ServicioRutas.ruta(ubicacion.puntoRuta(), PuntoRuta(lat, lon))) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { texto = "No se pudo consultar la ruta." }
    }
    if (texto.isNotBlank()) Text(texto, color = MaterialTheme.colorScheme.primary)
    TextButton(onClick = { consultar = true; intento++ }) { Text(if (consultar) "Actualizar tiempo" else "Calcular tiempo de llegada") }
}
