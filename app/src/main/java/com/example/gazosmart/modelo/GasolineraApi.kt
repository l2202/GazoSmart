package com.example.gazosmart.modelo

data class GasolineraApi(
    val id: String,
    val nombre: String,
    val permiso: String,
    val latitud: Double,
    val longitud: Double,
    var estado: String = "",
    var municipio: String = "",
    var distancia: Double = 0.0,
    var regular: Double? = null,
    var premium: Double? = null,
    var diesel: Double? = null
)