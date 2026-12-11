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
    var rutas by remember { mutableStateOf<Map<Int, RutaCarretera>>(emptyMap()) }
    var destino by remember { mutableStateOf<Gasolinera?>(null) }
    val corrutina = rememberCoroutineScope()
    fun responder(t: String) { respuesta = t; voz.hablar(t) }
    fun procesar(texto: String) {
        if (ocupado || texto.isBlank()) return
        consulta = texto; resultados = emptyList(); rutas = emptyMap(); destino = null
        val q = normalizarVoz(texto)
        if (q.contains("report")) { responder("Abriendo reportes de saturación."); navegar("Saturación"); return }
        if (q.contains("viaje")) { navegar("Viajes"); return }
        if (q.contains("comparador")) { navegar("Comparador"); return }
        if (q.contains("calculadora")) { navegar("Calculadora"); return }
        if (q.contains("evaluar") || q.contains("calificar una")) { navegar("Servicio"); return }
        val palabras = mapOf("un" to 1, "uno" to 1, "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5, "seis" to 6, "siete" to 7, "ocho" to 8, "nueve" to 9, "diez" to 10, "quince" to 15, "veinte" to 20, "treinta" to 30, "cincuenta" to 50, "cien" to 100)
        val radio = Regex("(\\d+(?:[.,]\\d+)?)\\s*(?:km|kilometro)").find(q)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
            ?: Regex("(?:" + palabras.keys.joinToString("|") + ")\\s+(?:km|kilometros?)").find(q)?.value?.substringBefore(" ")?.let { palabras[it]?.toDouble() }
        if (radio != null && (!radio.isFinite() || radio <= 0)) { responder("La distancia debe ser mayor que cero."); return }
        val presupuesto = Regex("(\\d+(?:[.,]\\d+)?)\\s*pesos").find(q)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
        val tipo = when { q.contains("premium") -> "Premium"; q.contains("diesel") -> "Diésel"; else -> "Regular" }
        val cerca = q.contains("cercana") || q.contains("cercano") || q.contains("minuto")
        val ruta = q.contains("llevame") || q.contains("como llegar")
        val mejor = q.contains("calificad") || q.contains("estrellas")
        val barata = q.contains("barat") || q.contains("econom") || q.contains("conviene") || presupuesto != null
        if (!cerca && !ruta && !mejor && !barata && radio == null && !q.contains("gasolin")) { responder("No entendí la consulta."); return }
        // El asistente no depende del filtro general de estado.
        val estadoPreferido = normalizarVoz(filtros.estadoActual())
        val municipios = (todas.map { it.municipio } + filtros.municipios)
            .filter { it.isNotBlank() && normalizarVoz(it) != "todos" }
            .distinctBy { normalizarVoz(it) }
            .sortedByDescending { it.length }
        val municipioPedido = municipios.firstOrNull { nombre ->
            val n = Regex.escape(normalizarVoz(nombre.trim()))
            Regex("\\b$n\\b").containsMatchIn(q)
        }
        // Si se escribió un lugar que no está identificado, no devolver todo el estado.
        val lugarEscrito = Regex("\\b(?:en|de)\\s+([a-z][a-z ]+)$").find(q)?.groupValues?.get(1)?.trim()
        val lugarTrasPrecio = Regex("\\b(?:barata|barato|economica|economico)\\s+([a-z][a-z ]+)$").find(q)?.groupValues?.get(1)?.trim()
        val posibleLugar = lugarEscrito ?: lugarTrasPrecio
        if (municipioPedido == null && radio == null && posibleLugar != null &&
            posibleLugar !in listOf("mi ubicacion", "mi zona", "mi localidad", "aqui", "regular", "premium", "diesel", "cerca de mi", "mi", "gasolina", "combustible", "cinco estrellas", "servicio", "precio", "la zona", "mi posicion")) {
            responder("No pude identificar el municipio $posibleLugar en el catálogo. Verifica el nombre o busca cerca de tu ubicación.")
            return
        }
        val origen = ubicacion?.puntoRuta()
        val usarRadio = municipioPedido == null || radio != null
        val limite = radio ?: filtros.radio.takeIf { it.isFinite() && it > 0 } ?: 5.0
        if ((usarRadio || cerca || ruta) && origen == null) {
            responder("Activa tu ubicación y permite el acceso al GPS para buscar gasolineras cercanas.")
            return
        }
        val delMunicipio = if (municipioPedido != null) todas.filter {
            normalizarVoz(it.municipio.trim()) == normalizarVoz(municipioPedido.trim())
        } else todas
        // Si el municipio existe en varios estados, priorizar el estado seleccionado.
        val coincidenciasEstado = delMunicipio.filter { normalizarVoz(it.estado.orEmpty()) == estadoPreferido }
        val base = if (municipioPedido != null && coincidenciasEstado.isNotEmpty()) coincidenciasEstado else delMunicipio
        val candidatas = base.filter { e ->
            e.activa && (!usarRadio || (e.latitud != null && e.longitud != null &&
                    distanciaDirecta(origen!!, PuntoRuta(e.latitud, e.longitud)) <= limite))
        }
        val ordenadas = when {
            mejor -> candidatas.filter { e -> evaluaciones.any { it.gasolineraId == e.id } }.sortedByDescending { e -> evaluaciones.filter { it.gasolineraId == e.id }.map { it.promedio }.average() }
            (cerca || radio != null || ruta || !barata) && !barata -> candidatas.filter { it.latitud != null && it.longitud != null }.sortedBy { e ->
                if (origen != null) distanciaDirecta(origen, PuntoRuta(e.latitud!!, e.longitud!!)) else 0.0
            }
            else -> candidatas.filter { (it.precio(tipo) ?: 0.0) > 0 }.sortedBy { it.precio(tipo) }
        }
        if (ordenadas.isEmpty()) { responder(if (municipioPedido != null) "No encontré gasolineras con datos suficientes en $municipioPedido" + (if (usarRadio) " dentro de $limite km de tu ubicación." else ".") else "No encontré gasolineras dentro de $limite km de tu ubicación. Puedes indicar un radio mayor."); return }
        ocupado = true
        corrutina.launch {
            try {
                val verificadas = mutableListOf<Pair<Gasolinera, RutaCarretera>>()
                // Verificar un conjunto pequeño para no saturar el servidor de rutas.
                if (origen != null && (cerca || ruta)) {
                    for (e in ordenadas.take(5)) {
                        if (e.latitud == null || e.longitud == null) continue
                        val r = try { ServicioRutas.ruta(origen, PuntoRuta(e.latitud, e.longitud)) }
                        catch (ex: CancellationException) { throw ex } catch (ex: Exception) { continue }
                        if (radio == null || r.km <= radio) verificadas.add(e to r)
                    }

                }
                val final = if (verificadas.isNotEmpty()) (if (cerca && !barata) verificadas.sortedBy { it.second.km } else verificadas).map { it.first } else ordenadas
                rutas = verificadas.associate { it.first.id to it.second }
                resultados = final.take(5)
                val e = final.first()
                val p = e.precio(tipo)
                val r = verificadas.firstOrNull { it.first.id == e.id }?.second
                var info = if (municipioPedido != null) "Resultados en $municipioPedido. ${e.nombre}. " else "Resultados dentro de $limite km de tu ubicación (en línea recta). ${e.nombre}. "
                if (p != null) info += "$tipo: ${String.format(Locale.US, "%.2f", p)} pesos por litro. "
                if (presupuesto != null && p != null && p > 0) info += "Con $presupuesto pesos puedes cargar ${String.format(Locale.US, "%.2f", presupuesto / p)} litros. "
                if (mejor) info += "Calificación promedio: ${String.format(Locale.US, "%.1f", evaluaciones.filter { it.gasolineraId == e.id }.map { it.promedio }.average())} de 5. "
                if (r != null) info += resumenRuta(r) + ". "
                else if (origen != null && e.latitud != null && e.longitud != null) info += String.format(Locale.US, "A %.1f km en línea recta. ", distanciaDirecta(origen, PuntoRuta(e.latitud, e.longitud)))
                if (ruta) { destino = e }
                responder(info)
            } finally { ocupado = false }
        }
    }
    val escuchar = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
        if (resultado.resultCode == Activity.RESULT_OK) resultado.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { procesar(it) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Asistente GazoSmart", style = MaterialTheme.typography.headlineSmall)
        Text(if (ubicacion != null) "Cerca de ti · Radio habitual: ${filtros.radio} km" else "Ubicación no disponible · Puedes consultar un municipio")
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
            Text(listOf(e.municipio, e.estado.orEmpty()).filter { it.isNotBlank() }.joinToString(", "), style = MaterialTheme.typography.bodySmall)
            Text("Regular: ${e.regular ?: "Sin precio"} · Premium: ${e.premium ?: "Sin precio"} · Diésel: ${e.diesel ?: "Sin precio"}")
            if (e.latitud != null && e.longitud != null) {
                if (ubicacion != null) Text(String.format(Locale.US, "%.1f km en línea recta", distanciaDirecta(ubicacion.puntoRuta(), PuntoRuta(e.latitud, e.longitud))))
                rutas[e.id]?.let { Text(resumenRuta(it)) }
                TiempoCarretera(ubicacion, e.latitud, e.longitud); BotonComoLlegar(e.latitud, e.longitud) }
        } } }
    }
}
