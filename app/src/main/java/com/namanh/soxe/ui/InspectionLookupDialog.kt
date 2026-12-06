package com.namanh.soxe.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private const val URL_GCN_DIEN_TU = "https://gcndangkiem.vr.org.vn"
private const val URL_PORTAL_TRUYEN_THONG = "http://app.vr.org.vn/ptpublic/ThongtinptPublic.aspx"

fun formatVrPlate(rawPlate: String, plateColor: String): String {
    val clean = rawPlate.uppercase().replace(Regex("[^A-Z0-9]"), "")
    if (clean.isEmpty()) return ""
    val color = plateColor.uppercase().takeIf { it in listOf("T", "V", "X") } ?: "T"
    if (clean.last() in listOf('T', 'V', 'X')) return clean
    val trailingDigits = clean.takeLastWhile { it.isDigit() }
    return if (trailingDigits.length >= 5) "$clean$color" else clean
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InspectionLookupDialog(
    plate: String,
    plateColor: String,
    inspectionStamp: String,
    vinLast6: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val formattedPlate = remember(plate, plateColor) { formatVrPlate(plate, plateColor) }

    var portalIndex by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    val targetUrl = if (portalIndex == 0) URL_GCN_DIEN_TU else URL_PORTAL_TRUYEN_THONG

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    isLoading = true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                }
            }
            loadUrl(targetUrl)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 12.dp,
                color = Color.White
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header Figma sáng gọn
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DrivvoColors.BluePrimary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = DrivvoColors.BluePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Tra cứu đăng kiểm",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DrivvoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Cổng thông tin Cục Đăng kiểm VN",
                                style = MaterialTheme.typography.labelSmall,
                                color = DrivvoColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { webView.reload() }) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Tải lại",
                                tint = DrivvoColors.BluePrimary
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Đóng",
                                tint = DrivvoColors.TextSecondary
                            )
                        }
                    }

                    HorizontalDivider(color = DrivvoColors.Divider)

                    // Chuyển cổng & chép nhanh thông tin xe
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DrivvoColors.Background)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = portalIndex == 0,
                                onClick = {
                                    if (portalIndex != 0) {
                                        portalIndex = 0
                                        webView.loadUrl(URL_GCN_DIEN_TU)
                                    }
                                },
                                label = { Text("GCN Điện tử (Mới)", maxLines = 1) }
                            )
                            FilterChip(
                                selected = portalIndex == 1,
                                onClick = {
                                    if (portalIndex != 1) {
                                        portalIndex = 1
                                        webView.loadUrl(URL_PORTAL_TRUYEN_THONG)
                                    }
                                },
                                label = { Text("Cổng Truyền thống", maxLines = 1) }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (formattedPlate.isNotBlank()) {
                                SuggestionChip(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(formattedPlate))
                                        copiedLabel = "Đã chép biển $formattedPlate"
                                    },
                                    icon = {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = DrivvoColors.BluePrimary
                                        )
                                    },
                                    label = { Text("Biển: $formattedPlate", maxLines = 1) }
                                )
                            }
                            if (inspectionStamp.isNotBlank()) {
                                SuggestionChip(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(inspectionStamp.trim()))
                                        copiedLabel = "Đã chép tem ${inspectionStamp.trim()}"
                                    },
                                    icon = {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = DrivvoColors.BluePrimary
                                        )
                                    },
                                    label = { Text("Tem: ${inspectionStamp.trim()}", maxLines = 1) }
                                )
                            }
                            if (vinLast6.isNotBlank()) {
                                SuggestionChip(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(vinLast6.trim()))
                                        copiedLabel = "Đã chép số khung ${vinLast6.trim()}"
                                    },
                                    icon = {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = DrivvoColors.BluePrimary
                                        )
                                    },
                                    label = { Text("Khung: ${vinLast6.trim()}", maxLines = 1) }
                                )
                            }
                        }

                        copiedLabel?.let { msg ->
                            Text(
                                msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = DrivvoColors.EfficiencyGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (isLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                            color = DrivvoColors.BluePrimary
                        )
                    } else {
                        HorizontalDivider(color = DrivvoColors.Divider)
                    }

                    AndroidView(
                        factory = { webView },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}
