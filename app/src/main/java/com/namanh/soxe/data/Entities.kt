package com.namanh.soxe.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "refuels")
data class RefuelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateMillis: Long,
    val odometer: Long,
    val liters: Double,
    val pricePerLiter: Long,
    val totalCost: Long,
    val isFullTank: Boolean,
    val station: String = "",
    val notes: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Entity(tableName = "expense_categories")
data class ExpenseCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isDefault: Boolean = false,
    val colorHex: Long = 0xFFF57C00L
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateMillis: Long,
    val odometer: Long,
    val categoryName: String,
    val title: String,
    val amount: Long,
    val location: String = "",
    val notes: String = "",
    val receiptImagePath: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

enum class ReminderType {
    ODOMETER,
    DATE,
    BOTH
}

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: ReminderType,
    val intervalKm: Long? = null,
    val lastOdometer: Long? = null,
    val nextOdometer: Long? = null,
    val intervalMonths: Int? = null,
    val lastDateMillis: Long? = null,
    val nextDateMillis: Long? = null,
    val notes: String = ""
)

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
)
