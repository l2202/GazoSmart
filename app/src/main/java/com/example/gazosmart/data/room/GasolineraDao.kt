package com.example.gazosmart.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import androidx.room.Transaction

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

    // BUSCAR POR IDENTIFICADOR DE LA API

    @Query("SELECT * FROM gasolineras WHERE idApi = :idApi LIMIT 1")
    suspend fun buscarPorApi(idApi: String): GasolineraEntity?

    // SINCRONIZAR GASOLINERAS

    @Transaction
    suspend fun sincronizar(lista: List<GasolineraEntity>) {

        for (gasolinera in lista) {

            val idApi = gasolinera.idApi ?: continue

            val existente = buscarPorApi(idApi)

            if (existente == null) {

                insertar(gasolinera)

            } else {

                actualizar(
                    gasolinera.copy(
                        id = existente.id,
                        estado = gasolinera.estado ?: existente.estado
                    )
                )
            }
        }
    }
}