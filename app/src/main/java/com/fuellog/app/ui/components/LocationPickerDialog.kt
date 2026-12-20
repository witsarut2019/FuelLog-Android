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
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.ui.i18n.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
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
 * Interactive Native osmdroid OpenStreetMap + GPS location picker dialog (zero WebView).
 * Supports tap-to-drop-pin, Google FusedLocationProvider GPS, Nominatim search, and nearby Thai gas stations.
 */
@Composable
fun LocationPickerDialog(
    initialName: String = "",
    initialLatitude: Double? = null,
    initialLongitude: Double? = null,
    isFuelStationMode: Boolean = true,
    onConfirm: (PickedLocation) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Default to Bangkok center if no previous coordinate
    var selectedLat by remember { mutableDoubleStateOf(initialLatitude ?: 13.7563) }
    var selectedLng by remember { mutableDoubleStateOf(initialLongitude ?: 100.5018) }
    var userGpsLat by remember { mutableStateOf<Double?>(null) }
    var userGpsLng by remember { mutableStateOf<Double?>(null) }
    var placeName by remember { mutableStateOf(initialName) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var showResultsDropdown by remember { mutableStateOf(false) }
    var searchBarWidthPx by remember { mutableIntStateOf(0) }
    var nearbyPins by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var layerStyle by remember { mutableStateOf(OsmMapHelper.MapLayerStyle.STREET) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var mainMarkerRef by remember { mutableStateOf<Marker?>(null) }

    fun moveMapTo(lat: Double, lng: Double, zoom: Double = 16.0) {
        selectedLat = lat
        selectedLng = lng
        val gp = GeoPoint(lat, lng)
        mainMarkerRef?.position = gp
        mapViewRef?.let { mv ->
            mv.controller.setZoom(zoom)
            mv.controller.animateTo(gp)
            mv.invalidate()
        }
    }

    fun triggerSearch(queryOverride: String = searchQuery) {
        val q = queryOverride.trim()
        if (q.isBlank()) {
            searchResults = emptyList()
            showResultsDropdown = false
            return
        }
        scope.launch {
            isSearching = true
            statusMessage = null
            val refLat = userGpsLat ?: selectedLat
            val refLng = userGpsLng ?: selectedLng
            val cachedNearby = nearbyPins
            val results = withContext(Dispatchers.IO) {
                searchNominatimPlaces(q, refLat, refLng, cachedNearby)
            }
            searchResults = results
            showResultsDropdown = results.isNotEmpty()
            if (results.isEmpty()) {
                statusMessage = if (isTh) "ไม่พบสถานที่ที่ค้นหา" else "No matching places found"
            }
            isSearching = false
        }
    }

    // Live debounced autocomplete suggestions in popup dropdown while typing
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            if (q.isEmpty()) {
                showResultsDropdown = false
            }
            return@LaunchedEffect
        }
        delay(450L)
        isSearching = true
        val refLat = userGpsLat ?: selectedLat
        val refLng = userGpsLng ?: selectedLng
        val cachedNearby = nearbyPins
        val results = withContext(Dispatchers.IO) {
            searchNominatimPlaces(q, refLat, refLng, cachedNearby)
        }
        if (searchQuery.trim() == q) {
            searchResults = results
            showResultsDropdown = results.isNotEmpty()
        }
        isSearching = false
    }

    fun triggerNearbyGasStations(
        lat: Double = userGpsLat ?: selectedLat,
        lng: Double = userGpsLng ?: selectedLng,
        openDropdown: Boolean = true
    ) {
        scope.launch {
            isSearching = true
            statusMessage = if (isTh) "กำลังค้นหาปั๊มน้ำมันใกล้เคียง..." else "Finding nearby gas stations..."
            val stations = withContext(Dispatchers.IO) {
                fetchNearbyGasStations(lat, lng)
            }
            searchResults = stations
            nearbyPins = stations
            showResultsDropdown = openDropdown && stations.isNotEmpty()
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
                userGpsLat = loc.latitude
                userGpsLng = loc.longitude
                moveMapTo(loc.latitude, loc.longitude, 16.5)
                val resolvedName = withContext(Dispatchers.IO) {
                    reverseGeocodePlace(loc.latitude, loc.longitude)
                }
                if (!resolvedName.isNullOrBlank() && placeName.isBlank()) {
                    placeName = resolvedName
                }
                statusMessage = if (isTh) "อัปเดตตำแหน่งปัจจุบันแล้ว" else "Updated to current GPS location"
                if (isFuelStationMode) {
                    triggerNearbyGasStations(loc.latitude, loc.longitude, openDropdown = false)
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
    LaunchedEffect(Unit) {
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
            mapViewRef?.onPause()
            mapViewRef?.onDetach()
            mapViewRef = null
            mainMarkerRef = null
        }
    }

    val density = LocalDensity.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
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
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isFuelStationMode) {
                                    if (isTh) "เลือกตำแหน่งปั๊มน้ำมัน" else "Select Gas Station Location"
                                } else {
                                    if (isTh) "ปักหมุดสถานที่บนแผนที่" else "Pin Place on Map"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTh) "แตะบนแผนที่เพื่อปักหมุด หรือกดใช้ GPS" else "Tap the map to drop a pin or use GPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                // Search Bar with Floating Popup DropdownMenu
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = if (isFuelStationMode) {
                                    if (isTh) "ค้นหาปั๊ม เช่น PTT รัชดา, บางจาก..." else "Search station e.g. PTT, Shell..."
                                } else {
                                    if (isTh) "ค้นหาสถานที่ เช่น ศูนย์บริการ, ห้าง..." else "Search place or shop..."
                                },
                                maxLines = 1
                            )
                        },
                        singleLine = true,
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotEmpty() || showResultsDropdown) {
                                    IconButton(
                                        onClick = {
                                            searchQuery = ""
                                            searchResults = emptyList()
                                            showResultsDropdown = false
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (isSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(end = 10.dp)
                                            .size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    IconButton(onClick = { triggerSearch() }) {
                                        Icon(Icons.Filled.Search, contentDescription = null)
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                searchBarWidthPx = coords.size.width
                            }
                    )

                    DropdownMenu(
                        expanded = showResultsDropdown && searchResults.isNotEmpty(),
                        onDismissRequest = { showResultsDropdown = false },
                        properties = PopupProperties(focusable = false),
                        modifier = Modifier
                            .then(
                                if (searchBarWidthPx > 0) {
                                    Modifier.width(with(density) { searchBarWidthPx.toDp() })
                                } else {
                                    Modifier.fillMaxWidth(0.86f)
                                }
                            )
                            .heightIn(max = 260.dp)
                    ) {
                        searchResults.forEachIndexed { idx, item ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isFuelStationMode) Icons.Filled.LocalGasStation else Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodySmall,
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
                                            Spacer(Modifier.width(6.dp))
                                            val distLabel = if (dist >= 1000) {
                                                String.format(Locale.US, "%.1f กม.", dist / 1000.0)
                                            } else {
                                                "${dist.toInt()} ม."
                                            }
                                            Text(
                                                text = distLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    placeName = item.name
                                    moveMapTo(item.lat, item.lng, 17.0)
                                    showResultsDropdown = false
                                    statusMessage = null
                                }
                            )
                            if (idx < searchResults.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                    }
                }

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
                        onClick = { triggerNearbyGasStations(openDropdown = true) },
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

                // Native osmdroid OpenStreetMap MapView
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

                                val initialPoint = GeoPoint(selectedLat, selectedLng)
                                controller.setZoom(15.5)
                                controller.setCenter(initialPoint)

                                val redPin = OsmMapHelper.createPinDrawable(ctx, 0xFFDC2626.toInt(), 28)
                                val pinMarker = Marker(this).apply {
                                    position = initialPoint
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    icon = redPin
                                    setInfoWindow(null)
                                }

                                val tapOverlay = MapEventsOverlay(object : MapEventsReceiver {
                                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                        if (p != null) {
                                            showResultsDropdown = false
                                            selectedLat = p.latitude
                                            selectedLng = p.longitude
                                            pinMarker.position = p
                                            invalidate()
                                            scope.launch(Dispatchers.Main) {
                                                val resolved = withContext(Dispatchers.IO) {
                                                    reverseGeocodePlace(p.latitude, p.longitude)
                                                }
                                                if (!resolved.isNullOrBlank()) {
                                                    placeName = resolved
                                                }
                                            }
                                        }
                                        return true
                                    }

                                    override fun longPressHelper(p: GeoPoint?): Boolean = false
                                })

                                overlays.add(tapOverlay)
                                overlays.add(pinMarker)
                                mainMarkerRef = pinMarker
                                mapViewRef = this
                                onResume()
                            }
                        },
                        update = { mapView ->
                            val desired = OsmMapHelper.tileSourceFor(layerStyle)
                            if (mapView.tileProvider.tileSource.name() != desired.name()) {
                                mapView.setTileSource(desired)
                            }
                            // Sync nearby station markers cleanly
                            mapView.overlays.removeAll { it is Marker && it !== mainMarkerRef }
                            val tealPin = OsmMapHelper.createPinDrawable(context, 0xFF0D9488.toInt(), 22)
                            nearbyPins.forEach { st ->
                                val stMarker = Marker(mapView).apply {
                                    position = GeoPoint(st.lat, st.lng)
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    icon = tealPin
                                    title = st.name
                                    setOnMarkerClickListener { _, _ ->
                                        placeName = st.name
                                        moveMapTo(st.lat, st.lng, 17.0)
                                        true
                                    }
                                }
                                mapView.overlays.add(stMarker)
                            }
                            mapView.invalidate()
                        }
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
                                if (isTh) "ชื่อสถานที่ / ร้านค้า" else "Place / Vendor Name"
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

@SuppressLint("MissingPermission")
private suspend fun getBestCurrentLocation(context: Context): Location? {
    // 1. Google Play Services FusedLocationProviderClient (most accurate & reliable indoors + outdoors on Samsung/Android)
    val gmsLoc = runCatching {
        val client = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
        val fresh = withTimeoutOrNull(6000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val cts = com.google.android.gms.tasks.CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                client.getCurrentLocation(
                    com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                    cts.token
                )
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        }
        fresh ?: withTimeoutOrNull(2000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                client.lastLocation
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        }
    }.getOrNull()
    if (gmsLoc != null) return gmsLoc

    // 2. Native Android LocationManager fallback (for devices without Google Play Services)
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

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        requestFreshFrom(LocationManager.FUSED_PROVIDER, 4500L)?.let { return it }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        requestFreshFrom(LocationManager.NETWORK_PROVIDER, 3500L)?.let { return it }
        requestFreshFrom(LocationManager.GPS_PROVIDER, 4500L)?.let { return it }
    }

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
    if (!urlString.startsWith("https://")) return null
    return runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = 6000
            readTimeout = 8000
            setRequestProperty("User-Agent", "FuelLogApp/1.0 (https://github.com/witsarut2019/FuelLog-Android)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode != 200) return@runCatching null
            val maxBytes = 2 * 1024 * 1024 // 2 MB safety cap
            conn.inputStream.use { input ->
                val buffer = ByteArray(8192)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) return@use null
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}

private fun parseNominatimJson(
    body: String,
    nearLat: Double,
    nearLng: Double
): List<PlaceSearchResult> = runCatching {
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
                add(
                    PlaceSearchResult(
                        name = primary,
                        subtitle = subtitle,
                        lat = lat,
                        lng = lng,
                        distanceMeters = haversineMeters(nearLat, nearLng, lat, lng)
                    )
                )
            }
        }
    }
}.getOrDefault(emptyList())

private fun expandThaiFuelQueryTokens(query: String): List<String> {
    val q = query.trim().lowercase(Locale.ROOT)
    val aliases = mapOf(
        "ptt" to listOf("ptt", "ปตท"),
        "ปตท" to listOf("ปตท", "ptt"),
        "bangchak" to listOf("bangchak", "บางจาก"),
        "บางจาก" to listOf("บางจาก", "bangchak"),
        "shell" to listOf("shell", "เชลล์"),
        "เชลล์" to listOf("เชลล์", "shell"),
        "caltex" to listOf("caltex", "คาลเท็กซ์"),
        "คาลเท็กซ์" to listOf("คาลเท็กซ์", "caltex"),
        "susco" to listOf("susco", "ซัสโก้"),
        "ซัสโก้" to listOf("ซัสโก้", "susco"),
        "esso" to listOf("esso", "เอสโซ่"),
        "เอสโซ่" to listOf("เอสโซ่", "esso"),
        "pt" to listOf("pt", "พีที"),
        "พีที" to listOf("พีที", "pt")
    )
    return aliases[q] ?: listOf(q)
}

private fun searchNominatimPlaces(
    query: String,
    nearLat: Double,
    nearLng: Double,
    cachedNearby: List<PlaceSearchResult> = emptyList()
): List<PlaceSearchResult> {
    val combined = mutableListOf<PlaceSearchResult>()

    // 1. Instant match from already-fetched nearby gas stations (recomputed from ref GPS)
    val tokens = expandThaiFuelQueryTokens(query)
    cachedNearby.forEach { st ->
        val haystack = "${st.name} ${st.subtitle}".lowercase(Locale.ROOT)
        if (tokens.any { tok -> haystack.contains(tok) }) {
            combined.add(st.copy(distanceMeters = haversineMeters(nearLat, nearLng, st.lat, st.lng)))
        }
    }

    // 2. Strictly bounded local search within ~25 km so nearby stations are prioritized over distant provinces
    val encoded = URLEncoder.encode(query, "UTF-8")
    val delta = 0.22
    val left = String.format(Locale.US, "%.4f", nearLng - delta)
    val top = String.format(Locale.US, "%.4f", nearLat + delta)
    val right = String.format(Locale.US, "%.4f", nearLng + delta)
    val bottom = String.format(Locale.US, "%.4f", nearLat - delta)
    val boundedUrl = "https://nominatim.openstreetmap.org/search?format=json&limit=15&countrycodes=th&accept-language=th,en&bounded=1&viewbox=$left,$top,$right,$bottom&q=$encoded"
    httpGetJson(boundedUrl)?.let { body ->
        combined.addAll(parseNominatimJson(body, nearLat, nearLng))
    }

    // 3. Fallback nationwide search if fewer than 5 nearby matches were found
    if (combined.size < 5) {
        val globalUrl = "https://nominatim.openstreetmap.org/search?format=json&limit=15&countrycodes=th&accept-language=th,en&viewbox=$left,$top,$right,$bottom&q=$encoded"
        httpGetJson(globalUrl)?.let { body ->
            combined.addAll(parseNominatimJson(body, nearLat, nearLng))
        }
    }

    // 4. Deduplicate stations within ~60m of each other and strictly sort by nearest distance first
    val deduped = mutableListOf<PlaceSearchResult>()
    combined.sortedBy { it.distanceMeters ?: Double.MAX_VALUE }.forEach { candidate ->
        val isDup = deduped.any { existing ->
            haversineMeters(existing.lat, existing.lng, candidate.lat, candidate.lng) < 60.0
        }
        if (!isDup) {
            deduped.add(candidate)
        }
    }
    return deduped.take(10)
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
