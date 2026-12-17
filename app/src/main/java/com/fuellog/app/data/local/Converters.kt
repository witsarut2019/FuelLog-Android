package com.fuellog.app.data.local

import androidx.room.TypeConverter
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.ReminderType

class Converters {
    @TypeConverter
    fun fromFuelType(value: FuelType): String = value.name

    @TypeConverter
    fun toFuelType(value: String): FuelType =
        runCatching { FuelType.valueOf(value) }.getOrDefault(FuelType.GASOHOL_95)

    @TypeConverter
    fun fromExpenseCategory(value: ExpenseCategory): String = value.name

    @TypeConverter
    fun toExpenseCategory(value: String): ExpenseCategory =
        runCatching { ExpenseCategory.valueOf(value) }.getOrDefault(ExpenseCategory.OTHER)

    @TypeConverter
    fun fromReminderType(value: ReminderType): String = value.name

    @TypeConverter
    fun toReminderType(value: String): ReminderType =
        runCatching { ReminderType.valueOf(value) }.getOrDefault(ReminderType.OTHER)
}
