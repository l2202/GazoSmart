package com.example.gazosmart.data.room

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        GasolineraEntity::class,
        EvaluacionEntity::class,
        ReporteEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class GazoSmartDatabase : RoomDatabase() {

    abstract fun gasolineraDao(): GasolineraDao

    abstract fun evaluacionDao(): EvaluacionDao

    abstract fun reporteDao(): ReporteDao
}