package com.fuellog.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuellog.app.data.local.AppLanguage
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.ui.i18n.LocalStrings

enum class AddEntryOption {
    FUEL,
    TOLL,
    MAINTENANCE,
    INSURANCE,
    WASH,
    PARKING,
    OTHER_EXPENSE,
    REMINDER
}

/**
 * Reusable DropdownMenu for picking what type of vehicle record to add:
 * Fuel, Toll / Easy Pass, Maintenance, Insurance / Tax, Car Wash, Parking, Other, or Reminder.
 */
@Composable
fun AddEntryDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onSelectOption: (AddEntryOption) -> Unit
) {
    val strings = LocalStrings.current
    val isTh = strings.language == AppLanguage.TH

    val isDark = isGlassDarkTheme()
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(18.dp),
        containerColor = if (isDark) Color(0xFA131C2B) else Color(0xFAFFFFFF)
    ) {
        // 1. Fuel
        DropdownMenuItem(
            leadingIcon = {
                MenuIconBadge(
                    icon = Icons.Filled.LocalGasStation,
                    bgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    iconColor = MaterialTheme.colorScheme.primary,
                    size = 32.dp
                )
            },
            text = {
                Text(
                    text = if (isTh) "เติมน้ำมัน" else "Fuel Refill",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            onClick = {
                onDismissRequest()
                onSelectOption(AddEntryOption.FUEL)
            }
        )

        // 2. Toll / Easy Pass (with official EXAT logo)
        DropdownMenuItem(
            leadingIcon = {
                EasyPassLogoBadge(size = 32.dp)
            },
            text = {
                Text(
                    text = if (isTh) "ทางด่วน / Easy Pass" else "Toll / Easy Pass",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            onClick = {
                onDismissRequest()
                onSelectOption(AddEntryOption.TOLL)
            }
        )

        // 3. Maintenance
        ExpenseCategoryDropdownRow(
            category = ExpenseCategory.MAINTENANCE,
            label = if (isTh) "ซ่อมบำรุง / เช็กระยะ" else "Maintenance / Service",
            onClick = {
                onDismissRequest()
                onSelectOption(AddEntryOption.MAINTENANCE)
            }
        )

        // 4. Insurance / Tax / PRB
        ExpenseCategoryDropdownRow(
            category = ExpenseCategory.INSURANCE,
            label = if (isTh) "ประกัน / ภาษี / พ.ร.บ." else "Insurance / Tax",
            onClick = {
                onDismissRequest()
                onSelectOption(AddEntryOption.INSURANCE)
            }
        )

        // 5. Car Wash
        ExpenseCategoryDropdownRow(
            category = ExpenseCategory.CAR_WASH,
            label = if (isTh) "ล้างรถ / ดูแลรถ" else "Car Wash / Detailing",
            onClick = {
                onDismissRequest()
                onSelectOption(AddEntryOption.WASH)
            }
        )

        // 6. Parking
        ExpenseCategoryDropdownRow(
            category = ExpenseCategory.PARKING,
            label = if (isTh) "ค่าจอดรถ" else "Parking Fee",
            onClick = {
                onDismissRequest()
                onSelectOption(AddEntryOption.PARKING)
            }
        )

        // 7. Other Expense
        ExpenseCategoryDropdownRow(
            category = ExpenseCategory.OTHER,
            label = if (isTh) "ค่าใช้จ่ายอื่นๆ" else "Other Expense",
            onClick = {
                onDismissRequest()
                onSelectOption(AddEntryOption.OTHER_EXPENSE)
            }
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )

        // 8. Reminder
        DropdownMenuItem(
            leadingIcon = {
                MenuIconBadge(
                    icon = Icons.Filled.NotificationsActive,
                    bgColor = Color(0xFF0284C7).copy(alpha = 0.14f),
                    iconColor = Color(0xFF0284C7),
                    size = 32.dp
                )
            },
            text = {
                Text(
                    text = if (isTh) "ตั้งแจ้งเตือนเช็กระยะ / พ.ร.บ." else "Service / Tax Reminder",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            onClick = {
                onDismissRequest()
                onSelectOption(AddEntryOption.REMINDER)
            }
        )
    }
}

@Composable
private fun ExpenseCategoryDropdownRow(
    category: ExpenseCategory,
    label: String,
    onClick: () -> Unit
) {
    val catColor = Color(category.colorHex)
    DropdownMenuItem(
        leadingIcon = {
            MenuIconBadge(
                icon = categoryIcon(category),
                bgColor = catColor.copy(alpha = 0.14f),
                iconColor = catColor,
                size = 32.dp
            )
        },
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        },
        onClick = onClick
    )
}
