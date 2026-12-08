package com.namanh.soxe.data

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "car_settings")

data class CarSettings(
    val carName: String = "Ô tô của tôi",
    val plate: String = "30H-00000",
    val fuelType: String = "RON 95-III",
    val currentOdometer: Long = 0L,
    val tankCapacity: Double = 50.0,
    val defaultFuelPrice: Long = 19050L,
    val fuelRegion: Int = 1,
    val lastPriceSyncMillis: Long = 0L,
    val lastSyncedFuelLabel: String = "",
    val plateColor: String = "T",
    val inspectionStamp: String = "",
    val vinLast6: String = "",
    val inspectionFiles: List<String> = emptyList()
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val CAR_NAME = stringPreferencesKey("car_name")
        val PLATE = stringPreferencesKey("plate")
        val FUEL_TYPE = stringPreferencesKey("fuel_type")
        val ODOMETER = longPreferencesKey("current_odometer")
        val TANK_CAPACITY = doublePreferencesKey("tank_capacity")
        val DEFAULT_FUEL_PRICE = longPreferencesKey("default_fuel_price")
        val FUEL_REGION = intPreferencesKey("fuel_region")
        val LAST_PRICE_SYNC = longPreferencesKey("last_price_sync")
        val LAST_SYNCED_FUEL_LABEL = stringPreferencesKey("last_synced_fuel_label")
        val PLATE_COLOR = stringPreferencesKey("plate_color")
        val INSPECTION_STAMP = stringPreferencesKey("inspection_stamp")
        val VIN_LAST_6 = stringPreferencesKey("vin_last_6")
        val INSPECTION_FILES = stringPreferencesKey("inspection_files")
    }

    val settingsFlow: Flow<CarSettings> = context.dataStore.data.map { prefs ->
        CarSettings(
            carName = prefs[Keys.CAR_NAME] ?: "Ô tô của tôi",
            plate = prefs[Keys.PLATE] ?: "30H-00000",
            fuelType = prefs[Keys.FUEL_TYPE] ?: "RON 95-III",
            currentOdometer = prefs[Keys.ODOMETER] ?: 0L,
            tankCapacity = prefs[Keys.TANK_CAPACITY] ?: 50.0,
            defaultFuelPrice = prefs[Keys.DEFAULT_FUEL_PRICE] ?: 19050L,
            fuelRegion = prefs[Keys.FUEL_REGION] ?: 1,
            lastPriceSyncMillis = prefs[Keys.LAST_PRICE_SYNC] ?: 0L,
            lastSyncedFuelLabel = prefs[Keys.LAST_SYNCED_FUEL_LABEL] ?: "",
            plateColor = prefs[Keys.PLATE_COLOR] ?: "T",
            inspectionStamp = prefs[Keys.INSPECTION_STAMP] ?: "",
            vinLast6 = prefs[Keys.VIN_LAST_6] ?: "",
            inspectionFiles = (prefs[Keys.INSPECTION_FILES] ?: "")
                .split('\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        )
    }

    suspend fun updateCarSettings(settings: CarSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CAR_NAME] = settings.carName
            prefs[Keys.PLATE] = settings.plate
            prefs[Keys.FUEL_TYPE] = settings.fuelType
            prefs[Keys.ODOMETER] = settings.currentOdometer
            prefs[Keys.TANK_CAPACITY] = settings.tankCapacity
            prefs[Keys.DEFAULT_FUEL_PRICE] = settings.defaultFuelPrice
            prefs[Keys.FUEL_REGION] = settings.fuelRegion
            prefs[Keys.LAST_PRICE_SYNC] = settings.lastPriceSyncMillis
            prefs[Keys.LAST_SYNCED_FUEL_LABEL] = settings.lastSyncedFuelLabel
            prefs[Keys.PLATE_COLOR] = settings.plateColor
            prefs[Keys.INSPECTION_STAMP] = settings.inspectionStamp
            prefs[Keys.VIN_LAST_6] = settings.vinLast6
            prefs[Keys.INSPECTION_FILES] = settings.inspectionFiles.joinToString("\n")
        }
    }

    suspend fun updateInspectionFiles(files: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INSPECTION_FILES] = files.joinToString("\n")
        }
    }

    suspend fun updateSyncedFuelPrice(price: Long, label: String, syncMillis: Long) {
        if (price <= 0) return
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_FUEL_PRICE] = price
            prefs[Keys.LAST_SYNCED_FUEL_LABEL] = label
            prefs[Keys.LAST_PRICE_SYNC] = syncMillis
        }
    }

    suspend fun updateOdometerIfHigher(newOdometer: Long) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.ODOMETER] ?: 0L
            if (newOdometer > current) {
                prefs[Keys.ODOMETER] = newOdometer
            }
        }
    }

    suspend fun updateDefaultFuelPrice(newPrice: Long) {
        if (newPrice <= 0) return
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_FUEL_PRICE] = newPrice
        }
    }
}
