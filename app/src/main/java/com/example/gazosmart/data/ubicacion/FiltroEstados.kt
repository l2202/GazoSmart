package com.example.gazosmart.ubicacion

import android.content.Context
import com.example.gazosmart.modelo.GasolineraApi
import java.io.DataInputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class FiltroEstados(private val contexto: Context) {

    // Los límites se conservan con todas sus coordenadas originales.
    private class Anillo(val x: DoubleArray, val y: DoubleArray) {
        val minX = x.minOrNull() ?: 0.0
        val maxX = x.maxOrNull() ?: 0.0
        val minY = y.minOrNull() ?: 0.0
        val maxY = y.maxOrNull() ?: 0.0
        // Agrupar aristas por latitud evita revisar todo el contorno cada vez.
        private val grupos by lazy {
            val listas = Array(64) { mutableListOf<Int>() }
            for (i in x.indices) {
                val j = if (i == 0) x.lastIndex else i - 1
                if (y[i] == y[j]) continue
                val inicio = grupo(minOf(y[i], y[j]))
                val fin = grupo(maxOf(y[i], y[j]))
                for (k in inicio..fin) listas[k].add(i)
            }
            Array(64) { listas[it].toIntArray() }
        }
        private fun grupo(lat: Double): Int =
            if (maxY == minY) 0 else (((lat - minY) / (maxY - minY)) * 63).toInt().coerceIn(0, 63)

        fun contiene(lon: Double, lat: Double): Boolean {
            if (lon !in minX..maxX || lat !in minY..maxY) return false
            var dentro = false
            for (i in grupos[grupo(lat)]) {
                val j = if (i == 0) x.lastIndex else i - 1
                if ((y[i] > lat) != (y[j] > lat) &&
                    lon < (x[j] - x[i]) * (lat - y[i]) / (y[j] - y[i]) + x[i]) {
                    dentro = !dentro
                }
            }
            return dentro
        }
    }

    private class Estado(val nombre: String, val poligonos: List<List<Anillo>>) {
        fun contiene(lon: Double, lat: Double): Boolean = poligonos.any { anillos ->
            anillos.isNotEmpty() && anillos[0].contiene(lon, lat) &&
                    anillos.drop(1).none { it.contiene(lon, lat) }
        }
    }

    private val estados by lazy {
        DataInputStream(contexto.assets.open("limites_estados.bin").buffered()).use { archivo ->
            List(archivo.readInt()) {
                val bytes = ByteArray(archivo.readInt())
                archivo.readFully(bytes)
                val nombre = String(bytes, Charsets.UTF_8)
                val poligonos = List(archivo.readInt()) {
                    List(archivo.readInt()) {
                        val n = archivo.readInt()
                        val x = DoubleArray(n)
                        val y = DoubleArray(n)
                        for (i in 0 until n) {
                            x[i] = archivo.readDouble()
                            y[i] = archivo.readDouble()
                        }
                        Anillo(x, y)
                    }
                }
                Estado(nombre, poligonos)
            }
        }
    }

    suspend fun asignarEstados(gasolineras: List<GasolineraApi>): List<GasolineraApi> {
        return gasolineras.map { gasolinera ->
            currentCoroutineContext().ensureActive()
            val estado = estados.firstOrNull { it.contiene(gasolinera.longitud, gasolinera.latitud) }
            gasolinera.copy(estado = estado?.nombre ?: "")
        }
    }

    fun obtenerPorEstado(gasolineras: List<GasolineraApi>, estadoSeleccionado: String): List<GasolineraApi> {
        val estado = estados.firstOrNull { it.nombre == estadoSeleccionado } ?: return emptyList()
        return gasolineras.filter {
            it.estado == estadoSeleccionado || (it.estado.isBlank() && estado.contiene(it.longitud, it.latitud))
        }.map { it.copy(estado = estadoSeleccionado) }.sortedBy { it.nombre }
    }
}
