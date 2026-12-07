package com.example.gazosmart.data.room

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        GasolineraEntity::class,
        EvaluacionEntity::class,
        ReporteEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class GazoSmartDatabase : RoomDatabase() {

    abstract fun gasolineraDao(): GasolineraDao

    abstract fun evaluacionDao(): EvaluacionDao

    abstract fun reporteDao(): ReporteDao

    companion object {

        val MIGRACION_1_2 = object : Migration(1, 2) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "ALTER TABLE gasolineras ADD COLUMN idApi TEXT"
                )

                db.execSQL(
                    "ALTER TABLE gasolineras ADD COLUMN permiso TEXT"
                )

                db.execSQL(
                    "ALTER TABLE gasolineras ADD COLUMN estado TEXT"
                )

                db.execSQL(
                    "ALTER TABLE gasolineras ADD COLUMN latitud REAL"
                )

                db.execSQL(
                    "ALTER TABLE gasolineras ADD COLUMN longitud REAL"
                )

                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                            "index_gasolineras_idApi ON gasolineras(idApi)"
                )
            }
        }
    }
}