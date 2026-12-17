package com.fuellog.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.ui.components.VehicleColorPalette
import com.fuellog.app.ui.components.categoryIcon
import com.fuellog.app.ui.i18n.LocalStrings
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelEntryDialog(
    vehicle: Vehicle,
    lastOdometerKm: Double,
    existing: FuelEntry? = null,
    onSave: (FuelEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    var timestamp by remember { mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis()) }
    var odometerText by remember {
        mutableStateOf(existing?.odometerKm?.let { formatNumInput(it) } ?: "")
    }
    var litersText by remember {
        mutableStateOf(existing?.liters?.let { formatNumInput(it) } ?: "")
    }
    var pricePerLiterText by remember {
        mutableStateOf(existing?.pricePerLiter?.let { formatNumInput(it) } ?: "")
    }
    var totalCostText by remember {
        mutableStateOf(existing?.totalCost?.let { formatNumInput(it) } ?: "")
    }
    var fuelType by remember { mutableStateOf(existing?.fuelType ?: vehicle.fuelType) }
    var isFullTank by remember { mutableStateOf(existing?.isFullTank ?: true) }
    var isMissedPrevious by remember { mutableStateOf(existing?.isMissedPrevious ?: false) }
    var stationName by remember { mutableStateOf(existing?.stationName ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showFuelDropdown by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { timestamp = it }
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
                    text = if (existing == null) strings.addFuelEntry else strings.editFuelEntry,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Date Row (full-area tap target)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = strings.formatDate(timestamp),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.dateLabel) },
                        trailingIcon = {
                            Icon(imageVector = Icons.Filled.CalendarMonth, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showDatePicker = true }
                    )
                }

                // Odometer
                OutlinedTextField(
                    value = odometerText,
                    onValueChange = { odometerText = filterDecimal(it) },
                    label = { Text(strings.odometerLabel) },
                    supportingText = if (lastOdometerKm > 0.0) {
                        { Text("${strings.lastOdometerHint} ${strings.formatOdometer(lastOdometerKm)}") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Liters & Price/L (auto-calculates Total)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = litersText,
                        onValueChange = { newVal ->
                            litersText = filterDecimal(newVal)
                            val l = litersText.toDoubleOrNull()
                            val p = pricePerLiterText.toDoubleOrNull()
                            val t = totalCostText.toDoubleOrNull()
                            if (l != null && p != null && l > 0 && p > 0) {
                                totalCostText = formatNumInput(l * p)
                            } else if (l != null && t != null && l > 0 && t > 0) {
                                pricePerLiterText = formatNumInput(t / l)
                            }
                        },
                        label = { Text(strings.litersLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pricePerLiterText,
                        onValueChange = { newVal ->
                            pricePerLiterText = filterDecimal(newVal)
                            val l = litersText.toDoubleOrNull()
                            val p = pricePerLiterText.toDoubleOrNull()
                            val t = totalCostText.toDoubleOrNull()
                            if (l != null && p != null && l > 0 && p > 0) {
                                totalCostText = formatNumInput(l * p)
                            } else if (t != null && p != null && t > 0 && p > 0) {
                                litersText = formatNumInput(t / p)
                            }
                        },
                        label = { Text(strings.pricePerLiterLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Total Cost (auto-calculates Liters if Price/L is set)
                OutlinedTextField(
                    value = totalCostText,
                    onValueChange = { newVal ->
                        totalCostText = filterDecimal(newVal)
                        val t = totalCostText.toDoubleOrNull()
                        val p = pricePerLiterText.toDoubleOrNull()
                        val l = litersText.toDoubleOrNull()
                        if (t != null && p != null && t > 0 && p > 0) {
                            litersText = formatNumInput(t / p)
                        } else if (t != null && l != null && t > 0 && l > 0) {
                            pricePerLiterText = formatNumInput(t / l)
                        }
                    },
                    label = { Text(strings.totalCostLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Fuel Type Dropdown
                ExposedDropdownMenuBox(
                    expanded = showFuelDropdown,
                    onExpandedChange = { showFuelDropdown = it }
                ) {
                    OutlinedTextField(
                        value = strings.fuelTypeLabel(fuelType),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.fuelTypeLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showFuelDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = showFuelDropdown,
                        onDismissRequest = { showFuelDropdown = false }
                    ) {
                        FuelType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(strings.fuelTypeLabel(type)) },
                                onClick = {
                                    fuelType = type
                                    showFuelDropdown = false
                                }
                            )
                        }
                    }
                }

                // Full Tank & Missed Previous Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.fullTankLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings.fullTankDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isFullTank, onCheckedChange = { isFullTank = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.missedPreviousLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings.missedPreviousDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isMissedPrevious, onCheckedChange = { isMissedPrevious = it })
                }

                // Station & Notes
                OutlinedTextField(
                    value = stationName,
                    onValueChange = { stationName = it },
                    label = { Text(strings.stationLabel) },
                    placeholder = { Text(strings.stationPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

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
                        val odo = odometerText.toDoubleOrNull()
                        val lit = litersText.toDoubleOrNull()
                        val ppl = pricePerLiterText.toDoubleOrNull()
                        val tot = totalCostText.toDoubleOrNull()

                        val finalLiters = lit ?: if (tot != null && ppl != null && ppl > 0) tot / ppl else null
                        val finalPpl = ppl ?: if (tot != null && finalLiters != null && finalLiters > 0) tot / finalLiters else null
                        val finalTotal = tot ?: if (finalLiters != null && finalPpl != null) finalLiters * finalPpl else null

                        if (odo == null || odo < 0 || finalLiters == null || finalLiters <= 0 ||
                            finalPpl == null || finalPpl <= 0 || finalTotal == null || finalTotal <= 0
                        ) {
                            errorMessage = strings.fuelValidationError
                            return@Button
                        }

                        onSave(
                            FuelEntry(
                                id = existing?.id ?: 0L,
                                vehicleId = vehicle.id,
                                timestamp = timestamp,
                                odometerKm = odo,
                                liters = finalLiters,
                                pricePerLiter = finalPpl,
                                totalCost = finalTotal,
                                fuelType = fuelType,
                                isFullTank = isFullTank,
                                isMissedPrevious = isMissedPrevious,
                                stationName = stationName.trim(),
                                notes = notes.trim()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEntryDialog(
    vehicleId: Long,
    existing: ExpenseEntry? = null,
    onSave: (ExpenseEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    var timestamp by remember { mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis()) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: ExpenseCategory.MAINTENANCE) }
    var amountText by remember { mutableStateOf(existing?.amount?.let { formatNumInput(it) } ?: "") }
    var odometerText by remember { mutableStateOf(existing?.odometerKm?.let { formatNumInput(it) } ?: "") }
    var vendor by remember { mutableStateOf(existing?.vendor ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { timestamp = it }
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
                    text = if (existing == null) strings.addExpense else strings.editExpense,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.expenseTitleLabel) },
                    placeholder = { Text(strings.expenseTitlePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = showCategoryDropdown,
                    onExpandedChange = { showCategoryDropdown = it }
                ) {
                    OutlinedTextField(
                        value = strings.categoryLabel(category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.categoryLabel) },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = null,
                                tint = Color(category.colorHex)
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCategoryDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = showCategoryDropdown,
                        onDismissRequest = { showCategoryDropdown = false }
                    ) {
                        ExpenseCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        tint = Color(cat.colorHex)
                                    )
                                },
                                text = { Text(strings.categoryLabel(cat)) },
                                onClick = {
                                    category = cat
                                    showCategoryDropdown = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = filterDecimal(it) },
                    label = { Text(strings.amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = strings.formatDate(timestamp),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.dateLabel) },
                        trailingIcon = {
                            Icon(imageVector = Icons.Filled.CalendarMonth, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showDatePicker = true }
                    )
                }

                OutlinedTextField(
                    value = vendor,
                    onValueChange = { vendor = it },
                    label = { Text(strings.vendorLabel) },
                    placeholder = { Text(strings.vendorPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = odometerText,
                    onValueChange = { odometerText = filterDecimal(it) },
                    label = { Text(strings.odometerOptionalLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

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
                        val amount = amountText.toDoubleOrNull()
                        if (title.isBlank() || amount == null || amount <= 0.0) {
                            errorMessage = strings.expenseValidationError
                            return@Button
                        }
                        onSave(
                            ExpenseEntry(
                                id = existing?.id ?: 0L,
                                vehicleId = vehicleId,
                                timestamp = timestamp,
                                title = title.trim(),
                                category = category,
                                amount = amount,
                                odometerKm = odometerText.toDoubleOrNull(),
                                vendor = vendor.trim(),
                                notes = notes.trim()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDialog(
    existing: Vehicle? = null,
    onSave: (Vehicle) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    val initialModel = remember(existing) {
        existing?.let {
            com.fuellog.app.data.model.CarCatalog.findModel(it.modelKey)
                ?: com.fuellog.app.data.model.CarCatalog.detectModelFromText(it.name, it.makeModel, it.brand)
        }
    }

    var selectedBrandId by remember {
        mutableStateOf(
            existing?.brand?.takeIf { it.isNotBlank() }
                ?: initialModel?.brandId
                ?: com.fuellog.app.data.model.CarCatalog.brands.first().id
        )
    }
    var selectedModelKey by remember {
        mutableStateOf(
            existing?.modelKey?.takeIf { it.isNotBlank() }
                ?: initialModel?.key
                ?: com.fuellog.app.data.model.CarCatalog.modelsForBrand(selectedBrandId).firstOrNull()?.key.orEmpty()
        )
    }

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var makeModel by remember { mutableStateOf(existing?.makeModel ?: "") }
    var licensePlate by remember { mutableStateOf(existing?.licensePlate ?: "") }
    var yearText by remember { mutableStateOf(existing?.year?.toString() ?: "") }
    var fuelType by remember { mutableStateOf(existing?.fuelType ?: FuelType.GASOHOL_95) }
    var tankText by remember { mutableStateOf(existing?.tankCapacityLiters?.let { formatNumInput(it) } ?: "") }
    var initialOdoText by remember {
        mutableStateOf(
            if (existing != null && existing.initialOdometerKm > 0.0) formatNumInput(existing.initialOdometerKm) else ""
        )
    }
    var selectedColor by remember { mutableLongStateOf(existing?.colorHex ?: VehicleColorPalette.first()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showBrandDropdown by remember { mutableStateOf(false) }
    var showModelDropdown by remember { mutableStateOf(false) }
    var showFuelDropdown by remember { mutableStateOf(false) }

    val availableModels = remember(selectedBrandId) {
        com.fuellog.app.data.model.CarCatalog.modelsForBrand(selectedBrandId)
    }
    val currentModelSpec = remember(selectedModelKey) {
        com.fuellog.app.data.model.CarCatalog.findModel(selectedModelKey)
    }
    val previewDrawable = currentModelSpec?.bodyStyle?.backgroundRes
        ?: com.fuellog.app.data.model.CarBodyStyle.SEDAN.backgroundRes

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
                    text = if (existing == null) strings.addVehicle else strings.editVehicle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Live Car Model Preview Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = previewDrawable),
                        contentDescription = currentModelSpec?.modelName,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.72f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    ) {
                        val brandDisplay = com.fuellog.app.data.model.CarCatalog.findBrand(selectedBrandId)?.displayName.orEmpty()
                        if (brandDisplay.isNotBlank()) {
                            Text(
                                text = brandDisplay.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = currentModelSpec?.modelName ?: name.ifBlank { strings.addVehicle },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Brand & Model Selectors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = showBrandDropdown,
                        onExpandedChange = { showBrandDropdown = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = com.fuellog.app.data.model.CarCatalog.findBrand(selectedBrandId)?.displayName ?: selectedBrandId,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.carBrandLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showBrandDropdown) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = showBrandDropdown,
                            onDismissRequest = { showBrandDropdown = false }
                        ) {
                            com.fuellog.app.data.model.CarCatalog.brands.forEach { brand ->
                                DropdownMenuItem(
                                    text = { Text(brand.displayName) },
                                    onClick = {
                                        selectedBrandId = brand.id
                                        val firstModel = com.fuellog.app.data.model.CarCatalog.modelsForBrand(brand.id).firstOrNull()
                                        if (firstModel != null) {
                                            selectedModelKey = firstModel.key
                                            if (existing == null && name.isBlank()) {
                                                name = firstModel.modelName
                                            }
                                            makeModel = firstModel.modelName
                                            fuelType = firstModel.defaultFuelType
                                            if (tankText.isBlank() && firstModel.defaultTankLiters != null) {
                                                tankText = formatNumInput(firstModel.defaultTankLiters)
                                            }
                                        }
                                        showBrandDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = showModelDropdown,
                        onExpandedChange = { showModelDropdown = it },
                        modifier = Modifier.weight(1.15f)
                    ) {
                        OutlinedTextField(
                            value = currentModelSpec?.modelName ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.carModelLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showModelDropdown) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = showModelDropdown,
                            onDismissRequest = { showModelDropdown = false }
                        ) {
                            availableModels.forEach { spec ->
                                DropdownMenuItem(
                                    text = { Text(spec.modelName) },
                                    onClick = {
                                        selectedModelKey = spec.key
                                        if (existing == null && (name.isBlank() || com.fuellog.app.data.model.CarCatalog.models.any { it.modelName == name })) {
                                            name = spec.modelName
                                        }
                                        makeModel = spec.modelName
                                        fuelType = spec.defaultFuelType
                                        spec.defaultTankLiters?.let { tankText = formatNumInput(it) }
                                        showModelDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.vehicleNameLabel) },
                    placeholder = { Text(strings.vehicleNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = makeModel,
                    onValueChange = { makeModel = it },
                    label = { Text(strings.makeModelLabel) },
                    placeholder = { Text(strings.makeModelPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = licensePlate,
                        onValueChange = { licensePlate = it },
                        label = { Text(strings.licensePlateLabel) },
                        placeholder = { Text(strings.licensePlatePlaceholder) },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text(strings.yearLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = showFuelDropdown,
                    onExpandedChange = { showFuelDropdown = it }
                ) {
                    OutlinedTextField(
                        value = strings.fuelTypeLabel(fuelType),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.fuelTypeLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showFuelDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = showFuelDropdown,
                        onDismissRequest = { showFuelDropdown = false }
                    ) {
                        FuelType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(strings.fuelTypeLabel(type)) },
                                onClick = {
                                    fuelType = type
                                    showFuelDropdown = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = tankText,
                        onValueChange = { tankText = filterDecimal(it) },
                        label = { Text(strings.tankCapacityLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = initialOdoText,
                        onValueChange = { initialOdoText = filterDecimal(it) },
                        label = { Text(strings.initialOdometerLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Accent color picker
                Text(
                    text = strings.vehicleColorLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VehicleColorPalette.forEach { colorHex ->
                        val isSelected = selectedColor == colorHex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(colorHex))
                                .then(
                                    if (isSelected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { selectedColor = colorHex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    maxLines = 2,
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
                        if (name.isBlank()) {
                            errorMessage = strings.vehicleValidationError
                            return@Button
                        }
                        onSave(
                            Vehicle(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                brand = selectedBrandId,
                                modelKey = selectedModelKey,
                                makeModel = makeModel.trim(),
                                licensePlate = licensePlate.trim(),
                                year = yearText.toIntOrNull(),
                                fuelType = fuelType,
                                tankCapacityLiters = tankText.toDoubleOrNull(),
                                initialOdometerKm = initialOdoText.toDoubleOrNull() ?: 0.0,
                                colorHex = selectedColor,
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

private fun filterDecimal(input: String): String {
    var dotSeen = false
    return buildString {
        for (ch in input) {
            if (ch.isDigit()) {
                append(ch)
            } else if (ch == '.' && !dotSeen) {
                dotSeen = true
                append(ch)
            }
        }
    }
}

private fun formatNumInput(value: Double): String {
    val formatted = String.format(Locale.US, "%.2f", value)
    return formatted.trimEnd('0').trimEnd('.')
}
