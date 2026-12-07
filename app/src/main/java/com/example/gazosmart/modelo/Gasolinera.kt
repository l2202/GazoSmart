package com.example.gazosmart.model

data class Gasolinera(
    val id: Int = 0,
    var nombre: String,
    var marca: String,
    var direccion: String,
    var municipio: String,
    var regular: Double?,
    var premium: Double?,
    var diesel: Double?,
    var desvio: Double,
    var activa: Boolean = true,

    // Nuevos datos de la API
    val idApi: String? = null,
    val permiso: String? = null,
    val estado: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null
)