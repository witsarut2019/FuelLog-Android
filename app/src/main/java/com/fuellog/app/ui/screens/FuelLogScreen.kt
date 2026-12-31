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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ComputedFuelLog
import com.fuellog.app.domain.PeriodFilter
import com.fuellog.app.domain.PeriodMode
import com.fuellog.app.domain.VehicleSummary
import com.fuellog.app.ui.components.ConfirmDeleteDialog
import com.fuellog.app.ui.components.EmptyVehicleState
import com.fuellog.app.ui.components.FuelStationBadge
import com.fuellog.app.ui.components.IosGlassCard
import com.fuellog.app.ui.components.PeriodFilterBar
import com.fuellog.app.ui.i18n.LocalStrings

@Composable
fun FuelLogScreen(
    activeVehicle: Vehicle?,
    periodFilter: PeriodFilter,
    availableYears: List<Int>,
    summary: VehicleSummary,
    fuelLogs: List<ComputedFuelLog>,
    onSelectPeriodMode: (PeriodMode) -> Unit,
    onSelectPeriodYear: (Int) -> Unit,
    onSelectPeriodMonth: (Int) -> Unit,
    onStepPeriodPrevious: () -> Unit,
    onStepPeriodNext: () -> Unit,
    onEditEntry: (FuelEntry) -> Unit,
    onDeleteEntry: (FuelEntry) -> Unit,
    onAddVehicle: () -> Unit,
    onLoadDemoData: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == com.fuellog.app.data.local.AppLanguage.TH
    var pendingDelete by remember { mutableStateOf<FuelEntry?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFuelType by remember { mutableStateOf<com.fuellog.app.data.model.FuelType?>(null) }

    if (activeVehicle == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyVehicleState(onAddVehicle = onAddVehicle, onLoadDemoData = onLoadDemoData)
        }
        return
    }

    val availableFuelTypes = remember(fuelLogs) {
        fuelLogs.map { it.entry.fuelType }.distinct()
    }
    val displayedFuelLogs = remember(fuelLogs, searchQuery, selectedFuelType) {
        val q = searchQuery.trim().lowercase(java.util.Locale.US)
        fuelLogs.filter { item ->
            val matchType = selectedFuelType == null || item.entry.fuelType == selectedFuelType
            val matchQuery = q.isEmpty() ||
                item.entry.stationName.lowercase(java.util.Locale.US).contains(q) ||
                item.entry.notes.lowercase(java.util.Locale.US).contains(q) ||
                strings.fuelTypeLabel(item.entry.fuelType).lowercase(java.util.Locale.US).contains(q)
            matchType && matchQuery
        }
    }

    pendingDelete?.let { entry ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = strings.confirmDeleteMessage,
            onConfirm = {
                onDeleteEntry(entry)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PeriodFilterBar(
                periodFilter = periodFilter,
                onSelectMode = onSelectPeriodMode,
                onStepPrevious = onStepPeriodPrevious,
                onStepNext = onStepPeriodNext,
                availableYears = availableYears,
                onSelectYear = onSelectPeriodYear,
                onSelectMonth = onSelectPeriodMonth
            )
        }

        if (fuelLogs.isNotEmpty()) {
            item {
                androidx.compose.material3.OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (isTh) "ค้นหาปั๊มน้ำมัน, ชนิดน้ำมัน, โน้ต..." else "Search station, fuel type, notes...",
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (availableFuelTypes.size > 1) {
                item {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            androidx.compose.material3.FilterChip(
                                selected = selectedFuelType == null,
                                onClick = { selectedFuelType = null },
                                label = { Text(strings.all) }
                            )
                        }
                        items(availableFuelTypes) { ft ->
                            androidx.compose.material3.FilterChip(
                                selected = selectedFuelType == ft,
                                onClick = {
                                    selectedFuelType = if (selectedFuelType == ft) null else ft
                                },
                                leadingIcon = {
                                    com.fuellog.app.ui.components.ThaiFuelGradeBadge(fuelType = ft)
                                },
                                label = { Text(strings.fuelTypeLabel(ft)) }
                            )
                        }
                    }
                }
            }
        }

        if (displayedFuelLogs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 16.dp),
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
                                imageVector = Icons.Filled.LocalGasStation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = if (periodFilter.mode == PeriodMode.ALL_TIME) strings.noFuelLogsTitle else strings.noEntriesInPeriod,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.noFuelLogsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Compact Enterprise Glass Summary Header
            item {
                val isEvList = displayedFuelLogs.isNotEmpty() && displayedFuelLogs.all { it.entry.fuelType.isElectric }
                val effUnit = if (isEvList) (if (isTh) "กม./kWh" else "km/kWh") else strings.unitKmPerLiter
                val volUnit = if (isEvList) "kWh" else strings.unitLiter

                IosGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = strings.avgConsumption,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = summary.avgKmPerLiter?.let {
                                    "${strings.formatDecimal(it, 2)} $effUnit"
                                } ?: "—",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (isEvList && summary.avgLitersPer100Km != null) {
                                Text(
                                    text = "${strings.formatDecimal(summary.avgLitersPer100Km, 1)} kWh/100${if (isTh) "กม." else "km"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isEvList) (if (isTh) "พลังงานรวม" else "Total Energy") else strings.totalFuelUsed,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${strings.formatDecimal(summary.totalLiters, 1)} $volUnit",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isEvList) (if (isTh) "ค่าชาร์จรวม" else "Charge Spend") else strings.fuelSpend,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = strings.formatCurrency(summary.totalFuelCost),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            items(displayedFuelLogs, key = { it.entry.id }) { computed ->
                FuelLogCard(
                    computed = computed,
                    onClick = { onEditEntry(computed.entry) },
                    onDelete = { pendingDelete = computed.entry }
                )
            }
        }

        item { Spacer(Modifier.height(96.dp)) }
    }
}

@Composable
private fun FuelLogCard(
    computed: ComputedFuelLog,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val entry = computed.entry
    val isEv = entry.fuelType.isElectric
    val unitVol = if (isEv) "kWh" else strings.unitLiter

    IosGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 2.dp,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FuelStationBadge(
                    stationName = entry.stationName,
                    size = 42.dp,
                    isElectric = isEv
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.stationName.ifBlank { strings.fuelTypeLabel(entry.fuelType) },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        val badgeText = when {
                            isEv && !entry.chargeType.isNullOrBlank() -> when (entry.chargeType) {
                                "HOME_AC" -> "Home AC"
                                "PUBLIC_AC" -> "Public AC"
                                "DC_FAST" -> "DC Fast"
                                else -> entry.chargeType
                            }
                            entry.isMissedPrevious -> strings.missedBadge
                            entry.isFullTank -> strings.fullTankBadge
                            else -> strings.partialTankBadge
                        }
                        val badgeBg = when {
                            isEv -> Color(0xFF0284C7).copy(alpha = 0.14f)
                            entry.isMissedPrevious -> MaterialTheme.colorScheme.errorContainer
                            entry.isFullTank -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        }
                        val badgeFg = when {
                            isEv -> Color(0xFF0284C7)
                            entry.isMissedPrevious -> MaterialTheme.colorScheme.onErrorContainer
                            entry.isFullTank -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeBg
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    val socText = if (isEv && entry.socStartPercent != null && entry.socEndPercent != null) {
                        " • SoC ${entry.socStartPercent}% → ${entry.socEndPercent}%"
                    } else ""
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        com.fuellog.app.ui.components.ThaiFuelGradeBadge(fuelType = entry.fuelType)
                        Text(
                            text = "${strings.formatDate(entry.timestamp)}$socText",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.formatCurrency(entry.totalCost),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${strings.formatDecimal(entry.liters, 2)} $unitVol × ${strings.formatDecimal(entry.pricePerLiter, 2)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.formatOdometer(entry.odometerKm),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold
                    )
                    computed.deltaKmFromPrev?.let { delta ->
                        Text(
                            text = " (+${strings.formatDecimal(delta, 0)} ${strings.unitKm})",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when {
                    computed.kmPerLiter != null -> {
                        val effUnit = if (entry.fuelType.isElectric) {
                            if (strings.language == com.fuellog.app.data.local.AppLanguage.TH) "กม./kWh" else "km/kWh"
                        } else strings.unitKmPerLiter
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${strings.formatDecimal(computed.kmPerLiter, 2)} $effUnit",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            computed.costPerKm?.let { cpk ->
                                Text(
                                    text = " • ${strings.formatDecimal(cpk, 2)} ${strings.unitPerKm}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    computed.isPartialPending -> {
                        Text(
                            text = strings.partialPendingHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    else -> {
                        Text(
                            text = "—",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val context = androidx.compose.ui.platform.LocalContext.current
            val isTh = strings.language == com.fuellog.app.data.local.AppLanguage.TH
            val hasLocation = entry.latitude != null && entry.longitude != null
            val hasReceipt = !entry.receiptPhotoPath.isNullOrBlank()
            var showReceiptViewer by remember { mutableStateOf(false) }

            if (showReceiptViewer && hasReceipt) {
                com.fuellog.app.ui.components.ReceiptViewerDialog(
                    photoPath = entry.receiptPhotoPath!!,
                    isTh = isTh,
                    onDismiss = { showReceiptViewer = false }
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (hasLocation) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    com.fuellog.app.ui.components.openLocationInMaps(
                                        context = context,
                                        latitude = entry.latitude!!,
                                        longitude = entry.longitude!!,
                                        label = entry.stationName.ifBlank { strings.fuelLogsTitle }
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Place,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isTh) "แผนที่" else "Map",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    if (hasReceipt) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showReceiptViewer = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isTh) "ใบเสร็จ" else "Receipt",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    if (entry.notes.isNotBlank()) {
                        Text(
                            text = entry.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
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
        }
    }
}
