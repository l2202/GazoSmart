package com.example.gazosmart.pantallas

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun BotonComoLlegar(latitud: Double, longitud: Double) {
    val contexto = LocalContext.current
    OutlinedButton(onClick = {
        val destino = "$latitud,$longitud"
        val uri = Uri.parse("https://www.google.com/maps/dir/").buildUpon()
            .appendQueryParameter("api", "1")
            .appendQueryParameter("destination", destino)
            .appendQueryParameter("travelmode", "driving")
            .build()
        try {
            contexto.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: android.content.ActivityNotFoundException) {
            Toast.makeText(contexto, "No hay una aplicación para abrir la ruta", Toast.LENGTH_SHORT).show()
        }
    }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Navigation, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Cómo llegar")
    }
}
