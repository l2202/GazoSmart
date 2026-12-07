package com.example.gazosmart.`data`.room

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performInTransactionSuspending
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.example.gazosmart.modelo.GasolineraApi
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Double
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class GasolineraDao_Impl(
  __db: RoomDatabase,
) : GasolineraDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfGasolineraEntity: EntityInsertAdapter<GasolineraEntity>

  private val __deleteAdapterOfGasolineraEntity: EntityDeleteOrUpdateAdapter<GasolineraEntity>

  private val __updateAdapterOfGasolineraEntity: EntityDeleteOrUpdateAdapter<GasolineraEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfGasolineraEntity = object : EntityInsertAdapter<GasolineraEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `gasolineras` (`id`,`nombre`,`marca`,`direccion`,`municipio`,`regular`,`premium`,`diesel`,`desvio`,`activa`,`idApi`,`permiso`,`estado`,`latitud`,`longitud`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: GasolineraEntity) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindText(2, entity.nombre)
        statement.bindText(3, entity.marca)
        statement.bindText(4, entity.direccion)
        statement.bindText(5, entity.municipio)
        val _tmpRegular: Double? = entity.regular
        if (_tmpRegular == null) {
          statement.bindNull(6)
        } else {
          statement.bindDouble(6, _tmpRegular)
        }
        val _tmpPremium: Double? = entity.premium
        if (_tmpPremium == null) {
          statement.bindNull(7)
        } else {
          statement.bindDouble(7, _tmpPremium)
        }
        val _tmpDiesel: Double? = entity.diesel
        if (_tmpDiesel == null) {
          statement.bindNull(8)
        } else {
          statement.bindDouble(8, _tmpDiesel)
        }
        statement.bindDouble(9, entity.desvio)
        val _tmp: Int = if (entity.activa) 1 else 0
        statement.bindLong(10, _tmp.toLong())
        val _tmpIdApi: String? = entity.idApi
        if (_tmpIdApi == null) {
          statement.bindNull(11)
        } else {
          statement.bindText(11, _tmpIdApi)
        }
        val _tmpPermiso: String? = entity.permiso
        if (_tmpPermiso == null) {
          statement.bindNull(12)
        } else {
          statement.bindText(12, _tmpPermiso)
        }
        val _tmpEstado: String? = entity.estado
        if (_tmpEstado == null) {
          statement.bindNull(13)
        } else {
          statement.bindText(13, _tmpEstado)
        }
        val _tmpLatitud: Double? = entity.latitud
        if (_tmpLatitud == null) {
          statement.bindNull(14)
        } else {
          statement.bindDouble(14, _tmpLatitud)
        }
        val _tmpLongitud: Double? = entity.longitud
        if (_tmpLongitud == null) {
          statement.bindNull(15)
        } else {
          statement.bindDouble(15, _tmpLongitud)
        }
      }
    }
    this.__deleteAdapterOfGasolineraEntity = object :
        EntityDeleteOrUpdateAdapter<GasolineraEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `gasolineras` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: GasolineraEntity) {
        statement.bindLong(1, entity.id.toLong())
      }
    }
    this.__updateAdapterOfGasolineraEntity = object :
        EntityDeleteOrUpdateAdapter<GasolineraEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `gasolineras` SET `id` = ?,`nombre` = ?,`marca` = ?,`direccion` = ?,`municipio` = ?,`regular` = ?,`premium` = ?,`diesel` = ?,`desvio` = ?,`activa` = ?,`idApi` = ?,`permiso` = ?,`estado` = ?,`latitud` = ?,`longitud` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: GasolineraEntity) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindText(2, entity.nombre)
        statement.bindText(3, entity.marca)
        statement.bindText(4, entity.direccion)
        statement.bindText(5, entity.municipio)
        val _tmpRegular: Double? = entity.regular
        if (_tmpRegular == null) {
          statement.bindNull(6)
        } else {
          statement.bindDouble(6, _tmpRegular)
        }
        val _tmpPremium: Double? = entity.premium
        if (_tmpPremium == null) {
          statement.bindNull(7)
        } else {
          statement.bindDouble(7, _tmpPremium)
        }
        val _tmpDiesel: Double? = entity.diesel
        if (_tmpDiesel == null) {
          statement.bindNull(8)
        } else {
          statement.bindDouble(8, _tmpDiesel)
        }
        statement.bindDouble(9, entity.desvio)
        val _tmp: Int = if (entity.activa) 1 else 0
        statement.bindLong(10, _tmp.toLong())
        val _tmpIdApi: String? = entity.idApi
        if (_tmpIdApi == null) {
          statement.bindNull(11)
        } else {
          statement.bindText(11, _tmpIdApi)
        }
        val _tmpPermiso: String? = entity.permiso
        if (_tmpPermiso == null) {
          statement.bindNull(12)
        } else {
          statement.bindText(12, _tmpPermiso)
        }
        val _tmpEstado: String? = entity.estado
        if (_tmpEstado == null) {
          statement.bindNull(13)
        } else {
          statement.bindText(13, _tmpEstado)
        }
        val _tmpLatitud: Double? = entity.latitud
        if (_tmpLatitud == null) {
          statement.bindNull(14)
        } else {
          statement.bindDouble(14, _tmpLatitud)
        }
        val _tmpLongitud: Double? = entity.longitud
        if (_tmpLongitud == null) {
          statement.bindNull(15)
        } else {
          statement.bindDouble(15, _tmpLongitud)
        }
        statement.bindLong(16, entity.id.toLong())
      }
    }
  }

  public override suspend fun insertar(gasolinera: GasolineraEntity): Long = performSuspending(__db,
      false, true) { _connection ->
    val _result: Long = __insertAdapterOfGasolineraEntity.insertAndReturnId(_connection, gasolinera)
    _result
  }

  public override suspend fun eliminar(gasolinera: GasolineraEntity): Int = performSuspending(__db,
      false, true) { _connection ->
    var _result: Int = 0
    _result += __deleteAdapterOfGasolineraEntity.handle(_connection, gasolinera)
    _result
  }

  public override suspend fun actualizar(gasolinera: GasolineraEntity): Int =
      performSuspending(__db, false, true) { _connection ->
    var _result: Int = 0
    _result += __updateAdapterOfGasolineraEntity.handle(_connection, gasolinera)
    _result
  }

  public override suspend fun guardarMunicipios(lista: List<GasolineraApi>): Unit =
      performInTransactionSuspending(__db) {
    super@GasolineraDao_Impl.guardarMunicipios(lista)
  }

  public override suspend fun sincronizar(lista: List<GasolineraEntity>): Unit =
      performInTransactionSuspending(__db) {
    super@GasolineraDao_Impl.sincronizar(lista)
  }

  public override suspend fun listar(): List<GasolineraEntity> {
    val _sql: String = "SELECT * FROM gasolineras ORDER BY nombre"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfNombre: Int = getColumnIndexOrThrow(_stmt, "nombre")
        val _columnIndexOfMarca: Int = getColumnIndexOrThrow(_stmt, "marca")
        val _columnIndexOfDireccion: Int = getColumnIndexOrThrow(_stmt, "direccion")
        val _columnIndexOfMunicipio: Int = getColumnIndexOrThrow(_stmt, "municipio")
        val _columnIndexOfRegular: Int = getColumnIndexOrThrow(_stmt, "regular")
        val _columnIndexOfPremium: Int = getColumnIndexOrThrow(_stmt, "premium")
        val _columnIndexOfDiesel: Int = getColumnIndexOrThrow(_stmt, "diesel")
        val _columnIndexOfDesvio: Int = getColumnIndexOrThrow(_stmt, "desvio")
        val _columnIndexOfActiva: Int = getColumnIndexOrThrow(_stmt, "activa")
        val _columnIndexOfIdApi: Int = getColumnIndexOrThrow(_stmt, "idApi")
        val _columnIndexOfPermiso: Int = getColumnIndexOrThrow(_stmt, "permiso")
        val _columnIndexOfEstado: Int = getColumnIndexOrThrow(_stmt, "estado")
        val _columnIndexOfLatitud: Int = getColumnIndexOrThrow(_stmt, "latitud")
        val _columnIndexOfLongitud: Int = getColumnIndexOrThrow(_stmt, "longitud")
        val _result: MutableList<GasolineraEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: GasolineraEntity
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpNombre: String
          _tmpNombre = _stmt.getText(_columnIndexOfNombre)
          val _tmpMarca: String
          _tmpMarca = _stmt.getText(_columnIndexOfMarca)
          val _tmpDireccion: String
          _tmpDireccion = _stmt.getText(_columnIndexOfDireccion)
          val _tmpMunicipio: String
          _tmpMunicipio = _stmt.getText(_columnIndexOfMunicipio)
          val _tmpRegular: Double?
          if (_stmt.isNull(_columnIndexOfRegular)) {
            _tmpRegular = null
          } else {
            _tmpRegular = _stmt.getDouble(_columnIndexOfRegular)
          }
          val _tmpPremium: Double?
          if (_stmt.isNull(_columnIndexOfPremium)) {
            _tmpPremium = null
          } else {
            _tmpPremium = _stmt.getDouble(_columnIndexOfPremium)
          }
          val _tmpDiesel: Double?
          if (_stmt.isNull(_columnIndexOfDiesel)) {
            _tmpDiesel = null
          } else {
            _tmpDiesel = _stmt.getDouble(_columnIndexOfDiesel)
          }
          val _tmpDesvio: Double
          _tmpDesvio = _stmt.getDouble(_columnIndexOfDesvio)
          val _tmpActiva: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfActiva).toInt()
          _tmpActiva = _tmp != 0
          val _tmpIdApi: String?
          if (_stmt.isNull(_columnIndexOfIdApi)) {
            _tmpIdApi = null
          } else {
            _tmpIdApi = _stmt.getText(_columnIndexOfIdApi)
          }
          val _tmpPermiso: String?
          if (_stmt.isNull(_columnIndexOfPermiso)) {
            _tmpPermiso = null
          } else {
            _tmpPermiso = _stmt.getText(_columnIndexOfPermiso)
          }
          val _tmpEstado: String?
          if (_stmt.isNull(_columnIndexOfEstado)) {
            _tmpEstado = null
          } else {
            _tmpEstado = _stmt.getText(_columnIndexOfEstado)
          }
          val _tmpLatitud: Double?
          if (_stmt.isNull(_columnIndexOfLatitud)) {
            _tmpLatitud = null
          } else {
            _tmpLatitud = _stmt.getDouble(_columnIndexOfLatitud)
          }
          val _tmpLongitud: Double?
          if (_stmt.isNull(_columnIndexOfLongitud)) {
            _tmpLongitud = null
          } else {
            _tmpLongitud = _stmt.getDouble(_columnIndexOfLongitud)
          }
          _item =
              GasolineraEntity(_tmpId,_tmpNombre,_tmpMarca,_tmpDireccion,_tmpMunicipio,_tmpRegular,_tmpPremium,_tmpDiesel,_tmpDesvio,_tmpActiva,_tmpIdApi,_tmpPermiso,_tmpEstado,_tmpLatitud,_tmpLongitud)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun buscar(id: Int): GasolineraEntity? {
    val _sql: String = "SELECT * FROM gasolineras WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfNombre: Int = getColumnIndexOrThrow(_stmt, "nombre")
        val _columnIndexOfMarca: Int = getColumnIndexOrThrow(_stmt, "marca")
        val _columnIndexOfDireccion: Int = getColumnIndexOrThrow(_stmt, "direccion")
        val _columnIndexOfMunicipio: Int = getColumnIndexOrThrow(_stmt, "municipio")
        val _columnIndexOfRegular: Int = getColumnIndexOrThrow(_stmt, "regular")
        val _columnIndexOfPremium: Int = getColumnIndexOrThrow(_stmt, "premium")
        val _columnIndexOfDiesel: Int = getColumnIndexOrThrow(_stmt, "diesel")
        val _columnIndexOfDesvio: Int = getColumnIndexOrThrow(_stmt, "desvio")
        val _columnIndexOfActiva: Int = getColumnIndexOrThrow(_stmt, "activa")
        val _columnIndexOfIdApi: Int = getColumnIndexOrThrow(_stmt, "idApi")
        val _columnIndexOfPermiso: Int = getColumnIndexOrThrow(_stmt, "permiso")
        val _columnIndexOfEstado: Int = getColumnIndexOrThrow(_stmt, "estado")
        val _columnIndexOfLatitud: Int = getColumnIndexOrThrow(_stmt, "latitud")
        val _columnIndexOfLongitud: Int = getColumnIndexOrThrow(_stmt, "longitud")
        val _result: GasolineraEntity?
        if (_stmt.step()) {
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpNombre: String
          _tmpNombre = _stmt.getText(_columnIndexOfNombre)
          val _tmpMarca: String
          _tmpMarca = _stmt.getText(_columnIndexOfMarca)
          val _tmpDireccion: String
          _tmpDireccion = _stmt.getText(_columnIndexOfDireccion)
          val _tmpMunicipio: String
          _tmpMunicipio = _stmt.getText(_columnIndexOfMunicipio)
          val _tmpRegular: Double?
          if (_stmt.isNull(_columnIndexOfRegular)) {
            _tmpRegular = null
          } else {
            _tmpRegular = _stmt.getDouble(_columnIndexOfRegular)
          }
          val _tmpPremium: Double?
          if (_stmt.isNull(_columnIndexOfPremium)) {
            _tmpPremium = null
          } else {
            _tmpPremium = _stmt.getDouble(_columnIndexOfPremium)
          }
          val _tmpDiesel: Double?
          if (_stmt.isNull(_columnIndexOfDiesel)) {
            _tmpDiesel = null
          } else {
            _tmpDiesel = _stmt.getDouble(_columnIndexOfDiesel)
          }
          val _tmpDesvio: Double
          _tmpDesvio = _stmt.getDouble(_columnIndexOfDesvio)
          val _tmpActiva: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfActiva).toInt()
          _tmpActiva = _tmp != 0
          val _tmpIdApi: String?
          if (_stmt.isNull(_columnIndexOfIdApi)) {
            _tmpIdApi = null
          } else {
            _tmpIdApi = _stmt.getText(_columnIndexOfIdApi)
          }
          val _tmpPermiso: String?
          if (_stmt.isNull(_columnIndexOfPermiso)) {
            _tmpPermiso = null
          } else {
            _tmpPermiso = _stmt.getText(_columnIndexOfPermiso)
          }
          val _tmpEstado: String?
          if (_stmt.isNull(_columnIndexOfEstado)) {
            _tmpEstado = null
          } else {
            _tmpEstado = _stmt.getText(_columnIndexOfEstado)
          }
          val _tmpLatitud: Double?
          if (_stmt.isNull(_columnIndexOfLatitud)) {
            _tmpLatitud = null
          } else {
            _tmpLatitud = _stmt.getDouble(_columnIndexOfLatitud)
          }
          val _tmpLongitud: Double?
          if (_stmt.isNull(_columnIndexOfLongitud)) {
            _tmpLongitud = null
          } else {
            _tmpLongitud = _stmt.getDouble(_columnIndexOfLongitud)
          }
          _result =
              GasolineraEntity(_tmpId,_tmpNombre,_tmpMarca,_tmpDireccion,_tmpMunicipio,_tmpRegular,_tmpPremium,_tmpDiesel,_tmpDesvio,_tmpActiva,_tmpIdApi,_tmpPermiso,_tmpEstado,_tmpLatitud,_tmpLongitud)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun buscarPorApi(idApi: String): GasolineraEntity? {
    val _sql: String = "SELECT * FROM gasolineras WHERE idApi = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, idApi)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfNombre: Int = getColumnIndexOrThrow(_stmt, "nombre")
        val _columnIndexOfMarca: Int = getColumnIndexOrThrow(_stmt, "marca")
        val _columnIndexOfDireccion: Int = getColumnIndexOrThrow(_stmt, "direccion")
        val _columnIndexOfMunicipio: Int = getColumnIndexOrThrow(_stmt, "municipio")
        val _columnIndexOfRegular: Int = getColumnIndexOrThrow(_stmt, "regular")
        val _columnIndexOfPremium: Int = getColumnIndexOrThrow(_stmt, "premium")
        val _columnIndexOfDiesel: Int = getColumnIndexOrThrow(_stmt, "diesel")
        val _columnIndexOfDesvio: Int = getColumnIndexOrThrow(_stmt, "desvio")
        val _columnIndexOfActiva: Int = getColumnIndexOrThrow(_stmt, "activa")
        val _columnIndexOfIdApi: Int = getColumnIndexOrThrow(_stmt, "idApi")
        val _columnIndexOfPermiso: Int = getColumnIndexOrThrow(_stmt, "permiso")
        val _columnIndexOfEstado: Int = getColumnIndexOrThrow(_stmt, "estado")
        val _columnIndexOfLatitud: Int = getColumnIndexOrThrow(_stmt, "latitud")
        val _columnIndexOfLongitud: Int = getColumnIndexOrThrow(_stmt, "longitud")
        val _result: GasolineraEntity?
        if (_stmt.step()) {
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpNombre: String
          _tmpNombre = _stmt.getText(_columnIndexOfNombre)
          val _tmpMarca: String
          _tmpMarca = _stmt.getText(_columnIndexOfMarca)
          val _tmpDireccion: String
          _tmpDireccion = _stmt.getText(_columnIndexOfDireccion)
          val _tmpMunicipio: String
          _tmpMunicipio = _stmt.getText(_columnIndexOfMunicipio)
          val _tmpRegular: Double?
          if (_stmt.isNull(_columnIndexOfRegular)) {
            _tmpRegular = null
          } else {
            _tmpRegular = _stmt.getDouble(_columnIndexOfRegular)
          }
          val _tmpPremium: Double?
          if (_stmt.isNull(_columnIndexOfPremium)) {
            _tmpPremium = null
          } else {
            _tmpPremium = _stmt.getDouble(_columnIndexOfPremium)
          }
          val _tmpDiesel: Double?
          if (_stmt.isNull(_columnIndexOfDiesel)) {
            _tmpDiesel = null
          } else {
            _tmpDiesel = _stmt.getDouble(_columnIndexOfDiesel)
          }
          val _tmpDesvio: Double
          _tmpDesvio = _stmt.getDouble(_columnIndexOfDesvio)
          val _tmpActiva: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfActiva).toInt()
          _tmpActiva = _tmp != 0
          val _tmpIdApi: String?
          if (_stmt.isNull(_columnIndexOfIdApi)) {
            _tmpIdApi = null
          } else {
            _tmpIdApi = _stmt.getText(_columnIndexOfIdApi)
          }
          val _tmpPermiso: String?
          if (_stmt.isNull(_columnIndexOfPermiso)) {
            _tmpPermiso = null
          } else {
            _tmpPermiso = _stmt.getText(_columnIndexOfPermiso)
          }
          val _tmpEstado: String?
          if (_stmt.isNull(_columnIndexOfEstado)) {
            _tmpEstado = null
          } else {
            _tmpEstado = _stmt.getText(_columnIndexOfEstado)
          }
          val _tmpLatitud: Double?
          if (_stmt.isNull(_columnIndexOfLatitud)) {
            _tmpLatitud = null
          } else {
            _tmpLatitud = _stmt.getDouble(_columnIndexOfLatitud)
          }
          val _tmpLongitud: Double?
          if (_stmt.isNull(_columnIndexOfLongitud)) {
            _tmpLongitud = null
          } else {
            _tmpLongitud = _stmt.getDouble(_columnIndexOfLongitud)
          }
          _result =
              GasolineraEntity(_tmpId,_tmpNombre,_tmpMarca,_tmpDireccion,_tmpMunicipio,_tmpRegular,_tmpPremium,_tmpDiesel,_tmpDesvio,_tmpActiva,_tmpIdApi,_tmpPermiso,_tmpEstado,_tmpLatitud,_tmpLongitud)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun actualizarMunicipio(
    idApi: String,
    estado: String,
    municipio: String,
  ) {
    val _sql: String = "UPDATE gasolineras SET municipio = ? WHERE idApi = ? AND estado = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, municipio)
        _argIndex = 2
        _stmt.bindText(_argIndex, idApi)
        _argIndex = 3
        _stmt.bindText(_argIndex, estado)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
