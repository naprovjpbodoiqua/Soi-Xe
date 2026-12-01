package com.namanh.soxe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.namanh.soxe.data.LocationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import java.util.Locale

private val GoogleMaps2D = object : OnlineTileSourceBase(
    "GoogleMaps2D",
    0,
    20,
    256,
    ".png",
    arrayOf(
        "https://mt0.google.com/vt/lyrs=m&hl=vi",
        "https://mt1.google.com/vt/lyrs=m&hl=vi",
        "https://mt2.google.com/vt/lyrs=m&hl=vi",
        "https://mt3.google.com/vt/lyrs=m&hl=vi"
    )
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        return "$baseUrl&x=${MapTileIndex.getX(pMapTileIndex)}&y=${MapTileIndex.getY(pMapTileIndex)}&z=${MapTileIndex.getZoom(pMapTileIndex)}"
    }
}

@Composable
fun DrivvoMapPickerDialog(
    initialLat: Double?,
    initialLng: Double?,
    onDismiss: () -> Unit,
    onConfirm: (Double, Double, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pickedLat by remember { mutableDoubleStateOf(initialLat ?: 21.028511) }
    var pickedLng by remember { mutableDoubleStateOf(initialLng ?: 105.804817) }
    var addressText by remember { mutableStateOf("Đang xác định vị trí...") }
    var resolveJob by remember { mutableStateOf<Job?>(null) }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(GoogleMaps2D)
            setMultiTouchControls(true)
            controller.setZoom(16.5)
            controller.setCenter(GeoPoint(pickedLat, pickedLng))
        }
    }

    fun scheduleAddressLookup(lat: Double, lng: Double) {
        resolveJob?.cancel()
        resolveJob = scope.launch {
            delay(250)
            addressText = LocationHelper.resolveAddressPublic(context, lat, lng)
        }
    }

    DisposableEffect(mapView) {
        val listener = DelayedMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                val center = mapView.mapCenter
                pickedLat = center.latitude
                pickedLng = center.longitude
                scheduleAddressLookup(center.latitude, center.longitude)
                return true
            }

            override fun onZoom(event: ZoomEvent?): Boolean {
                val center = mapView.mapCenter
                pickedLat = center.latitude
                pickedLng = center.longitude
                return true
            }
        }, 300L)

        mapView.addMapListener(listener)
        mapView.onResume()
        onDispose {
            mapView.removeMapListener(listener)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(Unit) {
        if (initialLat == null || initialLng == null) {
            val loc = LocationHelper.getCurrentLocation(context)
            if (loc != null) {
                pickedLat = loc.latitude
                pickedLng = loc.longitude
                addressText = loc.addressLabel
                mapView.controller.animateTo(GeoPoint(loc.latitude, loc.longitude))
            } else {
                addressText = "Kéo bản đồ để chọn vị trí"
            }
        } else {
            addressText = LocationHelper.resolveAddressPublic(context, initialLat, initialLng)
        }
    }

    var isConfirming by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 12.dp,
                color = Color.White
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar (Figma clean light header with icon badge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DrivvoColors.BluePrimary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, tint = DrivvoColors.BluePrimary)
                    }
                    Text(
                        "Kéo bản đồ để chọn vị trí",
                        color = DrivvoColors.TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng", tint = DrivvoColors.TextSecondary)
                    }
                }
                HorizontalDivider(color = DrivvoColors.Divider)

                // Native Map with Fixed Center Pin
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AndroidView(
                        factory = { mapView },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Fixed Center Pin (tip touches exact map center)
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Ghim vị trí",
                        tint = DrivvoColors.ExpenseOrange,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = (-22).dp)
                            .size(44.dp)
                    )

                    // Small center shadow dot
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                    )

                    // Re-center GPS button
                    FloatingActionButton(
                        onClick = {
                            scope.launch {
                                addressText = "Đang lấy GPS..."
                                val loc = LocationHelper.getCurrentLocation(context)
                                if (loc != null) {
                                    pickedLat = loc.latitude
                                    pickedLng = loc.longitude
                                    addressText = loc.addressLabel
                                    mapView.controller.animateTo(GeoPoint(loc.latitude, loc.longitude))
                                } else {
                                    addressText = "Không lấy được GPS"
                                }
                            }
                        },
                        containerColor = Color.White,
                        contentColor = DrivvoColors.BluePrimary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp)
                            .size(46.dp)
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Về vị trí của tôi")
                    }
                }

                // Bottom Address & Confirm Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        addressText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2
                    )
                    Text(
                        String.format(Locale.US, "Tọa độ: %.5f, %.5f", pickedLat, pickedLng),
                        style = MaterialTheme.typography.labelSmall,
                        color = DrivvoColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) { Text("Huỷ") }
                        Button(
                            enabled = !isConfirming,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.4f).height(44.dp),
                            onClick = {
                                isConfirming = true
                                scope.launch {
                                    val finalAddr = LocationHelper.resolveAddressPublic(context, pickedLat, pickedLng)
                                    onConfirm(pickedLat, pickedLng, finalAddr)
                                }
                            }
                        ) {
                            Text(if (isConfirming) "Đang lưu..." else "Xác nhận vị trí")
                        }
                    }
                }
            }
        }
        }
    }
}
