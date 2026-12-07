package com.example.gazosmart.data.api

import android.util.Xml
import com.example.gazosmart.modelo.GasolineraApi
import com.example.gazosmart.modelo.PrecioApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream

class RepositorioApi {

    suspend fun obtenerGasolinerasConPrecios(): List<GasolineraApi> =
        withContext(Dispatchers.IO) {

            val gasolineras = ConexionApi.servicio
                .obtenerGasolineras().use {
                    leerGasolineras(it.byteStream())
                }

            val precios = ConexionApi.servicio
                .obtenerPrecios().use {
                    leerPrecios(it.byteStream())
                }

            require(gasolineras.isNotEmpty()) { "El catálogo de estaciones está vacío" }
            require(precios.any { it.regular != null || it.premium != null || it.diesel != null }) {
                "La API no devolvió precios válidos"
            }
            val mapaPrecios = precios.associateBy { it.id }
            require(gasolineras.any { mapaPrecios.containsKey(it.id) }) {
                "No coinciden los identificadores de las API"
            }

            for (gasolinera in gasolineras) {

                val precio = mapaPrecios[gasolinera.id]

                if (precio != null) {

                    gasolinera.regular = precio.regular

                    gasolinera.premium = precio.premium

                    gasolinera.diesel = precio.diesel
                }
            }

            gasolineras
        }

    // LEER XML DE GASOLINERAS

    private fun leerGasolineras(
        archivo: InputStream
    ): List<GasolineraApi> {

        val lista = mutableListOf<GasolineraApi>()

        val lector = Xml.newPullParser()

        lector.setInput(archivo, null)

        var id = ""
        var nombre = ""
        var permiso = ""
        var latitud = 0.0
        var longitud = 0.0

        var evento = lector.eventType

        while (evento != XmlPullParser.END_DOCUMENT) {

            if (evento == XmlPullParser.START_TAG) {

                when (lector.name) {

                    "place" -> {

                        id = lector.getAttributeValue(
                            null, "place_id"
                        ) ?: ""

                        nombre = ""
                        permiso = ""
                        latitud = 0.0
                        longitud = 0.0
                    }

                    "name" -> {
                        nombre = lector.nextText()
                    }

                    "cre_id" -> {
                        permiso = lector.nextText()
                    }

                    "x" -> {
                        longitud = lector.nextText()
                            .toDoubleOrNull() ?: 0.0
                    }

                    "y" -> {
                        latitud = lector.nextText()
                            .toDoubleOrNull() ?: 0.0
                    }
                }
            }

            if (evento == XmlPullParser.END_TAG) {

                if (lector.name == "place") {

                    if (
                        id.isNotBlank() &&
                        nombre.isNotBlank() &&
                        latitud in 14.0..33.5 &&
                        longitud in -119.0..-86.0
                    ) {

                        lista.add(
                            GasolineraApi(
                                id = id,
                                nombre = nombre,
                                permiso = permiso,
                                latitud = latitud,
                                longitud = longitud
                            )
                        )
                    }
                }
            }

            evento = lector.next()
        }

        return lista
    }

    // LEER XML DE PRECIOS

    private fun leerPrecios(
        archivo: InputStream
    ): List<PrecioApi> {

        val lista = mutableListOf<PrecioApi>()

        val lector = Xml.newPullParser()

        lector.setInput(archivo, null)

        var id = ""

        var regular: Double? = null
        var premium: Double? = null
        var diesel: Double? = null

        var evento = lector.eventType

        while (evento != XmlPullParser.END_DOCUMENT) {

            if (evento == XmlPullParser.START_TAG) {

                when (lector.name) {

                    "place" -> {

                        id = lector.getAttributeValue(
                            null, "place_id"
                        ) ?: ""

                        regular = null
                        premium = null
                        diesel = null
                    }

                    "gas_price" -> {

                        val tipo = lector.getAttributeValue(
                            null, "type"
                        )

                        val precio = lector.nextText()
                            .toDoubleOrNull()
                            ?.takeIf { it.isFinite() && it > 0 }

                        when (tipo?.lowercase()) {

                            "regular" -> {
                                regular = precio
                            }

                            "premium" -> {
                                premium = precio
                            }

                            "diesel" -> {
                                diesel = precio
                            }
                        }
                    }
                }
            }

            if (evento == XmlPullParser.END_TAG) {

                if (lector.name == "place" && id.isNotBlank()) {

                    lista.add(
                        PrecioApi(
                            id = id,
                            regular = regular,
                            premium = premium,
                            diesel = diesel
                        )
                    )
                }
            }

            evento = lector.next()
        }

        return lista
    }
}