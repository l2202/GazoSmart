package com.example.gazosmart.ubicacion

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class UbicacionUsuario(private val contexto: Context) {

    private val cliente =
        LocationServices.getFusedLocationProviderClient(contexto)

    // Verificar permisos de ubicacion
    fun tienePermiso(): Boolean {

        val permisoPreciso = ContextCompat.checkSelfPermission(
            contexto,
            Manifest.permission.ACCESS_FINE_LOCATION
        )

        val permisoAproximado = ContextCompat.checkSelfPermission(
            contexto,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        return permisoPreciso == PackageManager.PERMISSION_GRANTED ||
                permisoAproximado == PackageManager.PERMISSION_GRANTED
    }

    // Obtener ubicacion actual
    @SuppressLint("MissingPermission")
    fun obtenerUbicacion(
        resultado: (Location?) -> Unit
    ) {

        if (!tienePermiso()) {
            resultado(null)
            return
        }

        val cancelacion = CancellationTokenSource()

        cliente.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancelacion.token
        ).addOnSuccessListener { ubicacion ->

            if (ubicacion != null) resultado(ubicacion)
            else cliente.lastLocation.addOnSuccessListener { ultima ->
                val edad = if (ultima == null) Long.MAX_VALUE else
                    (android.os.SystemClock.elapsedRealtimeNanos() - ultima.elapsedRealtimeNanos) / 1_000_000
                resultado(if (edad in 0..120_000L) ultima else null)
            }.addOnFailureListener { resultado(null) }

        }.addOnFailureListener {

            resultado(null)
        }
    }
}