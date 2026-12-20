package com.fuellog.app.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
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
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class PickedLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

private data class PlaceSearchResult(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double,
    val distanceMeters: Double? = null
)

/**
 * Opens saved coordinates in Google Maps or default map app (with browser fallback).
 */
fun openLocationInMaps(
    context: Context,
    latitude: Double,
    longitude: Double,
    label: String = ""
) {
    val encoded = Uri.encode(label.ifBlank { "FuelLog Location" })
    val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encoded)")
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
    if (mapIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(mapIntent)
    } else {
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
    }
}

/**
 * Interactive Map Location Picker powered by OpenStreetMap + Leaflet (no API key required):
 * - Tap or drag pin anywhere on map
 * - Search places / gas stations via OpenStreetMap Nominatim (Thailand biased)
 * - Grab current GPS location via Android LocationManager
 * - Discover nearby gas stations within 3 km via Overpass API
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LocationPickerDialog(
    initialName: String = "",
    initialLatitude: Double? = null,
    initialLongitude: Double? = null,
    isFuelStationMode: Boolean = true,
    onConfirm: (PickedLocation) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val scope = rememberCoroutineScope()

    // Default to Bangkok center if no previous coordinate
    var selectedLat by remember { mutableDoubleStateOf(initialLatitude ?: 13.7563) }
    var selectedLng by remember { mutableDoubleStateOf(initialLongitude ?: 100.5018) }
    var placeName by remember { mutableStateOf(initialName) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun moveMapTo(lat: Double, lng: Double, zoom: Int = 16) {
        selectedLat = lat
        selectedLng = lng
        val js = String.format(Locale.US, "if (window.setPin) window.setPin(%.7f, %.7f, %d);", lat, lng, zoom)
        webViewRef?.evaluateJavascript(js, null)
    }

    fun showNearbyPinsOnMap(stations: List<PlaceSearchResult>) {
        val jsonArr = JSONArray()
        stations.forEach { st ->
            jsonArr.put(
                JSONObject().apply {
                    put("name", st.name)
                    put("lat", st.lat)
                    put("lng", st.lng)
                }
            )
        }
        val escaped = JSONObject.quote(jsonArr.toString())
        webViewRef?.evaluateJavascript("if (window.setNearbyPins) window.setNearbyPins(JSON.parse($escaped));", null)
    }

    fun triggerSearch() {
        val q = searchQuery.trim()
        if (q.isBlank()) return
        scope.launch {
            isSearching = true
            statusMessage = null
            val results = withContext(Dispatchers.IO) {
                searchNominatimPlaces(q)
            }
            searchResults = results
            if (results.isEmpty()) {
                statusMessage = if (isTh) "ไม่พบสถานที่ที่ค้นหา" else "No matching places found"
            }
            isSearching = false
        }
    }

    fun triggerNearbyGasStations(lat: Double = selectedLat, lng: Double = selectedLng) {
        scope.launch {
            isSearching = true
            statusMessage = if (isTh) "กำลังค้นหาปั๊มน้ำมันใกล้เคียง..." else "Finding nearby gas stations..."
            val stations = withContext(Dispatchers.IO) {
                fetchNearbyGasStations(lat, lng)
            }
            searchResults = stations
            showNearbyPinsOnMap(stations)
            statusMessage = if (stations.isEmpty()) {
                if (isTh) "ไม่พบปั๊มน้ำมันในระยะ 3 กม. ลองแตะปักหมุดบนแผนที่" else "No gas stations within 3 km. Tap the map to drop a pin."
            } else {
                if (isTh) "พบ ${stations.size} ปั๊มน้ำมันใกล้เคียง แตะเพื่อเลือก" else "Found ${stations.size} nearby gas stations"
            }
            isSearching = false
        }
    }

    fun fetchCurrentGpsLocation() {
        scope.launch {
            isSearching = true
            statusMessage = if (isTh) "กำลังดึงตำแหน่ง GPS..." else "Getting GPS location..."
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val locationOn = lm != null && (
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lm.isLocationEnabled
                else lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            )
            if (!locationOn) {
                statusMessage = if (isTh) "กรุณาเปิดบริการตำแหน่ง (Location/GPS) ของเครื่องก่อนครับ" else "Please enable device Location / GPS in system settings."
                isSearching = false
                return@launch
            }
            val loc = getBestCurrentLocation(context)
            if (loc != null) {
                moveMapTo(loc.latitude, loc.longitude, 16)
                val resolvedName = withContext(Dispatchers.IO) {
                    reverseGeocodePlace(loc.latitude, loc.longitude)
                }
                if (!resolvedName.isNullOrBlank() && placeName.isBlank()) {
                    placeName = resolvedName
                }
                statusMessage = if (isTh) "อัปเดตตำแหน่งปัจจุบันแล้ว" else "Updated to current GPS location"
                if (isFuelStationMode) {
                    triggerNearbyGasStations(loc.latitude, loc.longitude)
                    return@launch
                }
            } else {
                statusMessage = if (isTh) "ไม่สามารถดึงพิกัด GPS ได้ ลองเปิด Wi-Fi/GPS หรือแตะปักหมุดบนแผนที่" else "Unable to get GPS fix. Enable Wi-Fi/GPS or tap the map."
            }
            isSearching = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentGpsLocation()
        } else {
            statusMessage = if (isTh) "ไม่ได้รับสิทธิ์เข้าถึงตำแหน่ง สามารถแตะเลือกบนแผนที่ได้" else "Location permission denied. You can still tap the map."
        }
    }

    fun requestGpsOrFetch() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchCurrentGpsLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Auto-center on current GPS location when opening map without an existing pin
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (initialLatitude == null && initialLongitude == null) {
            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (hasFine || hasCoarse) {
                fetchCurrentGpsLocation()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isFuelStationMode) {
                                if (isTh) "เลือกปั๊มน้ำมัน / ตำแหน่ง" else "Pick Gas Station / Location"
                            } else {
                                if (isTh) "เลือกสถานที่บนแผนที่" else "Pick Location on Map"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = strings.cancel)
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (isFuelStationMode) {
                                if (isTh) "ค้นหาปั๊ม เช่น PTT รัชดา, บางจาก..." else "Search station e.g. PTT, Shell..."
                            } else {
                                if (isTh) "ค้นหาสถานที่ เช่น ศูนย์บริการ, ห้าง..." else "Search place or shop..."
                            },
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            IconButton(onClick = { triggerSearch() }) {
                                Icon(Icons.Filled.Search, contentDescription = null)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick GPS & Nearby Gas Station Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { requestGpsOrFetch() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isTh) "ตำแหน่งฉัน" else "My GPS",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = { triggerNearbyGasStations() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalGasStation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isTh) "ปั๊มใกล้ฉัน" else "Nearby Fuel",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }

                // Search / Nearby Results List (collapsible)
                if (searchResults.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 150.dp)
                    ) {
                        LazyColumn {
                            items(searchResults) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            placeName = item.name
                                            moveMapTo(item.lat, item.lng, 17)
                                            searchResults = emptyList()
                                            statusMessage = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isFuelStationMode) {
                                        FuelStationBadge(stationName = item.name, size = 30.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.subtitle.isNotBlank()) {
                                            Text(
                                                text = item.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    item.distanceMeters?.let { dist ->
                                        val distLabel = if (dist < 1000) {
                                            "${dist.toInt()} ม."
                                        } else {
                                            String.format(Locale.US, "%.1f กม.", dist / 1000.0)
                                        }
                                        Text(
                                            text = distLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }

                // Interactive Leaflet Map WebView (bundled local Leaflet + CartoDB Voyager / ESRI fallback)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(265.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                settings.userAgentString = "FuelLogAndroid/1.0"
                                setBackgroundColor(android.graphics.Color.parseColor("#E5E7EB"))
                                setOnTouchListener { v, event ->
                                    if (event.action == android.view.MotionEvent.ACTION_DOWN ||
                                        event.action == android.view.MotionEvent.ACTION_MOVE
                                    ) {
                                        v.parent?.requestDisallowInterceptTouchEvent(true)
                                    }
                                    false
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: android.webkit.WebResourceRequest?
                                    ): Boolean = true

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        val syncJs = String.format(
                                            Locale.US,
                                            "if (window.setPin) window.setPin(%.7f, %.7f, 16); if (window.refreshMapSize) window.refreshMapSize();",
                                            selectedLat,
                                            selectedLng
                                        )
                                        view?.evaluateJavascript(syncJs, null)
                                    }
                                }
                                webChromeClient = WebChromeClient()
                                addJavascriptInterface(
                                    MapJsBridge(
                                        onTap = { lat, lng ->
                                            scope.launch(Dispatchers.Main) {
                                                selectedLat = lat
                                                selectedLng = lng
                                                val resolved = withContext(Dispatchers.IO) {
                                                    reverseGeocodePlace(lat, lng)
                                                }
                                                if (!resolved.isNullOrBlank()) {
                                                    placeName = resolved
                                                }
                                            }
                                        },
                                        onStation = { name, lat, lng ->
                                            scope.launch(Dispatchers.Main) {
                                                placeName = name
                                                selectedLat = lat
                                                selectedLng = lng
                                            }
                                        }
                                    ),
                                    "AndroidBridge"
                                )
                                loadDataWithBaseURL(
                                    "file:///android_asset/",
                                    buildLeafletMapHtml(selectedLat, selectedLng),
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                                webViewRef = this
                            }
                        }
                    )
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Editable Place / Station Name + Coordinate readout
                OutlinedTextField(
                    value = placeName,
                    onValueChange = { placeName = it },
                    label = {
                        Text(
                            if (isFuelStationMode) {
                                if (isTh) "ชื่อปั๊มน้ำมัน / สาขา" else "Gas Station Name"
                            } else {
                                if (isTh) "ชื่อสถานที่ / ร้านค้า" else "Location / Place Name"
                            }
                        )
                    },
                    supportingText = {
                        Text(
                            text = String.format(Locale.US, "📍 %.5f, %.5f", selectedLat, selectedLng),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Footer Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirm(
                                PickedLocation(
                                    name = placeName.trim(),
                                    latitude = selectedLat,
                                    longitude = selectedLng
                                )
                            )
                        }
                    ) {
                        Text(if (isTh) "ยืนยันตำแหน่ง" else "Confirm Location")
                    }
                }
            }
        }
    }
}

private class MapJsBridge(
    private val onTap: (Double, Double) -> Unit,
    private val onStation: (String, Double, Double) -> Unit
) {
    @JavascriptInterface
    fun onMapTap(lat: Double, lng: Double) {
        onTap(lat, lng)
    }

    @JavascriptInterface
    fun onStationSelect(name: String, lat: Double, lng: Double) {
        onStation(name, lat, lng)
    }
}

private fun buildLeafletMapHtml(initialLat: Double, initialLng: Double): String = """
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <link rel="stylesheet" href="leaflet.css" />
  <script src="leaflet.js"></script>
  <style>
    html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #e5e7eb; }
    .leaflet-control-attribution { font-size: 9px !important; opacity: 0.75; }
    .custom-pin { background: transparent; border: none; }
    .layer-toggle {
      position: absolute; top: 10px; right: 10px; z-index: 1000;
      background: rgba(255,255,255,0.94); color: #0f172a;
      border: 1px solid rgba(15,23,42,0.18); border-radius: 10px;
      padding: 6px 10px; font-family: sans-serif; font-size: 12px; font-weight: 700;
      box-shadow: 0 2px 6px rgba(0,0,0,0.18);
    }
  </style>
</head>
<body>
  <div id="map"></div>
  <button id="layerBtn" class="layer-toggle" onclick="toggleLayer()">ดาวเทียม</button>
  <script>
    var map = L.map('map', { zoomControl: true, attributionControl: true }).setView([$initialLat, $initialLng], 15);

    var streetLayer = L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png', {
      subdomains: 'abcd',
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap &copy; CARTO'
    });

    var esriStreet = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}', {
      maxZoom: 19,
      attribution: '&copy; Esri'
    });

    var satLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', {
      maxZoom: 19,
      attribution: '&copy; Esri'
    });

    var switchedFallback = false;
    streetLayer.on('tileerror', function() {
      if (!switchedFallback) {
        switchedFallback = true;
        map.removeLayer(streetLayer);
        esriStreet.addTo(map);
      }
    });

    streetLayer.addTo(map);
    var isSat = false;
    function toggleLayer() {
      var btn = document.getElementById('layerBtn');
      if (!isSat) {
        map.removeLayer(streetLayer);
        map.removeLayer(esriStreet);
        satLayer.addTo(map);
        btn.textContent = 'แผนที่';
        isSat = true;
      } else {
        map.removeLayer(satLayer);
        (switchedFallback ? esriStreet : streetLayer).addTo(map);
        btn.textContent = 'ดาวเทียม';
        isSat = false;
      }
    }

    var pinIcon = L.divIcon({
      className: 'custom-pin',
      html: '<svg width="34" height="44" viewBox="0 0 34 44" xmlns="http://www.w3.org/2000/svg"><path d="M17 0C7.6 0 0 7.6 0 17c0 12.2 17 27 17 27s17-14.8 17-27C34 7.6 26.4 0 17 0z" fill="#DC2626" stroke="#FFFFFF" stroke-width="2.5"/><circle cx="17" cy="17" r="6" fill="#FFFFFF"/></svg>',
      iconSize: [34, 44],
      iconAnchor: [17, 44]
    });

    var mainMarker = L.marker([$initialLat, $initialLng], { draggable: true, icon: pinIcon }).addTo(map);
    var nearbyLayer = L.layerGroup().addTo(map);

    mainMarker.on('dragend', function(e) {
      var pos = e.target.getLatLng();
      if (window.AndroidBridge) window.AndroidBridge.onMapTap(pos.lat, pos.lng);
    });

    map.on('click', function(e) {
      mainMarker.setLatLng(e.latlng);
      if (window.AndroidBridge) window.AndroidBridge.onMapTap(e.latlng.lat, e.latlng.lng);
    });

    window.setPin = function(lat, lng, zoom) {
      mainMarker.setLatLng([lat, lng]);
      map.setView([lat, lng], zoom || 16, { animate: true });
    };

    window.refreshMapSize = function() {
      setTimeout(function() { map.invalidateSize(true); }, 120);
    };

    window.setNearbyPins = function(list) {
      nearbyLayer.clearLayers();
      if (!Array.isArray(list)) return;
      list.forEach(function(item) {
        var circle = L.circleMarker([item.lat, item.lng], {
          radius: 9,
          fillColor: '#0D9488',
          color: '#ffffff',
          weight: 2.5,
          opacity: 1,
          fillOpacity: 0.95
        }).addTo(nearbyLayer);
        var tipEl = document.createElement('span');
        tipEl.textContent = item.name || '';
        circle.bindTooltip(tipEl, { direction: 'top' });
        circle.on('click', function() {
          mainMarker.setLatLng([item.lat, item.lng]);
          if (window.AndroidBridge) window.AndroidBridge.onStationSelect(item.name, item.lat, item.lng);
        });
      });
    };

    window.refreshMapSize();
  </script>
</body>
</html>
""".trimIndent()

@SuppressLint("MissingPermission")
private suspend fun getBestCurrentLocation(context: Context): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

    suspend fun requestFreshFrom(provider: String, timeoutMs: Long): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val enabled = runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
        if (!enabled) return null
        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching {
                    lm.getCurrentLocation(provider, signal, context.mainExecutor) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    // 1. Android 12+ (API 31+): Try FUSED_PROVIDER first (combines GPS + Wi-Fi + Cell, works indoors & outdoors!)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        requestFreshFrom(LocationManager.FUSED_PROVIDER, 5500L)?.let { return it }
    }

    // 2. Android 11+: Try NETWORK_PROVIDER first (instant Wi-Fi/Cell fix indoors), then GPS_PROVIDER (outdoors)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        requestFreshFrom(LocationManager.NETWORK_PROVIDER, 3500L)?.let { return it }
        requestFreshFrom(LocationManager.GPS_PROVIDER, 4500L)?.let { return it }
    }

    // 3. Fallback to freshest last known location across all available providers
    val providers = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.GPS_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.PASSIVE_PROVIDER)
    }
    return providers.mapNotNull { p ->
        runCatching { lm.getLastKnownLocation(p) }.getOrNull()
    }.maxByOrNull { it.time }
}

private fun httpGetJson(urlString: String): String? {
    return runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 8000
            setRequestProperty("User-Agent", "FuelLogApp/1.0 (https://github.com/witsarut2019/FuelLog-Android)")
            setRequestProperty("Accept", "application/json")
        }
        if (conn.responseCode == 200) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else null
    }.getOrNull()
}

private fun searchNominatimPlaces(query: String): List<PlaceSearchResult> {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val url = "https://nominatim.openstreetmap.org/search?format=json&limit=6&countrycodes=th&accept-language=th,en&q=$encoded"
    val body = httpGetJson(url) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(body)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                val lng = obj.optString("lon").toDoubleOrNull() ?: continue
                val full = obj.optString("display_name")
                val parts = full.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val primary = obj.optString("name").ifBlank { parts.firstOrNull().orEmpty() }
                val subtitle = parts.drop(1).take(3).joinToString(", ")
                if (primary.isNotBlank()) {
                    add(PlaceSearchResult(name = primary, subtitle = subtitle, lat = lat, lng = lng))
                }
            }
        }
    }.getOrDefault(emptyList())
}

private fun reverseGeocodePlace(lat: Double, lng: Double): String? {
    val url = "https://nominatim.openstreetmap.org/reverse?format=json&zoom=18&accept-language=th,en&lat=$lat&lon=$lng"
    val body = httpGetJson(url) ?: return null
    return runCatching {
        val obj = JSONObject(body)
        val name = obj.optString("name")
        if (name.isNotBlank()) return@runCatching name
        val addr = obj.optJSONObject("address")
        listOfNotNull(
            addr?.optString("amenity")?.takeIf { it.isNotBlank() },
            addr?.optString("road")?.takeIf { it.isNotBlank() },
            addr?.optString("suburb")?.takeIf { it.isNotBlank() }
                ?: addr?.optString("city_district")?.takeIf { it.isNotBlank() }
        ).joinToString(", ").ifBlank {
            obj.optString("display_name").split(",").firstOrNull()?.trim()
        }
    }.getOrNull()
}

private fun fetchNearbyGasStations(lat: Double, lng: Double): List<PlaceSearchResult> {
    val query = "[out:json][timeout:8];(node[\"amenity\"=\"fuel\"](around:3000,$lat,$lng);way[\"amenity\"=\"fuel\"](around:3000,$lat,$lng););out center 15;"
    val encoded = URLEncoder.encode(query, "UTF-8")
    val body = httpGetJson("https://overpass-api.de/api/interpreter?data=$encoded") ?: return emptyList()
    return runCatching {
        val root = JSONObject(body)
        val elements = root.optJSONArray("elements") ?: return emptyList()
        buildList {
            for (i in 0 until elements.length()) {
                val el = elements.getJSONObject(i)
                val tags = el.optJSONObject("tags") ?: continue
                val elLat = if (el.has("lat")) el.getDouble("lat") else el.optJSONObject("center")?.optDouble("lat") ?: continue
                val elLng = if (el.has("lon")) el.getDouble("lon") else el.optJSONObject("center")?.optDouble("lon") ?: continue
                val brand = tags.optString("brand").ifBlank { tags.optString("operator") }
                val name = tags.optString("name:th").ifBlank {
                    tags.optString("name").ifBlank { brand.ifBlank { "สถานีบริการน้ำมัน" } }
                }
                val displayName = if (brand.isNotBlank() && !name.contains(brand, ignoreCase = true)) {
                    "$brand - $name"
                } else {
                    name
                }
                val dist = haversineMeters(lat, lng, elLat, elLng)
                add(
                    PlaceSearchResult(
                        name = displayName,
                        subtitle = tags.optString("addr:street").ifBlank { brand },
                        lat = elLat,
                        lng = elLng,
                        distanceMeters = dist
                    )
                )
            }
        }.sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
    }.getOrDefault(emptyList())
}

private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}
