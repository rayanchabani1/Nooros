package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ps4.NoorHubLocalWebServer
import com.example.ps4.NoorHubQrHelper
import com.example.ui.components.LtrContainer
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono

/**
 * Full-screen OLED runner for the bundled NoorHub Web v0.1.4 site:
 * - Embedded offline WebView backed by loopback HTTP (127.0.0.1) so localStorage, CSP, and QR SVG work cleanly.
 * - Optional Wi-Fi LAN mode (0.0.0.0) with offline ZXing QR so PS4 Browser opens the exact same site.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NoorHubWebRunnerDialog(
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val serverState by NoorHubLocalWebServer.state.collectAsStateWithLifecycle()

    var showQrPanel by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val prefs = remember(context) { context.getSharedPreferences("noorhub_web_prefs", android.content.Context.MODE_PRIVATE) }
    var customPagesUrl by remember { mutableStateOf(prefs.getString("pages_url", "").orEmpty()) }
    var showPagesDialog by remember { mutableStateOf(false) }
    var pagesDraft by remember { mutableStateOf(customPagesUrl) }

    LaunchedEffect(Unit) {
        if (!serverState.running) {
            NoorHubLocalWebServer.start(context, lanVisible = false)
        }
    }

    val shareUrl = serverState.lanShortUrl ?: serverState.localShortUrl
    val qrBitmap = remember(shareUrl, serverState.lanVisible) {
        if (serverState.lanVisible && serverState.lanShortUrl != null) {
            NoorHubQrHelper.generateQrBitmap(shareUrl, 480)
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        BackHandler { onDismiss() }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("noorhub_web_runner_dialog"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("noorhub_web_close")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "إغلاق")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "NoorHub Web • 0.1.5",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                        LtrContainer {
                            Text(
                                when {
                                    serverState.running && serverState.lanVisible && serverState.lanShortUrl != null ->
                                        "PS4 URL • ${serverState.lanShortUrl} • #${serverState.hitCount}"
                                    serverState.running ->
                                        "Local • 127.0.0.1:${serverState.port}/ • #${serverState.hitCount}"
                                    else -> "Server stopped"
                                },
                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                color = if (serverState.error != null) errorColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { webViewRef?.reload() },
                        enabled = serverState.running
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "تحديث")
                    }
                    IconButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(shareUrl)))
                            }.onFailure {
                                onNotify("تعذّر فتح المتصفح الخارجي")
                            }
                        },
                        enabled = serverState.running
                    ) {
                        Icon(Icons.Outlined.OpenInBrowser, contentDescription = "فتح في المتصفح")
                    }
                }

                // Controls strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (serverState.lanVisible) "مشاركة Wi-Fi مفعّلة" else "تشغيل Wi-Fi لـ PS4",
                        active = serverState.lanVisible,
                        activeColor = primary,
                        onClick = {
                            val nextLan = !serverState.lanVisible
                            val st = NoorHubLocalWebServer.start(context, lanVisible = nextLan)
                            webViewRef?.loadUrl(st.localUrl)
                            if (nextLan) {
                                showQrPanel = true
                                onNotify(
                                    st.lanUrl?.let { "خادم Wi-Fi يعمل على $it" }
                                        ?: (st.error ?: "تم تشغيل الوضع المحلي")
                                )
                            } else {
                                showQrPanel = false
                                onNotify("تم التحويل للوضع المحلي الآمن (الجوال فقط)")
                            }
                        }
                    )

                    if (serverState.lanVisible && serverState.lanShortUrl != null) {
                        OutlinedButton(onClick = { showQrPanel = !showQrPanel }) {
                            Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showQrPanel) "إخفاء QR" else "QR لـ PS4")
                        }
                        OutlinedButton(onClick = {
                            clipboard.setText(AnnotatedString(shareUrl))
                            onNotify("تم نسخ الرابط القصير لـ PS4")
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("نسخ الرابط")
                        }
                    }

                    OutlinedButton(onClick = {
                        pagesDraft = customPagesUrl
                        showPagesDialog = true
                    }) {
                        Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("رابط GitHub")
                    }

                    if (serverState.running && serverState.lanVisible) {
                        OutlinedButton(onClick = {
                            NoorHubLocalWebServer.stop()
                            showQrPanel = false
                            onNotify("تم إيقاف خادم Wi-Fi")
                        }) {
                            Icon(Icons.Outlined.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إيقاف")
                        }
                    }
                }

                // Error banner
                serverState.error?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = errorColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, errorColor.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            err,
                            style = MaterialTheme.typography.labelSmall,
                            color = errorColor,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Optional QR Panel for PS4 Browser
                if (showQrPanel && serverState.lanVisible && serverState.lanShortUrl != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (qrBitmap != null) {
                                Surface(shape = RoundedCornerShape(10.dp), color = Color.White) {
                                    Image(
                                        bitmap = qrBitmap,
                                        contentDescription = "QR لفتح NoorHub Web على PS4",
                                        modifier = Modifier
                                            .size(96.dp)
                                            .padding(4.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Wifi, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("اكتب هذا الرابط القصير في متصفح PS4:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                                LtrContainer {
                                    Text(
                                        serverState.lanShortUrl.orEmpty(),
                                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = primary)
                                    )
                                }
                                Text(
                                    "يعمل مباشرةً بدون أي حقن أو تعديل. تأكد أن الهاتف وPS4 على نفس Wi-Fi.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Embedded offline WebView
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (serverState.running) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    setBackgroundColor(android.graphics.Color.BLACK)
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = false
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                                    settings.setSupportMultipleWindows(false)
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val uri = request?.url ?: return false
                                            val host = uri.host.orEmpty()
                                            val liveLanIp = NoorHubLocalWebServer.state.value.lanIp
                                            if (host == "127.0.0.1" || host == "localhost" || (liveLanIp != null && host == liveLanIp)) {
                                                return false
                                            }
                                            if (uri.scheme == "https" && host == "github.com") {
                                                runCatching {
                                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                                }
                                                return true
                                            }
                                            onNotify("حُظر رابط خارجي للحفاظ على العزل المحلي")
                                            return true
                                        }
                                    }
                                    setDownloadListener { _, _, _, _, _ ->
                                        onNotify("اضغط أيقونة «فتح في المتصفح» بالأعلى لتنزيل الملفات مباشرة")
                                    }
                                    loadUrl(serverState.localUrl)
                                    webViewRef = this
                                }
                            },
                            update = { view ->
                                val expected = serverState.localUrl
                                if (view.url.isNullOrBlank()) {
                                    view.loadUrl(expected)
                                }
                            },
                            onRelease = { view ->
                                view.stopLoading()
                                view.destroy()
                            }
                        )
                    } else {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("الخادم المحلي متوقف حالياً", style = MaterialTheme.typography.titleMedium)
                            Button(onClick = {
                                NoorHubLocalWebServer.start(context, lanVisible = false)
                            }) {
                                Text("تشغيل الموقع الآن")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPagesDialog) {
        AlertDialog(
            onDismissRequest = { showPagesDialog = false },
            title = { Text("رابط GitHub Pages المخصّص") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "أدخل رابط صفحتك (HTTPS فقط) بدون أي اسم مستودع ثابت:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LtrContainer {
                        OutlinedTextField(
                            value = pagesDraft,
                            onValueChange = { pagesDraft = it },
                            label = { Text("https://username.github.io/repo/") },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = pagesDraft.trim()
                    if (clean.isNotEmpty() && !clean.startsWith("https://", ignoreCase = true)) {
                        onNotify("الرابط يجب أن يبدأ بـ https://")
                    } else {
                        customPagesUrl = clean
                        prefs.edit().putString("pages_url", clean).apply()
                        showPagesDialog = false
                        if (clean.isNotEmpty()) {
                            clipboard.setText(AnnotatedString(clean))
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)))
                            }.onFailure {
                                onNotify("تم حفظ ونسخ الرابط")
                            }
                        } else {
                            onNotify("تم مسح الرابط")
                        }
                    }
                }) { Text("حفظ وفتح") }
            },
            dismissButton = {
                TextButton(onClick = { showPagesDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
