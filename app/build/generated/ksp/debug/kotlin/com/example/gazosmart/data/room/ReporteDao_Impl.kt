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
public class ReporteDao_Impl(
  __db: RoomDatabase,
) : ReporteDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfReporteEntity: EntityInsertAdapter<ReporteEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfReporteEntity = object : EntityInsertAdapter<ReporteEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `reportes` (`id`,`gasolineraId`,`vehiculos`,`espera`,`fecha`) VALUES (nullif(?, 0),?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ReporteEntity) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindLong(2, entity.gasolineraId.toLong())
        statement.bindLong(3, entity.vehiculos.toLong())
        statement.bindLong(4, entity.espera.toLong())
        statement.bindText(5, entity.fecha)
      }
    }
  }

  public override suspend fun insertar(reporte: ReporteEntity): Long = performSuspending(__db,
      false, true) { _connection ->
    val _result: Long = __insertAdapterOfReporteEntity.insertAndReturnId(_connection, reporte)
    _result
  }

  public override suspend fun listar(): List<ReporteEntity> {
    val _sql: String = "SELECT * FROM reportes ORDER BY id DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfGasolineraId: Int = getColumnIndexOrThrow(_stmt, "gasolineraId")
        val _columnIndexOfVehiculos: Int = getColumnIndexOrThrow(_stmt, "vehiculos")
        val _columnIndexOfEspera: Int = getColumnIndexOrThrow(_stmt, "espera")
        val _columnIndexOfFecha: Int = getColumnIndexOrThrow(_stmt, "fecha")
        val _result: MutableList<ReporteEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ReporteEntity
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpGasolineraId: Int
          _tmpGasolineraId = _stmt.getLong(_columnIndexOfGasolineraId).toInt()
          val _tmpVehiculos: Int
          _tmpVehiculos = _stmt.getLong(_columnIndexOfVehiculos).toInt()
          val _tmpEspera: Int
          _tmpEspera = _stmt.getLong(_columnIndexOfEspera).toInt()
          val _tmpFecha: String
          _tmpFecha = _stmt.getText(_columnIndexOfFecha)
          _item = ReporteEntity(_tmpId,_tmpGasolineraId,_tmpVehiculos,_tmpEspera,_tmpFecha)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun buscarPorGasolinera(id: Int): List<ReporteEntity> {
    val _sql: String = "SELECT * FROM reportes WHERE gasolineraId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfGasolineraId: Int = getColumnIndexOrThrow(_stmt, "gasolineraId")
        val _columnIndexOfVehiculos: Int = getColumnIndexOrThrow(_stmt, "vehiculos")
        val _columnIndexOfEspera: Int = getColumnIndexOrThrow(_stmt, "espera")
        val _columnIndexOfFecha: Int = getColumnIndexOrThrow(_stmt, "fecha")
        val _result: MutableList<ReporteEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ReporteEntity
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpGasolineraId: Int
          _tmpGasolineraId = _stmt.getLong(_columnIndexOfGasolineraId).toInt()
          val _tmpVehiculos: Int
          _tmpVehiculos = _stmt.getLong(_columnIndexOfVehiculos).toInt()
          val _tmpEspera: Int
          _tmpEspera = _stmt.getLong(_columnIndexOfEspera).toInt()
          val _tmpFecha: String
          _tmpFecha = _stmt.getText(_columnIndexOfFecha)
          _item = ReporteEntity(_tmpId,_tmpGasolineraId,_tmpVehiculos,_tmpEspera,_tmpFecha)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun buscarUltimoReporte(id: Int): ReporteEntity? {
    val _sql: String = "SELECT * FROM reportes WHERE gasolineraId = ? ORDER BY id DESC LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfGasolineraId: Int = getColumnIndexOrThrow(_stmt, "gasolineraId")
        val _columnIndexOfVehiculos: Int = getColumnIndexOrThrow(_stmt, "vehiculos")
        val _columnIndexOfEspera: Int = getColumnIndexOrThrow(_stmt, "espera")
        val _columnIndexOfFecha: Int = getColumnIndexOrThrow(_stmt, "fecha")
        val _result: ReporteEntity?
        if (_stmt.step()) {
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpGasolineraId: Int
          _tmpGasolineraId = _stmt.getLong(_columnIndexOfGasolineraId).toInt()
          val _tmpVehiculos: Int
          _tmpVehiculos = _stmt.getLong(_columnIndexOfVehiculos).toInt()
          val _tmpEspera: Int
          _tmpEspera = _stmt.getLong(_columnIndexOfEspera).toInt()
          val _tmpFecha: String
          _tmpFecha = _stmt.getText(_columnIndexOfFecha)
          _result = ReporteEntity(_tmpId,_tmpGasolineraId,_tmpVehiculos,_tmpEspera,_tmpFecha)
        } else {
          _result = null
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
