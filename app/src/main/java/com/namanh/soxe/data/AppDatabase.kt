package com.namanh.soxe.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class Converters {
    @TypeConverter
    fun fromReminderType(value: ReminderType): String = value.name

    @TypeConverter
    fun toReminderType(value: String): ReminderType =
        runCatching { ReminderType.valueOf(value) }.getOrDefault(ReminderType.ODOMETER)
}

@Database(
    entities = [
        RefuelEntity::class,
        ExpenseCategoryEntity::class,
        ExpenseEntity::class,
        ReminderEntity::class,
        SavedPlaceEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE refuels ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE refuels ADD COLUMN longitude REAL")
                db.execSQL("ALTER TABLE expenses ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE expenses ADD COLUMN longitude REAL")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE expense_categories ADD COLUMN colorHex INTEGER NOT NULL DEFAULT 4294278144")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM expense_categories WHERE isDefault = 1")
                DEFAULT_CATEGORIES_WITH_COLORS.forEach { (name, color) ->
                    db.execSQL(
                        "INSERT INTO expense_categories (name, isDefault, colorHex) VALUES (?, 1, ?)",
                        arrayOf(name, color)
                    )
                }
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS saved_places (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, address TEXT NOT NULL, latitude REAL, longitude REAL)")
            }
        }

        val DEFAULT_CATEGORIES_WITH_COLORS = listOf(
            "Bảo dưỡng" to 0xFFF57C00L,      // Orange
            "Đăng kiểm & BH" to 0xFF5E35B1L, // Purple
            "Gửi xe & VETC" to 0xFF00897BL,  // Teal
            "Rửa xe" to 0xFF039BE5L,         // Sky Blue
            "Khác" to 0xFFE53935L            // Red
        )

        val DEFAULT_CATEGORIES = DEFAULT_CATEGORIES_WITH_COLORS.map { it.first }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "so_xe_ca_nhan.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getInstance(context).appDao()
                                DEFAULT_CATEGORIES_WITH_COLORS.forEach { (name, color) ->
                                    dao.insertCategory(
                                        ExpenseCategoryEntity(
                                            name = name,
                                            isDefault = true,
                                            colorHex = color
                                        )
                                    )
                                }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
