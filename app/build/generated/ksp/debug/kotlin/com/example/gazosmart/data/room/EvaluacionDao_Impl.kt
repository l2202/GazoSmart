package com.example.gazosmart.`data`.room

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class EvaluacionDao_Impl(
  __db: RoomDatabase,
) : EvaluacionDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfEvaluacionEntity: EntityInsertAdapter<EvaluacionEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfEvaluacionEntity = object : EntityInsertAdapter<EvaluacionEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `evaluaciones` (`id`,`gasolineraId`,`atencion`,`limpieza`,`rapidez`,`comentario`) VALUES (nullif(?, 0),?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: EvaluacionEntity) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindLong(2, entity.gasolineraId.toLong())
        statement.bindLong(3, entity.atencion.toLong())
        statement.bindLong(4, entity.limpieza.toLong())
        statement.bindLong(5, entity.rapidez.toLong())
        statement.bindText(6, entity.comentario)
      }
    }
  }

  public override suspend fun insertar(evaluacion: EvaluacionEntity): Long = performSuspending(__db,
      false, true) { _connection ->
    val _result: Long = __insertAdapterOfEvaluacionEntity.insertAndReturnId(_connection, evaluacion)
    _result
  }

  public override suspend fun listar(): List<EvaluacionEntity> {
    val _sql: String = "SELECT * FROM evaluaciones ORDER BY id DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfGasolineraId: Int = getColumnIndexOrThrow(_stmt, "gasolineraId")
        val _columnIndexOfAtencion: Int = getColumnIndexOrThrow(_stmt, "atencion")
        val _columnIndexOfLimpieza: Int = getColumnIndexOrThrow(_stmt, "limpieza")
        val _columnIndexOfRapidez: Int = getColumnIndexOrThrow(_stmt, "rapidez")
        val _columnIndexOfComentario: Int = getColumnIndexOrThrow(_stmt, "comentario")
        val _result: MutableList<EvaluacionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: EvaluacionEntity
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpGasolineraId: Int
          _tmpGasolineraId = _stmt.getLong(_columnIndexOfGasolineraId).toInt()
          val _tmpAtencion: Int
          _tmpAtencion = _stmt.getLong(_columnIndexOfAtencion).toInt()
          val _tmpLimpieza: Int
          _tmpLimpieza = _stmt.getLong(_columnIndexOfLimpieza).toInt()
          val _tmpRapidez: Int
          _tmpRapidez = _stmt.getLong(_columnIndexOfRapidez).toInt()
          val _tmpComentario: String
          _tmpComentario = _stmt.getText(_columnIndexOfComentario)
          _item =
              EvaluacionEntity(_tmpId,_tmpGasolineraId,_tmpAtencion,_tmpLimpieza,_tmpRapidez,_tmpComentario)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun buscarPorGasolinera(id: Int): List<EvaluacionEntity> {
    val _sql: String = "SELECT * FROM evaluaciones WHERE gasolineraId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfGasolineraId: Int = getColumnIndexOrThrow(_stmt, "gasolineraId")
        val _columnIndexOfAtencion: Int = getColumnIndexOrThrow(_stmt, "atencion")
        val _columnIndexOfLimpieza: Int = getColumnIndexOrThrow(_stmt, "limpieza")
        val _columnIndexOfRapidez: Int = getColumnIndexOrThrow(_stmt, "rapidez")
        val _columnIndexOfComentario: Int = getColumnIndexOrThrow(_stmt, "comentario")
        val _result: MutableList<EvaluacionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: EvaluacionEntity
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpGasolineraId: Int
          _tmpGasolineraId = _stmt.getLong(_columnIndexOfGasolineraId).toInt()
          val _tmpAtencion: Int
          _tmpAtencion = _stmt.getLong(_columnIndexOfAtencion).toInt()
          val _tmpLimpieza: Int
          _tmpLimpieza = _stmt.getLong(_columnIndexOfLimpieza).toInt()
          val _tmpRapidez: Int
          _tmpRapidez = _stmt.getLong(_columnIndexOfRapidez).toInt()
          val _tmpComentario: String
          _tmpComentario = _stmt.getText(_columnIndexOfComentario)
          _item =
              EvaluacionEntity(_tmpId,_tmpGasolineraId,_tmpAtencion,_tmpLimpieza,_tmpRapidez,_tmpComentario)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
