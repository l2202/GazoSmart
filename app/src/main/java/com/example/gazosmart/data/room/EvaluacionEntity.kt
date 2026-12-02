package com.example.gazosmart.data.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "evaluaciones",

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
data class EvaluacionEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val gasolineraId: Int,
    val atencion: Int,
    val limpieza: Int,
    val rapidez: Int,
    val comentario: String
)