package com.fuellog.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.CarDocument
import com.fuellog.app.data.model.CarDocumentType
import com.fuellog.app.ui.i18n.LocalStrings

/**
 * Digital Car Glovebox: stores Insurance Policy, Tax/PRB, Car Registration, Easy Pass,
 * and Emergency Claim/Roadside phone numbers with 1-tap dial and photo viewer.
 */
@Composable
fun GloveboxDialog(
    vehicleId: Long,
    vehicleName: String,
    documents: List<CarDocument>,
    onSaveDocument: (CarDocument) -> Unit,
    onDeleteDocument: (CarDocument) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH
    val context = LocalContext.current

    var editingDoc by remember { mutableStateOf<CarDocument?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var viewingPhotoPath by remember { mutableStateOf<String?>(null) }

    viewingPhotoPath?.let { path ->
        ReceiptViewerDialog(
            photoPath = path,
            isTh = isTh,
            onDismiss = { viewingPhotoPath = null }
        )
    }

    if (showAddForm) {
        CarDocumentFormDialog(
            vehicleId = vehicleId,
            existing = editingDoc,
            isTh = isTh,
            onSave = { doc ->
                onSaveDocument(doc)
                showAddForm = false
                editingDoc = null
            },
            onDismiss = {
                showAddForm = false
                editingDoc = null
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderSpecial,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isTh) "คลังเอกสารรถดิจิทัล" else "Digital Car Glovebox",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = vehicleName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        editingDoc = null
                        showAddForm = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isTh) "เพิ่มเอกสารรถ / เบอร์แจ้งเคลม" else "Add Car Document / Hotline")
                }

                Spacer(Modifier.height(12.dp))

                if (documents.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (isTh) "ยังไม่มีเอกสารที่บันทึกไว้" else "No car documents saved yet",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isTh) {
                                    "เก็บรูปกรมธรรม์ พ.ร.บ. เล่มทะเบียน และเบอร์โทรแจ้งเคลมไว้หยิบใช้ด่วน"
                                } else {
                                    "Store insurance policies, registration photos, and emergency claim hotlines."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(documents, key = { it.id }) { doc ->
                            val type = doc.resolvedType()
                            val accent = Color(type.colorHex)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        editingDoc = doc
                                        showAddForm = true
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = accent.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = if (isTh) type.thLabel else type.enLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteDocument(doc) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = doc.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )

                                    if (doc.policyNumber.isNotBlank()) {
                                        Text(
                                            text = (if (isTh) "เลขที่อ้างอิง: " else "Ref / Policy: ") + doc.policyNumber,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (doc.emergencyPhone.isNotBlank()) {
                                            FilledTonalButton(
                                                onClick = {
                                                    runCatching {
                                                        val safePhone = doc.emergencyPhone.filter {
                                                            it.isDigit() || it == '+' || it == '-' || it == '*' || it == '#'
                                                        }
                                                        if (safePhone.isNotBlank()) {
                                                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(safePhone)}"))
                                                            context.startActivity(dial)
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = doc.emergencyPhone.trim(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (!doc.photoPath.isNullOrBlank()) {
                                            FilledTonalButton(
                                                onClick = { viewingPhotoPath = doc.photoPath },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = if (isTh) "ดูรูปเอกสาร" else "View Photo",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarDocumentFormDialog(
    vehicleId: Long,
    existing: CarDocument?,
    isTh: Boolean,
    onSave: (CarDocument) -> Unit,
    onDismiss: () -> Unit
) {
    var docType by remember { mutableStateOf(existing?.resolvedType() ?: CarDocumentType.INSURANCE) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var policyNumber by remember { mutableStateOf(existing?.policyNumber ?: "") }
    var emergencyPhone by remember { mutableStateOf(existing?.emergencyPhone ?: "") }
    var photoPath by remember { mutableStateOf(existing?.photoPath) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showDropdown by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (existing == null) {
                        if (isTh) "เพิ่มเอกสารรถ" else "Add Car Document"
                    } else {
                        if (isTh) "แก้ไขเอกสารรถ" else "Edit Car Document"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                ExposedDropdownMenuBox(
                    expanded = showDropdown,
                    onExpandedChange = { showDropdown = it }
                ) {
                    OutlinedTextField(
                        value = if (isTh) docType.thLabel else docType.enLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isTh) "ประเภทเอกสาร" else "Document Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = { showDropdown = false }
                    ) {
                        CarDocumentType.entries.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(if (isTh) t.thLabel else t.enLabel) },
                                onClick = {
                                    docType = t
                                    showDropdown = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isTh) "ชื่อเอกสาร / บริษัทประกัน" else "Title / Insurer") },
                    placeholder = { Text(if (isTh) "เช่น ประกันชั้น 1 วิริยะ" else "e.g. Viriyah Class 1 Insurance") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = policyNumber,
                    onValueChange = { policyNumber = it },
                    label = { Text(if (isTh) "เลขกรมธรรม์ / เลขตัวถัง / หมายเลขบัตร" else "Policy / VIN / Card No.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = emergencyPhone,
                    onValueChange = { emergencyPhone = it },
                    label = { Text(if (isTh) "เบอร์โทรแจ้งเคลม / รถยก (กดโทร 1 แตะ)" else "Emergency / Claim Phone") },
                    placeholder = { Text("1557") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ReceiptAttachmentRow(
                    photoPath = photoPath,
                    isTh = isTh,
                    onPhotoPicked = { photoPath = it },
                    onRemovePhoto = { photoPath = null },
                    onOcrParsed = null
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isTh) "หมายเหตุ" else "Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(if (isTh) "ยกเลิก" else "Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isBlank()) return@Button
                            onSave(
                                CarDocument(
                                    id = existing?.id ?: 0L,
                                    vehicleId = vehicleId,
                                    docType = docType.name,
                                    title = title.trim(),
                                    policyNumber = policyNumber.trim(),
                                    emergencyPhone = emergencyPhone.trim(),
                                    photoPath = photoPath,
                                    notes = notes.trim(),
                                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                                )
                            )
                        }
                    ) {
                        Text(if (isTh) "บันทึก" else "Save")
                    }
                }
            }
        }
    }
}
