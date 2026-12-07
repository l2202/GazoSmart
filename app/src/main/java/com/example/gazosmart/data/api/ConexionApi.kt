package com.example.gazosmart.data.api

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

object ConexionApi {

    private const val URL =
        "https://publicacionexterna.azurewebsites.net/"

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(URL)
        .client(cliente)
        .build()

    val servicio: ServicioApi =
        retrofit.create(ServicioApi::class.java)
}