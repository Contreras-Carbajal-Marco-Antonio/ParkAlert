package mx.edu.utez.parkalert.ui.components

import android.content.Context
import android.location.Address
import android.location.Geocoder
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import mx.edu.utez.parkalert.data.repository.GeoPoint
import mx.edu.utez.parkalert.ui.theme.Blue600
import mx.edu.utez.parkalert.ui.theme.Rose600
import mx.edu.utez.parkalert.ui.theme.Slate100
import mx.edu.utez.parkalert.ui.theme.Slate200
import mx.edu.utez.parkalert.ui.theme.Slate500
import mx.edu.utez.parkalert.ui.theme.Slate900
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import java.util.Locale
import kotlin.coroutines.resume

private const val PREVIEW_ZOOM = 16.0
private const val PICKER_ZOOM = 17.0

/**
 * Vista previa (no interactiva) de la ubicación elegida, con el pin al centro.
 * Al tocarla se abre el selector a pantalla completa.
 */
@Composable
fun LocationPreview(
    location: GeoPoint?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val address by produceState<String?>(initialValue = null, location) {
        value = location?.let { reverseGeocode(context, it) }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, Slate200, RoundedCornerShape(18.dp))
                .background(Slate100)
        ) {
            if (location != null) {
                // textureMode: el mapa está dentro de un formulario con scroll
                val mapView = rememberMapViewWithLifecycle(textureMode = true)
                var map by remember { mutableStateOf<MapLibreMap?>(null) }
                LaunchedEffect(mapView) {
                    mapView.getMapAsync { m ->
                        m.uiSettings.setAllGesturesEnabled(false)
                        m.uiSettings.isCompassEnabled = false
                        m.setStyle(MAP_STYLE_URL)
                        map = m
                    }
                }
                LaunchedEffect(map, location) {
                    map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(location.lat, location.lng), PREVIEW_ZOOM))
                }
                AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
                MapPin(lifted = false, modifier = Modifier.align(Alignment.Center))
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Slate500, modifier = Modifier.size(32.dp))
                    Text("Toca para elegir la ubicación", fontSize = 12.sp, color = Slate500, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.EditLocationAlt, contentDescription = null, tint = Blue600, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (location == null) "Elegir en el mapa" else "Ajustar en el mapa",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Blue600
                    )
                }
            }

            // Capa que recibe el toque (el mapa de la vista previa no es interactivo)
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(onClick = onClick)
            )
        }

        if (location != null) {
            Text(
                address ?: formatCoordinates(location),
                fontSize = 11.sp,
                color = Slate500,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Selector a pantalla completa estilo Google Maps: el pin queda fijo al centro
 * y el usuario mueve el mapa (o toca un punto) para colocarlo.
 *
 * @param onLocateMe lee el GPS; devuelve null si no hay permiso o está apagado.
 */
@Composable
fun LocationPickerDialog(
    initial: GeoPoint,
    onLocateMe: suspend () -> GeoPoint?,
    onConfirm: (GeoPoint) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val mapView = rememberMapViewWithLifecycle()
        var map by remember { mutableStateOf<MapLibreMap?>(null) }
        var target by remember { mutableStateOf(initial) }
        var isMoving by remember { mutableStateOf(false) }
        var isLocating by remember { mutableStateOf(false) }
        var locateFailed by remember { mutableStateOf(false) }

        LaunchedEffect(mapView) {
            mapView.getMapAsync { m ->
                m.uiSettings.isCompassEnabled = true
                m.uiSettings.isRotateGesturesEnabled = false
                m.setStyle(MAP_STYLE_URL)
                m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(initial.lat, initial.lng), PICKER_ZOOM))
                m.addOnCameraMoveStartedListener { isMoving = true }
                m.addOnCameraIdleListener {
                    m.cameraPosition.target?.let { target = GeoPoint(it.latitude, it.longitude) }
                    isMoving = false
                }
                // Tocar un punto lleva el pin hasta ahí
                m.addOnMapClickListener { point ->
                    m.animateCamera(CameraUpdateFactory.newLatLng(point), 300)
                    true
                }
                map = m
            }
        }

        // Dirección aproximada del punto donde está el pin
        val address by produceState<String?>(initialValue = null, target, isMoving) {
            value = null
            if (isMoving) return@produceState
            delay(250)
            value = reverseGeocode(context, target)
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(Color.White)
        ) {
            AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
            MapPin(lifted = isMoving, modifier = Modifier.align(Alignment.Center))

            // Barra superior: regresar + instrucción
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(12.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar", tint = Slate900)
                }
                Spacer(Modifier.width(10.dp))
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White, shadowElevation = 4.dp) {
                    Text(
                        "Mueve el mapa o toca un punto para colocar el pin",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate900
                    )
                }
            }

            // Parte inferior: "Mi ubicación" + dirección + confirmar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(12.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        if (isLocating) return@SmallFloatingActionButton
                        scope.launch {
                            isLocating = true
                            val gps = onLocateMe()
                            isLocating = false
                            locateFailed = gps == null
                            gps?.let {
                                map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.lat, it.lng), PICKER_ZOOM), 500)
                            }
                        }
                    },
                    containerColor = Color.White
                ) {
                    if (isLocating) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = "Mi ubicación", tint = Blue600)
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Rose600, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Ubicación del estacionamiento", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Slate900)
                                Text(
                                    when {
                                        isMoving -> "Moviendo el pin..."
                                        address != null -> address!!
                                        else -> formatCoordinates(target)
                                    },
                                    fontSize = 12.sp,
                                    color = Slate500,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (locateFailed) {
                                    Text(
                                        "No se pudo leer tu ubicación. Revisa el permiso y el GPS.",
                                        fontSize = 11.sp,
                                        color = Rose600
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = { onConfirm(target) },
                            enabled = !isMoving,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("Confirmar ubicación", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/** Pin rojo cuya punta marca el centro exacto; se "levanta" mientras se mueve el mapa. */
@Composable
private fun MapPin(lifted: Boolean, modifier: Modifier = Modifier) {
    val pinSize = 46.dp
    val lift: Dp by animateDpAsState(if (lifted) 10.dp else 0.dp, label = "pinLift")
    Box(modifier, contentAlignment = Alignment.Center) {
        // Sombra en el punto exacto
        Box(
            Modifier
                .size(width = 10.dp, height = 4.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.3f))
        )
        Icon(
            Icons.Default.LocationOn,
            contentDescription = "Ubicación elegida",
            tint = Rose600,
            // El ícono se sube media altura para que la punta quede en el centro
            modifier = Modifier
                .size(pinSize)
                .offset(y = -(pinSize / 2) - lift + 4.dp)
        )
    }
}

private fun formatCoordinates(point: GeoPoint): String =
    String.format(Locale.US, "%.5f, %.5f", point.lat, point.lng)

/** Dirección aproximada de un punto (Geocoder de Android). Null si no está disponible. */
internal suspend fun reverseGeocode(context: Context, point: GeoPoint): String? {
    if (!Geocoder.isPresent()) return null
    return suspendCancellableCoroutine { continuation ->
        try {
            Geocoder(context, Locale.forLanguageTag("es-MX")).getFromLocation(
                point.lat,
                point.lng,
                1,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        if (continuation.isActive) continuation.resume(addresses.firstOrNull()?.getAddressLine(0))
                    }

                    override fun onError(errorMessage: String?) {
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
            )
        } catch (_: Exception) {
            if (continuation.isActive) continuation.resume(null)
        }
    }
}
