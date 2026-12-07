package com.example.gazosmart.data.api

import okhttp3.ResponseBody
import retrofit2.http.GET

interface ServicioApi {

    @GET("publicaciones/places")
    suspend fun obtenerGasolineras(): ResponseBody

    @GET("publicaciones/prices")
    suspend fun obtenerPrecios(): ResponseBody
}