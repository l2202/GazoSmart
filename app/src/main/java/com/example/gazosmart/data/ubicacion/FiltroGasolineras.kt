package com.example.gazosmart.ubicacion

import android.location.Location
import com.example.gazosmart.modelo.GasolineraApi

class FiltroGasolineras {

    // Calcular distancia entre dos ubicaciones
    fun calcularDistancia(
        latitudUsuario: Double,
        longitudUsuario: Double,
        latitudGasolinera: Double,
        longitudGasolinera: Double
    ): Double {

        val resultado = FloatArray(1)

        Location.distanceBetween(
            latitudUsuario,
            longitudUsuario,
            latitudGasolinera,
            longitudGasolinera,
            resultado
        )

        return resultado[0].toDouble() / 1000
    }

    // Obtener gasolineras cercanas
    fun obtenerCercanas(
        gasolineras: List<GasolineraApi>,
        latitud: Double,
        longitud: Double,
        radioKm: Double
    ): List<GasolineraApi> {

        val cercanas = mutableListOf<GasolineraApi>()

        for (gasolinera in gasolineras) {

            val distancia = calcularDistancia(
                latitud,
                longitud,
                gasolinera.latitud,
                gasolinera.longitud
            )

            if (distancia <= radioKm) {

                cercanas.add(
                    gasolinera.copy(distancia = distancia)
                )
            }
        }

        return cercanas.sortedBy { it.distancia }
    }
}