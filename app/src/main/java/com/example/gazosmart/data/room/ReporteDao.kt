package com.example.gazosmart.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ReporteDao {

    @Insert
    suspend fun insertar(reporte: ReporteEntity): Long

    @Query("SELECT * FROM reportes ORDER BY id DESC")
    suspend fun listar(): List<ReporteEntity>

    @Query("SELECT * FROM reportes WHERE gasolineraId = :id")
    suspend fun buscarPorGasolinera(id: Int): List<ReporteEntity>

    @Query("SELECT * FROM reportes WHERE gasolineraId = :id ORDER BY id DESC LIMIT 1")
    suspend fun buscarUltimoReporte(id: Int): ReporteEntity?
}