package com.namanh.soxe.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Refuels
    @Query("SELECT * FROM refuels ORDER BY dateMillis DESC, odometer DESC")
    fun observeRefuels(): Flow<List<RefuelEntity>>

    @Query("SELECT * FROM refuels ORDER BY dateMillis DESC, odometer DESC")
    suspend fun getAllRefuels(): List<RefuelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRefuel(item: RefuelEntity): Long

    @Update
    suspend fun updateRefuel(item: RefuelEntity)

    @Delete
    suspend fun deleteRefuel(item: RefuelEntity)

    @Query("DELETE FROM refuels")
    suspend fun clearRefuels()

    // Categories
    @Query("SELECT * FROM expense_categories ORDER BY id ASC")
    fun observeCategories(): Flow<List<ExpenseCategoryEntity>>

    @Query("SELECT * FROM expense_categories ORDER BY id ASC")
    suspend fun getAllCategories(): List<ExpenseCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(item: ExpenseCategoryEntity): Long

    @Update
    suspend fun updateCategory(item: ExpenseCategoryEntity)

    @Delete
    suspend fun deleteCategory(item: ExpenseCategoryEntity)

    @Query("DELETE FROM expense_categories")
    suspend fun clearCategories()

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC, odometer DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC, odometer DESC")
    suspend fun getAllExpenses(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(item: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(item: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(item: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    // Reminders
    @Query("SELECT * FROM reminders ORDER BY id DESC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY id DESC")
    suspend fun getAllReminders(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(item: ReminderEntity): Long

    @Update
    suspend fun updateReminder(item: ReminderEntity)

    @Delete
    suspend fun deleteReminder(item: ReminderEntity)

    @Query("DELETE FROM reminders")
    suspend fun clearReminders()

    // Saved Places
    @Query("SELECT * FROM saved_places ORDER BY name COLLATE NOCASE ASC")
    fun observeSavedPlaces(): Flow<List<SavedPlaceEntity>>

    @Query("SELECT * FROM saved_places ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllSavedPlaces(): List<SavedPlaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPlace(item: SavedPlaceEntity): Long

    @Update
    suspend fun updateSavedPlace(item: SavedPlaceEntity)

    @Delete
    suspend fun deleteSavedPlace(item: SavedPlaceEntity)

    @Query("DELETE FROM saved_places")
    suspend fun clearSavedPlaces()
}
