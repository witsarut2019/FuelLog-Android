package com.fuellog.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.fuellog.app.domain.ParsedReceiptData
import com.fuellog.app.domain.ReceiptOcrParser
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.max

/**
 * Verifies that a receipt path resolves strictly inside the app's private receipts/ directory.
 */
private fun isSafeReceiptFile(context: Context, file: File): Boolean = runCatching {
    val receiptsRoot = File(context.filesDir, "receipts").canonicalPath + File.separator
    file.exists() && file.isFile && file.canonicalPath.startsWith(receiptsRoot)
}.getOrDefault(false)

/**
 * Runs on-device ML Kit Text Recognition on a saved receipt image and parses fuel/expense fields.
 */
suspend fun scanReceiptWithMlKit(context: Context, photoPath: String): ParsedReceiptData? {
    val file = File(photoPath)
    if (!isSafeReceiptFile(context, file)) return null
    val rawText = suspendCancellableCoroutine<String?> { cont ->
        runCatching {
            val image = InputImage.fromFilePath(context, Uri.fromFile(file))
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(visionText.text)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume(null)
                }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }
    return rawText?.takeIf { it.isNotBlank() }?.let { ReceiptOcrParser.parse(it) }
}

/**
 * Decodes, downscales (max 1280px), and compresses a picked receipt photo into private app storage.
 */
suspend fun saveReceiptImageFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 1280) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching null

        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val outFile = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
        }
        bitmap.recycle()
        outFile.absolutePath
    }.getOrNull()
}

suspend fun loadReceiptBitmap(
    context: Context,
    path: String,
    maxSizePx: Int = 1280
): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val file = File(path)
        if (!isSafeReceiptFile(context, file)) return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.canonicalPath, bounds)
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / sample > maxSizePx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.canonicalPath, opts)?.asImageBitmap()
    }.getOrNull()
}

private fun formatOcrSummary(parsed: ParsedReceiptData, isTh: Boolean): String {
    val parts = mutableListOf<String>()
    parsed.totalCost?.let { parts += String.format(Locale.US, "฿%,.2f", it) }
    parsed.liters?.let {
        parts += String.format(Locale.US, if (isTh) "%.2f ล." else "%.2f L", it)
    }
    parsed.pricePerLiter?.let {
        parts += String.format(Locale.US, if (isTh) "฿%.2f/ล." else "฿%.2f/L", it)
    }
    parsed.stationName?.takeIf { it.isNotBlank() }?.let { parts += it }
    val prefix = if (isTh) "✓ กรอกอัตโนมัติ: " else "✓ Auto-filled: "
    return prefix + parts.joinToString(" • ")
}

@Composable
fun ReceiptAttachmentRow(
    photoPath: String?,
    isTh: Boolean,
    onPhotoPicked: (String) -> Unit,
    onRemovePhoto: () -> Unit,
    onOcrParsed: ((ParsedReceiptData) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var previewBitmap by remember(photoPath) { mutableStateOf<ImageBitmap?>(null) }
    var showFullScreen by remember { mutableStateOf(false) }
    var isScanningOcr by remember { mutableStateOf(false) }
    var ocrStatusText by remember { mutableStateOf<String?>(null) }
    var ocrSucceeded by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(photoPath) {
        previewBitmap = if (photoPath.isNullOrBlank()) null else loadReceiptBitmap(context, photoPath, 360)
    }

    fun runOcrScan(path: String) {
        if (onOcrParsed == null) return
        scope.launch {
            isScanningOcr = true
            ocrSucceeded = false
            ocrStatusText = if (isTh) "กำลังสแกนตัวเลขและยอดเงินจากสลิป..." else "Scanning receipt amount & details..."
            val parsed = scanReceiptWithMlKit(context, path)
            isScanningOcr = false
            if (parsed != null && (parsed.totalCost != null || parsed.liters != null || parsed.pricePerLiter != null || parsed.stationName != null)) {
                onOcrParsed(parsed)
                ocrSucceeded = true
                ocrStatusText = formatOcrSummary(parsed, isTh)
            } else {
                ocrSucceeded = false
                ocrStatusText = if (isTh) "ไม่พบตัวเลขชัดเจนในรูป สามารถกรอกเองได้" else "Could not detect numbers clearly"
            }
        }
    }

    fun handlePickedUri(uri: Uri) {
        scope.launch {
            val savedPath = saveReceiptImageFromUri(context, uri)
            if (savedPath != null) {
                onPhotoPicked(savedPath)
                if (onOcrParsed != null) {
                    runOcrScan(savedPath)
                }
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) handlePickedUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        pendingCameraUri = null
        if (success && capturedUri != null) {
            handlePickedUri(capturedUri)
        }
    }

    if (showFullScreen && !photoPath.isNullOrBlank()) {
        ReceiptViewerDialog(
            photoPath = photoPath,
            isTh = isTh,
            onDismiss = { showFullScreen = false }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    runCatching {
                        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
                        val photoFile = File(cameraDir, "capture_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            photoFile
                        )
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isTh) "ถ่ายรูปสแกน" else "Camera Scan",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = { imagePicker.launch("image/*") },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isTh) "เลือกรูปสลิป" else "Gallery Slip",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }

        if (!ocrStatusText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    isScanningOcr -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ocrSucceeded -> Color(0xFF10B981).copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = ocrStatusText!!,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (ocrSucceeded) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        isScanningOcr -> MaterialTheme.colorScheme.onSurfaceVariant
                        ocrSucceeded -> Color(0xFF047857)
                        else -> MaterialTheme.colorScheme.onErrorContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (!photoPath.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showFullScreen = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap!!,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTh) "แนบรูปสลิปแล้ว" else "Receipt attached",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isTh) "แตะเพื่อดูรูปขนาดเต็ม" else "Tap to view full size",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (onOcrParsed != null) {
                        IconButton(
                            onClick = { runOcrScan(photoPath) },
                            enabled = !isScanningOcr,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = if (isTh) "สแกนซ้ำ" else "Rescan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    IconButton(onClick = {
                        ocrStatusText = null
                        ocrSucceeded = false
                        onRemovePhoto()
                    }, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptViewerDialog(
    photoPath: String,
    isTh: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var fullBitmap by remember(photoPath) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(photoPath) {
        fullBitmap = loadReceiptBitmap(context, photoPath, 1600)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTh) "รูปสลิป / ใบเสร็จ" else "Receipt Photo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 520.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (fullBitmap != null) {
                        Image(
                            bitmap = fullBitmap!!,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = if (isTh) "ไม่พบไฟล์รูปภาพ" else "Image file not found",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
