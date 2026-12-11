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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import com.example.gazosmart.modelo.GasolineraApi
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.math.*

private data class Parada(val estacion: GasolineraApi, val distancia: Double, val avance: Double)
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
private fun CampoLugar(titulo: String, texto: String, punto: PuntoRuta?, activo: Boolean,
                       cambiar: (String) -> Unit, seleccionar: (String, PuntoRuta) -> Unit) {
    val contexto = LocalContext.current
    var opciones by remember { mutableStateOf<List<Pair<String,PuntoRuta>>>(emptyList()) }
    var buscando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf("") }
    LaunchedEffect(texto, punto, activo) {
        opciones = emptyList(); aviso = ""; buscando = false
        if (!activo || punto != null || texto.trim().length < 3) return@LaunchedEffect
        delay(500)
        buscando = true
        try {
            opciones = buscarLugar(Geocoder(contexto, Locale("es", "MX")), texto.trim()).distinctBy { it.first }
            if (opciones.isEmpty()) aviso = "Sin resultados. Escribe también el estado."
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { aviso = "No se pudieron buscar lugares. Revisa tu conexión." }
        finally { buscando = false }
    }
    OutlinedTextField(value=texto, onValueChange=cambiar, label={ Text(titulo) },
        placeholder={ Text("Ciudad o dirección, estado") }, singleLine=true, enabled=activo,
        modifier=Modifier.fillMaxWidth(), shape=RoundedCornerShape(14.dp),
        supportingText={ Text(if (punto != null) "Lugar seleccionado" else "Escribe al menos 3 letras y selecciona una opción") })
    if (buscando) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (aviso.isNotBlank()) Text(aviso, style=MaterialTheme.typography.bodySmall)
    if (opciones.isNotEmpty()) ElevatedCard(Modifier.fillMaxWidth()) {
        opciones.forEach { (nombre, coordenada) ->
            TextButton(onClick={ opciones=emptyList(); seleccionar(nombre,coordenada) }, modifier=Modifier.fillMaxWidth()) { Text(nombre) }
        }
    }
}

@Composable
fun Viajes(estaciones: List<GasolineraApi>, ubicacion: Location?) {
    val corrutina = rememberCoroutineScope()
    var origenTexto by remember { mutableStateOf("") }
    var destinoTexto by remember { mutableStateOf("") }
    var origen by remember { mutableStateOf<PuntoRuta?>(null) }
    var destino by remember { mutableStateOf<PuntoRuta?>(null) }
    var usarUbicacion by remember(ubicacion != null) { mutableStateOf(ubicacion != null) }
    var tipo by remember { mutableStateOf("Regular") }
    var rendimiento by remember { mutableStateOf("12") }
    var precioManual by remember { mutableStateOf("") }
    var ruta by remember { mutableStateOf<RutaCarretera?>(null) }
    var aproximada by remember { mutableStateOf(false) }
    var paradas by remember { mutableStateOf<List<Parada>>(emptyList()) }
    var ocupado by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("") }
    val verde = Color(0xFF176B45)
    val origenActual = if (usarUbicacion) ubicacion?.puntoRuta() else origen
    fun limpiar() { ruta=null; paradas=emptyList(); mensaje=""; aproximada=false }
    val kmLitro = rendimiento.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
    val precio = precioManual.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=24.dp), verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=verde, contentColor=Color.White), shape=RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text("Planea tu viaje", style=MaterialTheme.typography.headlineSmall)
                Text("Consulta la distancia, calcula tu combustible y encuentra estaciones cercanas al recorrido.")
            }
        }
        ElevatedCard(Modifier.fillMaxWidth(), shape=RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text("1. Tu recorrido", style=MaterialTheme.typography.titleLarge)
                Row { Checkbox(checked=usarUbicacion, onCheckedChange={ usarUbicacion=it; limpiar() }, enabled=ubicacion!=null && !ocupado); Text("Salir desde mi ubicación", Modifier.padding(top=12.dp)) }
                if (!usarUbicacion) CampoLugar("Origen", origenTexto, origen, !ocupado,
                    { origenTexto=it; origen=null; limpiar() }, { nombre,punto -> origenTexto=nombre; origen=punto; limpiar() })
                CampoLugar("Destino", destinoTexto, destino, !ocupado,
                    { destinoTexto=it; destino=null; limpiar() }, { nombre,punto -> destinoTexto=nombre; destino=punto; limpiar() })
            }
        }
        ElevatedCard(Modifier.fillMaxWidth(), shape=RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text("2. Combustible", style=MaterialTheme.typography.titleLarge)
                if (!ocupado) MenuExplorar("Tipo de combustible", tipo, listOf("Regular","Premium","Diésel")) { tipo=it }
                OutlinedTextField(rendimiento, { rendimiento=it }, label={ Text("Rendimiento (km/L)") },
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal), singleLine=true, enabled=!ocupado,
                    isError=kmLitro==null, modifier=Modifier.fillMaxWidth(), supportingText={ Text("Ejemplo: 12 km por cada litro. Ajusta al rendimiento de tu auto.") })
                OutlinedTextField(precioManual, { precioManual=it }, label={ Text("Precio por litro (opcional)") },
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal), singleLine=true, enabled=!ocupado,
                    isError=precioManual.isNotBlank() && precio==null, modifier=Modifier.fillMaxWidth(),
                    supportingText={ Text("Si lo dejas vacío se usará el promedio de precios disponibles del trayecto.") })
            }
        }
        Button(onClick={
            val a=origenActual ?: return@Button
            val b=destino ?: return@Button
            limpiar(); ocupado=true; mensaje="Calculando distancia y buscando gasolineras…"
            corrutina.launch {
                try {
                    val directa=distanciaDirecta(a,b)
                    if (directa < 0.01) { mensaje="Selecciona lugares diferentes."; return@launch }
                    val carretera = try { ServicioRutas.ruta(a,b) }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { null }
                    aproximada=carretera==null
                    val base=carretera ?: RutaCarretera(directa,0.0,listOf(a,b))
                    val resultado=withContext(Dispatchers.Default) {
                        val puntos=base.puntos.ifEmpty { listOf(a,b) }
                        val segmentos=puntos.zipWithNext()
                        val acumulado=DoubleArray(puntos.size)
                        for (i in 1 until puntos.size) acumulado[i]=acumulado[i-1]+distanciaDirecta(puntos[i-1],puntos[i])
                        val margen=if(carretera==null) 5.0 else 2.0
                        val grados=margen/90.0
                        val minLat=puntos.minOf { it.lat }-grados; val maxLat=puntos.maxOf { it.lat }+grados
                        val minLon=puntos.minOf { it.lon }-grados; val maxLon=puntos.maxOf { it.lon }+grados
                        estaciones.asSequence().filter { it.latitud in minLat..maxLat && it.longitud in minLon..maxLon }
                            .distinctBy { it.id }.mapNotNull { e ->
                                val p=PuntoRuta(e.latitud,e.longitud)
                                var menor=Double.MAX_VALUE; var avance=0.0
                                segmentos.forEachIndexed { i,(x,y) ->
                                    val d=distanciaSegmento(p,x,y)
                                    if(d<menor) {
                                        menor=d
                                        val escala=cos(Math.toRadians(p.lat))*111.32
                                        val dx=(y.lon-x.lon)*escala; val dy=(y.lat-x.lat)*111.32
                                        val largo=dx*dx+dy*dy
                                        val t=if(largo==0.0) 0.0 else (((p.lon-x.lon)*escala*dx+(p.lat-x.lat)*111.32*dy)/largo).coerceIn(0.0,1.0)
                                        avance=acumulado[i]+t*(acumulado[i+1]-acumulado[i])
                                    }
                                }
                                if(menor<=margen) Parada(e,menor,avance) else null
                            }.sortedBy { it.avance }.toList()
                    }
                    ruta=base; paradas=resultado; mensaje=""
                } catch(e: CancellationException) { throw e }
                catch(e: Exception) { mensaje="No fue posible calcular el recorrido. Intenta nuevamente." }
                finally { ocupado=false }
            }
        }, enabled=!ocupado && origenActual!=null && destino!=null && kmLitro!=null && (precioManual.isBlank() || precio!=null),
            modifier=Modifier.fillMaxWidth().height(52.dp), colors=ButtonDefaults.buttonColors(containerColor=verde), shape=RoundedCornerShape(14.dp)) { Text("Calcular viaje") }
        if(ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
        if(mensaje.isNotBlank()) Text(mensaje)
        ruta?.let { r ->
            val litros=kmLitro?.let { r.km/it }
            val precios=paradas.mapNotNull { precioViaje(it.estacion,tipo)?.takeIf { p -> p.isFinite() && p>0 } }
            val precioEstimado=precio ?: precios.takeIf { it.isNotEmpty() }?.average()
            Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=Color(0xFFE4F4EA), contentColor=Color(0xFF173D29)), shape=RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("Resumen del viaje", style=MaterialTheme.typography.titleLarge)
                    Text(String.format(Locale.US,"%.1f km",r.km), style=MaterialTheme.typography.headlineMedium)
                    Text(if(aproximada) "Distancia en línea recta (mínimo aproximado)" else "Distancia por carretera")
                    if(!aproximada) Text("Tiempo aproximado: ${ceil(r.minutos).toInt()} min")
                    if(litros!=null) Text(String.format(Locale.US,"Combustible necesario: %.1f L",litros), style=MaterialTheme.typography.titleMedium)
                    if(litros!=null && precioEstimado!=null) Text(String.format(Locale.US,"Costo estimado: $%.2f MXN",litros*precioEstimado))
                    else Text("Ingresa un precio por litro para estimar el costo.")
                    if(aproximada) Text("La ruta por carretera no está disponible. El consumo mostrado es un mínimo orientativo; las estaciones están cerca de la línea directa, no de una carretera confirmada.", style=MaterialTheme.typography.bodySmall)
                    Text("Estimación del combustible total para el trayecto de ida; no descuenta lo que ya tienes en el tanque.", style=MaterialTheme.typography.bodySmall)
                }
            }
            Text(if(aproximada) "Estaciones cercanas a la línea directa" else "Gasolineras durante el trayecto", style=MaterialTheme.typography.titleLarge)
            Text("${paradas.size} estaciones · ${if(aproximada) "Hasta 5 km de la línea directa" else "Hasta 2 km de la ruta"}")
            MapaGasolineras(paradas.map { it.estacion }, null, Modifier.fillMaxWidth().height(300.dp), recorrido=if(aproximada) emptyList() else r.puntos)
            if(paradas.isEmpty()) Text("No hay estaciones disponibles en los datos cargados para este recorrido.")
            paradas.forEach { p -> ElevatedCard(Modifier.fillMaxWidth(), shape=RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text(p.estacion.nombre, style=MaterialTheme.typography.titleMedium)
                    Text(listOf(p.estacion.municipio,p.estacion.estado).filter { it.isNotBlank() }.joinToString(", "))
                    Text(String.format(Locale.US,"Aprox. km %.1f del recorrido",p.avance))
                    val costo=precioViaje(p.estacion,tipo)
                    Text(if(costo!=null && costo>0) String.format(Locale.US,"%s · $%.2f/L",tipo,costo) else "Precio no disponible")
                    BotonComoLlegar(p.estacion.latitud,p.estacion.longitud)
                }
            } }
        }
    }
}
