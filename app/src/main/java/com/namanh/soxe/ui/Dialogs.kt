package com.namanh.soxe.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.namanh.soxe.data.BackupManager
import com.namanh.soxe.data.CarSettings
import com.namanh.soxe.data.ExpenseCategoryEntity
import com.namanh.soxe.data.ExpenseEntity
import com.namanh.soxe.data.FuelPriceEntry
import com.namanh.soxe.data.LocationHelper
import com.namanh.soxe.data.PetrolimexPriceFetcher
import com.namanh.soxe.data.RefuelEntity
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToLong

val CATEGORY_COLOR_PALETTE = listOf(
    0xFFF57C00L, // Orange
    0xFF1976D2L, // Blue
    0xFF2E7D32L, // Green
    0xFFE53935L, // Red
    0xFF5E35B1L, // Deep Purple
    0xFF00897BL, // Teal
    0xFF039BE5L, // Light Blue
    0xFF8E24AAL, // Purple
    0xFFD81B60L, // Pink
    0xFF546E7AL, // Blue Grey
    0xFF6D4C41L, // Brown
    0xFFFBC02DL  // Amber
)

private fun localToUtcMidnight(localMillis: Long): Long {
    val local = java.util.Calendar.getInstance().apply { timeInMillis = localMillis }
    val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(java.util.Calendar.YEAR), local.get(java.util.Calendar.MONTH), local.get(java.util.Calendar.DAY_OF_MONTH))
    }
    return utc.timeInMillis
}

private fun utcToLocalMidday(utcMillis: Long): Long {
    val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val local = java.util.Calendar.getInstance().apply {
        clear()
        set(utc.get(java.util.Calendar.YEAR), utc.get(java.util.Calendar.MONTH), utc.get(java.util.Calendar.DAY_OF_MONTH), 12, 0, 0)
    }
    return local.timeInMillis
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarDateButton(
    dateMillis: Long,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    prefix: String = "Ngày"
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showPicker = true },
        modifier = modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("$prefix: ${formatDate(dateMillis)}")
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = localToUtcMidnight(dateMillis))
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onDateSelected(utcToLocalMidday(it)) }
                        showPicker = false
                    }
                ) { Text("Chọn") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Huỷ") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun LocationPinField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    latitude: Double?,
    longitude: Double?,
    autoCaptureOnInit: Boolean = false,
    onLocationCaptured: (Double, Double, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val autoPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                val loc = LocationHelper.getCurrentLocation(context)
                if (loc != null) onLocationCaptured(loc.latitude, loc.longitude, loc.addressLabel, false)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (autoCaptureOnInit && (latitude == null || longitude == null)) {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (fine || coarse) {
                val loc = LocationHelper.getCurrentLocation(context)
                if (loc != null) onLocationCaptured(loc.latitude, loc.longitude, loc.addressLabel, false)
            } else {
                autoPermLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    var showMapPicker by remember { mutableStateOf(false) }

    val mapPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        showMapPicker = true
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            FilledTonalIconButton(
                onClick = {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (fine || coarse) {
                        showMapPicker = true
                    } else {
                        mapPermLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                }
            ) {
                Icon(Icons.Default.Map, contentDescription = "Chọn trên bản đồ")
            }
        }

        if (latitude != null && longitude != null) {
            AssistChip(
                onClick = {
                    LocationHelper.openInGoogleMaps(context, latitude, longitude, value)
                },
                label = { Text("Mở Google Maps") },
                leadingIcon = {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = DrivvoColors.EfficiencyGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
    }

    if (showMapPicker) {
        DrivvoMapPickerDialog(
            initialLat = latitude,
            initialLng = longitude,
            onDismiss = { showMapPicker = false },
            onConfirm = { la, lo, addr ->
                onLocationCaptured(la, lo, addr, true)
                showMapPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryColorPickerDialog(
    categoryName: String,
    initialColorHex: Long,
    onDismiss: () -> Unit,
    onColorSelected: (Long) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chọn màu cho \"$categoryName\"") },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CATEGORY_COLOR_PALETTE.forEach { hex ->
                    val selected = hex == initialColorHex
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .then(
                                if (selected) Modifier.border(3.dp, Color.Black, CircleShape)
                                else Modifier
                            )
                            .clickable { onColorSelected(hex) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RefuelDialog(
    settings: CarSettings,
    petrolimexPrices: List<FuelPriceEntry> = emptyList(),
    initial: RefuelEntity? = null,
    onDismiss: () -> Unit,
    onSave: (RefuelEntity, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val fuelPresets = listOf("RON 95-III", "RON 95-V", "E5 RON 92", "Dầu DO 0,05S", "Dầu DO 0,001S")
    val initialFuel = remember(settings.fuelType) {
        if (settings.fuelType.equals("Xăng A95", ignoreCase = true)) "RON 95-III" else settings.fuelType
    }

    var dateMillis by remember { mutableLongStateOf(initial?.dateMillis ?: System.currentTimeMillis()) }
    var odometer by remember { mutableStateOf((initial?.odometer ?: settings.currentOdometer).toString()) }
    var selectedFuelType by remember { mutableStateOf(initialFuel) }
    var price by remember { mutableStateOf((initial?.pricePerLiter ?: settings.defaultFuelPrice).toString()) }
    var liters by remember { mutableStateOf(initial?.liters?.toString() ?: "") }
    var totalCost by remember { mutableStateOf(initial?.totalCost?.toString() ?: "") }
    var isFullTank by remember { mutableStateOf(initial?.isFullTank ?: true) }
    var station by remember { mutableStateOf(initial?.station ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var lat by remember { mutableStateOf(initial?.latitude) }
    var lng by remember { mutableStateOf(initial?.longitude) }

    var loadedPrices by remember { mutableStateOf(petrolimexPrices) }
    var loadingPrices by remember { mutableStateOf(false) }
    var matchedLabel by remember { mutableStateOf(settings.lastSyncedFuelLabel) }
    var userEditedPrice by remember { mutableStateOf(false) }

    fun applyPrice(newPrice: Long) {
        price = newPrice.toString()
        val l = liters.toDoubleOrNull()
        val t = totalCost.toLongOrNull()
        if (l != null && l > 0) {
            totalCost = (l * newPrice).roundToLong().toString()
        } else if (t != null && t > 0) {
            liters = String.format(java.util.Locale.US, "%.2f", t.toDouble() / newPrice)
        }
    }

    LaunchedEffect(Unit) {
        if (loadedPrices.isEmpty()) {
            loadingPrices = true
            PetrolimexPriceFetcher.fetchPetrolimexPrices().onSuccess { entries ->
                loadedPrices = entries
            }
            loadingPrices = false
        }
        if (initial == null && !userEditedPrice && loadedPrices.isNotEmpty()) {
            val matched = PetrolimexPriceFetcher.matchPriceForFuelType(loadedPrices, selectedFuelType, settings.fuelRegion)
            if (matched != null) {
                matchedLabel = matched.second
                applyPrice(matched.first)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Ghi chép Đổ xăng" else "Sửa lần đổ xăng") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CalendarDateButton(
                    dateMillis = dateMillis,
                    onDateSelected = { dateMillis = it }
                )

                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it },
                    label = { Text("Số ODO (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("Loại xăng", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    fuelPresets.forEach { preset ->
                        FilterChip(
                            selected = selectedFuelType.equals(preset, ignoreCase = true),
                            onClick = {
                                selectedFuelType = preset
                                userEditedPrice = false
                                val currentList = loadedPrices
                                if (currentList.isNotEmpty()) {
                                    val matched = PetrolimexPriceFetcher.matchPriceForFuelType(currentList, preset, settings.fuelRegion)
                                    if (matched != null) {
                                        matchedLabel = matched.second
                                        applyPrice(matched.first)
                                    }
                                } else if (!loadingPrices) {
                                    scope.launch {
                                        loadingPrices = true
                                        PetrolimexPriceFetcher.fetchPetrolimexPrices().onSuccess { entries ->
                                            loadedPrices = entries
                                            val matched = PetrolimexPriceFetcher.matchPriceForFuelType(entries, preset, settings.fuelRegion)
                                            if (matched != null && !userEditedPrice) {
                                                matchedLabel = matched.second
                                                applyPrice(matched.first)
                                            }
                                        }
                                        loadingPrices = false
                                    }
                                }
                            },
                            label = { Text(preset) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { newVal ->
                            userEditedPrice = true
                            price = newVal
                            val p = newVal.toLongOrNull() ?: 0L
                            val l = liters.toDoubleOrNull()
                            val t = totalCost.toLongOrNull()
                            if (p > 0) {
                                if (l != null && l > 0) totalCost = (l * p).roundToLong().toString()
                                else if (t != null && t > 0) liters = String.format(java.util.Locale.US, "%.2f", t.toDouble() / p)
                            }
                        },
                        label = { Text("Đơn giá (đ/L)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = liters,
                        onValueChange = { newVal ->
                            liters = newVal
                            val l = newVal.toDoubleOrNull()
                            val p = price.toLongOrNull() ?: 0L
                            if (l != null && l > 0 && p > 0) {
                                totalCost = (l * p).roundToLong().toString()
                            }
                        },
                        label = { Text("Số lít") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                if (loadingPrices) {
                    Text(
                        "Đang tải giá Petrolimex...",
                        style = MaterialTheme.typography.bodySmall,
                        color = DrivvoColors.TextSecondary
                    )
                } else if (matchedLabel.isNotBlank()) {
                    Text(
                        "Petrolimex Vùng ${settings.fuelRegion}: $matchedLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = DrivvoColors.EfficiencyGreen
                    )
                }
                OutlinedTextField(
                    value = totalCost,
                    onValueChange = { newVal ->
                        totalCost = newVal
                        val t = newVal.toLongOrNull()
                        val p = price.toLongOrNull() ?: 0L
                        if (t != null && t > 0 && p > 0) {
                            liters = String.format(java.util.Locale.US, "%.2f", t.toDouble() / p)
                        }
                    },
                    label = { Text("Tổng tiền (VNĐ)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(checked = isFullTank, onCheckedChange = { isFullTank = it })
                    Column {
                        Text("Đổ đầy bình (Full tank)", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Tính chính xác km/L cho từng lần đổ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LocationPinField(
                    label = "Trạm xăng / Vị trí",
                    value = station,
                    onValueChange = { station = it },
                    latitude = lat,
                    longitude = lng,
                    autoCaptureOnInit = (initial == null),
                    onLocationCaptured = { la, lo, addr, replaceText ->
                        lat = la
                        lng = lo
                        if (replaceText || station.isBlank()) station = addr
                    }
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Ghi chú") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val odo = odometer.toLongOrNull() ?: settings.currentOdometer
                    val p = price.toLongOrNull() ?: settings.defaultFuelPrice
                    val l = liters.toDoubleOrNull() ?: 0.0
                    val t = totalCost.toLongOrNull() ?: (l * p).roundToLong()
                    if (l > 0.0 && t > 0L) {
                        onSave(
                            RefuelEntity(
                                id = initial?.id ?: 0L,
                                dateMillis = dateMillis,
                                odometer = odo,
                                liters = l,
                                pricePerLiter = p,
                                totalCost = t,
                                isFullTank = isFullTank,
                                station = station.trim(),
                                notes = notes.trim(),
                                latitude = lat,
                                longitude = lng
                            ),
                            selectedFuelType
                        )
                    }
                }
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseDialog(
    settings: CarSettings,
    categories: List<ExpenseCategoryEntity>,
    initial: ExpenseEntity? = null,
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var dateMillis by remember { mutableLongStateOf(initial?.dateMillis ?: System.currentTimeMillis()) }
    var selectedCategory by remember {
        mutableStateOf(initial?.categoryName ?: categories.firstOrNull()?.name ?: "Bảo dưỡng")
    }
    var amount by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var odometer by remember { mutableStateOf((initial?.odometer ?: settings.currentOdometer).toString()) }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var noteAndContent by remember {
        mutableStateOf(
            if (initial == null) ""
            else when {
                initial.title.isNotBlank() && initial.title != initial.categoryName &&
                    initial.notes.isNotBlank() && initial.notes != initial.title ->
                    "${initial.title} - ${initial.notes}"
                initial.title.isNotBlank() && initial.title != initial.categoryName ->
                    initial.title
                else -> initial.notes
            }
        )
    }
    var receiptPath by remember { mutableStateOf(initial?.receiptImagePath) }
    var lat by remember { mutableStateOf(initial?.latitude) }
    var lng by remember { mutableStateOf(initial?.longitude) }

    var previewInsideDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = BackupManager.saveReceiptImage(context, uri)
                if (saved != null) receiptPath = saved
            }
        }
    }

    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                val saved = BackupManager.saveReceiptImage(context, uri)
                if (saved != null) receiptPath = saved
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Thêm Chi phí & Bảo dưỡng" else "Sửa chi phí") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CalendarDateButton(
                    dateMillis = dateMillis,
                    onDateSelected = { dateMillis = it }
                )

                Text("Danh mục", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = { selectedCategory = cat.name },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(cat.colorHex))
                                )
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Số tiền (VNĐ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = odometer,
                        onValueChange = { odometer = it },
                        label = { Text("Số ODO (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                LocationPinField(
                    label = "Gara / Địa điểm",
                    value = location,
                    onValueChange = { location = it },
                    latitude = lat,
                    longitude = lng,
                    autoCaptureOnInit = (initial == null),
                    onLocationCaptured = { la, lo, addr, replaceText ->
                        lat = la
                        lng = lo
                        if (replaceText || location.isBlank()) location = addr
                    }
                )

                // Primary button opens Camera; compact Album icon next to it
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            val tempFile = File(context.cacheDir, "cam_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                tempFile
                            )
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (receiptPath == null) "Thêm hoá đơn" else "Chụp lại hoá đơn")
                    }
                    FilledTonalIconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Chọn từ Album")
                    }
                }

                receiptPath?.let { path ->
                    val bmp = remember(path) {
                        if (File(path).exists()) BitmapFactory.decodeFile(path) else null
                    }
                    bmp?.let {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { previewInsideDialog = true }
                        ) {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = "Ảnh hoá đơn",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            androidx.compose.material3.Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Xem", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            androidx.compose.material3.IconButton(
                                onClick = { receiptPath = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Xoá ảnh", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (previewInsideDialog && receiptPath != null) {
                    ReceiptPreviewDialog(
                        imagePath = receiptPath!!,
                        onDismiss = { previewInsideDialog = false }
                    )
                }

                OutlinedTextField(
                    value = noteAndContent,
                    onValueChange = { noteAndContent = it },
                    label = { Text("Ghi chú / Nội dung chi (tuỳ chọn)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toLongOrNull() ?: 0L
                    if (amt > 0L) {
                        val trimmed = noteAndContent.trim()
                        onSave(
                            ExpenseEntity(
                                id = initial?.id ?: 0L,
                                dateMillis = dateMillis,
                                odometer = odometer.toLongOrNull() ?: settings.currentOdometer,
                                categoryName = selectedCategory,
                                title = trimmed.ifBlank { selectedCategory },
                                amount = amt,
                                location = location.trim(),
                                notes = "",
                                receiptImagePath = receiptPath,
                                latitude = lat,
                                longitude = lng
                            )
                        )
                    }
                }
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        }
    )
}

@Composable
fun ReceiptPreviewDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    val bmp = remember(imagePath) {
        if (File(imagePath).exists()) BitmapFactory.decodeFile(imagePath) else null
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Hoá đơn",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = newScale
                                if (newScale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
            } else {
                Text("Không tìm thấy tệp ảnh trên máy.", color = Color.White)
            }

            androidx.compose.material3.IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Default.Close, contentDescription = "Đóng", tint = Color.White)
            }
        }
    }
}
