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
import org.maplibre.android.annotations.Marker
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
 *
 * La cámara sigue al usuario mientras se mueve. Si el usuario arrastra el mapa o toca un lugar,
 * deja de seguirlo hasta que se pide volver a centrar ([recenterRequest] cambia).
 *
 * @param selectedId lugar resaltado en el mapa.
 * @param focusedId lugar que el usuario tocó; la cámara se mueve hacia él.
 */
@Composable
fun ParkingMapView(
    parkings: List<Parking>,
    userLocation: GeoPoint?,
    selectedId: Long?,
    focusedId: Long?,
    recenterRequest: Int,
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
    var followUser by remember { mutableStateOf(true) }
    val markerParkings = remember { mutableMapOf<Long, Parking>() }
    val parkingMarkers = remember { mutableListOf<Marker>() }
    var userMarker by remember { mutableStateOf<Marker?>(null) }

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
            // Si el usuario arrastra el mapa, se deja de seguir su ubicación
            mapLibreMap.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) followUser = false
            }
            mapLibreMap.setOnMarkerClickListener { marker ->
                markerParkings[marker.id]?.let { currentOnClick(it) }
                true
            }
            mapLibreMap.setStyle(MAP_STYLE_URL) { styleLoaded = true }
            map = mapLibreMap
        }
    }

    // Primera vez: centrar en el usuario (o en el primer lugar si no hay GPS).
    // Después, mientras se siga al usuario, la cámara lo acompaña al moverse.
    LaunchedEffect(map, userLocation, parkings.isEmpty()) {
        val m = map ?: return@LaunchedEffect
        if (!cameraCentered) {
            val target = userLocation ?: parkings.firstOrNull()?.let { GeoPoint(it.lat, it.lng) }
                ?: return@LaunchedEffect
            m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(target.lat, target.lng), DEFAULT_ZOOM))
            // Si se centró en un lugar por falta de GPS, se centra en el usuario cuando llegue su ubicación
            cameraCentered = userLocation != null
        } else if (followUser && userLocation != null) {
            m.animateCamera(CameraUpdateFactory.newLatLng(LatLng(userLocation.lat, userLocation.lng)), 600)
        }
    }

    // Botón de actualizar: volver a centrar en el usuario y seguirlo de nuevo
    LaunchedEffect(map, recenterRequest) {
        val m = map ?: return@LaunchedEffect
        if (recenterRequest == 0) return@LaunchedEffect
        followUser = true
        val location = userLocation ?: return@LaunchedEffect
        m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(location.lat, location.lng), DEFAULT_ZOOM), 500)
        cameraCentered = true
    }

    // Llevar la cámara al lugar que el usuario tocó
    LaunchedEffect(map, focusedId) {
        val m = map ?: return@LaunchedEffect
        val focused = parkings.firstOrNull { it.id == focusedId } ?: return@LaunchedEffect
        followUser = false
        m.animateCamera(CameraUpdateFactory.newLatLng(LatLng(focused.lat, focused.lng)), 400)
    }

    // Marcadores de los estacionamientos: se redibujan solo cuando cambian los lugares o la selección
    LaunchedEffect(map, styleLoaded, parkings, selectedId) {
        val m = map ?: return@LaunchedEffect
        if (!styleLoaded) return@LaunchedEffect
        parkingMarkers.forEach { m.removeMarker(it) }
        parkingMarkers.clear()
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
            parkingMarkers += marker
            markerParkings[marker.id] = parking
        }
    }

    // Punto azul del usuario: se mueve sin redibujar los demás marcadores
    LaunchedEffect(map, styleLoaded, userLocation) {
        val m = map ?: return@LaunchedEffect
        if (!styleLoaded) return@LaunchedEffect
        val location = userLocation ?: return@LaunchedEffect
        val position = LatLng(location.lat, location.lng)
        val marker = userMarker
        if (marker == null) {
            userMarker = m.addMarker(
                MarkerOptions()
                    .position(position)
                    .title("Tú estás aquí")
                    .icon(IconFactory.getInstance(context).fromBitmap(userLocationBitmap(context)))
            )
        } else {
            marker.position = position
            m.updateMarker(marker)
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
