package com.example.gazosmart.model

data class Evaluacion(
    val gasolineraId: Int,
    val atencion: Int,
    val limpieza: Int,
    val rapidez: Int,
    val comentario: String,
    val id: Int = 0
) {

    val promedio: Double
        get() = (atencion + limpieza + rapidez) / 3.0
}