package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.system.SystemControlsHelper
import com.example.ui.components.LtrContainer
import com.example.ui.theme.JetBrainsMono

/**
 * Hardened in-app browser for user-configured PKG web sources (e.g. PSPKG Arabic).
 * - Disables local file/content access and popup windows
 * - Restricts navigation strictly to http:// and https://
 * - Detects .pkg links and offers explicit Save / Copy / Queue handoff actions
 *   (no automatic background scraping or mirroring).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PkgSafeBrowserDialog(
    initialUrl: String,
    sourceName: String,
    onEnqueueUrl: (String) -> Unit,
    onSaveUrlToCatalog: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    var currentUrl by remember { mutableStateOf(initialUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var capturedPkgUrl by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val isHttps = currentUrl.startsWith("https://", ignoreCase = true)

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("pkg_browser_close")) {
                            Icon(Icons.Outlined.Close, contentDescription = "إغلاق المتصفح")
                        }
                        Icon(
                            imageVector = if (isHttps) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                            contentDescription = if (isHttps) "HTTPS" else "HTTP غير مشفّر",
                            tint = if (isHttps) primary else errorColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                sourceName,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LtrContainer {
                                Text(
                                    currentUrl,
                                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(currentUrl))
                            onNotify("تم نسخ الرابط الحالي")
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ الرابط")
                        }
                        IconButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                            }.onFailure { onNotify("تعذّر فتح المتصفح الخارجي") }
                        }) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = "فتح خارجياً")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row {
                            IconButton(onClick = { webViewRef?.goBack() }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                            }
                            IconButton(onClick = { webViewRef?.goForward() }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "تقدم")
                            }
                            IconButton(onClick = { webViewRef?.reload() }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "إعادة تحميل")
                            }
                        }
                        if (!isHttps) {
                            Text(
                                "تحذير: الصفحة غير مشفرة (HTTP)",
                                style = MaterialTheme.typography.labelSmall,
                                color = errorColor
                            )
                        } else {
                            Text(
                                "اضغط على أي رابط .pkg لالتقاطه",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Hardened WebView
            AndroidView(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewRef = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.setSupportMultipleWindows(false)
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.userAgentString = settings.userAgentString + " NoorOS/0.1.4"

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val uri = request?.url ?: return true
                                val scheme = uri.scheme?.lowercase().orEmpty()
                                if (scheme != "http" && scheme != "https") {
                                    return true
                                }
                                val urlStr = uri.toString()
                                if (urlStr.substringBefore('?').endsWith(".pkg", ignoreCase = true)) {
                                    capturedPkgUrl = urlStr
                                    SystemControlsHelper.vibrateTick(ctx, strong = false)
                                    return true
                                }
                                currentUrl = urlStr
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) currentUrl = url
                            }
                        }
                        setDownloadListener { url, _, _, _, _ ->
                            val clean = url?.trim().orEmpty()
                            if (clean.startsWith("http://", true) || clean.startsWith("https://", true)) {
                                capturedPkgUrl = clean
                                SystemControlsHelper.vibrateTick(ctx, strong = false)
                            }
                        }
                        if (initialUrl.startsWith("http://", true) || initialUrl.startsWith("https://", true)) {
                            loadUrl(initialUrl)
                        }
                    }
                }
            )

            // Captured .pkg bottom action bar
            capturedPkgUrl?.let { pkgUrl ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "تم التقاط رابط تحميل .pkg",
                                style = MaterialTheme.typography.titleSmall,
                                color = primary,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { capturedPkgUrl = null }) {
                                Text("إخفاء")
                            }
                        }
                        LtrContainer {
                            Text(
                                pkgUrl,
                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onEnqueueUrl(pkgUrl)
                                    capturedPkgUrl = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("pkg_browser_send_queue")
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("للطابور", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveUrlToCatalog(pkgUrl)
                                    capturedPkgUrl = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("للفهرس", maxLines = 1)
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(pkgUrl))
                                onNotify("تم نسخ رابط .pkg")
                            }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ")
                            }
                        }
                    }
                }
            }
        }
    }
}
