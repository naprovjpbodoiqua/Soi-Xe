package com.namanh.soxe.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.namanh.soxe.data.AppDatabase
import com.namanh.soxe.data.BackupManager
import com.namanh.soxe.data.CarSettings
import com.namanh.soxe.data.ExpenseCategoryEntity
import com.namanh.soxe.data.ExpenseEntity
import com.namanh.soxe.data.FuelPriceEntry
import com.namanh.soxe.data.PetrolimexPriceFetcher
import com.namanh.soxe.data.RefuelEntity
import com.namanh.soxe.data.SavedPlaceEntity
import com.namanh.soxe.data.SettingsStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class RefuelItemMetrics(
    val distanceKm: Long? = null,
    val kmPerLiter: Double? = null,
    val isExactFullTank: Boolean = false
)

enum class DateRangePreset(val label: String) {
    THIS_MONTH("Tháng này"),
    LAST_30_DAYS("30 ngày"),
    THIS_YEAR("Năm nay"),
    ALL_TIME("Tất cả")
}

data class CategorySlice(
    val name: String,
    val amount: Long,
    val colorHex: Long
)

data class RangeSummary(
    val startMillis: Long,
    val endMillis: Long,
    val distanceKm: Long,
    val totalLiters: Double,
    val fuelCost: Long,
    val expenseCost: Long,
    val totalCost: Long,
    val avgKmPerLiter: Double?,
    val refuelCount: Int,
    val categoryBreakdown: List<CategorySlice> = emptyList()
)

data class MonthlyBarPoint(
    val label: String,
    val slices: List<CategorySlice>
) {
    val total: Long get() = slices.sumOf { it.amount }
}

data class EfficiencyChartPoint(
    val dateMillis: Long,
    val kmPerLiter: Double
)

data class FuelStats(
    val avgKmPerLiter: Double? = null,
    val avgLitersPer100Km: Double? = null,
    val costPerKm: Long? = null,
    val totalTrackedKm: Long = 0L,
    val metricsByRefuelId: Map<Long, RefuelItemMetrics> = emptyMap(),
    val efficiencySeries: List<EfficiencyChartPoint> = emptyList()
)

data class MainUiState(
    val settings: CarSettings = CarSettings(),
    val refuels: List<RefuelEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val categories: List<ExpenseCategoryEntity> = emptyList(),
    val savedPlaces: List<SavedPlaceEntity> = emptyList(),
    val fuelStats: FuelStats = FuelStats(),
    val rangeStartMillis: Long = defaultMonthStart(),
    val rangeEndMillis: Long = defaultTodayEnd(),
    val rangeSummary: RangeSummary = RangeSummary(
        startMillis = defaultMonthStart(),
        endMillis = defaultTodayEnd(),
        distanceKm = 0L,
        totalLiters = 0.0,
        fuelCost = 0L,
        expenseCost = 0L,
        totalCost = 0L,
        avgKmPerLiter = null,
        refuelCount = 0
    ),
    val rangeEfficiencySeries: List<EfficiencyChartPoint> = emptyList(),
    val monthlyBars: List<MonthlyBarPoint> = emptyList(),
    val barChartTitle: String = "Biểu đồ chi phí theo ngày",
    val totalSpend: Long = 0L,
    val isSyncingPrice: Boolean = false,
    val petrolimexPrices: List<FuelPriceEntry> = emptyList(),
    val isAllTime: Boolean = false,
    val displayStartMillis: Long = defaultMonthStart(),
    val displayEndMillis: Long = defaultTodayEnd()
)

private fun defaultMonthStart(): Long {
    return Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun defaultTodayEnd(): Long {
    return Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).appDao()
    private val settingsStore = SettingsStore(application)

    private val _dateRange = MutableStateFlow(defaultMonthStart() to defaultTodayEnd())
    private val _isSyncingPrice = MutableStateFlow(false)
    private val _petrolimexPrices = MutableStateFlow<List<FuelPriceEntry>>(emptyList())

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        settingsStore.settingsFlow,
        dao.observeRefuels(),
        dao.observeExpenses(),
        dao.observeCategories(),
        _dateRange
    ) { settings, refuels, expenses, categories, (startMillis, endMillis) ->
        val stats = computeFuelStats(refuels)
        val colorMap = categories.associate { it.name to it.colorHex }
        val isAllTime = (startMillis == 0L && endMillis == Long.MAX_VALUE)
        val earliestDate = (refuels.map { it.dateMillis } + expenses.map { it.dateMillis }).minOrNull()
        val latestDate = (refuels.map { it.dateMillis } + expenses.map { it.dateMillis }).maxOrNull()
        val effectiveEnd = if (endMillis == Long.MAX_VALUE) maxOf(defaultTodayEnd(), latestDate ?: defaultTodayEnd()) else endMillis
        val displayStart = if (isAllTime) (earliestDate ?: defaultMonthStart()) else startMillis

        val summary = computeRangeSummary(startMillis, endMillis, refuels, expenses, stats, colorMap)
        val rangeSeries = if (isAllTime) stats.efficiencySeries else stats.efficiencySeries.filter { it.dateMillis in startMillis..endMillis }
        val (barTitle, bars) = computeRangeBars(startMillis, effectiveEnd, refuels, expenses, colorMap)
        val totalSpend = refuels.sumOf { it.totalCost } + expenses.sumOf { it.amount }

        MainUiState(
            settings = settings,
            refuels = refuels,
            expenses = expenses,
            categories = categories,
            fuelStats = stats,
            rangeStartMillis = startMillis,
            rangeEndMillis = endMillis,
            rangeSummary = summary,
            rangeEfficiencySeries = rangeSeries,
            monthlyBars = bars,
            barChartTitle = barTitle,
            totalSpend = totalSpend,
            isAllTime = isAllTime,
            displayStartMillis = displayStart,
            displayEndMillis = effectiveEnd
        )
    }.combine(_isSyncingPrice) { state, syncing ->
        state.copy(isSyncingPrice = syncing)
    }.combine(_petrolimexPrices) { state, prices ->
        state.copy(petrolimexPrices = prices)
    }.combine(dao.observeSavedPlaces()) { state, places ->
        state.copy(savedPlaces = places)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainUiState())

    init {
        viewModelScope.launch {
            val s = settingsStore.settingsFlow.first()
            val result = PetrolimexPriceFetcher.fetchPetrolimexPrices()
            result.onSuccess { entries ->
                _petrolimexPrices.value = entries
                if (System.currentTimeMillis() - s.lastPriceSyncMillis > 12L * 3600L * 1000L) {
                    val matched = PetrolimexPriceFetcher.matchPriceForFuelType(entries, s.fuelType, s.fuelRegion)
                    if (matched != null) {
                        settingsStore.updateSyncedFuelPrice(matched.first, matched.second, System.currentTimeMillis())
                    }
                }
            }
        }
    }

    fun syncPetrolimexPrice(
        fuelTypeOverride: String? = null,
        regionOverride: Int? = null,
        silent: Boolean = false
    ) = viewModelScope.launch {
        if (_isSyncingPrice.value) return@launch
        _isSyncingPrice.value = true
        try {
            val current = settingsStore.settingsFlow.first()
            val targetFuel = fuelTypeOverride ?: current.fuelType
            val targetRegion = regionOverride ?: current.fuelRegion

            if (fuelTypeOverride != null || regionOverride != null) {
                settingsStore.updateCarSettings(
                    current.copy(fuelType = targetFuel, fuelRegion = targetRegion)
                )
            }

            val result = PetrolimexPriceFetcher.fetchPetrolimexPrices()
            result.onSuccess { entries ->
                _petrolimexPrices.value = entries
                val matched = PetrolimexPriceFetcher.matchPriceForFuelType(entries, targetFuel, targetRegion)
                if (matched != null) {
                    val (price, label) = matched
                    settingsStore.updateSyncedFuelPrice(price, label, System.currentTimeMillis())
                    if (!silent) {
                        _messages.emit("Đã cập nhật giá $label (Vùng $targetRegion): ${formatVnd(price)}")
                    }
                } else if (!silent) {
                    _messages.emit("Không khớp loại nhiên liệu \"$targetFuel\"")
                }
            }.onFailure { err ->
                if (!silent) {
                    _messages.emit("Không lấy được giá Petrolimex (${err.message ?: "lỗi mạng"}), giữ nguyên giá cũ")
                }
            }
        } finally {
            _isSyncingPrice.value = false
        }
    }

    fun setStartDate(millis: Long) {
        val normalized = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val curEnd = _dateRange.value.second
        _dateRange.value = if (normalized > curEnd) normalized to normalized + 86_399_999L else normalized to curEnd
    }

    fun setEndDate(millis: Long) {
        val normalized = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        val curStart = _dateRange.value.first
        _dateRange.value = if (normalized < curStart) (normalized - 86_399_999L) to normalized else curStart to normalized
    }

    fun applyPreset(preset: DateRangePreset) {
        val end = if (preset == DateRangePreset.ALL_TIME) Long.MAX_VALUE else defaultTodayEnd()
        val cal = Calendar.getInstance()
        val start = when (preset) {
            DateRangePreset.THIS_MONTH -> defaultMonthStart()
            DateRangePreset.LAST_30_DAYS -> {
                cal.add(Calendar.DAY_OF_YEAR, -30)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateRangePreset.THIS_YEAR -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateRangePreset.ALL_TIME -> 0L
        }
        _dateRange.value = start to end
    }

    fun saveRefuel(
        item: RefuelEntity,
        selectedFuelType: String? = null,
        selectedFuelRegion: Int? = null
    ) = viewModelScope.launch {
        if (item.id == 0L) dao.insertRefuel(item) else dao.updateRefuel(item)
        settingsStore.updateOdometerIfHigher(item.odometer)
        settingsStore.updateDefaultFuelPrice(item.pricePerLiter)
        val current = settingsStore.settingsFlow.first()
        val newFuelType = if (!selectedFuelType.isNullOrBlank()) selectedFuelType else current.fuelType
        val newFuelRegion = selectedFuelRegion ?: current.fuelRegion
        if (current.fuelType != newFuelType || current.fuelRegion != newFuelRegion) {
            settingsStore.updateCarSettings(
                current.copy(fuelType = newFuelType, fuelRegion = newFuelRegion)
            )
        }
        _messages.emit("Đã lưu lần đổ xăng")
    }

    fun deleteRefuel(item: RefuelEntity) = viewModelScope.launch {
        dao.deleteRefuel(item)
        _messages.emit("Đã xoá bản ghi đổ xăng")
    }

    fun saveExpense(item: ExpenseEntity) = viewModelScope.launch {
        if (item.id == 0L) dao.insertExpense(item) else dao.updateExpense(item)
        settingsStore.updateOdometerIfHigher(item.odometer)
        _messages.emit("Đã lưu chi phí")
    }

    fun deleteExpense(item: ExpenseEntity) = viewModelScope.launch {
        dao.deleteExpense(item)
        _messages.emit("Đã xoá chi phí")
    }

    fun updateCarSettings(settings: CarSettings) = viewModelScope.launch {
        settingsStore.updateCarSettings(settings)
        _messages.emit("Đã lưu thông tin xe & cấu hình")
    }

    fun addCategory(name: String, colorHex: Long = 0xFFF57C00L) = viewModelScope.launch {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            dao.insertCategory(ExpenseCategoryEntity(name = trimmed, isDefault = false, colorHex = colorHex))
            _messages.emit("Đã thêm danh mục \"$trimmed\"")
        }
    }

    fun updateCategoryColor(cat: ExpenseCategoryEntity, colorHex: Long) = viewModelScope.launch {
        dao.updateCategory(cat.copy(colorHex = colorHex))
        _messages.emit("Đã đổi màu danh mục \"${cat.name}\"")
    }

    fun deleteCategory(cat: ExpenseCategoryEntity) = viewModelScope.launch {
        dao.deleteCategory(cat)
        _messages.emit("Đã xoá danh mục \"${cat.name}\"")
    }

    fun saveSavedPlace(place: SavedPlaceEntity) = viewModelScope.launch {
        if (place.id == 0L) dao.insertSavedPlace(place) else dao.updateSavedPlace(place)
        _messages.emit("Đã lưu địa điểm \"${place.name}\"")
    }

    fun deleteSavedPlace(place: SavedPlaceEntity) = viewModelScope.launch {
        dao.deleteSavedPlace(place)
        _messages.emit("Đã xoá địa điểm \"${place.name}\"")
    }

    fun addInspectionFile(path: String) = viewModelScope.launch {
        val current = settingsStore.settingsFlow.first()
        val updated = (current.inspectionFiles + path).distinct()
        settingsStore.updateInspectionFiles(updated)
        _messages.emit("Đã lưu tệp đăng kiểm")
    }

    fun removeInspectionFile(path: String) = viewModelScope.launch {
        val current = settingsStore.settingsFlow.first()
        val updated = current.inspectionFiles.filterNot { it == path }
        settingsStore.updateInspectionFiles(updated)
        runCatching { java.io.File(path).delete() }
        _messages.emit("Đã xoá tệp đăng kiểm")
    }

    fun exportBackupZip(uri: Uri) = viewModelScope.launch {
        val res = BackupManager.exportBackupZip(getApplication(), uri, dao, settingsStore)
        _messages.emit(if (res.isSuccess) "Đã sao lưu thành công!" else "Lỗi sao lưu: ${res.exceptionOrNull()?.message}")
    }

    fun importBackupZip(uri: Uri) = viewModelScope.launch {
        val res = BackupManager.importBackupZip(getApplication(), uri, dao, settingsStore)
        _messages.emit(if (res.isSuccess) "Đã khôi phục toàn bộ dữ liệu!" else "Lỗi khôi phục: ${res.exceptionOrNull()?.message}")
    }

    fun exportCsv(uri: Uri) = viewModelScope.launch {
        val res = BackupManager.exportCsv(getApplication(), uri, dao)
        _messages.emit(if (res.isSuccess) "Đã xuất file Excel (CSV)!" else "Lỗi xuất CSV: ${res.exceptionOrNull()?.message}")
    }

    private fun computeFuelStats(refuels: List<RefuelEntity>): FuelStats {
        if (refuels.isEmpty()) return FuelStats()
        val sorted = refuels.sortedWith(compareBy({ it.odometer }, { it.dateMillis }))

        var lastFullOdo: Long? = null
        var pendingLiters = 0.0
        var pendingCost = 0L

        var prevOdo: Long? = null
        var totalKm = 0L
        var totalLiters = 0.0
        var totalCost = 0L
        val byId = mutableMapOf<Long, RefuelItemMetrics>()
        val series = mutableListOf<EfficiencyChartPoint>()

        for (r in sorted) {
            val stepDist = prevOdo?.let { (r.odometer - it).takeIf { d -> d > 0 } }
            prevOdo = r.odometer

            if (lastFullOdo == null) {
                if (r.isFullTank) lastFullOdo = r.odometer
                if (stepDist != null && r.liters > 0) {
                    val eff = stepDist.toDouble() / r.liters
                    byId[r.id] = RefuelItemMetrics(
                        distanceKm = stepDist,
                        kmPerLiter = eff,
                        isExactFullTank = false
                    )
                    series += EfficiencyChartPoint(r.dateMillis, eff)
                }
                continue
            }

            pendingLiters += r.liters
            pendingCost += r.totalCost

            if (r.isFullTank) {
                val dist = r.odometer - lastFullOdo
                if (dist > 0 && pendingLiters > 0.0) {
                    val kmPerL = dist.toDouble() / pendingLiters
                    byId[r.id] = RefuelItemMetrics(
                        distanceKm = dist,
                        kmPerLiter = kmPerL,
                        isExactFullTank = true
                    )
                    series += EfficiencyChartPoint(r.dateMillis, kmPerL)
                    totalKm += dist
                    totalLiters += pendingLiters
                    totalCost += pendingCost
                }
                lastFullOdo = r.odometer
                pendingLiters = 0.0
                pendingCost = 0L
            } else if (stepDist != null && r.liters > 0) {
                val eff = stepDist.toDouble() / r.liters
                byId[r.id] = RefuelItemMetrics(
                    distanceKm = stepDist,
                    kmPerLiter = eff,
                    isExactFullTank = false
                )
                series += EfficiencyChartPoint(r.dateMillis, eff)
            }
        }

        return FuelStats(
            avgKmPerLiter = if (totalKm > 0 && totalLiters > 0) totalKm.toDouble() / totalLiters else null,
            avgLitersPer100Km = if (totalKm > 0 && totalLiters > 0) (totalLiters / totalKm.toDouble()) * 100.0 else null,
            costPerKm = if (totalKm > 0) totalCost / totalKm else null,
            totalTrackedKm = totalKm,
            metricsByRefuelId = byId,
            efficiencySeries = series.takeLast(12)
        )
    }

    private fun buildBreakdownSlices(
        fuelCost: Long,
        expenses: List<ExpenseEntity>,
        colorMap: Map<String, Long>
    ): List<CategorySlice> {
        val list = mutableListOf<CategorySlice>()
        if (fuelCost > 0) {
            list += CategorySlice(
                name = "Nhiên liệu",
                amount = fuelCost,
                colorHex = 0xFF1976D2L
            )
        }
        expenses.groupBy { it.categoryName }.forEach { (catName, items) ->
            val sum = items.sumOf { it.amount }
            if (sum > 0) {
                list += CategorySlice(
                    name = catName,
                    amount = sum,
                    colorHex = colorMap[catName] ?: 0xFFF57C00L
                )
            }
        }
        return list.sortedByDescending { it.amount }
    }

    private fun computeRangeSummary(
        startMillis: Long,
        endMillis: Long,
        refuels: List<RefuelEntity>,
        expenses: List<ExpenseEntity>,
        stats: FuelStats,
        colorMap: Map<String, Long>
    ): RangeSummary {
        val rangeRefuels = if (startMillis == 0L && endMillis == Long.MAX_VALUE) {
            refuels
        } else {
            refuels.filter { it.dateMillis in startMillis..endMillis }
        }
        val rangeExpenses = if (startMillis == 0L && endMillis == Long.MAX_VALUE) {
            expenses
        } else {
            expenses.filter { it.dateMillis in startMillis..endMillis }
        }

        val fuelCost = rangeRefuels.sumOf { it.totalCost }
        val expenseCost = rangeExpenses.sumOf { it.amount }
        val totalLiters = rangeRefuels.sumOf { it.liters }

        val allBefore = (
            refuels.filter { it.dateMillis < startMillis }.map { it.odometer } +
                expenses.filter { it.dateMillis < startMillis }.map { it.odometer }
            ).maxOrNull()

        val odoInRange = (rangeRefuels.map { it.odometer } + rangeExpenses.map { it.odometer }).filter { it > 0 }
        val maxOdo = odoInRange.maxOrNull()
        val minOdo = odoInRange.minOrNull()

        val distanceKm = when {
            maxOdo != null && allBefore != null && maxOdo > allBefore -> maxOdo - allBefore
            maxOdo != null && minOdo != null && maxOdo > minOdo -> maxOdo - minOdo
            else -> rangeRefuels.sumOf { stats.metricsByRefuelId[it.id]?.distanceKm ?: 0L }
        }

        val avgKmPerLiter = if (distanceKm > 0 && totalLiters > 0.0) {
            distanceKm.toDouble() / totalLiters
        } else {
            val pts = rangeRefuels.mapNotNull { stats.metricsByRefuelId[it.id]?.kmPerLiter }
            if (pts.isNotEmpty()) pts.average() else null
        }

        return RangeSummary(
            startMillis = startMillis,
            endMillis = endMillis,
            distanceKm = distanceKm,
            totalLiters = totalLiters,
            fuelCost = fuelCost,
            expenseCost = expenseCost,
            totalCost = fuelCost + expenseCost,
            avgKmPerLiter = avgKmPerLiter,
            refuelCount = rangeRefuels.size,
            categoryBreakdown = buildBreakdownSlices(fuelCost, rangeExpenses, colorMap)
        )
    }

    private fun computeRangeBars(
        startMillis: Long,
        endMillis: Long,
        refuels: List<RefuelEntity>,
        expenses: List<ExpenseEntity>,
        colorMap: Map<String, Long>
    ): Pair<String, List<MonthlyBarPoint>> {
        val earliestRecord = (refuels.map { it.dateMillis } + expenses.map { it.dateMillis }).minOrNull()
        val effectiveStart = if (startMillis <= 0L) {
            earliestRecord ?: Calendar.getInstance().apply {
                timeInMillis = endMillis
                add(Calendar.MONTH, -5)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else {
            startMillis
        }

        val spanDays = (((endMillis - effectiveStart).coerceAtLeast(0L)) / 86_400_000L) + 1L
        val rangeRefuels = refuels.filter { it.dateMillis in effectiveStart..endMillis }
        val rangeExpenses = expenses.filter { it.dateMillis in effectiveStart..endMillis }

        if (spanDays <= 35L) {
            val cal = Calendar.getInstance()
            val dayFmt = java.text.SimpleDateFormat("dd/MM", java.util.Locale("vi", "VN"))
            val result = mutableListOf<MonthlyBarPoint>()

            if (spanDays <= 7L) {
                cal.timeInMillis = effectiveStart
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                while (cal.timeInMillis <= endMillis) {
                    val dayStart = cal.timeInMillis
                    val label = dayFmt.format(cal.time)
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                    val dayEnd = cal.timeInMillis - 1L
                    val fuel = rangeRefuels.filter { it.dateMillis in dayStart..dayEnd }.sumOf { it.totalCost }
                    val exps = rangeExpenses.filter { it.dateMillis in dayStart..dayEnd }
                    result += MonthlyBarPoint(label = label, slices = buildBreakdownSlices(fuel, exps, colorMap))
                }
            } else {
                // Group active days in range so chart stays readable across 8..35 days
                val dayKeys = (rangeRefuels.map { it.dateMillis } + rangeExpenses.map { it.dateMillis })
                    .map { millis ->
                        Calendar.getInstance().apply {
                            timeInMillis = millis
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                    }
                    .distinct()
                    .sorted()
                    .takeLast(12)

                for (dayStart in dayKeys) {
                    val dayEnd = dayStart + 86_399_999L
                    cal.timeInMillis = dayStart
                    val label = dayFmt.format(cal.time)
                    val fuel = rangeRefuels.filter { it.dateMillis in dayStart..dayEnd }.sumOf { it.totalCost }
                    val exps = rangeExpenses.filter { it.dateMillis in dayStart..dayEnd }
                    result += MonthlyBarPoint(label = label, slices = buildBreakdownSlices(fuel, exps, colorMap))
                }
            }
            return "Biểu đồ chi phí theo ngày" to result
        } else {
            val startCal = Calendar.getInstance().apply {
                timeInMillis = effectiveStart
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance().apply { timeInMillis = endMillis }
            val allMonths = mutableListOf<MonthlyBarPoint>()
            val multiYear = startCal.get(Calendar.YEAR) != endCal.get(Calendar.YEAR)

            while (startCal.timeInMillis <= endMillis) {
                val mStart = startCal.timeInMillis
                val mNum = startCal.get(Calendar.MONTH) + 1
                val yShort = startCal.get(Calendar.YEAR) % 100
                val label = if (multiYear) String.format("%02d/%02d", mNum, yShort) else "T$mNum"
                startCal.add(Calendar.MONTH, 1)
                val mEnd = startCal.timeInMillis - 1L

                val fuel = rangeRefuels.filter { it.dateMillis in mStart..mEnd }.sumOf { it.totalCost }
                val exps = rangeExpenses.filter { it.dateMillis in mStart..mEnd }
                allMonths += MonthlyBarPoint(label = label, slices = buildBreakdownSlices(fuel, exps, colorMap))
            }
            return "Biểu đồ chi phí theo tháng" to allMonths.takeLast(12)
        }
    }
}
