package com.example.gazosmart.pantallas

import android.location.Location
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.gazosmart.modelo.GasolineraApi
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import java.util.Locale

@Composable
fun MapaGasolineras(
    gasolineras: List<GasolineraApi>,
    ubicacion: Location?,
    modifier: Modifier = Modifier
) {

    val contexto = LocalContext.current
    var seleccionada by remember(gasolineras) { mutableStateOf<GasolineraApi?>(null) }

    val cicloVida = LocalLifecycleOwner.current.lifecycle

    var mapa by remember {
        mutableStateOf<MapLibreMap?>(null)
    }

    var mapaListo by remember {
        mutableStateOf(false)
    }

    val vistaMapa = remember {

        MapLibre.getInstance(contexto)

        MapView(contexto).apply {
            onCreate(null)
        }
    }


    // CONTROLAR EL CICLO DE VIDA DEL MAPA

    DisposableEffect(vistaMapa, cicloVida) {

        val observador = LifecycleEventObserver { _, evento ->

            when (evento) {

                Lifecycle.Event.ON_START ->
                    vistaMapa.onStart()

                Lifecycle.Event.ON_RESUME ->
                    vistaMapa.onResume()

                Lifecycle.Event.ON_PAUSE ->
                    vistaMapa.onPause()

                Lifecycle.Event.ON_STOP ->
                    vistaMapa.onStop()

                else -> Unit
            }
        }

        cicloVida.addObserver(observador)

        onDispose {

            cicloVida.removeObserver(observador)

            if (
                cicloVida.currentState.isAtLeast(
                    Lifecycle.State.RESUMED
                )
            ) {
                vistaMapa.onPause()
            }

            if (
                cicloVida.currentState.isAtLeast(
                    Lifecycle.State.STARTED
                )
            ) {
                vistaMapa.onStop()
            }

            vistaMapa.onDestroy()
        }
    }


    // CONFIGURAR EL MAPA

    LaunchedEffect(vistaMapa) {

        vistaMapa.getMapAsync { mapaRecibido ->

            mapa = mapaRecibido

            mapaRecibido.setStyle(
                Style.Builder().fromUri(
                    "https://tiles.openfreemap.org/styles/liberty"
                )
            ) {

                mapaListo = true

                mapaRecibido.uiSettings
                    .isCompassEnabled = true

                mapaRecibido.uiSettings
                    .isZoomGesturesEnabled = true

                mapaRecibido.uiSettings
                    .isScrollGesturesEnabled = true
            }
        }
    }


    // AGREGAR LOS MARCADORES

    LaunchedEffect(gasolineras, ubicacion, mapaListo) {

        val mapaActual = mapa

        if (mapaActual != null && mapaListo) {

            mapaActual.clear()

            val marcadores =
                mutableListOf<MarkerOptions>()

            val posiciones =
                mutableListOf<LatLng>()

            for (gasolinera in gasolineras) {

                val posicion = LatLng(
                    gasolinera.latitud,
                    gasolinera.longitud
                )

                posiciones.add(posicion)

                val informacion =
                    "Regular: ${formatoPrecio(gasolinera.regular)}\n" +
                            "Premium: ${formatoPrecio(gasolinera.premium)}\n" +
                            "Diésel: ${formatoPrecio(gasolinera.diesel)}"

                marcadores.add(

                    MarkerOptions()
                        .position(posicion)
                        .title(gasolinera.nombre)
                        .snippet(informacion)
                )
            }


            // AGREGAR MARCADOR DEL USUARIO

            if (ubicacion != null) {

                val posicionUsuario = LatLng(
                    ubicacion.latitude,
                    ubicacion.longitude
                )

                posiciones.add(posicionUsuario)

                marcadores.add(

                    MarkerOptions()
                        .position(posicionUsuario)
                        .title("Mi ubicación")
                        .snippet("Te encuentras aquí")
                )
            }

            mapaActual.addMarkers(marcadores)
            mapaActual.setOnMarkerClickListener { marcador ->
                val estacion = gasolineras.firstOrNull {
                    it.latitud == marcador.position.latitude &&
                            it.longitud == marcador.position.longitude && it.nombre == marcador.title
                }
                if (estacion != null) {
                    seleccionada = estacion
                    true
                } else false
            }


            // CENTRAR EL MAPA

            if (posiciones.isEmpty()) {

                mapaActual.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(23.6345, -102.5528),
                        4.5
                    )
                )

            } else if (posiciones.distinct().size == 1) {

                mapaActual.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        posiciones.first(),
                        14.0
                    )
                )

            } else {

                val limites =
                    LatLngBounds.Builder()

                for (posicion in posiciones) {

                    limites.include(posicion)
                }

                vistaMapa.post {

                    mapaActual.moveCamera(

                        CameraUpdateFactory.newLatLngBounds(
                            limites.build(),
                            60
                        )
                    )
                }
            }
        }
    }


    // MOSTRAR MAPA EN JETPACK COMPOSE

    AndroidView(
        factory = {
            vistaMapa
        },
        modifier = modifier
    )
    seleccionada?.let { estacion ->
        AlertDialog(onDismissRequest = { seleccionada = null },
            title = { Text(estacion.nombre) },
            text = {
                Column {
                    Text("Regular: ${formatoPrecio(estacion.regular)}")
                    Text("Premium: ${formatoPrecio(estacion.premium)}")
                    Text("Diésel: ${formatoPrecio(estacion.diesel)}")
                    BotonComoLlegar(estacion.latitud, estacion.longitud)
                }
            }, confirmButton = { TextButton(onClick = { seleccionada = null }) { Text("Cerrar") } })
    }
}


// FORMATEAR LOS PRECIOS

private fun formatoPrecio(precio: Double?): String {

    if (precio == null) {

        return "Sin precio"
    }

    return "$" + String.format(
        Locale.US,
        "%.2f",
        precio
    )
}