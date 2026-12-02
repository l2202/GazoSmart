package com.example.gazosmart.data.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "reportes",

    foreignKeys = [
        ForeignKey(
            entity = GasolineraEntity::class,
            parentColumns = ["id"],
            childColumns = ["gasolineraId"],
            onDelete = ForeignKey.CASCADE
        )
    ],

    indices = [
        Index(value = ["gasolineraId"])
    ]
)
data class ReporteEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val gasolineraId: Int,
    val vehiculos: Int,
    val espera: Int,
    val fecha: String
)