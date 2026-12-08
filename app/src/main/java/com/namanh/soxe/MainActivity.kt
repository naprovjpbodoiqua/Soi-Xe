package com.namanh.soxe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.namanh.soxe.data.BackupManager
import com.namanh.soxe.data.ExpenseEntity
import com.namanh.soxe.data.RefuelEntity
import com.namanh.soxe.ui.DrivvoColors
import com.namanh.soxe.ui.DrivvoTheme
import com.namanh.soxe.ui.ExpenseDialog
import com.namanh.soxe.ui.MainViewModel
import com.namanh.soxe.ui.ReceiptPreviewDialog
import com.namanh.soxe.ui.RefuelDialog
import com.namanh.soxe.ui.ReportsScreen
import com.namanh.soxe.ui.SettingsScreen
import com.namanh.soxe.ui.TimelineScreen
import com.namanh.soxe.ui.formatNumber
import com.namanh.soxe.ui.formatVietnamPlate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DrivvoTheme {
                var showSplash by remember { mutableStateOf(true) }
                LaunchedEffect(Unit) {
                    delay(1450)
                    showSplash = false
                }
                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = 400),
                    label = "splash_crossfade"
                ) { isSplash ->
                    if (isSplash) {
                        SoiXeSplashScreen()
                    } else {
                        SoXeRoot()
                    }
                }
            }
        }
    }
}

@Composable
fun SoiXeSplashScreen() {
    val logoScale = remember { Animatable(0.65f) }
    val contentAlpha = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 500)
            )
        }
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D47A1),
                        DrivvoColors.BluePrimary,
                        Color(0xFF1565C0)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(32.dp)
                .alpha(contentAlpha.value)
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .size(136.dp)
                    .scale(logoScale.value)
                    .border(4.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(32.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.soi_xe_logo),
                    contentDescription = "Soi Xe",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "SOI XE",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Sổ tay ô tô cá nhân",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(36.dp))

            LinearProgressIndicator(
                progress = { progress.value },
                color = DrivvoColors.ExpenseOrange,
                trackColor = Color.White.copy(alpha = 0.25f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .width(180.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoXeRoot(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val snackbarHost = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        vm.messages.collect { msg -> snackbarHost.showSnackbar(msg) }
    }

    // 0 = Timeline, 1 = Báo cáo, 2 = Cài đặt
    var tab by remember { mutableIntStateOf(0) }
    var lastMainTab by remember { mutableIntStateOf(0) }
    var showAddSheet by remember { mutableStateOf(false) }

    var showRefuelDialog by remember { mutableStateOf(false) }
    var editingRefuel by remember { mutableStateOf<RefuelEntity?>(null) }

    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    var previewReceiptPath by remember { mutableStateOf<String?>(null) }

    val backupZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> uri?.let { vm.exportBackupZip(it) } }

    val restoreZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { vm.importBackupZip(it) } }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { vm.exportCsv(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DrivvoColors.BluePrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    if (tab == 2) {
                        IconButton(onClick = { tab = lastMainTab }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                        }
                    }
                },
                title = {
                    AnimatedContent(
                        targetState = tab == 2,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "topbar_title"
                    ) { isSettings ->
                        if (isSettings) {
                            Text(
                                "Cài đặt xe & Dữ liệu",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        lastMainTab = tab
                                        tab = 2
                                    }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        state.settings.carName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.White.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                formatVietnamPlate(state.settings.plate),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            "${formatNumber(state.settings.currentOdometer)} km",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "Cài đặt",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(end = 10.dp).size(20.dp)
                                )
                            }
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.align(Alignment.BottomCenter)) {
                    HorizontalDivider(color = DrivvoColors.Divider)
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = tab == 0,
                            onClick = { tab = 0 },
                            icon = { Icon(Icons.Default.Timeline, contentDescription = null) },
                            label = { Text("Timeline") }
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        NavigationBarItem(
                            selected = tab == 1,
                            onClick = { tab = 1 },
                            icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                            label = { Text("Báo cáo") }
                        )
                    }
                }

                // Raised rounded-square '+' button protruding above the footer
                val plusRotation by animateFloatAsState(
                    targetValue = if (showAddSheet) 45f else 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "plus_rot"
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DrivvoColors.ExpenseOrange,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-18).dp)
                        .size(56.dp)
                        .border(3.dp, Color.White, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAddSheet = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Thêm mới",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp).rotate(plusRotation)
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    when {
                        targetState == 2 -> (slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 12 } + fadeIn(tween(220))) togetherWith
                            fadeOut(tween(150))
                        initialState == 2 -> fadeIn(tween(220)) togetherWith
                            (slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 12 } + fadeOut(tween(180)))
                        targetState > initialState -> (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 10 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 10 } + fadeOut(tween(160)))
                        else -> (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 10 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 10 } + fadeOut(tween(160)))
                    }
                },
                label = "main_tab_transition"
            ) { currentTab ->
                when (currentTab) {
                    0 -> TimelineScreen(
                        state = state,
                        onEditRefuel = {
                            editingRefuel = it
                            showRefuelDialog = true
                        },
                        onDeleteRefuel = { vm.deleteRefuel(it) },
                        onEditExpense = {
                            editingExpense = it
                            showExpenseDialog = true
                        },
                        onDeleteExpense = { vm.deleteExpense(it) },
                        onPreviewReceipt = { path ->
                            if (BackupManager.isImageFile(path)) {
                                previewReceiptPath = path
                            } else if (!BackupManager.openAttachmentFile(context, path)) {
                                scope.launch { snackbarHost.showSnackbar("Không có ứng dụng hỗ trợ mở tệp này") }
                            }
                        }
                    )
                    1 -> ReportsScreen(
                        state = state,
                        onSetStartDate = { vm.setStartDate(it) },
                        onSetEndDate = { vm.setEndDate(it) },
                        onApplyPreset = { vm.applyPreset(it) }
                    )
                    2 -> SettingsScreen(
                        state = state,
                        onSaveSettings = { vm.updateCarSettings(it) },
                        onAddCategory = { name, colorHex -> vm.addCategory(name, colorHex) },
                        onUpdateCategoryColor = { cat, colorHex -> vm.updateCategoryColor(cat, colorHex) },
                        onDeleteCategory = { vm.deleteCategory(it) },
                        onSaveSavedPlace = { vm.saveSavedPlace(it) },
                        onDeleteSavedPlace = { vm.deleteSavedPlace(it) },
                        onAddInspectionFile = { vm.addInspectionFile(it) },
                        onRemoveInspectionFile = { vm.removeInspectionFile(it) },
                        onOpenAttachment = { path ->
                            if (BackupManager.isImageFile(path)) {
                                previewReceiptPath = path
                            } else if (!BackupManager.openAttachmentFile(context, path)) {
                                scope.launch { snackbarHost.showSnackbar("Không có ứng dụng hỗ trợ mở tệp này") }
                            }
                        },
                        onBackupDriveZip = {
                            val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            backupZipLauncher.launch("so-xe-backup-$stamp.zip")
                        },
                        onRestoreDriveZip = {
                            restoreZipLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                        },
                        onExportCsv = {
                            val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            exportCsvLauncher.launch("chi-phi-xe-$stamp.csv")
                        }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Thêm bản ghi mới",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DrivvoColors.BlueLight,
                    border = BorderStroke(1.dp, DrivvoColors.BluePrimary.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAddSheet = false
                            editingRefuel = null
                            showRefuelDialog = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(DrivvoColors.BluePrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = Color.White)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("Đổ xăng", fontWeight = FontWeight.Bold, color = DrivvoColors.BlueDark)
                            Text("Ghi số lít, đơn giá, ODO & vị trí", style = MaterialTheme.typography.bodySmall, color = DrivvoColors.TextSecondary)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DrivvoColors.ExpenseLight,
                    border = BorderStroke(1.dp, DrivvoColors.ExpenseOrange.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAddSheet = false
                            editingExpense = null
                            showExpenseDialog = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(DrivvoColors.ExpenseOrange),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = Color.White)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("Chi phí / Bảo dưỡng", fontWeight = FontWeight.Bold, color = DrivvoColors.ExpenseOrange)
                            Text("Thay nhớt, gửi xe, VETC, ảnh hoá đơn...", style = MaterialTheme.typography.bodySmall, color = DrivvoColors.TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showRefuelDialog) {
        RefuelDialog(
            settings = state.settings,
            petrolimexPrices = state.petrolimexPrices,
            savedPlaces = state.savedPlaces,
            initial = editingRefuel,
            onDismiss = { showRefuelDialog = false },
            onSave = { refuel, fuelType, fuelRegion ->
                vm.saveRefuel(refuel, fuelType, fuelRegion)
                showRefuelDialog = false
            }
        )
    }

    if (showExpenseDialog) {
        ExpenseDialog(
            settings = state.settings,
            categories = state.categories,
            savedPlaces = state.savedPlaces,
            initial = editingExpense,
            onDismiss = { showExpenseDialog = false },
            onSave = {
                vm.saveExpense(it)
                showExpenseDialog = false
            }
        )
    }

    previewReceiptPath?.let { path ->
        ReceiptPreviewDialog(
            imagePath = path,
            onDismiss = { previewReceiptPath = null }
        )
    }
}
