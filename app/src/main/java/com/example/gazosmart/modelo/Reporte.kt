package com.example.gazosmart.model

data class Reporte(
    val gasolineraId: Int,
    val vehiculos: Int,
    val espera: Int,
    val fecha: String,
    val id: Int = 0
)