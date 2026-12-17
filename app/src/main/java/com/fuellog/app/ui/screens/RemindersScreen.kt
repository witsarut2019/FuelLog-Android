package com.fuellog.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.ReminderType
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.EvaluatedReminder
import com.fuellog.app.domain.ReminderStatus
import com.fuellog.app.ui.components.ConfirmDeleteDialog
import com.fuellog.app.ui.components.EmptyVehicleState
import com.fuellog.app.ui.i18n.LocalStrings
import java.util.Locale

fun reminderIcon(type: ReminderType): ImageVector = when (type) {
    ReminderType.OIL_CHANGE -> Icons.Filled.OilBarrel
    ReminderType.SERVICE_CHECK -> Icons.Filled.Build
    ReminderType.TAX_PRB -> Icons.Filled.Description
    ReminderType.INSURANCE -> Icons.Filled.Security
    ReminderType.TIRES -> Icons.Filled.TireRepair
    ReminderType.BATTERY -> Icons.Filled.BatteryChargingFull
    ReminderType.BRAKES -> Icons.Filled.Warning
    ReminderType.OTHER -> Icons.Filled.NotificationsActive
}

@Composable
fun RemindersScreen(
    activeVehicle: Vehicle?,
    reminders: List<EvaluatedReminder>,
    onEditReminder: (ReminderEntry) -> Unit,
    onCompleteReminder: (ReminderEntry) -> Unit,
    onDeleteReminder: (ReminderEntry) -> Unit,
    onAddVehicle: () -> Unit,
    onLoadDemoData: () -> Unit
) {
    val strings = LocalStrings.current
    var pendingDelete by remember { mutableStateOf<ReminderEntry?>(null) }

    if (activeVehicle == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyVehicleState(onAddVehicle = onAddVehicle, onLoadDemoData = onLoadDemoData)
        }
        return
    }

    pendingDelete?.let { entry ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = strings.confirmDeleteMessage,
            onConfirm = {
                onDeleteReminder(entry)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    if (reminders.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.noRemindersTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.noRemindersSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val activeList = reminders.filter { !it.entry.isCompleted }
    val completedList = reminders.filter { it.entry.isCompleted }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeList.isNotEmpty()) {
            item {
                Text(
                    text = strings.activeRemindersSection,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(activeList, key = { it.entry.id }) { evaluated ->
                ReminderCard(
                    evaluated = evaluated,
                    onClick = { onEditReminder(evaluated.entry) },
                    onComplete = { onCompleteReminder(evaluated.entry) },
                    onDelete = { pendingDelete = evaluated.entry }
                )
            }
        }

        if (completedList.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.completedRemindersSection,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(completedList, key = { it.entry.id }) { evaluated ->
                ReminderCard(
                    evaluated = evaluated,
                    onClick = { onEditReminder(evaluated.entry) },
                    onComplete = {},
                    onDelete = { pendingDelete = evaluated.entry }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun ReminderCard(
    evaluated: EvaluatedReminder,
    onClick: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val entry = evaluated.entry
    val typeColor = Color(entry.type.colorHex)

    val (badgeText, badgeBg, badgeFg) = when (evaluated.status) {
        ReminderStatus.OVERDUE -> Triple(
            strings.statusOverdue,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        ReminderStatus.DUE_SOON -> Triple(
            strings.statusDueSoon,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        ReminderStatus.UPCOMING -> Triple(
            strings.statusUpcoming,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        ReminderStatus.COMPLETED -> Triple(
            strings.statusCompleted,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(typeColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = reminderIcon(entry.type),
                        contentDescription = null,
                        tint = typeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (entry.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = strings.reminderTypeLabel(entry.type),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Due Date & Odometer Details
            val details = buildList {
                entry.dueDateMillis?.let { dueMs ->
                    val dateStr = strings.formatDate(dueMs)
                    val remStr = evaluated.daysRemaining?.let { d ->
                        if (d < 0) String.format(Locale.US, strings.overdueDaysFmt, -d)
                        else String.format(Locale.US, strings.inDaysFmt, d)
                    }
                    add(if (remStr != null && !entry.isCompleted) "$dateStr ($remStr)" else dateStr)
                }
                entry.dueOdometerKm?.let { dueKm ->
                    val odoStr = strings.formatOdometer(dueKm)
                    val remStr = evaluated.kmRemaining?.let { km ->
                        val r = km.toInt()
                        if (r <= 0) String.format(Locale.US, strings.overdueKmFmt, -r)
                        else String.format(Locale.US, strings.inKmFmt, r)
                    }
                    add(if (remStr != null && !entry.isCompleted) "$odoStr ($remStr)" else odoStr)
                }
            }

            if (details.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    details.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Recurring indicator & Mark Done button
            if (!entry.isCompleted || entry.repeatMonths != null || entry.repeatKm != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val repeatParts = buildList {
                        entry.repeatMonths?.let { add("$it ${strings.monthsUnit}") }
                        entry.repeatKm?.let { add(strings.formatOdometer(it)) }
                    }
                    if (repeatParts.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${strings.repeatEveryLabel} ${repeatParts.joinToString(" / ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    if (!entry.isCompleted) {
                        FilledTonalButton(
                            onClick = onComplete,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.markDone, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (entry.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = entry.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDialog(
    vehicleId: Long,
    currentOdometerKm: Double,
    existing: ReminderEntry? = null,
    onSave: (ReminderEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: ReminderType.TAX_PRB) }
    var dueDateMillis by remember { mutableStateOf(existing?.dueDateMillis) }
    var dueOdoText by remember {
        mutableStateOf(existing?.dueOdometerKm?.let { String.format(Locale.US, "%.0f", it) } ?: "")
    }
    var repeatMonthsText by remember { mutableStateOf(existing?.repeatMonths?.toString() ?: "") }
    var repeatKmText by remember {
        mutableStateOf(existing?.repeatKm?.let { String.format(Locale.US, "%.0f", it) } ?: "")
    }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showTypeDropdown by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueDateMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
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
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existing == null) strings.addReminder else strings.editReminder,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.reminderTitleLabel) },
                    placeholder = { Text(strings.reminderTitlePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = showTypeDropdown,
                    onExpandedChange = { showTypeDropdown = it }
                ) {
                    OutlinedTextField(
                        value = strings.reminderTypeLabel(type),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.reminderTypeLabel) },
                        leadingIcon = {
                            Icon(
                                imageVector = reminderIcon(type),
                                contentDescription = null,
                                tint = Color(type.colorHex)
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showTypeDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = showTypeDropdown,
                        onDismissRequest = { showTypeDropdown = false }
                    ) {
                        ReminderType.entries.forEach { t ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = reminderIcon(t),
                                        contentDescription = null,
                                        tint = Color(t.colorHex)
                                    )
                                },
                                text = { Text(strings.reminderTypeLabel(t)) },
                                onClick = {
                                    type = t
                                    showTypeDropdown = false
                                }
                            )
                        }
                    }
                }

                // Due Date Picker
                OutlinedTextField(
                    value = dueDateMillis?.let { strings.formatDate(it) } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.dueDateOptionalLabel) },
                    trailingIcon = {
                        Row {
                            if (dueDateMillis != null) {
                                IconButton(onClick = { dueDateMillis = null }) {
                                    Icon(Icons.Filled.Clear, contentDescription = null)
                                }
                            }
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                )

                // Due Odometer
                OutlinedTextField(
                    value = dueOdoText,
                    onValueChange = { dueOdoText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.dueOdometerOptionalLabel) },
                    supportingText = if (currentOdometerKm > 0.0) {
                        { Text("${strings.lastOdometerHint} ${strings.formatOdometer(currentOdometerKm)}") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Recurring intervals
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = repeatMonthsText,
                        onValueChange = { repeatMonthsText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text(strings.repeatMonthsLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repeatKmText,
                        onValueChange = { repeatKmText = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text(strings.repeatKmLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val dueKm = dueOdoText.toDoubleOrNull()
                        if (title.isBlank() || (dueDateMillis == null && dueKm == null)) {
                            errorMessage = strings.reminderValidationError
                            return@Button
                        }
                        onSave(
                            ReminderEntry(
                                id = existing?.id ?: 0L,
                                vehicleId = vehicleId,
                                title = title.trim(),
                                type = type,
                                dueDateMillis = dueDateMillis,
                                dueOdometerKm = dueKm,
                                repeatMonths = repeatMonthsText.toIntOrNull()?.takeIf { it > 0 },
                                repeatKm = repeatKmText.toDoubleOrNull()?.takeIf { it > 0.0 },
                                isCompleted = existing?.isCompleted ?: false,
                                notes = notes.trim(),
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}
