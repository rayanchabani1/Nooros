package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.files.FileManagerEngine
import com.example.mcp.McpHttpsClient
import com.example.mcp.McpLogEntry
import com.example.mcp.McpProfileStore
import com.example.mcp.McpResourceInfo
import com.example.mcp.McpServerProfile
import com.example.mcp.McpToolInfo
import com.example.ui.components.OledCard
import com.example.ui.components.StatusPill
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class McpTab(val arabicTitle: String) {
    CONNECTION("الاتصال"),
    TOOLS("الأدوات"),
    RESOURCES("الموارد"),
    LOGS("السجل")
}

@Composable
fun McpClientScreen(
    pendingSharedFile: Pair<String, String>?,
    onClearPendingSharedFile: () -> Unit,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember { McpHttpsClient() }
    val store = remember { McpProfileStore(context) }

    var activeTab by remember { mutableStateOf(if (pendingSharedFile != null) McpTab.TOOLS else McpTab.CONNECTION) }
    var profiles by remember { mutableStateOf(store.loadProfiles()) }
    var selectedProfileId by remember {
        mutableStateOf(
            store.getLastSelectedId()?.takeIf { id -> profiles.any { it.id == id } }
                ?: profiles.firstOrNull()?.id
        )
    }
    val activeProfile = profiles.firstOrNull { it.id == selectedProfileId }

    var isBusy by remember { mutableStateOf(false) }
    var sessionId by remember { mutableStateOf<String?>(null) }
    var connectedServerInfo by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf<String?>(null) }

    var tools by remember { mutableStateOf<List<McpToolInfo>>(emptyList()) }
    var selectedTool by remember { mutableStateOf<McpToolInfo?>(null) }
    var toolArgsJson by remember { mutableStateOf("{}") }
    var toolResultText by remember { mutableStateOf<String?>(null) }
    var toolPendingConfirm by remember { mutableStateOf<McpToolInfo?>(null) }

    var resources by remember { mutableStateOf<List<McpResourceInfo>>(emptyList()) }
    var resourcePreviewTitle by remember { mutableStateOf<String?>(null) }
    var resourcePreviewBody by remember { mutableStateOf<String?>(null) }

    val logs = remember { mutableStateListOf<McpLogEntry>() }

    var showProfileEditor by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<McpServerProfile?>(null) }
    var profilePendingDelete by remember { mutableStateOf<McpServerProfile?>(null) }

    // Prefill tool arguments when user sends a file from File Manager
    LaunchedEffect(pendingSharedFile) {
        if (pendingSharedFile != null) {
            val (name, content) = pendingSharedFile
            val prefill = JSONObject()
                .put("filename", name)
                .put("content", content.take(4000))
                .toString(2)
            toolArgsJson = prefill
            activeTab = McpTab.TOOLS
            onNotify("تم تجهيز محتوى «$name» داخل محرر مدخلات MCP")
        }
    }

    fun copyText(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        onNotify("تم نسخ $label")
    }

    fun saveOutputFile(suggestedName: String, content: String) {
        scope.launch {
            val result = FileManagerEngine.saveTextToWorkspace(context, suggestedName, content)
            onNotify(result.message)
        }
    }

    fun addLog(entry: McpLogEntry) {
        logs.add(0, entry)
        if (logs.size > 120) logs.removeAt(logs.lastIndex)
    }

    fun connectAndDiscover(profile: McpServerProfile) {
        scope.launch {
            isBusy = true
            statusError = null
            val init = client.initialize(profile)
            addLog(init.logEntry)
            if (init.errorMessage != null || init.data == null) {
                connectedServerInfo = null
                sessionId = null
                statusError = init.errorMessage
                isBusy = false
                onNotify(init.errorMessage ?: "فشل الاتصال بخادم MCP")
                return@launch
            }
            sessionId = init.sessionId
            connectedServerInfo = "${init.data.serverName} (${init.data.serverVersion}) • بروتوكول ${init.data.protocolVersion}"

            val toolRes = client.listTools(profile, sessionId)
            addLog(toolRes.logEntry)
            sessionId = toolRes.sessionId ?: sessionId
            if (toolRes.data != null) {
                tools = toolRes.data
                if (selectedTool == null) selectedTool = toolRes.data.firstOrNull()
            }

            val resList = client.listResources(profile, sessionId)
            addLog(resList.logEntry)
            sessionId = resList.sessionId ?: sessionId
            if (resList.data != null) {
                resources = resList.data
            }

            isBusy = false
            onNotify("تم الاتصال بنجاح • ${tools.size} أداة • ${resources.size} مورد")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("mcp_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "رجوع"
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "عميل ربط MCP (HTTPS)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = connectedServerInfo ?: "اتصال مشفر حصراً عبر TLS/HTTPS • NoorOS 0.0.9",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (connectedServerInfo != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "HTTPS مشفر",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "HTTPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Tab pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                McpTab.entries.forEach { tab ->
                    val label = when (tab) {
                        McpTab.TOOLS -> "${tab.arabicTitle} (${tools.size})"
                        McpTab.RESOURCES -> "${tab.arabicTitle} (${resources.size})"
                        McpTab.LOGS -> "${tab.arabicTitle} (${logs.size})"
                        McpTab.CONNECTION -> tab.arabicTitle
                    }
                    StatusPill(
                        label = label,
                        active = activeTab == tab,
                        icon = when (tab) {
                            McpTab.CONNECTION -> Icons.Outlined.Hub
                            McpTab.TOOLS -> Icons.Outlined.Build
                            McpTab.RESOURCES -> Icons.Outlined.Description
                            McpTab.LOGS -> Icons.Outlined.History
                        },
                        onClick = { activeTab = tab },
                        modifier = Modifier.testTag("mcp_tab_${tab.name.lowercase()}")
                    )
                }
            }

            if (isBusy) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = "جارٍ تنفيذ طلب MCP المشفر عبر HTTPS...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            when (activeTab) {
                McpTab.CONNECTION -> ConnectionTabContent(
                    profiles = profiles,
                    selectedProfileId = selectedProfileId,
                    connectedServerInfo = connectedServerInfo,
                    statusError = statusError,
                    isBusy = isBusy,
                    onSelectProfile = { profile ->
                        selectedProfileId = profile.id
                        store.setLastSelectedId(profile.id)
                        connectedServerInfo = null
                        sessionId = null
                        statusError = null
                        tools = emptyList()
                        resources = emptyList()
                    },
                    onAddProfile = {
                        editingProfile = null
                        showProfileEditor = true
                    },
                    onEditProfile = {
                        editingProfile = it
                        showProfileEditor = true
                    },
                    onDeleteProfile = { profilePendingDelete = it },
                    onConnect = { connectAndDiscover(it) }
                )

                McpTab.TOOLS -> ToolsTabContent(
                    activeProfile = activeProfile,
                    tools = tools,
                    selectedTool = selectedTool,
                    toolArgsJson = toolArgsJson,
                    toolResultText = toolResultText,
                    pendingSharedFileName = pendingSharedFile?.first,
                    isBusy = isBusy,
                    onClearPendingFile = onClearPendingSharedFile,
                    onSelectTool = { selectedTool = it },
                    onArgsChange = { toolArgsJson = it },
                    onRefreshTools = {
                        val p = activeProfile ?: return@ToolsTabContent
                        scope.launch {
                            isBusy = true
                            val res = client.listTools(p, sessionId)
                            addLog(res.logEntry)
                            sessionId = res.sessionId ?: sessionId
                            if (res.data != null) {
                                tools = res.data
                                if (selectedTool == null) selectedTool = res.data.firstOrNull()
                            } else {
                                onNotify(res.errorMessage ?: "تعذّر تحديث الأدوات")
                            }
                            isBusy = false
                        }
                    },
                    onRequestRunTool = { tool -> toolPendingConfirm = tool },
                    onCopyResult = { copyText("نتيجة MCP", it) },
                    onSaveResultToFiles = { text ->
                        val fname = "mcp_${selectedTool?.name ?: "result"}_${System.currentTimeMillis() % 10000}.txt"
                        saveOutputFile(fname, text)
                    },
                    onGoToConnection = { activeTab = McpTab.CONNECTION }
                )

                McpTab.RESOURCES -> ResourcesTabContent(
                    activeProfile = activeProfile,
                    resources = resources,
                    previewTitle = resourcePreviewTitle,
                    previewBody = resourcePreviewBody,
                    isBusy = isBusy,
                    onRefreshResources = {
                        val p = activeProfile ?: return@ResourcesTabContent
                        scope.launch {
                            isBusy = true
                            val res = client.listResources(p, sessionId)
                            addLog(res.logEntry)
                            sessionId = res.sessionId ?: sessionId
                            if (res.data != null) resources = res.data
                            else onNotify(res.errorMessage ?: "تعذّر جلب الموارد")
                            isBusy = false
                        }
                    },
                    onReadResource = { item ->
                        val p = activeProfile ?: return@ResourcesTabContent
                        scope.launch {
                            isBusy = true
                            val res = client.readResource(p, sessionId, item.uri)
                            addLog(res.logEntry)
                            sessionId = res.sessionId ?: sessionId
                            if (res.data != null) {
                                resourcePreviewTitle = item.name
                                resourcePreviewBody = res.data
                            } else {
                                onNotify(res.errorMessage ?: "تعذّرت قراءة المورد")
                            }
                            isBusy = false
                        }
                    },
                    onCopyPreview = { copyText("محتوى مورد MCP", it) },
                    onSavePreviewToFiles = { name, body ->
                        val safe = name.replace(Regex("[^A-Za-z0-9._\\-\\u0600-\\u06FF]"), "_")
                        saveOutputFile("resource_${safe}.txt", body)
                    }
                )

                McpTab.LOGS -> LogsTabContent(
                    logs = logs,
                    onCopyAll = {
                        val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
                        val dump = logs.joinToString("\n") {
                            "[${fmt.format(Date(it.timestampMs))}] ${it.method} | HTTP ${it.httpCode ?: "-"} | ${it.latencyMs}ms | ${it.summary}"
                        }
                        copyText("سجل MCP", dump.ifBlank { "السجل فارغ" })
                    },
                    onClear = { logs.clear() }
                )
            }
        }
    }

    if (showProfileEditor) {
        McpProfileEditorDialog(
            initial = editingProfile,
            client = client,
            onDismiss = { showProfileEditor = false },
            onSave = { saved ->
                val updated = if (profiles.any { it.id == saved.id }) {
                    profiles.map { if (it.id == saved.id) saved else it }
                } else {
                    profiles + saved
                }
                profiles = updated
                store.saveProfiles(updated)
                selectedProfileId = saved.id
                store.setLastSelectedId(saved.id)
                showProfileEditor = false
                onNotify("تم حفظ خادم «${saved.name}» بأمان")
            }
        )
    }

    profilePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { profilePendingDelete = null },
            title = { Text("حذف اتصال MCP؟") },
            text = { Text("سيتم حذف ملف الاتصال «${target.name}» من الجهاز.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = profiles.filterNot { it.id == target.id }
                        profiles = updated
                        store.saveProfiles(updated)
                        if (selectedProfileId == target.id) {
                            selectedProfileId = updated.firstOrNull()?.id
                            store.setLastSelectedId(selectedProfileId)
                            connectedServerInfo = null
                            sessionId = null
                            tools = emptyList()
                            resources = emptyList()
                        }
                        profilePendingDelete = null
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { profilePendingDelete = null }) { Text("إلغاء") }
            }
        )
    }

    toolPendingConfirm?.let { tool ->
        val profile = activeProfile
        AlertDialog(
            onDismissRequest = { toolPendingConfirm = null },
            title = { Text("تأكيد تشغيل أداة MCP") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("سيتم إرسال طلب مشفر عبر HTTPS لتشغيل الأداة «${tool.name}» على الخادم «${profile?.name.orEmpty()}».")
                    Text(
                        text = toolArgsJson.take(400),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = profile ?: return@Button
                        toolPendingConfirm = null
                        scope.launch {
                            isBusy = true
                            val res = client.callTool(p, sessionId, tool.name, toolArgsJson)
                            addLog(res.logEntry)
                            sessionId = res.sessionId ?: sessionId
                            if (res.data != null) {
                                toolResultText = res.data
                                onNotify("تم تنفيذ «${tool.name}» بنجاح")
                            } else {
                                toolResultText = "خطأ: ${res.errorMessage}"
                                onNotify(res.errorMessage ?: "فشل تنفيذ الأداة")
                            }
                            isBusy = false
                        }
                    }
                ) { Text("تنفيذ الآن") }
            },
            dismissButton = {
                TextButton(onClick = { toolPendingConfirm = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ConnectionTabContent(
    profiles: List<McpServerProfile>,
    selectedProfileId: String?,
    connectedServerInfo: String?,
    statusError: String?,
    isBusy: Boolean,
    onSelectProfile: (McpServerProfile) -> Unit,
    onAddProfile: () -> Unit,
    onEditProfile: (McpServerProfile) -> Unit,
    onDeleteProfile: (McpServerProfile) -> Unit,
    onConnect: (McpServerProfile) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OledCard(highlighted = true) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حماية HTTPS صارمة مفعّلة",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "يتم رفض روابط HTTP غير المشفرة وأي تحويل يخفض مستوى التشفير. الرموز والتوكنات تُخفى تلقائياً في السجل.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!statusError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = statusError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "خوادم MCP المحفوظة (${profiles.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = onAddProfile,
                    modifier = Modifier.testTag("mcp_add_server_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة خادم")
                }
            }
        }

        if (profiles.isEmpty()) {
            item {
                OledCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "لا توجد خوادم MCP بعد",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "أضف رابط خادم MCP متوافق مع Streamable HTTP/SSE بصيغة https:// للبدء.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onAddProfile) {
                            Text("إضافة أول خادم HTTPS")
                        }
                    }
                }
            }
        } else {
            items(profiles, key = { it.id }) { profile ->
                val isSelected = profile.id == selectedProfileId
                OledCard(
                    highlighted = isSelected,
                    onClick = { onSelectProfile(profile) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isSelected && connectedServerInfo != null) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "متصل",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = profile.endpointUrl,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (profile.hasAuth()) "مصادقة مفعّلة (التوكن مخفي)" else "بدون مصادقة إضافية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                )
                            }
                            IconButton(onClick = { onEditProfile(profile) }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "تعديل", modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { onDeleteProfile(profile) }) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "حذف",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    onSelectProfile(profile)
                                    onConnect(profile)
                                },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("mcp_connect_button")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("اختبار واتصال")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsTabContent(
    activeProfile: McpServerProfile?,
    tools: List<McpToolInfo>,
    selectedTool: McpToolInfo?,
    toolArgsJson: String,
    toolResultText: String?,
    pendingSharedFileName: String?,
    isBusy: Boolean,
    onClearPendingFile: () -> Unit,
    onSelectTool: (McpToolInfo) -> Unit,
    onArgsChange: (String) -> Unit,
    onRefreshTools: () -> Unit,
    onRequestRunTool: (McpToolInfo) -> Unit,
    onCopyResult: (String) -> Unit,
    onSaveResultToFiles: (String) -> Unit,
    onGoToConnection: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pendingSharedFileName != null) {
            item {
                OledCard(highlighted = true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ملف مرفق من مدير الملفات: «$pendingSharedFileName»",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearPendingFile) { Text("مسح") }
                    }
                }
            }
        }

        if (activeProfile == null) {
            item {
                OledCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("اختر خادم MCP واتصل به أولاً", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = onGoToConnection) { Text("الذهاب إلى الاتصال") }
                    }
                }
            }
            return@LazyColumn
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("الأدوات المتاحة (${tools.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onRefreshTools, enabled = !isBusy) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تحديث")
                }
            }
        }

        if (tools.isEmpty()) {
            item {
                OledCard {
                    Text(
                        text = "اضغط «اختبار واتصال» من تبويب الاتصال أو زر «تحديث» لاكتشاف الأدوات.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(tools, key = { it.name }) { tool ->
                val isSelected = selectedTool?.name == tool.name
                OledCard(highlighted = isSelected, onClick = { onSelectTool(tool) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tool.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tool.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isSelected) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "مخطط المدخلات (inputSchema):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = tool.inputSchemaJson.take(500),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        selectedTool?.let { tool ->
            item {
                OledCard(highlighted = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "تشغيل الأداة: ${tool.name}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedTextField(
                            value = toolArgsJson,
                            onValueChange = onArgsChange,
                            label = { Text("مدخلات JSON") },
                            minLines = 3,
                            maxLines = 8,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onRequestRunTool(tool) },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تشغيل الأداة عبر HTTPS")
                        }
                    }
                }
            }
        }

        if (!toolResultText.isNullOrBlank()) {
            item {
                OledCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("نتيجة التنفيذ", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = toolResultText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onCopyResult(toolResultText) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("نسخ")
                            }
                            Button(onClick = { onSaveResultToFiles(toolResultText) }) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حفظ في مدير الملفات")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourcesTabContent(
    activeProfile: McpServerProfile?,
    resources: List<McpResourceInfo>,
    previewTitle: String?,
    previewBody: String?,
    isBusy: Boolean,
    onRefreshResources: () -> Unit,
    onReadResource: (McpResourceInfo) -> Unit,
    onCopyPreview: (String) -> Unit,
    onSavePreviewToFiles: (String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("موارد الخادم (${resources.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = onRefreshResources,
                    enabled = activeProfile != null && !isBusy
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تحديث")
                }
            }
        }

        if (resources.isEmpty()) {
            item {
                OledCard {
                    Text(
                        text = "لا توجد موارد معروضة من هذا الخادم حالياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(resources, key = { it.uri }) { res ->
                OledCard(onClick = { onReadResource(res) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(res.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = res.uri,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${res.mimeType} • ${res.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!previewBody.isNullOrBlank()) {
            item {
                OledCard(highlighted = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "معاينة: ${previewTitle.orEmpty()}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = previewBody.take(4000),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onCopyPreview(previewBody) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("نسخ")
                            }
                            Button(onClick = { onSavePreviewToFiles(previewTitle ?: "mcp_resource", previewBody) }) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حفظ في مدير الملفات")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogsTabContent(
    logs: List<McpLogEntry>,
    onCopyAll: () -> Unit,
    onClear: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("سجل الاتصال والتشخيص (${logs.size})", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onCopyAll) { Text("نسخ") }
                    TextButton(onClick = onClear) { Text("مسح") }
                }
            }
        }
        if (logs.isEmpty()) {
            item {
                OledCard {
                    Text(
                        text = "سيظهر هنا سجل الطلبات الحقيقي مع رمز HTTP وزمن الاستجابة (مع إخفاء التوكنات).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(logs, key = { it.id }) { entry ->
                OledCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.method,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                                color = if (entry.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "${fmt.format(Date(entry.timestampMs))} • HTTP ${entry.httpCode ?: "-"} • ${entry.latencyMs}ms",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = entry.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun McpProfileEditorDialog(
    initial: McpServerProfile?,
    client: McpHttpsClient,
    onDismiss: () -> Unit,
    onSave: (McpServerProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var url by remember { mutableStateOf(initial?.endpointUrl ?: "https://") }
    var token by remember { mutableStateOf(initial?.bearerToken.orEmpty()) }
    var showToken by remember { mutableStateOf(false) }
    var customHeaderName by remember { mutableStateOf(initial?.customHeaderName.orEmpty()) }
    var customHeaderValue by remember { mutableStateOf(initial?.customHeaderValue.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة خادم MCP (HTTPS)" else "تعديل خادم MCP") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("اسم الخادم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; errorMsg = null },
                    label = { Text("رابط الخادم (https:// فقط)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("Bearer Token (اختياري)") },
                    singleLine = true,
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                imageVector = if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "إظهار أو إخفاء التوكن"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customHeaderName,
                    onValueChange = { customHeaderName = it },
                    label = { Text("اسم ترويسة مخصصة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (customHeaderName.isNotBlank()) {
                    OutlinedTextField(
                        value = customHeaderValue,
                        onValueChange = { customHeaderValue = it },
                        label = { Text("قيمة الترويسة المخصصة") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        errorMsg = "أدخل اسماً للخادم"
                        return@Button
                    }
                    when (val check = client.validateHttpsUrl(url)) {
                        is McpHttpsClient.UrlValidationResult.Invalid -> {
                            errorMsg = check.reason
                            return@Button
                        }
                        is McpHttpsClient.UrlValidationResult.Valid -> {
                            onSave(
                                McpServerProfile(
                                    id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                                    name = trimmedName,
                                    endpointUrl = check.normalizedUrl,
                                    bearerToken = token.trim(),
                                    customHeaderName = customHeaderName.trim(),
                                    customHeaderValue = customHeaderValue.trim()
                                )
                            )
                        }
                    }
                }
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
