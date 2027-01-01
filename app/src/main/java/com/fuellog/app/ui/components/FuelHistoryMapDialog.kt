package com.fuellog.app.ui.components

import android.view.MotionEvent
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.ui.i18n.LocalStrings
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.util.Locale
import kotlin.math.abs

/**
 * Native Android osmdroid OpenStreetMap Fuel & EV History Map (zero WebView).
 * Plots every valid geotagged refill/charge entry as native color-coded markers with tap details.
 */
@Composable
fun FuelHistoryMapDialog(
    fuelEntries: List<FuelEntry>,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val context = LocalContext.current

    val pinnedEntries = remember(fuelEntries) {
        fuelEntries.filter { e ->
            val lat = e.latitude
            val lng = e.longitude
            lat != null && lng != null &&
                lat in -90.0..90.0 && lng in -180.0..180.0 &&
                (abs(lat) > 0.0001 || abs(lng) > 0.0001)
        }
    }
    val cheapest = remember(pinnedEntries) {
        pinnedEntries.minByOrNull { it.pricePerLiter }
    }

    var selectedEntry by remember { mutableStateOf<FuelEntry?>(pinnedEntries.firstOrNull()) }
    var layerStyle by remember { mutableStateOf(OsmMapHelper.MapLayerStyle.STREET) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            mapViewRef?.onPause()
            mapViewRef?.onDetach()
            mapViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        IosGlassModalCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Map,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isTh) "แผนที่ประวัติปั๊ม / จุดชาร์จ" else "Fuel & EV History Map",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTh) {
                                    "พบ ${pinnedEntries.size} จุดที่ปักหมุดไว้ (OpenStreetMap)"
                                } else {
                                    "${pinnedEntries.size} mapped locations (OpenStreetMap)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                if (cheapest != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val u = if (cheapest.fuelType.isElectric) "฿/kWh" else "฿/ล."
                        Text(
                            text = if (isTh) {
                                String.format(Locale.US, "ถูกสุดที่เคยเติม: %s (%.2f %s)", cheapest.stationName.ifBlank { "-" }, cheapest.pricePerLiter, u)
                            } else {
                                String.format(Locale.US, "Best price: %s (%.2f %s)", cheapest.stationName.ifBlank { "-" }, cheapest.pricePerLiter, u)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (pinnedEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isTh) {
                                "ยังไม่มีรายการที่ปักหมุดตำแหน่ง\nลองเลือกตำแหน่งบนแผนที่ตอนบันทึกเติมน้ำมันหรือชาร์จ EV"
                            } else {
                                "No geotagged refills yet.\nPin a station on the map when logging fuel or EV charges."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                OsmMapHelper.ensureInitialized(ctx)
                                MapView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    setTileSource(OsmMapHelper.tileSourceFor(layerStyle))
                                    setMultiTouchControls(true)
                                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                                    setOnTouchListener { v, event ->
                                        if (event.action == MotionEvent.ACTION_DOWN ||
                                            event.action == MotionEvent.ACTION_MOVE
                                        ) {
                                            v.parent?.requestDisallowInterceptTouchEvent(true)
                                        }
                                        false
                                    }

                                    val fuelPinIcon = OsmMapHelper.createPinDrawable(ctx, 0xFF10B981.toInt(), 24)
                                    val evPinIcon = OsmMapHelper.createPinDrawable(ctx, 0xFF007AFF.toInt(), 24)

                                    val points = mutableListOf<GeoPoint>()
                                    pinnedEntries.forEach { entry ->
                                        val gp = GeoPoint(entry.latitude!!, entry.longitude!!)
                                        points.add(gp)
                                        val marker = Marker(this).apply {
                                            position = gp
                                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                            icon = if (entry.fuelType.isElectric) evPinIcon else fuelPinIcon
                                            title = entry.stationName.ifBlank { strings.fuelTypeLabel(entry.fuelType) }
                                            setOnMarkerClickListener { _, _ ->
                                                selectedEntry = entry
                                                controller.animateTo(gp)
                                                true
                                            }
                                        }
                                        overlays.add(marker)
                                    }

                                    if (points.size == 1) {
                                        controller.setZoom(15.0)
                                        controller.setCenter(points.first())
                                    } else if (points.size > 1) {
                                        controller.setZoom(11.0)
                                        controller.setCenter(points.first())
                                        post {
                                            runCatching {
                                                val box = BoundingBox.fromGeoPoints(points)
                                                zoomToBoundingBox(box, false, 64)
                                            }
                                        }
                                    }
                                    onResume()
                                    mapViewRef = this
                                }
                            },
                            update = { mapView ->
                                val desired = OsmMapHelper.tileSourceFor(layerStyle)
                                if (mapView.tileProvider.tileSource.name() != desired.name()) {
                                    mapView.setTileSource(desired)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Map Layer Cycle Toggle (ESRI Street -> OSM -> Satellite)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { layerStyle = layerStyle.next() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = when (layerStyle) {
                                        OsmMapHelper.MapLayerStyle.STREET -> if (isTh) "แผนที่" else "Street"
                                        OsmMapHelper.MapLayerStyle.OSM -> "OSM"
                                        OsmMapHelper.MapLayerStyle.SATELLITE -> if (isTh) "ดาวเทียม" else "Satellite"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Selected Pin Detail Card
                    selectedEntry?.let { sel ->
                        Spacer(Modifier.height(10.dp))
                        val unit = if (sel.fuelType.isElectric) "฿/kWh" else "฿/ล."
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (sel.latitude != null && sel.longitude != null) {
                                        openLocationInMaps(context, sel.latitude, sel.longitude, sel.stationName)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sel.stationName.ifBlank { strings.fuelTypeLabel(sel.fuelType) },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${strings.formatDate(sel.timestamp)} • ${String.format(Locale.US, "%.2f %s", sel.pricePerLiter, unit)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = strings.formatCurrency(sel.totalCost),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isTh) "นำทาง ↗" else "Maps ↗",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
