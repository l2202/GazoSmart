package com.example.gazosmart.ubicacion

import com.example.gazosmart.modelo.GasolineraApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class FiltroMunicipios {
    // Claves oficiales del INEGI (no son el orden alfabético del menú).
    private val claves = listOf(
        "Aguascalientes", "Baja California", "Baja California Sur", "Campeche",
        "Coahuila", "Colima", "Chiapas", "Chihuahua", "Ciudad de México", "Durango",
        "Guanajuato", "Guerrero", "Hidalgo", "Jalisco", "Estado de México", "Michoacán",
        "Morelos", "Nayarit", "Nuevo León", "Oaxaca", "Puebla", "Querétaro",
        "Quintana Roo", "San Luis Potosí", "Sinaloa", "Sonora", "Tabasco", "Tamaulipas",
        "Tlaxcala", "Veracruz", "Yucatán", "Zacatecas"
    )

    private class Anillo(val x: DoubleArray, val y: DoubleArray) {
        val minX = x.minOrNull() ?: 0.0
        val maxX = x.maxOrNull() ?: 0.0
        val minY = y.minOrNull() ?: 0.0
        val maxY = y.maxOrNull() ?: 0.0
        fun contiene(lon: Double, lat: Double): Boolean {
            if (lon !in minX..maxX || lat !in minY..maxY) return false
            var dentro = false
            var j = x.lastIndex
            for (i in x.indices) {
                if ((y[i] > lat) != (y[j] > lat) &&
                    lon < (x[j] - x[i]) * (lat - y[i]) / (y[j] - y[i]) + x[i]) {
                    dentro = !dentro
                }
                j = i
            }
            return dentro
        }
    }
    private class Municipio(val nombre: String, val poligonos: List<List<Anillo>>) {
        fun contiene(lon: Double, lat: Double): Boolean = poligonos.any { anillos ->
            anillos.isNotEmpty() && anillos.first().contiene(lon, lat) &&
                    anillos.drop(1).none { it.contiene(lon, lat) }
        }
    }
    data class Resultado(val nombres: List<String>, val gasolineras: List<GasolineraApi>)

    suspend fun clasificar(estado: String, gasolineras: List<GasolineraApi>): Resultado = withContext(Dispatchers.IO) {
        val indice = claves.indexOf(estado)
        require(indice >= 0) { "Estado no reconocido" }
        val clave = (indice + 1).toString().padStart(2, '0')
        val conexion = URL("https://gaia.inegi.org.mx/wscatgeo/v2/geo/mgem/$clave")
            .openConnection() as HttpURLConnection
        conexion.connectTimeout = 30000
        conexion.readTimeout = 90000
        val contenido = try {
            require(conexion.responseCode == 200) { "INEGI no respondió correctamente" }
            conexion.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally { conexion.disconnect() }
        val features = JSONObject(contenido).getJSONArray("features")
        val municipios = mutableListOf<Municipio>()
        for (i in 0 until features.length()) {
            currentCoroutineContext().ensureActive()
            val feature = features.getJSONObject(i)
            val propiedades = feature.getJSONObject("properties")
            val nombre = propiedades.optString("nomgeo").ifBlank { propiedades.optString("nom_agem") }
            if (nombre.isBlank()) continue
            val geometria = feature.optJSONObject("geometry") ?: continue
            val coordenadas = geometria.getJSONArray("coordinates")
            val poligonos = when (geometria.getString("type")) {
                "Polygon" -> listOf(leerPoligono(coordenadas))
                "MultiPolygon" -> List(coordenadas.length()) { leerPoligono(coordenadas.getJSONArray(it)) }
                else -> emptyList()
            }
            if (poligonos.isNotEmpty()) municipios.add(Municipio(nombre, poligonos))
        }
        require(municipios.isNotEmpty()) { "No se encontraron límites municipales" }
        val clasificadas = gasolineras.filter { it.estado == estado }.map { g ->
            currentCoroutineContext().ensureActive()
            val municipio = municipios.firstOrNull { it.contiene(g.longitud, g.latitud) }
            g.copy(municipio = municipio?.nombre ?: g.municipio)
        }
        Resultado(municipios.map { it.nombre }.distinct().sorted(), clasificadas)
    }

    private fun leerPoligono(coordenadas: JSONArray): List<Anillo> = List(coordenadas.length()) { i ->
        val puntos = coordenadas.getJSONArray(i)
        val x = DoubleArray(puntos.length())
        val y = DoubleArray(puntos.length())
        for (j in 0 until puntos.length()) {
            val punto = puntos.getJSONArray(j)
            x[j] = punto.getDouble(0)
            y[j] = punto.getDouble(1)
            require(x[j] in -180.0..180.0 && y[j] in -90.0..90.0) { "Coordenadas no geográficas" }
        }
        Anillo(x, y)
    }
}
