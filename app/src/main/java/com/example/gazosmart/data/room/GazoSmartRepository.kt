package com.example.gazosmart.data

import com.example.gazosmart.data.room.GasolineraDao
import com.example.gazosmart.data.room.EvaluacionDao
import com.example.gazosmart.data.room.ReporteDao

import com.example.gazosmart.data.room.GasolineraEntity
import com.example.gazosmart.data.room.EvaluacionEntity
import com.example.gazosmart.data.room.ReporteEntity

import com.example.gazosmart.model.Gasolinera
import com.example.gazosmart.model.Evaluacion
import com.example.gazosmart.model.Reporte
import com.example.gazosmart.modelo.GasolineraApi

class GazoSmartRepository(
    private val gasolineraDao: GasolineraDao,
    private val evaluacionDao: EvaluacionDao,
    private val reporteDao: ReporteDao
) {

    suspend fun registrarGasolinera(
        gasolinera: Gasolinera
    ): Long {

        validarGasolinera(gasolinera)

        return gasolineraDao.insertar(
            convertirGasolineraEntity(gasolinera)
        )
    }

    suspend fun listarGasolineras(): List<Gasolinera> {

        val lista = mutableListOf<Gasolinera>()

        for (entity in gasolineraDao.listar()) {
            lista.add(convertirGasolinera(entity))
        }

        return lista
    }

    suspend fun buscarGasolinera(id: Int): Gasolinera? {

        val entity = gasolineraDao.buscar(id)

        if (entity != null) {
            return convertirGasolinera(entity)
        }

        return null
    }

    suspend fun actualizarGasolinera(
        gasolinera: Gasolinera
    ): Boolean {

        val existente = gasolineraDao.buscar(gasolinera.id)

        require(existente != null) {
            "La gasolinera no existe"
        }

        require(existente.idApi == null) {
            "No se pueden editar gasolineras de la API"
        }

        validarGasolinera(gasolinera)

        val resultado = gasolineraDao.actualizar(
            convertirGasolineraEntity(gasolinera)
        )

        return resultado > 0
    }

    suspend fun eliminarGasolinera(
        gasolinera: Gasolinera
    ): Boolean {
        val existente = gasolineraDao.buscar(gasolinera.id)

        require(existente != null) {
            "La gasolinera no existe"
        }

        require(existente.idApi == null) {
            "No se pueden eliminar gasolineras de la API"
        }

        val resultado = gasolineraDao.eliminar(
            convertirGasolineraEntity(gasolinera)
        )

        return resultado > 0
    }

    suspend fun registrarEvaluacion(
        evaluacion: Evaluacion
    ): Long {

        require(evaluacion.atencion in 1..5) {
            "La atención debe estar entre 1 y 5"
        }

        require(evaluacion.limpieza in 1..5) {
            "La limpieza debe estar entre 1 y 5"
        }

        require(evaluacion.rapidez in 1..5) {
            "La rapidez debe estar entre 1 y 5"
        }

        require(gasolineraDao.buscar(evaluacion.gasolineraId) != null) {
            "La gasolinera no existe"
        }

        return evaluacionDao.insertar(
            convertirEvaluacionEntity(evaluacion)
        )
    }

    suspend fun listarEvaluaciones(): List<Evaluacion> {

        val lista = mutableListOf<Evaluacion>()

        for (entity in evaluacionDao.listar()) {
            lista.add(convertirEvaluacion(entity))
        }

        return lista
    }

    suspend fun buscarEvaluaciones(
        id: Int
    ): List<Evaluacion> {

        val lista = mutableListOf<Evaluacion>()

        for (entity in evaluacionDao.buscarPorGasolinera(id)) {
            lista.add(convertirEvaluacion(entity))
        }

        return lista
    }

    suspend fun registrarReporte(reporte: Reporte): Long {

        require(reporte.vehiculos >= 0) {
            "La cantidad de vehículos no puede ser negativa"
        }

        require(reporte.espera >= 0) {
            "El tiempo de espera no puede ser negativo"
        }

        require(gasolineraDao.buscar(reporte.gasolineraId) != null) {
            "La gasolinera no existe"
        }

        return reporteDao.insertar(
            convertirReporteEntity(reporte)
        )
    }

    suspend fun listarReportes(): List<Reporte> {

        val lista = mutableListOf<Reporte>()

        for (entity in reporteDao.listar()) {
            lista.add(convertirReporte(entity))
        }

        return lista
    }

    suspend fun buscarReportes(id: Int): List<Reporte> {

        val lista = mutableListOf<Reporte>()

        for (entity in reporteDao.buscarPorGasolinera(id)) {
            lista.add(convertirReporte(entity))
        }

        return lista
    }

    suspend fun buscarUltimoReporte(id: Int): Reporte? {

        val entity = reporteDao.buscarUltimoReporte(id)

        if (entity != null) {
            return convertirReporte(entity)
        }

        return null
    }

    private fun validarGasolinera(gasolinera: Gasolinera) {

        require(gasolinera.nombre.isNotBlank()) {
            "Ingresa el nombre de la gasolinera"
        }

        require(gasolinera.marca.isNotBlank()) {
            "Ingresa la marca"
        }

        require(gasolinera.direccion.isNotBlank()) {
            "Ingresa la dirección"
        }

        require(gasolinera.municipio.isNotBlank()) {
            "Ingresa el municipio"
        }

        val regular = gasolinera.regular
        val premium = gasolinera.premium
        val diesel = gasolinera.diesel

        require(
            regular == null ||
                    (regular.isFinite() && regular > 0)
        ) {
            "El precio regular debe ser mayor a cero"
        }

        require(
            premium == null ||
                    (premium.isFinite() && premium > 0)
        ) {
            "El precio premium debe ser mayor a cero"
        }

        require(
            diesel == null ||
                    (diesel.isFinite() && diesel > 0)
        ) {
            "El precio del diésel debe ser mayor a cero"
        }

        require(
            gasolinera.desvio.isFinite() &&
                    gasolinera.desvio >= 0
        ) {
            "El desvío no puede ser negativo"
        }
    }

    private fun convertirGasolineraEntity(
        gasolinera: Gasolinera
    ): GasolineraEntity {

        return GasolineraEntity(
            id = gasolinera.id,
            nombre = gasolinera.nombre,
            marca = gasolinera.marca,
            direccion = gasolinera.direccion,
            municipio = gasolinera.municipio,
            regular = gasolinera.regular,
            premium = gasolinera.premium,
            diesel = gasolinera.diesel,
            desvio = gasolinera.desvio,
            activa = gasolinera.activa,
            idApi = gasolinera.idApi,
            permiso = gasolinera.permiso,
            estado = gasolinera.estado,
            latitud = gasolinera.latitud,
            longitud = gasolinera.longitud
        )
    }
    private fun convertirGasolinera(
        entity: GasolineraEntity
    ): Gasolinera {

        return Gasolinera(
            id = entity.id,
            nombre = entity.nombre,
            marca = entity.marca,
            direccion = entity.direccion,
            municipio = entity.municipio,
            regular = entity.regular,
            premium = entity.premium,
            diesel = entity.diesel,
            desvio = entity.desvio,
            activa = entity.activa,
            idApi = entity.idApi,
            permiso = entity.permiso,
            estado = entity.estado,
            latitud = entity.latitud,
            longitud = entity.longitud
        )
    }

    private fun convertirEvaluacionEntity(
        evaluacion: Evaluacion
    ): EvaluacionEntity {

        return EvaluacionEntity(
            id = evaluacion.id,
            gasolineraId = evaluacion.gasolineraId,
            atencion = evaluacion.atencion,
            limpieza = evaluacion.limpieza,
            rapidez = evaluacion.rapidez,
            comentario = evaluacion.comentario
        )
    }

    private fun convertirEvaluacion(
        entity: EvaluacionEntity
    ): Evaluacion {

        return Evaluacion(
            id = entity.id,
            gasolineraId = entity.gasolineraId,
            atencion = entity.atencion,
            limpieza = entity.limpieza,
            rapidez = entity.rapidez,
            comentario = entity.comentario
        )
    }

    private fun convertirReporteEntity(
        reporte: Reporte
    ): ReporteEntity {

        return ReporteEntity(
            id = reporte.id,
            gasolineraId = reporte.gasolineraId,
            vehiculos = reporte.vehiculos,
            espera = reporte.espera,
            fecha = reporte.fecha
        )
    }

    private fun convertirReporte(
        entity: ReporteEntity
    ): Reporte {

        return Reporte(
            id = entity.id,
            gasolineraId = entity.gasolineraId,
            vehiculos = entity.vehiculos,
            espera = entity.espera,
            fecha = entity.fecha
        )
    }

    // SINCRONIZAR GASOLINERAS DE LA API

    suspend fun guardarMunicipios(gasolineras: List<GasolineraApi>) {
        gasolineraDao.guardarMunicipios(gasolineras)
    }

    suspend fun sincronizarGasolinerasApi(
        gasolineras: List<GasolineraApi>
    ) {

        val lista = mutableListOf<GasolineraEntity>()

        for (gasolinera in gasolineras) {

            if (gasolinera.id.isBlank()) {
                continue
            }

            lista.add(
                GasolineraEntity(
                    nombre = gasolinera.nombre,
                    marca = "No disponible",
                    direccion = "Consultar mapa",
                    municipio = gasolinera.municipio.ifBlank {
                        "No disponible"
                    },
                    regular = gasolinera.regular,
                    premium = gasolinera.premium,
                    diesel = gasolinera.diesel,
                    desvio = 0.0,
                    activa = true,
                    idApi = gasolinera.id,
                    permiso = gasolinera.permiso,
                    estado = gasolinera.estado.ifBlank {
                        null
                    },
                    latitud = gasolinera.latitud,
                    longitud = gasolinera.longitud
                )
            )
        }

        gasolineraDao.sincronizar(lista)
    }
}