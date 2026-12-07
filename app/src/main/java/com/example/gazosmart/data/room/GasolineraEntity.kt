package com.example.gazosmart.data.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(
    tableName = "gasolineras",
    indices = [
        Index(value = ["idApi"], unique = true)
    ]
)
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
    val activa: Boolean = true,

    // Nuevos campos
    val idApi: String? = null,
    val permiso: String? = null,
    val estado: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null
)