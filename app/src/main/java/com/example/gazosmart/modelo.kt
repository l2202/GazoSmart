package com.example.gazosmart

data class Gasolinera(
    val id: Int,
    var nombre: String,
    var marca: String,
    var direccion: String,
    var municipio: String,
    var regular: Double?,
    var premium: Double?,
    var diesel: Double?,
    var desvio: Double,
    var activa: Boolean = true
)

data class Evaluacion(
    val gasolineraId: Int,
    val atencion: Int,
    val limpieza: Int,
    val rapidez: Int,
    val comentario: String
) {
    val promedio get() = (atencion + limpieza + rapidez) / 3.0
}

data class Reporte(val gasolineraId: Int, val vehiculos: Int, val espera: Int, val fecha: String)
