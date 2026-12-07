package com.example.gazosmart.modelo

data class PrecioApi(
    val id: String,
    val regular: Double? = null,
    val premium: Double? = null,
    val diesel: Double? = null
)