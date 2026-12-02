package com.example.gazosmart.data.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "gasolineras")
data class GasolineraEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val nombre: String,
    val marca: String,
    val direccion: String,
    val municipio: String,
    val regular: Double?,
    val premium: Double?,
    val diesel: Double?,
    val desvio: Double,
    val activa: Boolean = true
)