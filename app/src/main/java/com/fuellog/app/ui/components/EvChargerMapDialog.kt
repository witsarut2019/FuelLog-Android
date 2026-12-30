package com.fuellog.app.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.ui.i18n.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class EvStationPin(
    val name: String,
    val brand: String,
    val powerInfo: String,
    val lat: Double,
    val lng: Double,
    val distanceKm: Double
)

/**
 * Feature 10: Real-Time Thailand EV Charging Station Map (Native osmdroid, zero WebView)
 * with Thai EV brand filters (PluZ, EA Anywhere, PEA VOLTA, EleXA, Tesla) + EV Route Stop Planner.
 */
@Composable
fun EvChargerMapDialog(
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var centerLat by remember { mutableDoubleStateOf(13.7563) }
    var centerLng by remember { mutableDoubleStateOf(100.5018) }
    var layerStyle by remember { mutableStateOf(OsmMapHelper.MapLayerStyle.STREET) }
    var selectedBrand by remember { mutableStateOf("ALL") }
    var stations by remember { mutableStateOf<List<EvStationPin>>(emptyList()) }
    var selectedStation by remember { mutableStateOf<EvStationPin?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    // EV Route Planner fields
    var tripDistanceKm by remember { mutableStateOf("420") }
    var batteryKwh by remember { mutableStateOf("60") }
    var startSocPct by remember { mutableStateOf("80") }
    var consumptionKwhPer100 by remember { mutableStateOf("15.5") }
    var tariffPerKwh by remember { mutableStateOf("7.5") }

    val filteredStations = remember(stations, selectedBrand) {
        if (selectedBrand == "ALL") stations
        else stations.filter {
            val hay = "${it.name} ${it.brand}".lowercase(Locale.ROOT)
            hay.contains(selectedBrand.lowercase(Locale.ROOT))
        }
    }

    fun loadChargersAround(lat: Double, lng: Double) {
        scope.launch {
            isLoading = true
            statusText = if (isTh) "กำลังค้นหาสถานีชาร์จ EV รอบตัว (15 กม.)..." else "Finding EV chargers within 15 km..."
            val fetched = withContext(Dispatchers.IO) { fetchNearbyEvChargers(lat, lng) }
            stations = fetched
            selectedStation = fetched.firstOrNull()
            statusText = if (fetched.isEmpty()) {
                if (isTh) "ไม่พบข้อมูลสถานีชาร์จในรัศมี 15 กม." else "No EV chargers found within 15 km."
            } else {
                if (isTh) "พบ ${fetched.size} สถานีชาร์จ EV ใกล้คุณ" else "Found ${fetched.size} nearby EV stations"
            }
            isLoading = false
        }
    }

    @SuppressLint("MissingPermission")
    fun centerOnGpsAndLoad() {
        scope.launch {
            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (hasFine || hasCoarse) {
                val loc = runCatching {
                    val client = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
                    withTimeoutOrNull(3000L) {
                        suspendCancellableCoroutine<android.location.Location?> { cont ->
                            client.lastLocation
                                .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                        }
                    }
                }.getOrNull()
                if (loc != null) {
                    centerLat = loc.latitude
                    centerLng = loc.longitude
                    mapViewRef?.controller?.animateTo(GeoPoint(centerLat, centerLng))
                }
            }
            loadChargersAround(centerLat, centerLng)
        }
    }

    LaunchedEffect(Unit) {
        centerOnGpsAndLoad()
    }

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
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFF007AFF))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isTh) "สถานีชาร์จ EV & วางแผนเส้นทาง" else "EV Chargers & Route Planner",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTh) "กรอง PluZ / EA / VOLTA / EleXA / Tesla • คำนวณจุดแวะชาร์จ" else "Filter Thai EV networks & estimate charging stops",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                // Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        if (isTh) "⚡ แผนที่จุดชาร์จ" else "⚡ Charger Map",
                        if (isTh) "🛣️ คำนวณจุดแวะชาร์จ" else "🛣️ Route Planner"
                    )
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTab = idx }
                        ) {
                            Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (selectedTab == 0) {
                    // Brand Filter Chips
                    val brands = listOf(
                        "ALL" to (if (isTh) "ทั้งหมด" else "All"),
                        "pluz" to "PTT PluZ",
                        "ea" to "EA Anywhere",
                        "volta" to "PEA VOLTA",
                        "elexa" to "EleXA",
                        "tesla" to "Tesla"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(brands.size) { idx ->
                            val (key, label) = brands[idx]
                            val active = selectedBrand == key
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (active) Color(0xFF007AFF) else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { selectedBrand = key }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Native osmdroid Map
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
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
                                    controller.setZoom(13.0)
                                    controller.setCenter(GeoPoint(centerLat, centerLng))
                                    mapViewRef = this
                                    onResume()
                                }
                            },
                            update = { mapView ->
                                val desired = OsmMapHelper.tileSourceFor(layerStyle)
                                if (mapView.tileProvider.tileSource.name() != desired.name()) {
                                    mapView.setTileSource(desired)
                                }
                                mapView.overlays.clear()
                                val evPin = OsmMapHelper.createPinDrawable(context, 0xFF007AFF.toInt(), 24)
                                filteredStations.forEach { st ->
                                    val m = Marker(mapView).apply {
                                        position = GeoPoint(st.lat, st.lng)
                                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                        icon = evPin
                                        title = st.name
                                        setOnMarkerClickListener { _, _ ->
                                            selectedStation = st
                                            mapView.controller.animateTo(GeoPoint(st.lat, st.lng))
                                            true
                                        }
                                    }
                                    mapView.overlays.add(m)
                                }
                                mapView.invalidate()
                            }
                        )

                        // Layer & GPS Controls
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { centerOnGpsAndLoad() }
                            ) {
                                Box(Modifier.padding(7.dp)) {
                                    Icon(Icons.Filled.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { layerStyle = layerStyle.next() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = when (layerStyle) {
                                            OsmMapHelper.MapLayerStyle.STREET -> if (isTh) "แผนที่" else "Street"
                                            OsmMapHelper.MapLayerStyle.OSM -> "OSM"
                                            OsmMapHelper.MapLayerStyle.SATELLITE -> if (isTh) "ดาวเทียม" else "Sat"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(32.dp)
                            )
                        }
                    }

                    statusText?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }

                    selectedStation?.let { st ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { openLocationInMaps(context, st.lat, st.lng, st.name) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(st.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${st.brand.ifBlank { "EV Charger" }} • ${st.powerInfo} • ${String.format(Locale.US, "%.1f กม.", st.distanceKm)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { openLocationInMaps(context, st.lat, st.lng, st.name) }) {
                                    Text(if (isTh) "นำทาง ↗" else "Maps ↗", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                } else {
                    // Tab 1: EV Route Stop & Charging Cost Planner
                    val dist = tripDistanceKm.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 420.0
                    val batt = batteryKwh.toDoubleOrNull()?.coerceAtLeast(10.0) ?: 60.0
                    val soc = startSocPct.toDoubleOrNull()?.coerceIn(10.0, 100.0) ?: 80.0
                    val cons = consumptionKwhPer100.toDoubleOrNull()?.coerceAtLeast(5.0) ?: 15.5
                    val tariff = tariffPerKwh.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 7.5

                    val totalKwhNeeded = (dist / 100.0) * cons
                    val usableStartKwh = batt * ((soc - 15.0).coerceAtLeast(0.0) / 100.0)
                    val kwhToChargeEnRoute = (totalKwhNeeded - usableStartKwh).coerceAtLeast(0.0)
                    val kwhPerStop = batt * 0.65 // 15% -> 80% fast charge window
                    val stopsNeeded = if (kwhToChargeEnRoute <= 0.0) 0 else ceil(kwhToChargeEnRoute / kwhPerStop).toInt()
                    val estTripCost = totalKwhNeeded * tariff
                    val estChargeMinutes = (kwhToChargeEnRoute / 60.0 * 60.0).toInt() // ~60kW avg DC fast

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = tripDistanceKm,
                                onValueChange = { tripDistanceKm = it },
                                label = { Text(if (isTh) "ระยะทาง (กม.)" else "Distance (km)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = batteryKwh,
                                onValueChange = { batteryKwh = it },
                                label = { Text(if (isTh) "ขนาดแบต (kWh)" else "Battery (kWh)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startSocPct,
                                onValueChange = { startSocPct = it },
                                label = { Text(if (isTh) "แบตเริ่มต้น (%)" else "Start SoC (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = consumptionKwhPer100,
                                onValueChange = { consumptionKwhPer100 = it },
                                label = { Text("kWh/100km") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = tariffPerKwh,
                                onValueChange = { tariffPerKwh = it },
                                label = { Text("฿/kWh") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF007AFF).copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (stopsNeeded == 0) {
                                        if (isTh) "✅ วิ่งถึงปลายทางได้โดยไม่ต้องแวะชาร์จ!" else "✅ Reach destination with 0 charging stops!"
                                    } else {
                                        if (isTh) "⚡ แนะนำแวะชาร์จ DC Fast $stopsNeeded ครั้ง (~$estChargeMinutes นาที)"
                                        else "⚡ Recommended: $stopsNeeded DC Fast stop(s) (~$estChargeMinutes min)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF007AFF)
                                )
                                Text(
                                    text = if (isTh) {
                                        String.format(Locale.US, "พลังงานที่ใช้ทั้งหมด: %.1f kWh • ค่าไฟรวมประมาณ ฿%,.0f (เฉลี่ย ฿%.2f/กม.)", totalKwhNeeded, estTripCost, estTripCost / dist)
                                    } else {
                                        String.format(Locale.US, "Total energy: %.1f kWh • Est. cost ฿%,.0f (฿%.2f/km)", totalKwhNeeded, estTripCost, estTripCost / dist)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun fetchNearbyEvChargers(lat: Double, lng: Double): List<EvStationPin> {
    val query = "[out:json][timeout:8];(node[\"amenity\"=\"charging_station\"](around:15000,$lat,$lng);way[\"amenity\"=\"charging_station\"](around:15000,$lat,$lng););out center 25;"
    val encoded = URLEncoder.encode(query, "UTF-8")
    val urlStr = "https://overpass-api.de/api/interpreter?data=$encoded"
    val body = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = 6000
            readTimeout = 8000
            setRequestProperty("User-Agent", "FuelLogApp/1.0")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode != 200) return@runCatching null
            val maxBytes = 2 * 1024 * 1024
            conn.inputStream.use { input ->
                val buf = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val r = input.read(buf)
                    if (r == -1) break
                    total += r
                    if (total > maxBytes) return@use null
                    out.write(buf, 0, r)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull() ?: return emptyList()

    return runCatching {
        val root = JSONObject(body)
        val arr = root.optJSONArray("elements") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val el = arr.getJSONObject(i)
                val tags = el.optJSONObject("tags") ?: continue
                val elLat = if (el.has("lat")) el.getDouble("lat") else el.optJSONObject("center")?.optDouble("lat") ?: continue
                val elLng = if (el.has("lon")) el.getDouble("lon") else el.optJSONObject("center")?.optDouble("lon") ?: continue
                val brand = tags.optString("brand").ifBlank { tags.optString("operator") }
                val name = tags.optString("name:th").ifBlank {
                    tags.optString("name").ifBlank { brand.ifBlank { "EV Charging Station" } }
                }
                val outputPower = tags.optString("socket:type2_combo:output")
                    .ifBlank { tags.optString("socket:chademo:output") }
                    .ifBlank { tags.optString("socket:type2:output") }
                    .ifBlank { "DC / AC" }
                val distKm = haversineKmEv(lat, lng, elLat, elLng)
                add(EvStationPin(name = name, brand = brand, powerInfo = outputPower, lat = elLat, lng = elLng, distanceKm = distKm))
            }
        }.sortedBy { it.distanceKm }
    }.getOrDefault(emptyList())
}

private fun haversineKmEv(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}
