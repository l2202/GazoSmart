package com.example.gazosmart.`data`.room

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class GazoSmartDatabase_Impl : GazoSmartDatabase() {
  private val _gasolineraDao: Lazy<GasolineraDao> = lazy {
    GasolineraDao_Impl(this)
  }

  private val _evaluacionDao: Lazy<EvaluacionDao> = lazy {
    EvaluacionDao_Impl(this)
  }

  private val _reporteDao: Lazy<ReporteDao> = lazy {
    ReporteDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(2,
        "697228bdf71bb7182c7bb65d6e99a716", "d887f3306d301ff62c2c0511a114bb0a") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `gasolineras` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nombre` TEXT NOT NULL, `marca` TEXT NOT NULL, `direccion` TEXT NOT NULL, `municipio` TEXT NOT NULL, `regular` REAL, `premium` REAL, `diesel` REAL, `desvio` REAL NOT NULL, `activa` INTEGER NOT NULL, `idApi` TEXT, `permiso` TEXT, `estado` TEXT, `latitud` REAL, `longitud` REAL)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_gasolineras_idApi` ON `gasolineras` (`idApi`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `evaluaciones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `gasolineraId` INTEGER NOT NULL, `atencion` INTEGER NOT NULL, `limpieza` INTEGER NOT NULL, `rapidez` INTEGER NOT NULL, `comentario` TEXT NOT NULL, FOREIGN KEY(`gasolineraId`) REFERENCES `gasolineras`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_evaluaciones_gasolineraId` ON `evaluaciones` (`gasolineraId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `reportes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `gasolineraId` INTEGER NOT NULL, `vehiculos` INTEGER NOT NULL, `espera` INTEGER NOT NULL, `fecha` TEXT NOT NULL, FOREIGN KEY(`gasolineraId`) REFERENCES `gasolineras`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_reportes_gasolineraId` ON `reportes` (`gasolineraId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '697228bdf71bb7182c7bb65d6e99a716')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `gasolineras`")
        connection.execSQL("DROP TABLE IF EXISTS `evaluaciones`")
        connection.execSQL("DROP TABLE IF EXISTS `reportes`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA foreign_keys = ON")
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection):
          RoomOpenDelegate.ValidationResult {
        val _columnsGasolineras: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsGasolineras.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("nombre", TableInfo.Column("nombre", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("marca", TableInfo.Column("marca", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("direccion", TableInfo.Column("direccion", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("municipio", TableInfo.Column("municipio", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("regular", TableInfo.Column("regular", "REAL", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("premium", TableInfo.Column("premium", "REAL", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("diesel", TableInfo.Column("diesel", "REAL", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("desvio", TableInfo.Column("desvio", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("activa", TableInfo.Column("activa", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("idApi", TableInfo.Column("idApi", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("permiso", TableInfo.Column("permiso", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("estado", TableInfo.Column("estado", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("latitud", TableInfo.Column("latitud", "REAL", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGasolineras.put("longitud", TableInfo.Column("longitud", "REAL", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysGasolineras: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesGasolineras: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesGasolineras.add(TableInfo.Index("index_gasolineras_idApi", true, listOf("idApi"),
            listOf("ASC")))
        val _infoGasolineras: TableInfo = TableInfo("gasolineras", _columnsGasolineras,
            _foreignKeysGasolineras, _indicesGasolineras)
        val _existingGasolineras: TableInfo = read(connection, "gasolineras")
        if (!_infoGasolineras.equals(_existingGasolineras)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |gasolineras(com.example.gazosmart.data.room.GasolineraEntity).
              | Expected:
              |""".trimMargin() + _infoGasolineras + """
              |
              | Found:
              |""".trimMargin() + _existingGasolineras)
        }
        val _columnsEvaluaciones: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsEvaluaciones.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsEvaluaciones.put("gasolineraId", TableInfo.Column("gasolineraId", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsEvaluaciones.put("atencion", TableInfo.Column("atencion", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsEvaluaciones.put("limpieza", TableInfo.Column("limpieza", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsEvaluaciones.put("rapidez", TableInfo.Column("rapidez", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsEvaluaciones.put("comentario", TableInfo.Column("comentario", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysEvaluaciones: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysEvaluaciones.add(TableInfo.ForeignKey("gasolineras", "CASCADE", "NO ACTION",
            listOf("gasolineraId"), listOf("id")))
        val _indicesEvaluaciones: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesEvaluaciones.add(TableInfo.Index("index_evaluaciones_gasolineraId", false,
            listOf("gasolineraId"), listOf("ASC")))
        val _infoEvaluaciones: TableInfo = TableInfo("evaluaciones", _columnsEvaluaciones,
            _foreignKeysEvaluaciones, _indicesEvaluaciones)
        val _existingEvaluaciones: TableInfo = read(connection, "evaluaciones")
        if (!_infoEvaluaciones.equals(_existingEvaluaciones)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |evaluaciones(com.example.gazosmart.data.room.EvaluacionEntity).
              | Expected:
              |""".trimMargin() + _infoEvaluaciones + """
              |
              | Found:
              |""".trimMargin() + _existingEvaluaciones)
        }
        val _columnsReportes: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsReportes.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReportes.put("gasolineraId", TableInfo.Column("gasolineraId", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReportes.put("vehiculos", TableInfo.Column("vehiculos", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReportes.put("espera", TableInfo.Column("espera", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReportes.put("fecha", TableInfo.Column("fecha", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysReportes: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysReportes.add(TableInfo.ForeignKey("gasolineras", "CASCADE", "NO ACTION",
            listOf("gasolineraId"), listOf("id")))
        val _indicesReportes: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesReportes.add(TableInfo.Index("index_reportes_gasolineraId", false,
            listOf("gasolineraId"), listOf("ASC")))
        val _infoReportes: TableInfo = TableInfo("reportes", _columnsReportes, _foreignKeysReportes,
            _indicesReportes)
        val _existingReportes: TableInfo = read(connection, "reportes")
        if (!_infoReportes.equals(_existingReportes)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |reportes(com.example.gazosmart.data.room.ReporteEntity).
              | Expected:
              |""".trimMargin() + _infoReportes + """
              |
              | Found:
              |""".trimMargin() + _existingReportes)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "gasolineras", "evaluaciones",
        "reportes")
  }

  public override fun clearAllTables() {
    super.performClear(true, "gasolineras", "evaluaciones", "reportes")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(GasolineraDao::class, GasolineraDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(EvaluacionDao::class, EvaluacionDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(ReporteDao::class, ReporteDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override
      fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>):
      List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun gasolineraDao(): GasolineraDao = _gasolineraDao.value

  public override fun evaluacionDao(): EvaluacionDao = _evaluacionDao.value

  public override fun reporteDao(): ReporteDao = _reporteDao.value
}
