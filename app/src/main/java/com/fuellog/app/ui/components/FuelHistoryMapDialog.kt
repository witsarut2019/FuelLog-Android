package com.fuellog.app.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.ui.i18n.LocalStrings
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Interactive Fuel & EV Charging History Map displaying every geotagged refill/charge entry
 * as color-coded Leaflet markers with station, date, price/unit, and total cost popups.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FuelHistoryMapDialog(
    fuelEntries: List<FuelEntry>,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH

    val pinnedEntries = remember(fuelEntries) {
        fuelEntries.filter { it.latitude != null && it.longitude != null }
    }
    val cheapest = remember(pinnedEntries) {
        pinnedEntries.minByOrNull { it.pricePerLiter }
    }

    val markersJson = remember(pinnedEntries, isTh) {
        val arr = JSONArray()
        pinnedEntries.forEach { e ->
            val obj = JSONObject()
            obj.put("lat", e.latitude)
            obj.put("lng", e.longitude)
            obj.put("name", e.stationName.ifBlank { strings.fuelTypeLabel(e.fuelType) })
            obj.put("date", strings.formatDate(e.timestamp))
            obj.put("cost", strings.formatCurrency(e.totalCost))
            val unit = if (e.fuelType.isElectric) "฿/kWh" else "฿/ล."
            obj.put("price", String.format(Locale.US, "%.2f %s", e.pricePerLiter, unit))
            obj.put("isEv", e.fuelType.isElectric)
            arr.put(obj)
        }
        arr.toString()
            .replace("</", "<\\/")
            .replace("\u2028", "\\u2028")
            .replace("\u2029", "\\u2029")
    }

    val html = remember(markersJson) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
          <link rel="stylesheet" href="leaflet.css"/>
          <script src="leaflet.js"></script>
          <style>
            html, body, #map { margin:0; padding:0; width:100%; height:100%; background:#E5E7EB; font-family:-apple-system,sans-serif; }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            var pins = $markersJson;
            var map = L.map('map', { zoomControl: true }).setView([13.7563, 100.5018], 11);
            var cartoLayer = L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png', {
              subdomains: 'abcd',
              maxZoom: 19,
              attribution: '&copy; CartoDB'
            });
            var esriLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}', {
              maxZoom: 19,
              attribution: '&copy; Esri'
            });
            var tileErrCount = 0;
            cartoLayer.on('tileerror', function() {
              tileErrCount++;
              if (tileErrCount >= 4 && !map.hasLayer(esriLayer)) {
                esriLayer.addTo(map);
              }
            });
            cartoLayer.addTo(map);
            var bounds = [];
            pins.forEach(function(p) {
              var color = p.isEv ? '#007AFF' : '#10B981';
              var marker = L.circleMarker([p.lat, p.lng], {
                radius: 9,
                fillColor: color,
                color: '#FFFFFF',
                weight: 2.5,
                opacity: 1,
                fillOpacity: 0.92
              }).addTo(map);
              var popupEl = document.createElement('div');
              var titleEl = document.createElement('b');
              titleEl.textContent = p.name || '';
              popupEl.appendChild(titleEl);
              popupEl.appendChild(document.createElement('br'));
              popupEl.appendChild(document.createTextNode(p.date || ''));
              popupEl.appendChild(document.createElement('br'));
              var costEl = document.createElement('span');
              costEl.style.color = '#007AFF';
              costEl.style.fontWeight = '700';
              costEl.textContent = p.cost || '';
              popupEl.appendChild(costEl);
              popupEl.appendChild(document.createTextNode(' (' + (p.price || '') + ')'));
              marker.bindPopup(popupEl);
              bounds.push([p.lat, p.lng]);
            });
            if (bounds.length === 1) {
              map.setView(bounds[0], 14);
            } else if (bounds.length > 1) {
              map.fitBounds(bounds, { padding: [36, 36] });
            }
            setTimeout(function() { map.invalidateSize(true); }, 150);
          </script>
        </body>
        </html>
        """.trimIndent()
    }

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
                                    "พบ ${pinnedEntries.size} จุดที่ปักหมุดไว้"
                                } else {
                                    "${pinnedEntries.size} mapped locations"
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
                        color = Color(0xFF34C759).copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val u = if (cheapest.fuelType.isElectric) "฿/kWh" else "฿/ล."
                        Text(
                            text = if (isTh) {
                                String.format(Locale.US, "🏆 ถูกสุดที่เคยเติม: %s (%.2f %s)", cheapest.stationName.ifBlank { "-" }, cheapest.pricePerLiter, u)
                            } else {
                                String.format(Locale.US, "🏆 Best price: %s (%.2f %s)", cheapest.stationName.ifBlank { "-" }, cheapest.pricePerLiter, u)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF047857),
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
                            .height(420.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        AndroidView(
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
                                            view?.evaluateJavascript("if (typeof map !== 'undefined') map.invalidateSize(true);", null)
                                        }
                                    }
                                    webChromeClient = android.webkit.WebChromeClient()
                                    loadDataWithBaseURL("file:///android_asset/", html, "text/html", "UTF-8", null)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}
