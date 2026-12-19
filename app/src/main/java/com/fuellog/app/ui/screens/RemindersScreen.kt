package com.fuellog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewWeek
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.ReminderType
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.EvaluatedReminder
import com.fuellog.app.domain.ReminderStatus
import com.fuellog.app.ui.components.ConfirmDeleteDialog
import com.fuellog.app.ui.components.EmptyVehicleState
import com.fuellog.app.ui.i18n.LocalStrings
import kotlinx.coroutines.launch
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

private data class KanbanColumnSpec(
    val status: ReminderStatus,
    val titleTh: String,
    val titleEn: String,
    val emptyTh: String,
    val emptyEn: String,
    val accentColor: Color,
    val items: List<EvaluatedReminder>
)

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
    val isTh = strings.language == AppLanguage.TH
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<ReminderEntry?>(null) }
    var isKanbanMode by remember { mutableStateOf(true) }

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

    val overdueList = remember(reminders) { reminders.filter { it.status == ReminderStatus.OVERDUE } }
    val dueSoonList = remember(reminders) { reminders.filter { it.status == ReminderStatus.DUE_SOON } }
    val upcomingList = remember(reminders) { reminders.filter { it.status == ReminderStatus.UPCOMING } }
    val completedList = remember(reminders) { reminders.filter { it.status == ReminderStatus.COMPLETED } }

    val kanbanColumns = remember(overdueList, dueSoonList, upcomingList, completedList) {
        listOf(
            KanbanColumnSpec(
                status = ReminderStatus.OVERDUE,
                titleTh = "เกินกำหนด",
                titleEn = "Overdue",
                emptyTh = "✓ ไม่มีรายการเกินกำหนด",
                emptyEn = "✓ No overdue tasks",
                accentColor = Color(0xFFDC2626),
                items = overdueList
            ),
            KanbanColumnSpec(
                status = ReminderStatus.DUE_SOON,
                titleTh = "ใกล้ถึงกำหนด",
                titleEn = "Due Soon",
                emptyTh = "ไม่มีรายการเร็วๆ นี้",
                emptyEn = "Nothing due soon",
                accentColor = Color(0xFFD97706),
                items = dueSoonList
            ),
            KanbanColumnSpec(
                status = ReminderStatus.UPCOMING,
                titleTh = "วางแผนไว้",
                titleEn = "Planned",
                emptyTh = "ไม่มีรายการที่วางแผน",
                emptyEn = "No planned tasks",
                accentColor = Color(0xFF0284C7),
                items = upcomingList
            ),
            KanbanColumnSpec(
                status = ReminderStatus.COMPLETED,
                titleTh = "เสร็จแล้ว",
                titleEn = "Done",
                emptyTh = "ยังไม่มีรายการที่เสร็จ",
                emptyEn = "No completed tasks",
                accentColor = Color(0xFF059669),
                items = completedList
            )
        )
    }

    val boardListState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Kanban Control Bar: View Toggle + Status Jump Pills
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isTh) "บอร์ดเช็กระยะ & แจ้งเตือน" else "Maintenance Kanban",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isTh) "ปัดซ้าย-ขวาเพื่อดูสถานะแต่ละคอลัมน์" else "Swipe columns to track service status",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Segmented Board / List Switcher
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isKanbanMode) MaterialTheme.colorScheme.surface else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { isKanbanMode = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ViewWeek,
                                    contentDescription = "Kanban",
                                    tint = if (isKanbanMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Kanban",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isKanbanMode) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isKanbanMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (!isKanbanMode) MaterialTheme.colorScheme.surface else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { isKanbanMode = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ViewAgenda,
                                    contentDescription = "List",
                                    tint = if (!isKanbanMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isTh) "รายการ" else "List",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (!isKanbanMode) FontWeight.Bold else FontWeight.Medium,
                                    color = if (!isKanbanMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Tap-to-jump Status Summary Pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(kanbanColumns.size) { index ->
                    val col = kanbanColumns[index]
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = col.accentColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, col.accentColor.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                if (!isKanbanMode) isKanbanMode = true
                                scope.launch { boardListState.animateScrollToItem(index) }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(col.accentColor)
                            )
                            Text(
                                text = if (isTh) col.titleTh else col.titleEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = col.accentColor
                            )
                            Surface(
                                shape = CircleShape,
                                color = col.accentColor
                            ) {
                                Text(
                                    text = col.items.size.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isKanbanMode) {
            // Horizontal Swipeable Kanban Board
            LazyRow(
                state = boardListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 84.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(kanbanColumns, key = { it.status.name }) { col ->
                    KanbanColumn(
                        column = col,
                        isTh = isTh,
                        onEditReminder = onEditReminder,
                        onCompleteReminder = onCompleteReminder,
                        onDeleteReminder = { pendingDelete = it }
                    )
                }
            }
        } else {
            // Classic Vertical List View
            val activeList = reminders.filter { !it.entry.isCompleted }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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
    }
}

@Composable
private fun KanbanColumn(
    column: KanbanColumnSpec,
    isTh: Boolean,
    onEditReminder: (ReminderEntry) -> Unit,
    onCompleteReminder: (ReminderEntry) -> Unit,
    onDeleteReminder: (ReminderEntry) -> Unit
) {
    Surface(
        modifier = Modifier
            .width(292.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            // Column Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(column.accentColor)
                    )
                    Text(
                        text = if (isTh) column.titleTh else column.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = column.accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${column.items.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = column.accentColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (column.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (isTh) column.emptyTh else column.emptyEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(column.items, key = { it.entry.id }) { evaluated ->
                        KanbanReminderCard(
                            evaluated = evaluated,
                            columnAccent = column.accentColor,
                            isTh = isTh,
                            onClick = { onEditReminder(evaluated.entry) },
                            onComplete = { onCompleteReminder(evaluated.entry) },
                            onDelete = { onDeleteReminder(evaluated.entry) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KanbanReminderCard(
    evaluated: EvaluatedReminder,
    columnAccent: Color,
    isTh: Boolean,
    onClick: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val entry = evaluated.entry
    val typeColor = Color(entry.type.colorHex)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left color-coded Kanban priority bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(columnAccent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tag chip + Delete button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = typeColor.copy(alpha = 0.13f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = reminderIcon(entry.type),
                                contentDescription = null,
                                tint = typeColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.reminderTypeLabel(entry.type),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = typeColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Card Title
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (entry.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Due Date & Odometer Metadata Chips
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    entry.dueDateMillis?.let { dueMs ->
                        val dateStr = strings.formatDate(dueMs)
                        val remStr = evaluated.daysRemaining?.let { d ->
                            if (d < 0) String.format(Locale.US, strings.overdueDaysFmt, -d)
                            else String.format(Locale.US, strings.inDaysFmt, d)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = columnAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (remStr != null && !entry.isCompleted) "$dateStr • $remStr" else dateStr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = if (!entry.isCompleted && evaluated.status == ReminderStatus.OVERDUE) columnAccent
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    entry.dueOdometerKm?.let { dueKm ->
                        val odoStr = strings.formatOdometer(dueKm)
                        val remStr = evaluated.kmRemaining?.let { km ->
                            val r = km.toInt()
                            if (r <= 0) String.format(Locale.US, strings.overdueKmFmt, -r)
                            else String.format(Locale.US, strings.inKmFmt, r)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = columnAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (remStr != null && !entry.isCompleted) "$odoStr • $remStr" else odoStr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Notes snippet if present
                if (entry.notes.isNotBlank()) {
                    Text(
                        text = entry.notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Footer: Recurring tag + 1-Tap Move to Done button
                val repeatParts = buildList {
                    entry.repeatMonths?.let { add("$it ${strings.monthsUnit}") }
                    entry.repeatKm?.let { add(strings.formatOdometer(it)) }
                }
                if (repeatParts.isNotEmpty() || !entry.isCompleted) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (repeatParts.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Repeat,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = repeatParts.joinToString("/"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        if (!entry.isCompleted) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF059669).copy(alpha = 0.13f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onComplete)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isTh) "ทำเสร็จแล้ว" else "Done",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF059669)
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
