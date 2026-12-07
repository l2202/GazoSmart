package com.example.gazosmart.ubicacion

import android.content.Context
import com.example.gazosmart.modelo.GasolineraApi
import org.json.JSONArray
import org.json.JSONObject

class FiltroEstados(private val contexto: Context) {

    private val estados by lazy {

        val contenido = contexto.assets
            .open("estados_mexico.geojson")
            .bufferedReader()
            .use { it.readText() }

        JSONObject(contenido).getJSONArray("features")
    }

    // BUSCAR GASOLINERAS DE UN ESTADO

    fun obtenerPorEstado(
        gasolineras: List<GasolineraApi>,
        estadoSeleccionado: String
    ): List<GasolineraApi> {

        val resultados = mutableListOf<GasolineraApi>()

        for (i in 0 until estados.length()) {

            val estado = estados.getJSONObject(i)

            val propiedades = estado
                .getJSONObject("properties")

            val nombre = propiedades
                .getString("nom_agee")

            if (
                normalizarNombre(nombre) ==
                normalizarNombre(estadoSeleccionado)
            ) {

                val geometria = estado
                    .getJSONObject("geometry")

                val tipo = geometria.getString("type")

                val coordenadas = geometria
                    .getJSONArray("coordinates")

                for (gasolinera in gasolineras) {

                    val pertenece = cuandoPertenece(
                        gasolinera.longitud,
                        gasolinera.latitud,
                        tipo,
                        coordenadas
                    )

                    if (pertenece) {

                        resultados.add(
                            gasolinera.copy(
                                estado = estadoSeleccionado
                            )
                        )
                    }
                }

                break
            }
        }

        return resultados.sortedBy { it.nombre }
    }


    // NORMALIZAR NOMBRES DE ESTADOS

    private fun normalizarNombre(nombre: String): String {

        return when (nombre) {

            "México" -> "Estado de México"

            "Michoacán de Ocampo" -> "Michoacán"

            "Veracruz de Ignacio de la Llave" -> "Veracruz"

            "Coahuila de Zaragoza" -> "Coahuila"

            "Querétaro de Arteaga" -> "Querétaro"

            "Distrito Federal" -> "Ciudad de México"

            else -> nombre
        }.trim().lowercase()
    }


    // COMPROBAR TIPO DE GEOMETRIA

    private fun cuandoPertenece(
        longitud: Double,
        latitud: Double,
        tipo: String,
        coordenadas: JSONArray
    ): Boolean {

        if (tipo == "Polygon") {

            return dentroPoligono(
                longitud,
                latitud,
                coordenadas
            )
        }

        if (tipo == "MultiPolygon") {

            for (i in 0 until coordenadas.length()) {

                val poligono = coordenadas.getJSONArray(i)

                if (
                    dentroPoligono(
                        longitud,
                        latitud,
                        poligono
                    )
                ) {

                    return true
                }
            }
        }

        return false
    }


    // COMPROBAR POLIGONO COMPLETO

    private fun dentroPoligono(
        longitud: Double,
        latitud: Double,
        poligono: JSONArray
    ): Boolean {

        if (poligono.length() == 0) {
            return false
        }

        val exterior = poligono.getJSONArray(0)

        if (!dentroLimite(longitud, latitud, exterior)) {

            return false
        }

        // Revisar posibles huecos del poligono

        for (i in 1 until poligono.length()) {

            val interior = poligono.getJSONArray(i)

            if (dentroLimite(longitud, latitud, interior)) {

                return false
            }
        }

        return true
    }


    // COMPROBAR SI UN PUNTO ESTA DENTRO DEL LIMITE

    private fun dentroLimite(
        longitud: Double,
        latitud: Double,
        puntos: JSONArray
    ): Boolean {

        if (puntos.length() < 3) {
            return false
        }

        var dentro = false

        var j = puntos.length() - 1

        for (i in 0 until puntos.length()) {

            val puntoActual = puntos.getJSONArray(i)

            val puntoAnterior = puntos.getJSONArray(j)

            val xi = puntoActual.getDouble(0)
            val yi = puntoActual.getDouble(1)

            val xj = puntoAnterior.getDouble(0)
            val yj = puntoAnterior.getDouble(1)

            if (
                (yi > latitud) != (yj > latitud) &&
                longitud < (xj - xi) *
                (latitud - yi) / (yj - yi) + xi
            ) {

                dentro = !dentro
            }

            j = i
        }

        return dentro
    }
}