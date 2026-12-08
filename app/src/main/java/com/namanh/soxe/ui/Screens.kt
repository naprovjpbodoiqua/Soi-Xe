package com.namanh.soxe.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.namanh.soxe.data.BackupManager
import com.namanh.soxe.data.CarSettings
import com.namanh.soxe.data.ExpenseCategoryEntity
import com.namanh.soxe.data.ExpenseEntity
import com.namanh.soxe.data.LocationHelper
import com.namanh.soxe.data.RefuelEntity
import com.namanh.soxe.data.SavedPlaceEntity
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private sealed class TimelineRow(val dateMillis: Long) {
    class Refuel(val item: RefuelEntity) : TimelineRow(item.dateMillis)
    class Expense(val item: ExpenseEntity) : TimelineRow(item.dateMillis)
}

@Composable
fun TimelineScreen(
    state: MainUiState,
    onEditRefuel: (RefuelEntity) -> Unit,
    onDeleteRefuel: (RefuelEntity) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onPreviewReceipt: (String) -> Unit
) {
    var filter by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }

    val categoryColorMap = remember(state.categories) {
        state.categories.associate { it.name to Color(it.colorHex) }
    }

    val groupedByMonth = remember(state.refuels, state.expenses, filter, query) {
        val list = buildList {
            if (filter != 2) addAll(state.refuels.map { TimelineRow.Refuel(it) })
            if (filter != 1) addAll(state.expenses.map { TimelineRow.Expense(it) })
        }.sortedByDescending { it.dateMillis }

        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) list
        else list.filter {
            when (it) {
                is TimelineRow.Refuel -> it.item.station.lowercase().contains(q) || "đổ xăng".contains(q)
                is TimelineRow.Expense -> it.item.title.lowercase().contains(q) ||
                    it.item.categoryName.lowercase().contains(q) ||
                    it.item.location.lowercase().contains(q)
            }
        }

        val fmt = SimpleDateFormat("'Tháng' MM / yyyy", Locale("vi", "VN"))
        filtered.groupBy { fmt.format(Date(it.dateMillis)) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DrivvoColors.Background)
    ) {
        Surface(color = Color.White) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Tất cả", "Đổ xăng", "Chi phí").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = filter == idx,
                            onClick = { filter = idx },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Tìm trạm xăng, bảo dưỡng, vị trí...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
        HorizontalDivider(color = DrivvoColors.Divider)

        if (groupedByMonth.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Chưa có nhật ký nào.\nBấm nút + màu cam ở góc dưới để thêm Đổ xăng hoặc Chi phí.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DrivvoColors.TextSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 88.dp)
            ) {
                groupedByMonth.forEach { (monthLabel, rows) ->
                    item(key = "hdr_$monthLabel") {
                        Text(
                            text = monthLabel.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = DrivvoColors.BluePrimary,
                            modifier = Modifier.padding(start = 48.dp, top = 8.dp, bottom = 8.dp)
                        )
                    }

                    items(
                        items = rows,
                        key = { row ->
                            when (row) {
                                is TimelineRow.Refuel -> "r_${row.item.id}"
                                is TimelineRow.Expense -> "e_${row.item.id}"
                            }
                        }
                    ) { row ->
                        val catColor = if (row is TimelineRow.Expense) {
                            categoryColorMap[row.item.categoryName] ?: DrivvoColors.ExpenseOrange
                        } else {
                            DrivvoColors.BluePrimary
                        }
                        TimelineItemCard(
                            row = row,
                            accentColor = catColor,
                            metrics = if (row is TimelineRow.Refuel) state.fuelStats.metricsByRefuelId[row.item.id] else null,
                            onEditRefuel = onEditRefuel,
                            onDeleteRefuel = onDeleteRefuel,
                            onEditExpense = onEditExpense,
                            onDeleteExpense = onDeleteExpense,
                            onPreviewReceipt = onPreviewReceipt,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineItemCard(
    row: TimelineRow,
    accentColor: Color,
    metrics: RefuelItemMetrics?,
    onEditRefuel: (RefuelEntity) -> Unit,
    onDeleteRefuel: (RefuelEntity) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onPreviewReceipt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isRefuel = row is TimelineRow.Refuel

    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val x = 22.dp.toPx()
                drawLine(
                    color = DrivvoColors.Divider,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 2.dp.toPx()
                )
            }
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .width(44.dp)
                .padding(top = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRefuel) Icons.Default.LocalGasStation else Icons.Default.Build,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.width(6.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, DrivvoColors.Divider),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 8.dp)
                .animateContentSize()
                .clickable {
                    when (row) {
                        is TimelineRow.Refuel -> onEditRefuel(row.item)
                        is TimelineRow.Expense -> onEditExpense(row.item)
                    }
                }
        ) {
            when (row) {
                is TimelineRow.Refuel -> {
                    val r = row.item
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Đổ xăng • ${formatDecimal(r.liters, 2)} L",
                                fontWeight = FontWeight.Bold,
                                color = DrivvoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                formatVnd(r.totalCost),
                                fontWeight = FontWeight.Bold,
                                color = DrivvoColors.BluePrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${formatDate(r.dateMillis)} • ODO ${formatNumber(r.odometer)} km",
                            style = MaterialTheme.typography.bodySmall,
                            color = DrivvoColors.TextSecondary
                        )

                        if (r.station.isNotBlank() || (r.latitude != null && r.longitude != null)) {
                            Spacer(Modifier.height(6.dp))
                            AssistChip(
                                onClick = {
                                    LocationHelper.openInGoogleMaps(context, r.latitude, r.longitude, r.station)
                                },
                                label = {
                                    Text(
                                        r.station.ifBlank { "Mở vị trí Google Maps" },
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = "Google Maps",
                                        tint = DrivvoColors.BluePrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (metrics != null && (metrics.distanceKm != null || metrics.kmPerLiter != null)) {
                                val prefix = if (metrics.isExactFullTank) "" else "~"
                                val dist = metrics.distanceKm?.let { "+${formatNumber(it)} km" } ?: ""
                                val eff = metrics.kmPerLiter?.let { "$prefix${formatDecimal(it)} km/L" } ?: ""
                                val text = listOf(dist, eff).filter { it.isNotEmpty() }.joinToString(" • ")
                                Surface(
                                    color = DrivvoColors.EfficiencyLight,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = text,
                                        color = DrivvoColors.EfficiencyGreen,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Text(
                                    "${formatVnd(r.pricePerLiter)}/L",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DrivvoColors.TextSecondary
                                )
                            }

                            IconButton(
                                onClick = { onDeleteRefuel(r) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Xoá",
                                    tint = DrivvoColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                is TimelineRow.Expense -> {
                    val e = row.item
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                e.title,
                                fontWeight = FontWeight.Bold,
                                color = DrivvoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                formatVnd(e.amount),
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${formatDate(e.dateMillis)} • ODO ${formatNumber(e.odometer)} km",
                            style = MaterialTheme.typography.bodySmall,
                            color = DrivvoColors.TextSecondary
                        )

                        if (e.location.isNotBlank() || (e.latitude != null && e.longitude != null)) {
                            Spacer(Modifier.height(6.dp))
                            AssistChip(
                                onClick = {
                                    LocationHelper.openInGoogleMaps(context, e.latitude, e.longitude, e.location)
                                },
                                label = {
                                    Text(
                                        e.location.ifBlank { "Mở vị trí Google Maps" },
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = "Google Maps",
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = accentColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = e.categoryName,
                                    color = accentColor,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Row {
                                if (e.receiptImagePath != null) {
                                    IconButton(
                                        onClick = { onPreviewReceipt(e.receiptImagePath) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (BackupManager.isImageFile(e.receiptImagePath)) Icons.Default.Image else Icons.Default.AttachFile,
                                            contentDescription = "Xem tệp đính kèm",
                                            tint = DrivvoColors.BluePrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteExpense(e) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Xoá",
                                        tint = DrivvoColors.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(
    state: MainUiState,
    onSetStartDate: (Long) -> Unit,
    onSetEndDate: (Long) -> Unit,
    onApplyPreset: (DateRangePreset) -> Unit
) {
    val summary = state.rangeSummary

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DrivvoColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Flexible Timestamp Range Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DrivvoColors.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Khoảng thời gian tổng hợp",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DateRangePreset.entries.forEach { preset ->
                            AssistChip(
                                onClick = { onApplyPreset(preset) },
                                label = { Text(preset.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalendarDateButton(
                            dateMillis = state.displayStartMillis,
                            onDateSelected = onSetStartDate,
                            prefix = "Từ",
                            modifier = Modifier.weight(1f)
                        )
                        CalendarDateButton(
                            dateMillis = state.displayEndMillis,
                            onDateSelected = onSetEndDate,
                            prefix = "Đến",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 1. Drivvo Donut Chart Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DrivvoColors.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val rangeLabel = if (state.isAllTime) "Tất cả"
                    else "${formatDate(state.displayStartMillis)} – ${formatDate(state.displayEndMillis)}"
                    val animatedTotal by animateFloatAsState(
                        targetValue = summary.totalCost.toFloat(),
                        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                        label = "report_total_roll"
                    )
                    val donutProgress = remember { Animatable(0f) }
                    LaunchedEffect(summary.totalCost, summary.categoryBreakdown) {
                        donutProgress.snapTo(0f)
                        donutProgress.animateTo(
                            1f,
                            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                        )
                    }

                    Text(
                        "Cơ cấu chi phí ($rangeLabel)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatVnd(animatedTotal.toLong()),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = DrivvoColors.BluePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.size(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val totalDouble = summary.totalCost.coerceAtLeast(1L).toDouble()
                            val slices = summary.categoryBreakdown

                            Canvas(modifier = Modifier.size(106.dp)) {
                                drawArc(
                                    color = DrivvoColors.Divider,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 22f)
                                )
                                var currentAngle = -90f
                                slices.forEach { slice ->
                                    val fullSweep = if (summary.totalCost <= 0L) 0f
                                    else ((slice.amount.toDouble() / totalDouble) * 360.0).toFloat()
                                    val sweep = fullSweep * donutProgress.value
                                    if (sweep > 0f) {
                                        drawArc(
                                            color = Color(slice.colorHex),
                                            startAngle = currentAngle,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = Stroke(width = 22f, cap = StrokeCap.Butt)
                                        )
                                        currentAngle += sweep
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Tổng", style = MaterialTheme.typography.labelSmall, color = DrivvoColors.TextSecondary)
                                Text(
                                    formatCompactVnd(animatedTotal.toLong()),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (summary.categoryBreakdown.isEmpty()) {
                                Text(
                                    "Chưa có chi phí trong khoảng thời gian này",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DrivvoColors.TextSecondary
                                )
                            } else {
                                summary.categoryBreakdown.forEach { slice ->
                                    val pct = if (summary.totalCost > 0L) {
                                        ((slice.amount.toDouble() * 100.0) / summary.totalCost.toDouble()).roundToInt()
                                    } else 0
                                    val pctLabel = if (slice.amount > 0L && pct == 0) "<1%" else "$pct%"
                                    LegendRow(
                                        color = Color(slice.colorHex),
                                        label = "${slice.name} ($pctLabel)",
                                        amount = formatVnd(slice.amount)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Dynamic Daily / Monthly Stacked Bar Chart
        item {
            MonthlyBarChartCard(
                title = state.barChartTitle,
                bars = state.monthlyBars
            )
        }

        // 3. Fuel Efficiency Trend Line Chart
        item {
            EfficiencyLineChartCard(points = state.rangeEfficiencySeries)
        }

        // 4. Distance & Fuel Efficiency Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DrivvoColors.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Quãng đường & Tiêu hao trong kỳ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(color = DrivvoColors.Divider)
                    ReportStatRow("Quãng đường đi được", "${formatNumber(summary.distanceKm)} km")
                    ReportStatRow("Lượng xăng đã đổ", "${formatDecimal(summary.totalLiters, 2)} lít (${summary.refuelCount} lần)")
                    ReportStatRow(
                        "Trung bình 1 lít đi được",
                        summary.avgKmPerLiter?.let { "${formatDecimal(it)} km/L" } ?: "—",
                        highlightColor = DrivvoColors.EfficiencyGreen
                    )
                    ReportStatRow(
                        "Định mức tiêu thụ",
                        summary.avgKmPerLiter?.let { "${formatDecimal(100.0 / it)} L/100km" } ?: "—"
                    )
                }
            }
        }

        // 5. All-time Summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DrivvoColors.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Tổng cộng từ trước đến nay",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(color = DrivvoColors.Divider)
                    ReportStatRow("Tổng chi toàn bộ", formatVnd(state.totalSpend))
                    ReportStatRow(
                        "Hiệu suất trung bình toàn kỳ",
                        state.fuelStats.avgKmPerLiter?.let { "${formatDecimal(it)} km/L" } ?: "—",
                        highlightColor = DrivvoColors.EfficiencyGreen
                    )
                    ReportStatRow(
                        "Chi phí xăng / km",
                        state.fuelStats.costPerKm?.let { "${formatNumber(it)} đ/km" } ?: "—"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthlyBarChartCard(
    title: String,
    bars: List<MonthlyBarPoint>
) {
    val maxTotal = (bars.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(100_000L).toFloat()
    val legendItems = remember(bars) {
        bars.flatMap { it.slices }
            .distinctBy { it.name }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DrivvoColors.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (legendItems.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    legendItems.forEach { item ->
                        MiniLegend(Color(item.colorHex), item.name)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            if (bars.isEmpty()) {
                Text(
                    "Chưa có phát sinh chi phí trong khoảng thời gian đã chọn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DrivvoColors.TextSecondary,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                val barProgress = remember { Animatable(0f) }
                LaunchedEffect(bars) {
                    barProgress.snapTo(0f)
                    barProgress.animateTo(
                        1f,
                        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                    )
                }
                val useScroll = bars.size > 7
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                        .then(if (useScroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                    horizontalArrangement = if (useScroll) Arrangement.spacedBy(14.dp) else Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    bars.forEachIndexed { idx, bar ->
                        val itemProgress = ((barProgress.value * 1.25f) - idx * 0.04f).coerceIn(0f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = (if (useScroll) Modifier.width(44.dp) else Modifier.weight(1f)).fillMaxHeight()
                        ) {
                            if (bar.total > 0) {
                                Text(
                                    formatCompactVnd(bar.total),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DrivvoColors.TextSecondary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier.width(22.dp).weight(1f),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (bar.total == 0L) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(DrivvoColors.Divider)
                                    )
                                } else {
                                    val targetRatio = (bar.total / maxTotal).coerceIn(0.05f, 1f)
                                    val animatedRatio = (targetRatio * itemProgress).coerceAtLeast(0.02f)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(animatedRatio)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    ) {
                                        bar.slices.asReversed().forEach { slice ->
                                            val w = (slice.amount.toFloat() / bar.total.toFloat()).coerceAtLeast(0.02f)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(w)
                                                    .background(Color(slice.colorHex))
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(bar.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EfficiencyLineChartCard(points: List<EfficiencyChartPoint>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DrivvoColors.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Xu hướng tiêu hao (km/L)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                points.lastOrNull()?.let { last ->
                    Surface(color = DrivvoColors.EfficiencyLight, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "${formatDecimal(last.kmPerLiter)} km/L",
                            color = DrivvoColors.EfficiencyGreen,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (points.size < 2) {
                Text(
                    "Cần ít nhất 2 lần đổ xăng có ghi ODO để vẽ biểu đồ xu hướng km/L.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DrivvoColors.TextSecondary,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                val minVal = (points.minOf { it.kmPerLiter } * 0.85).toFloat()
                val maxVal = (points.maxOf { it.kmPerLiter } * 1.15).toFloat()
                val range = (maxVal - minVal).coerceAtLeast(1f)
                val lineProgress = remember { Animatable(0f) }
                LaunchedEffect(points) {
                    lineProgress.snapTo(0f)
                    lineProgress.animateTo(
                        1f,
                        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                    )
                }

                Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                    val padX = 16f
                    val padY = 16f
                    val w = size.width - padX * 2
                    val h = size.height - padY * 2

                    val coords = points.mapIndexed { idx, p ->
                        val x = padX + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * w
                        val y = padY + h - ((p.kmPerLiter.toFloat() - minVal) / range) * h
                        Offset(x, y)
                    }

                    val fillPath = Path().apply {
                        moveTo(coords.first().x, size.height - padY)
                        coords.forEach { lineTo(it.x, it.y) }
                        lineTo(coords.last().x, size.height - padY)
                        close()
                    }
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        coords.drop(1).forEach { lineTo(it.x, it.y) }
                    }

                    val revealX = size.width * lineProgress.value
                    clipRect(right = revealX) {
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    DrivvoColors.EfficiencyGreen.copy(alpha = 0.25f),
                                    Color.Transparent
                                )
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = DrivvoColors.EfficiencyGreen,
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                    }

                    coords.forEach { pt ->
                        if (pt.x <= revealX + 6f) {
                            val dotScale = ((revealX - pt.x + 24f) / 24f).coerceIn(0f, 1f)
                            drawCircle(color = Color.White, radius = 9f * dotScale, center = pt)
                            drawCircle(color = DrivvoColors.EfficiencyGreen, radius = 6f * dotScale, center = pt)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatDate(points.first().dateMillis), style = MaterialTheme.typography.labelSmall, color = DrivvoColors.TextSecondary)
                    Text(formatDate(points.last().dateMillis), style = MaterialTheme.typography.labelSmall, color = DrivvoColors.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun MiniLegend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = DrivvoColors.TextSecondary)
    }
}

private fun formatCompactVnd(amount: Long): String {
    return when {
        amount >= 1_000_000L -> String.format(Locale("vi", "VN"), "%.1ftr", amount / 1_000_000.0)
        amount >= 1_000L -> "${amount / 1_000L}k"
        else -> amount.toString()
    }
}

@Composable
private fun LegendRow(color: Color, label: String, amount: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = DrivvoColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                amount,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReportStatRow(label: String, value: String, highlightColor: Color = DrivvoColors.TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = DrivvoColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = highlightColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    tint: Color,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DrivvoColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    onSaveSettings: (CarSettings) -> Unit,
    onAddCategory: (String, Long) -> Unit,
    onUpdateCategoryColor: (ExpenseCategoryEntity, Long) -> Unit,
    onDeleteCategory: (ExpenseCategoryEntity) -> Unit,
    onSaveSavedPlace: (SavedPlaceEntity) -> Unit,
    onDeleteSavedPlace: (SavedPlaceEntity) -> Unit,
    onAddInspectionFile: (String) -> Unit,
    onRemoveInspectionFile: (String) -> Unit,
    onOpenAttachment: (String) -> Unit,
    onBackupDriveZip: () -> Unit,
    onRestoreDriveZip: () -> Unit,
    onExportCsv: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var carName by remember(state.settings) { mutableStateOf(state.settings.carName) }
    var plate by remember(state.settings) { mutableStateOf(sanitizePlateRaw(state.settings.plate)) }
    var plateColor by remember(state.settings) { mutableStateOf(state.settings.plateColor) }
    var inspectionStamp by remember(state.settings) { mutableStateOf(sanitizeInspectionStampRaw(state.settings.inspectionStamp)) }
    var vinLast6 by remember(state.settings) { mutableStateOf(sanitizeVinLast6(state.settings.vinLast6)) }
    var odometer by remember(state.settings) {
        mutableStateOf(digitsOnly(state.settings.currentOdometer.toString(), MAX_ODO_DIGITS))
    }

    var showInspectionLookup by remember { mutableStateOf(false) }

    val inspectionFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = BackupManager.saveAttachmentFile(context, uri, prefix = "insp")
                if (saved != null) onAddInspectionFile(saved)
            }
        }
    }

    var pendingInspCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val inspectionCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingInspCameraUri
        if (success && uri != null) {
            scope.launch {
                val saved = BackupManager.saveReceiptImage(context, uri)
                if (saved != null) onAddInspectionFile(saved)
            }
        }
    }

    var newCategory by remember { mutableStateOf("") }
    var newCategoryColor by remember { mutableLongStateOf(CATEGORY_COLOR_PALETTE.first()) }
    var pickNewColor by remember { mutableStateOf(false) }
    var editingColorForCat by remember { mutableStateOf<ExpenseCategoryEntity?>(null) }

    var showPlaceEditor by remember { mutableStateOf(false) }
    var editingPlace by remember { mutableStateOf<SavedPlaceEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DrivvoColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DrivvoColors.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        icon = Icons.Default.DirectionsCar,
                        tint = DrivvoColors.BluePrimary,
                        title = "Thông tin xe"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = carName, onValueChange = { carName = it }, label = { Text("Tên xe") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(
                            value = plate,
                            onValueChange = { plate = sanitizePlateRaw(it) },
                            label = { Text("Biển số") },
                            placeholder = { Text("30H-12345") },
                            visualTransformation = LicensePlateVisualTransformation(),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Text("Màu biển số", style = MaterialTheme.typography.labelMedium, color = DrivvoColors.TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("T", "Trắng", Color.White),
                            Triple("V", "Vàng", Color(0xFFF59E0B)),
                            Triple("X", "Xanh", Color(0xFF1A6DFF))
                        ).forEach { (code, label, dotColor) ->
                            val selected = plateColor == code
                            val bgColor by animateColorAsState(
                                targetValue = if (selected) DrivvoColors.BlueLight else DrivvoColors.SurfaceSubtle,
                                animationSpec = tween(180),
                                label = "plate_bg_$code"
                            )
                            val borderColor by animateColorAsState(
                                targetValue = if (selected) DrivvoColors.BluePrimary else DrivvoColors.Divider,
                                animationSpec = tween(180),
                                label = "plate_border_$code"
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (selected) DrivvoColors.BluePrimary else DrivvoColors.TextPrimary,
                                animationSpec = tween(180),
                                label = "plate_text_$code"
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bgColor,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = borderColor
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { plateColor = code }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(1.dp, DrivvoColors.Divider, CircleShape)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "$label ($code)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = odometer,
                        onValueChange = { odometer = digitsOnly(it, MAX_ODO_DIGITS) },
                        label = { Text("ODO hiện tại") },
                        suffix = { Text("km") },
                        visualTransformation = ThousandsSeparatorTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            onSaveSettings(
                                state.settings.copy(
                                    carName = carName.trim().ifEmpty { "Ô tô của tôi" },
                                    plate = formatVietnamPlate(plate),
                                    plateColor = plateColor,
                                    inspectionStamp = formatInspectionStamp(inspectionStamp),
                                    vinLast6 = sanitizeVinLast6(vinLast6),
                                    currentOdometer = odometer.toLongOrNull() ?: state.settings.currentOdometer
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Lưu thông tin xe") }
                }
            }
        }

        // Tra cứu đăng kiểm trực tuyến trong app
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DrivvoColors.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        icon = Icons.Default.VerifiedUser,
                        tint = DrivvoColors.BluePrimary,
                        title = "Tra cứu & Lưu trữ đăng kiểm"
                    )
                    Text(
                        "Tra cứu hạn đăng kiểm & giấy chứng nhận trực tiếp từ Cục Đăng kiểm VN (vr.org.vn) ngay trong app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DrivvoColors.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = inspectionStamp,
                            onValueChange = { inspectionStamp = sanitizeInspectionStampRaw(it) },
                            label = { Text("Số tem / GCN") },
                            placeholder = { Text("KC-2860472") },
                            visualTransformation = InspectionStampVisualTransformation(),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = vinLast6,
                            onValueChange = { vinLast6 = sanitizeVinLast6(it) },
                            label = { Text("6 số cuối khung") },
                            placeholder = { Text("123456") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    val vrPlatePreview = formatVrPlate(plate, plateColor)
                    if (vrPlatePreview.isNotBlank()) {
                        Text(
                            "Biển tra cứu: $vrPlatePreview",
                            style = MaterialTheme.typography.bodySmall,
                            color = DrivvoColors.BluePrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = {
                            onSaveSettings(
                                state.settings.copy(
                                    carName = carName.trim().ifEmpty { "Ô tô của tôi" },
                                    plate = formatVietnamPlate(plate),
                                    plateColor = plateColor,
                                    inspectionStamp = formatInspectionStamp(inspectionStamp),
                                    vinLast6 = sanitizeVinLast6(vinLast6),
                                    currentOdometer = odometer.toLongOrNull() ?: state.settings.currentOdometer
                                )
                            )
                            showInspectionLookup = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Tra cứu đăng kiểm ngay")
                    }

                    HorizontalDivider(color = DrivvoColors.Divider)

                    Text(
                        "Hồ sơ đăng kiểm đã lưu (PDF, ảnh, tệp...)",
                        style = MaterialTheme.typography.labelMedium,
                        color = DrivvoColors.TextSecondary
                    )

                    if (state.settings.inspectionFiles.isEmpty()) {
                        Text(
                            "Chưa có tệp nào. Bạn có thể lưu GCN đăng kiểm PDF, bảo hiểm hoặc ảnh chụp tem.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DrivvoColors.TextSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.settings.inspectionFiles.forEach { filePath ->
                                val isImg = BackupManager.isImageFile(filePath)
                                val isPdf = filePath.lowercase().endsWith(".pdf")
                                val sizeText = remember(filePath) { BackupManager.formatFileSize(filePath) }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = DrivvoColors.Background,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenAttachment(filePath) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isPdf -> Icons.Default.PictureAsPdf
                                                isImg -> Icons.Default.Image
                                                else -> Icons.Default.Description
                                            },
                                            contentDescription = null,
                                            tint = when {
                                                isPdf -> Color(0xFFDC2626)
                                                isImg -> DrivvoColors.BluePrimary
                                                else -> DrivvoColors.EfficiencyGreen
                                            },
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                BackupManager.getDisplayFileName(filePath),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (sizeText.isNotEmpty()) {
                                                Text(
                                                    sizeText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DrivvoColors.TextSecondary
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onRemoveInspectionFile(filePath) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Xoá tệp",
                                                tint = DrivvoColors.TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { inspectionFilePicker.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Thêm tệp / PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalIconButton(
                            onClick = {
                                val tempFile = File(context.cacheDir, "insp_cam_${System.currentTimeMillis()}.jpg")
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    tempFile
                                )
                                pendingInspCameraUri = uri
                                inspectionCameraLauncher.launch(uri)
                            }
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Chụp ảnh đăng kiểm")
                        }
                    }
                }
            }
        }

        // Địa điểm quen thuộc
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DrivvoColors.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        icon = Icons.Default.Place,
                        tint = DrivvoColors.EfficiencyGreen,
                        title = "Địa điểm quen thuộc"
                    )
                    Text(
                        "Lưu trạm xăng, nhà hoặc gara hay đi để chọn nhanh hoặc tự điền khi đứng gần (≤ 150m).",
                        style = MaterialTheme.typography.bodySmall,
                        color = DrivvoColors.TextSecondary
                    )

                    if (state.savedPlaces.isEmpty()) {
                        Text(
                            "Chưa có địa điểm nào. Bấm nút bên dưới để thêm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DrivvoColors.TextSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.savedPlaces.forEach { place ->
                                val hasCoords = place.latitude != null && place.longitude != null
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = DrivvoColors.Background,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Place,
                                            contentDescription = null,
                                            tint = if (hasCoords) DrivvoColors.EfficiencyGreen else DrivvoColors.TextSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                place.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (place.address.isNotBlank()) {
                                                Text(
                                                    place.address,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = DrivvoColors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                editingPlace = place
                                                showPlaceEditor = true
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Sửa",
                                                tint = DrivvoColors.BluePrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteSavedPlace(place) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Xoá",
                                                tint = DrivvoColors.TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            editingPlace = null
                            showPlaceEditor = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Thêm địa điểm")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DrivvoColors.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        icon = Icons.Default.Build,
                        tint = DrivvoColors.ExpenseOrange,
                        title = "Danh mục chi phí (Chạm để đổi màu)"
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.categories.forEach { cat ->
                            InputChip(
                                selected = false,
                                onClick = { editingColorForCat = cat },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(cat.colorHex))
                                    )
                                },
                                label = { Text(cat.name) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Xoá",
                                        modifier = Modifier.size(16.dp).clickable { onDeleteCategory(cat) }
                                    )
                                }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(newCategoryColor))
                                .border(2.dp, DrivvoColors.Divider, CircleShape)
                                .clickable { pickNewColor = true }
                        )
                        OutlinedTextField(
                            value = newCategory,
                            onValueChange = { newCategory = it },
                            label = { Text("Thêm danh mục mới") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(onClick = {
                            onAddCategory(newCategory, newCategoryColor)
                            newCategory = ""
                        }) { Text("Thêm") }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DrivvoColors.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        icon = Icons.Default.Backup,
                        tint = DrivvoColors.BluePrimary,
                        title = "Sao lưu Google Drive & Xuất Excel"
                    )
                    Text(
                        "Chọn trực tiếp thư mục Google Drive trong trình quản lý tệp của Android để lưu hoặc khôi phục toàn bộ dữ liệu + ảnh hoá đơn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DrivvoColors.TextSecondary
                    )
                    Button(onClick = onBackupDriveZip, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sao lưu toàn bộ (.zip) lên Drive")
                    }
                    OutlinedButton(onClick = onRestoreDriveZip, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Restore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Khôi phục từ tệp (.zip)")
                    }
                    AssistChip(
                        onClick = onExportCsv,
                        label = { Text("Xuất báo cáo Excel (.csv)") },
                        leadingIcon = { Icon(Icons.Default.TableView, contentDescription = null) }
                    )
                }
            }
        }
    }

    if (showInspectionLookup) {
        InspectionLookupDialog(
            plate = formatVietnamPlate(plate),
            plateColor = plateColor,
            inspectionStamp = formatInspectionStamp(inspectionStamp),
            vinLast6 = sanitizeVinLast6(vinLast6),
            onDismiss = { showInspectionLookup = false }
        )
    }

    if (showPlaceEditor) {
        SavedPlaceEditorDialog(
            initial = editingPlace,
            onDismiss = { showPlaceEditor = false },
            onSave = { place ->
                onSaveSavedPlace(place)
                showPlaceEditor = false
            }
        )
    }

    editingColorForCat?.let { cat ->
        CategoryColorPickerDialog(
            categoryName = cat.name,
            initialColorHex = cat.colorHex,
            onDismiss = { editingColorForCat = null },
            onColorSelected = { hex ->
                onUpdateCategoryColor(cat, hex)
                editingColorForCat = null
            }
        )
    }

    if (pickNewColor) {
        CategoryColorPickerDialog(
            categoryName = "Danh mục mới",
            initialColorHex = newCategoryColor,
            onDismiss = { pickNewColor = false },
            onColorSelected = { hex ->
                newCategoryColor = hex
                pickNewColor = false
            }
        )
    }
}
