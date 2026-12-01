// La API de marcadores (MarkerOptions/IconFactory) está marcada como obsoleta en MapLibre 11,
// pero sigue funcionando y es la forma más sencilla de dibujar marcadores con clic.
@file:Suppress("DEPRECATION")

package mx.edu.utez.parkalert.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.repository.GeoPoint
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Emerald600
import mx.edu.utez.parkalert.ui.theme.Slate900
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.Icon
import org.maplibre.android.annotations.IconFactory
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

/** Estilo de mapa gratuito (OpenStreetMap vía OpenFreeMap), no requiere API key. */
private const val MAP_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val DEFAULT_ZOOM = 15.5

/**
 * Mapa interactivo (MapLibre) con un marcador por estacionamiento
 * y la ubicación GPS del usuario.
 */
@Composable
fun ParkingMapView(
    parkings: List<Parking>,
    userLocation: GeoPoint?,
    selectedId: Long?,
    onParkingClick: (Parking) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnClick by rememberUpdatedState(onParkingClick)

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(null) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleLoaded by remember { mutableStateOf(false) }
    var cameraCentered by remember { mutableStateOf(false) }
    val markerParkings = remember { mutableMapOf<Long, Parking>() }

    // Ciclo de vida del MapView ligado al de la pantalla
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val state = lifecycleOwner.lifecycle.currentState
            if (state.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (state.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { mapLibreMap ->
            mapLibreMap.uiSettings.isCompassEnabled = true
            mapLibreMap.setOnMarkerClickListener { marker ->
                markerParkings[marker.id]?.let { currentOnClick(it) }
                true
            }
            mapLibreMap.setStyle(MAP_STYLE_URL) { styleLoaded = true }
            map = mapLibreMap
        }
    }

    // Centrar la cámara la primera vez que hay ubicación
    LaunchedEffect(map, userLocation) {
        val m = map ?: return@LaunchedEffect
        val target = userLocation ?: parkings.firstOrNull()?.let { GeoPoint(it.lat, it.lng) } ?: return@LaunchedEffect
        if (!cameraCentered) {
            m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(target.lat, target.lng), DEFAULT_ZOOM))
            cameraCentered = true
        }
    }

    // Llevar la cámara al estacionamiento seleccionado
    LaunchedEffect(map, selectedId) {
        val m = map ?: return@LaunchedEffect
        val selected = parkings.firstOrNull { it.id == selectedId } ?: return@LaunchedEffect
        if (cameraCentered) {
            m.animateCamera(CameraUpdateFactory.newLatLng(LatLng(selected.lat, selected.lng)), 400)
        }
    }

    // Dibujar marcadores cada vez que cambian los datos
    LaunchedEffect(map, styleLoaded, parkings, userLocation, selectedId) {
        val m = map ?: return@LaunchedEffect
        if (!styleLoaded) return@LaunchedEffect
        m.clear()
        markerParkings.clear()
        val iconFactory = IconFactory.getInstance(context)
        parkings.forEach { parking ->
            val icon = markerIcon(context, iconFactory, parking, parking.id == selectedId)
            val marker = m.addMarker(
                MarkerOptions()
                    .position(LatLng(parking.lat, parking.lng))
                    .title(parking.title)
                    .icon(icon)
            )
            markerParkings[marker.id] = parking
        }
        userLocation?.let {
            m.addMarker(
                MarkerOptions()
                    .position(LatLng(it.lat, it.lng))
                    .title("Tú estás aquí")
                    .icon(iconFactory.fromBitmap(userLocationBitmap(context)))
            )
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

// ---------------------------------------------------------------------
// Íconos de los marcadores dibujados con Canvas
// ---------------------------------------------------------------------
private fun markerIcon(context: Context, factory: IconFactory, parking: Parking, selected: Boolean): Icon {
    val color = when {
        selected -> Slate900
        parking.isStreet -> Emerald600
        else -> Blue600
    }.toArgb()
    val label = "P  " + formatShortPrice(parking.billingType, parking.price)
    return factory.fromBitmap(pillBitmap(context, label, color))
}

/** Globo con texto y una pequeña punta hacia abajo. */
private fun pillBitmap(context: Context, text: String, color: Int): Bitmap {
    val density = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
        textSize = 12 * density
        typeface = Typeface.DEFAULT_BOLD
    }
    val paddingH = 10 * density
    val height = 26 * density
    val pointer = 6 * density
    val stroke = 2 * density
    val width = textPaint.measureText(text) + paddingH * 2

    val bitmap = Bitmap.createBitmap(
        (width + stroke * 2).toInt(),
        (height + pointer + stroke * 2).toInt(),
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    val rect = RectF(stroke, stroke, stroke + width, stroke + height)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = stroke
    }
    val pointerPath = Path().apply {
        moveTo(rect.centerX() - pointer, rect.bottom - 1)
        lineTo(rect.centerX(), rect.bottom + pointer)
        lineTo(rect.centerX() + pointer, rect.bottom - 1)
        close()
    }
    canvas.drawRoundRect(rect, height / 2, height / 2, fill)
    canvas.drawRoundRect(rect, height / 2, height / 2, border)
    canvas.drawPath(pointerPath, fill)
    val baseline = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2
    canvas.drawText(text, rect.left + paddingH, baseline, textPaint)
    return bitmap
}

/** Punto azul con borde blanco para la ubicación del usuario. */
private fun userLocationBitmap(context: Context): Bitmap {
    val density = context.resources.displayMetrics.density
    val size = (22 * density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = size / 2f
    canvas.drawCircle(center, center, center, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Blue600.copy(alpha = 0.3f).toArgb()
    })
    canvas.drawCircle(center, center, center * 0.6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    })
    canvas.drawCircle(center, center, center * 0.45f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Blue600.toArgb()
    })
    return bitmap
}
