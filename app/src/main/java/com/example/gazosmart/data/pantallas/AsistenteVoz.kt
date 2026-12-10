package com.example.gazosmart.pantallas

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale
import java.text.Normalizer
import android.location.Location
import com.example.gazosmart.model.Gasolinera
import com.example.gazosmart.model.Evaluacion
import com.example.gazosmart.precio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class VozGazo(contexto: android.content.Context) {
    private var lista = false
    private var motor: TextToSpeech? = null
    init { motor = TextToSpeech(contexto.applicationContext) { estado ->
        if (estado == TextToSpeech.SUCCESS) {
            lista = (motor?.setLanguage(Locale("es", "MX")) ?: -1) >= 0
        }
    } }
    fun hablar(texto: String) { if (lista) motor?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "gazo") }
    fun cerrar() { motor?.stop(); motor?.shutdown(); motor = null; lista = false }
}
fun normalizarVoz(texto: String) = Normalizer.normalize(texto.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

@Composable
fun AsistenteVoz(todas: List<Gasolinera>, zona: List<Gasolinera>, evaluaciones: List<Evaluacion>, ubicacion: Location?, filtros: FiltrosZona,
                 voz: VozGazo, navegar: (String) -> Unit) {
    var consulta by remember { mutableStateOf("") }
    var respuesta by remember { mutableStateOf("¿En qué puedo ayudarte?") }
    var resultados by remember { mutableStateOf<List<Gasolinera>>(emptyList()) }
    var ocupado by remember { mutableStateOf(false) }
    var destino by remember { mutableStateOf<Gasolinera?>(null) }
    val corrutina = rememberCoroutineScope()
    fun responder(t: String) { respuesta = t; voz.hablar(t) }
    fun procesar(texto: String) {
        if (ocupado || texto.isBlank()) return
        consulta = texto; resultados = emptyList(); destino = null
        val q = normalizarVoz(texto)
        if (q.contains("report")) { responder("Abriendo reportes de saturación."); navegar("Saturación"); return }
        if (q.contains("viaje")) { navegar("Viajes"); return }
        if (q.contains("comparador")) { navegar("Comparador"); return }
        if (q.contains("calculadora")) { navegar("Calculadora"); return }
        if (q.contains("evaluar") || q.contains("calificar una")) { navegar("Servicio"); return }
        val radio = Regex("(\\d+(?:[.,]\\d+)?)\\s*(?:km|kilometro)").find(q)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
        val presupuesto = Regex("(\\d+(?:[.,]\\d+)?)\\s*pesos").find(q)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
        val tipo = when { q.contains("premium") -> "Premium"; q.contains("diesel") -> "Diésel"; else -> "Regular" }
        val cerca = q.contains("cercana") || q.contains("cercano") || q.contains("minuto")
        val ruta = q.contains("llevame") || q.contains("como llegar")
        val mejor = q.contains("calificad") || q.contains("estrellas")
        val barata = q.contains("barat") || q.contains("econom") || q.contains("conviene") || presupuesto != null
        if (!cerca && !ruta && !mejor && !barata && radio == null) { responder("Prueba preguntar por precio, distancia, calificaciones, presupuesto, viajes o reportes."); return }
        if ((radio != null || cerca || ruta) && ubicacion == null) { responder("Necesito tu ubicación para calcular distancias. También puedes buscar precios y calificaciones por estado y municipio."); return }
        val origen = ubicacion?.puntoRuta()
        val usarRadio = origen != null && (radio != null || filtros.usaRadio(ubicacion) || cerca || ruta)
        val limite = radio ?: filtros.radio
        val candidatas = (if (usarRadio) todas else zona).filter { e ->
            e.activa && (!usarRadio || (e.latitud != null && e.longitud != null && distanciaDirecta(origen!!, PuntoRuta(e.latitud!!, e.longitud!!)) <= limite))
        }
        val ordenadas = when {
            mejor -> candidatas.filter { e -> evaluaciones.any { it.gasolineraId == e.id } }.sortedByDescending { e -> evaluaciones.filter { it.gasolineraId == e.id }.map { it.promedio }.average() }
            cerca && !barata -> candidatas.filter { it.latitud != null && it.longitud != null }.sortedBy { distanciaDirecta(origen!!, PuntoRuta(it.latitud!!, it.longitud!!)) }
            else -> candidatas.filter { (it.precio(tipo) ?: 0.0) > 0 }.sortedBy { it.precio(tipo) }
        }
        if (ordenadas.isEmpty()) { responder("No encontré estaciones con datos suficientes en esa zona."); return }
        ocupado = true
        corrutina.launch {
            try {
                val verificadas = mutableListOf<Pair<Gasolinera, RutaCarretera>>()
                // Verificar un conjunto pequeño para no saturar el servidor de rutas.
                if (origen != null && (radio != null || cerca || ruta)) {
                    for (e in ordenadas.take(5)) {
                        if (e.latitud == null || e.longitud == null) continue
                        val r = try { ServicioRutas.ruta(origen, PuntoRuta(e.latitud, e.longitud)) }
                        catch (ex: CancellationException) { throw ex } catch (ex: Exception) { continue }
                        if (radio == null || r.km <= radio) verificadas.add(e to r)
                    }
                    if (verificadas.isEmpty()) { responder("No encontré una ruta válida entre las cinco primeras opciones consultadas."); return@launch }
                }
                val final = if (verificadas.isNotEmpty()) (if (cerca && !barata) verificadas.sortedBy { it.second.km } else verificadas).map { it.first } else ordenadas
                resultados = final.take(5)
                val e = final.first()
                val p = e.precio(tipo)
                val r = verificadas.firstOrNull { it.first.id == e.id }?.second
                var info = "${e.nombre}. "
                if (p != null) info += "$tipo: ${String.format(Locale.US, "%.2f", p)} pesos por litro. "
                if (presupuesto != null && p != null && p > 0) info += "Con $presupuesto pesos puedes cargar ${String.format(Locale.US, "%.2f", presupuesto / p)} litros. "
                if (mejor) info += "Calificación promedio: ${String.format(Locale.US, "%.1f", evaluaciones.filter { it.gasolineraId == e.id }.map { it.promedio }.average())} de 5. "
                if (r != null) info += resumenRuta(r) + ". Se revisaron hasta cinco opciones. "
                if (ruta) { destino = e; info += "Pulsa Cómo llegar para iniciar la navegación." }
                responder(info)
            } finally { ocupado = false }
        }
    }
    val escuchar = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
        if (resultado.resultCode == Activity.RESULT_OK) resultado.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { procesar(it) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Asistente GazoSmart", style = MaterialTheme.typography.headlineSmall)
        Text(filtros.resumen(ubicacion))
        OutlinedTextField(consulta, { consulta = it }, label = { Text("Escribe o usa tu voz") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { try { escuchar.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX") }) } catch (e: Exception) { responder("Reconocimiento de voz no disponible. Escribe tu consulta.") } }, enabled = !ocupado, modifier = Modifier.weight(1f)) { Text("Hablar") }
            OutlinedButton(onClick = { procesar(consulta) }, enabled = !ocupado, modifier = Modifier.weight(1f)) { Text("Enviar") }
        }
        if (ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
        Card(Modifier.fillMaxWidth()) { Text(respuesta, Modifier.padding(16.dp)) }
        destino?.let { if (it.latitud != null && it.longitud != null) BotonComoLlegar(it.latitud, it.longitud) }
        resultados.forEach { e -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
            Text(e.nombre, style = MaterialTheme.typography.titleMedium)
            Text("Regular: ${e.regular ?: "Sin precio"} · Premium: ${e.premium ?: "Sin precio"} · Diésel: ${e.diesel ?: "Sin precio"}")
            if (e.latitud != null && e.longitud != null) { TiempoCarretera(ubicacion, e.latitud, e.longitud); BotonComoLlegar(e.latitud, e.longitud) }
        } } }
        Text("Ejemplos", style = MaterialTheme.typography.titleMedium)
        listOf("Busca la gasolinera más barata a menos de 10 kilómetros", "¿A cuántos minutos está la gasolinera más cercana?", "Tengo 500 pesos, ¿dónde me conviene cargar gasolina?", "Muéstrame las gasolineras mejor calificadas", "Quiero reportar una gasolinera", "Llévame a la gasolinera más económica").forEach { ejemplo -> TextButton(onClick = { procesar(ejemplo) }, enabled = !ocupado) { Text(ejemplo) } }
    }
}
