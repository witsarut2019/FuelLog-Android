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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.PeriodFilter
import com.fuellog.app.domain.PeriodMode
import com.fuellog.app.ui.components.ConfirmDeleteDialog
import com.fuellog.app.ui.components.EmptyVehicleState
import com.fuellog.app.ui.components.ExpenseItemBadge
import com.fuellog.app.ui.components.IosGlassCard
import com.fuellog.app.ui.components.PeriodFilterBar
import com.fuellog.app.ui.components.categoryIcon
import com.fuellog.app.ui.i18n.LocalStrings

@Composable
fun ExpensesScreen(
    activeVehicle: Vehicle?,
    periodFilter: PeriodFilter,
    availableYears: List<Int>,
    expenses: List<ExpenseEntry>,
    selectedCategory: ExpenseCategory?,
    onSelectPeriodMode: (PeriodMode) -> Unit,
    onSelectPeriodYear: (Int) -> Unit,
    onSelectPeriodMonth: (Int) -> Unit,
    onStepPeriodPrevious: () -> Unit,
    onStepPeriodNext: () -> Unit,
    onSelectCategory: (ExpenseCategory?) -> Unit,
    onEditExpense: (ExpenseEntry) -> Unit,
    onDeleteExpense: (ExpenseEntry) -> Unit,
    onAddVehicle: () -> Unit,
    onLoadDemoData: () -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == com.fuellog.app.data.local.AppLanguage.TH
    var pendingDelete by remember { mutableStateOf<ExpenseEntry?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    if (activeVehicle == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyVehicleState(onAddVehicle = onAddVehicle, onLoadDemoData = onLoadDemoData)
        }
        return
    }

    val displayedExpenses = remember(expenses, searchQuery) {
        val q = searchQuery.trim().lowercase(java.util.Locale.US)
        if (q.isEmpty()) expenses else expenses.filter { e ->
            e.title.lowercase(java.util.Locale.US).contains(q) ||
                e.vendor.lowercase(java.util.Locale.US).contains(q) ||
                e.notes.lowercase(java.util.Locale.US).contains(q) ||
                strings.categoryLabel(e.category).lowercase(java.util.Locale.US).contains(q)
        }
    }

    pendingDelete?.let { entry ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = strings.confirmDeleteMessage,
            onConfirm = {
                onDeleteExpense(entry)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    val filteredTotal = displayedExpenses.sumOf { it.amount }

    Column(modifier = Modifier.fillMaxSize()) {
        // Period Filter Bar
        PeriodFilterBar(
            periodFilter = periodFilter,
            onSelectMode = onSelectPeriodMode,
            onStepPrevious = onStepPeriodPrevious,
            onStepNext = onStepPeriodNext,
            availableYears = availableYears,
            onSelectYear = onSelectPeriodYear,
            onSelectMonth = onSelectPeriodMonth,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
        )

        // Search Bar
        androidx.compose.material3.OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    if (isTh) "ค้นหารายการ, สถานที่, โน้ต..." else "Search title, place, notes...",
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp)
        )

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text(strings.all) }
                )
            }
            items(ExpenseCategory.entries) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = {
                        onSelectCategory(if (selectedCategory == category) null else category)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(strings.categoryLabel(category)) }
                )
            }
        }

        if (displayedExpenses.isEmpty()) {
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
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (periodFilter.mode == PeriodMode.ALL_TIME) strings.noExpensesTitle else strings.noEntriesInPeriod,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.noExpensesSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Total Enterprise Glass Card
            item {
                IosGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = selectedCategory?.let { strings.categoryLabel(it) } ?: strings.otherExpenses,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${displayedExpenses.size} ${strings.expensesCount}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = strings.formatCurrency(filteredTotal),
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            items(displayedExpenses, key = { it.id }) { entry ->
                ExpenseCard(
                    entry = entry,
                    onClick = { onEditExpense(entry) },
                    onDelete = { pendingDelete = entry }
                )
            }

            item { Spacer(Modifier.height(96.dp)) }
        }
    }
}

@Composable
private fun ExpenseCard(
    entry: ExpenseEntry,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current

    IosGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 2.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpenseItemBadge(
                title = entry.title,
                vendor = entry.vendor,
                category = entry.category,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = listOfNotNull(
                        strings.categoryLabel(entry.category),
                        entry.vendor.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val meta = listOfNotNull(
                    strings.formatDate(entry.timestamp),
                    entry.odometerKm?.let { strings.formatOdometer(it) }
                ).joinToString(" • ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.notes.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val hasLocation = entry.latitude != null && entry.longitude != null
                val hasReceipt = !entry.receiptPhotoPath.isNullOrBlank()
                if (hasLocation || hasReceipt) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val isTh = strings.language == com.fuellog.app.data.local.AppLanguage.TH
                    var showReceiptViewer by remember { mutableStateOf(false) }

                    if (showReceiptViewer && hasReceipt) {
                        com.fuellog.app.ui.components.ReceiptViewerDialog(
                            photoPath = entry.receiptPhotoPath!!,
                            isTh = isTh,
                            onDismiss = { showReceiptViewer = false }
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                            label = entry.vendor.ifBlank { entry.title }
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = strings.formatCurrency(entry.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
