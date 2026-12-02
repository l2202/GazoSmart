package com.example.gazosmart.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface EvaluacionDao {

    @Insert
    suspend fun insertar(evaluacion: EvaluacionEntity): Long

    @Query("SELECT * FROM evaluaciones ORDER BY id DESC")
    suspend fun listar(): List<EvaluacionEntity>

    @Query("SELECT * FROM evaluaciones WHERE gasolineraId = :id")
    suspend fun buscarPorGasolinera(id: Int): List<EvaluacionEntity>
}