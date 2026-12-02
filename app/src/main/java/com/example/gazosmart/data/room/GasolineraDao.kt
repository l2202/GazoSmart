package com.example.gazosmart.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete

@Dao
interface GasolineraDao {

    @Insert
    suspend fun insertar(gasolinera: GasolineraEntity): Long

    @Query("SELECT * FROM gasolineras ORDER BY nombre")
    suspend fun listar(): List<GasolineraEntity>

    @Query("SELECT * FROM gasolineras WHERE id = :id")
    suspend fun buscar(id: Int): GasolineraEntity?

    @Update
    suspend fun actualizar(gasolinera: GasolineraEntity): Int

    @Delete
    suspend fun eliminar(gasolinera: GasolineraEntity): Int
}