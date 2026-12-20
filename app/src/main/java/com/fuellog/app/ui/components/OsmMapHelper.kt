package com.fuellog.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.MapTileIndex
import java.io.File

/**
 * Configures native osmdroid (ESRI World Street Map / OpenStreetMap Standard / ESRI Satellite)
 * with private app-cache tile storage (no storage permissions or API keys required) and custom marker icons.
 */
object OsmMapHelper {

    enum class MapLayerStyle {
        STREET,
        OSM,
        SATELLITE;

        fun next(): MapLayerStyle = when (this) {
            STREET -> OSM
            OSM -> SATELLITE
            SATELLITE -> STREET
        }
    }

    @Volatile
    private var initialized = false

    val ESRI_STREET: OnlineTileSourceBase = object : OnlineTileSourceBase(
        "EsriWorldStreetMap",
        1, 19, 256, ".jpg",
        arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"),
        "© Esri"
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            return baseUrl +
                MapTileIndex.getZoom(pMapTileIndex) + "/" +
                MapTileIndex.getY(pMapTileIndex) + "/" +
                MapTileIndex.getX(pMapTileIndex)
        }
    }

    val ESRI_SATELLITE: OnlineTileSourceBase = object : OnlineTileSourceBase(
        "EsriWorldImagery",
        1, 18, 256, ".jpg",
        arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"),
        "© Esri"
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            return baseUrl +
                MapTileIndex.getZoom(pMapTileIndex) + "/" +
                MapTileIndex.getY(pMapTileIndex) + "/" +
                MapTileIndex.getX(pMapTileIndex)
        }
    }

    val OSM_STANDARD: OnlineTileSourceBase = TileSourceFactory.MAPNIK

    fun tileSourceFor(style: MapLayerStyle): OnlineTileSourceBase = when (style) {
        MapLayerStyle.STREET -> ESRI_STREET
        MapLayerStyle.OSM -> OSM_STANDARD
        MapLayerStyle.SATELLITE -> ESRI_SATELLITE
    }

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            val config = Configuration.getInstance()
            config.userAgentValue = "${appCtx.packageName}/1.0 (Android)"
            val baseDir = File(appCtx.cacheDir, "osmdroid").apply { mkdirs() }
            val tileDir = File(baseDir, "tiles").apply { mkdirs() }
            // Clean up any legacy CartoDB cached tiles that showed API KEY REQUIRED
            runCatching { File(tileDir, "CartoVoyager").deleteRecursively() }
            config.osmdroidBasePath = baseDir
            config.osmdroidTileCache = tileDir
            initialized = true
        }
    }

    /**
     * Draws a crisp circular native marker pin (white border + colored fill + inner dot) for osmdroid.
     */
    fun createPinDrawable(context: Context, fillColorInt: Int, sizeDp: Int = 24): Drawable {
        val density = context.resources.displayMetrics.density
        val px = (sizeDp * density).toInt().coerceAtLeast(24)
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = px / 2f
        val cy = px / 2f
        val radius = px * 0.42f

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x44000000
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy + density, radius, shadowPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, borderPaint)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColorInt
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius * 0.78f, fillPaint)

        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius * 0.28f, innerPaint)

        return BitmapDrawable(context.resources, bmp)
    }
}
