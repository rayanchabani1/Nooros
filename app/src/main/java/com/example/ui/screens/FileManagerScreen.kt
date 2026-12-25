package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.files.FileCategory
import com.example.files.FileManagerEngine
import com.example.files.FileSortMode
import com.example.files.ManagedEntrySource
import com.example.files.ManagedFileEntry
import com.example.system.SystemTelemetryProvider
import com.example.ui.components.OledCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface ActiveFileRoot {
    data object Workspace : ActiveFileRoot
    data class Saf(val treeUri: String, val label: String) : ActiveFileRoot
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(
    safTreeUris: Set<String>,
    onAddSafTreeUri: (String) -> Unit,
    onRemoveSafTreeUri: (String) -> Unit,
    onSendTextToMcp: (fileName: String, content: String) -> Unit,
    onSendFileToPs4: (localFile: File, asPayload: Boolean) -> Unit,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    var activeRoot by remember { mutableStateOf<ActiveFileRoot>(ActiveFileRoot.Workspace) }
    var workspacePath by remember { mutableStateOf("") }
    var safStack by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) } // (docId, label)
    var entries by remember { mutableStateOf<List<ManagedFileEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf(FileCategory.ALL) }
    var sortMode by remember { mutableStateOf(FileSortMode.NAME) }
    var gridView by remember { mutableStateOf(false) }

    var selectedEntry by remember { mutableStateOf<ManagedFileEntry?>(null) }
    var previewEntry by remember { mutableStateOf<ManagedFileEntry?>(null) }
    var previewText by remember { mutableStateOf("") }
    var previewTruncated by remember { mutableStateOf(false) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ManagedFileEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<ManagedFileEntry?>(null) }

    val (storageFree, storageTotal) = remember { FileManagerEngine.storageStats() }
    val storageUsedRatio = ((storageTotal - storageFree).toFloat() / storageTotal.toFloat()).coerceIn(0f, 1f)

    fun navigateUp(): Boolean {
        return when (activeRoot) {
            is ActiveFileRoot.Workspace -> {
                if (workspacePath.isNotEmpty()) {
                    workspacePath = workspacePath.substringBeforeLast('/', "")
                    true
                } else false
            }
            is ActiveFileRoot.Saf -> {
                if (safStack.size > 1) {
                    safStack = safStack.dropLast(1)
                    true
                } else false
            }
        }
    }

    BackHandler {
        if (!navigateUp()) onBack()
    }

    fun refreshList() {
        scope.launch {
            loading = true
            when (val root = activeRoot) {
                is ActiveFileRoot.Workspace -> {
                    entries = FileManagerEngine.listWorkspace(context, workspacePath)
                }
                is ActiveFileRoot.Saf -> {
                    val parentDoc = safStack.lastOrNull()?.first
                    val (list, resolvedId) = FileManagerEngine.listSafFolder(context, root.treeUri, parentDoc)
                    if (safStack.isEmpty() && resolvedId != null) {
                        safStack = listOf(resolvedId to root.label)
                    }
                    entries = list
                }
            }
            loading = false
        }
    }

    LaunchedEffect(activeRoot, workspacePath, safStack.size) {
        refreshList()
    }

    val openTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            val uriStr = uri.toString()
            onAddSafTreeUri(uriStr)
            val label = uri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/') ?: "مجلد الجهاز"
            activeRoot = ActiveFileRoot.Saf(uriStr, label)
            safStack = emptyList()
            onNotify("تم ربط المجلد «$label» بنجاح (SAF)")
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = FileManagerEngine.importUriToWorkspace(context, uri, workspacePath)
                onNotify(res.message)
                if (res.success && activeRoot is ActiveFileRoot.Workspace) refreshList()
            }
        }
    }

    val filteredEntries = remember(entries, searchQuery, categoryFilter, sortMode) {
        val q = searchQuery.trim().lowercase(Locale.US)
        val filtered = entries.filter { e ->
            val matchQ = q.isEmpty() || e.name.lowercase(Locale.US).contains(q)
            val matchCat = categoryFilter == FileCategory.ALL || e.isDirectory || e.category == categoryFilter
            matchQ && matchCat
        }
        val sorted = when (sortMode) {
            FileSortMode.NAME -> filtered.sortedWith(compareByDescending<ManagedFileEntry> { it.isDirectory }.thenBy { it.name.lowercase(Locale.US) })
            FileSortMode.SIZE -> filtered.sortedWith(compareByDescending<ManagedFileEntry> { it.isDirectory }.thenByDescending { it.sizeBytes })
            FileSortMode.MODIFIED -> filtered.sortedWith(compareByDescending<ManagedFileEntry> { it.isDirectory }.thenByDescending { it.lastModifiedMs })
        }
        sorted
    }

    fun openEntry(entry: ManagedFileEntry) {
        if (entry.isDirectory) {
            when (val src = entry.source) {
                is ManagedEntrySource.Local -> workspacePath = src.relativePath
                is ManagedEntrySource.Saf -> safStack = safStack + (src.docId to entry.name)
            }
        } else if (entry.category == FileCategory.TEXT || entry.extension in setOf("json", "txt", "md", "log", "xml", "sh", "prop", "kt", "csv")) {
            scope.launch {
                val (content, truncated) = FileManagerEngine.readTextPreview(context, entry)
                previewText = content
                previewTruncated = truncated
                previewEntry = entry
            }
        } else if (entry.category == FileCategory.IMAGE) {
            previewText = ""
            previewTruncated = false
            previewEntry = entry
        } else {
            selectedEntry = entry
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = { if (!navigateUp()) onBack() }, modifier = Modifier.testTag("files_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        Text("مدير الملفات المتطور", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "NoorOS v0.1.3 · آمن بدون أذونات تخزين واسعة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = { gridView = !gridView }, modifier = Modifier.testTag("files_view_toggle")) {
                        Icon(
                            imageVector = if (gridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                            contentDescription = "تبديل طريقة العرض",
                            tint = primary
                        )
                    }
                    IconButton(onClick = { refreshList() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "تحديث")
                    }
                }
            }

            // Storage & Root Source Switcher Card
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("المساحة الحرة بالجهاز", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${SystemTelemetryProvider.formatBytesGb(storageFree)} / ${SystemTelemetryProvider.formatBytesGb(storageTotal)}",
                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                                color = primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { storageUsedRatio },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                            color = primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        var stagingBytes by remember { mutableStateOf(com.example.ps4.Ps4TransferStore.stagingSizeBytes(context)) }
                        if (stagingBytes > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "ملفات PS4 المؤقتة: ${FileManagerEngine.formatSize(stagingBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = {
                                    val (cnt, freed) = com.example.ps4.Ps4TransferStore.clearStaging(context)
                                    stagingBytes = com.example.ps4.Ps4TransferStore.stagingSizeBytes(context)
                                    onNotify("تم تنظيف $cnt ملف مؤقت (${FileManagerEngine.formatSize(freed)})")
                                }) {
                                    Text("تنظيف المؤقت")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                label = "المساحة الخاصة",
                                active = activeRoot is ActiveFileRoot.Workspace,
                                icon = Icons.Outlined.FolderOpen,
                                onClick = {
                                    activeRoot = ActiveFileRoot.Workspace
                                    workspacePath = ""
                                }
                            )
                            safTreeUris.forEach { uriStr ->
                                val label = remember(uriStr) {
                                    Uri.parse(uriStr).lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/') ?: "مجلد خارجي"
                                }
                                StatusPill(
                                    label = label,
                                    active = activeRoot is ActiveFileRoot.Saf && (activeRoot as ActiveFileRoot.Saf).treeUri == uriStr,
                                    onClick = {
                                        activeRoot = ActiveFileRoot.Saf(uriStr, label)
                                        safStack = emptyList()
                                    }
                                )
                            }
                            StatusPill(
                                label = "+ إضافة مجلد (SAF)",
                                active = false,
                                icon = Icons.Outlined.Add,
                                onClick = { openTreeLauncher.launch(null) }
                            )
                        }
                    }
                }

                // Breadcrumb Path + Search Bar
                val pathLabel = when (val root = activeRoot) {
                    is ActiveFileRoot.Workspace -> if (workspacePath.isEmpty()) "المساحة / الرئيسية" else "المساحة / ${workspacePath.replace('/', '›')}"
                    is ActiveFileRoot.Saf -> safStack.joinToString(" › ") { it.second }.ifEmpty { root.label }
                }
                Text(
                    text = pathLabel,
                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                    color = primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                OledCard(
                    highlighted = searchQuery.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("ابحث في الملفات والمجلدات…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(primary),
                                modifier = Modifier.fillMaxWidth().testTag("files_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "مسح", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Filters + Sort Pills
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FileCategory.entries.forEach { cat ->
                        StatusPill(label = cat.arabicLabel, active = categoryFilter == cat, onClick = { categoryFilter = cat })
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    FileSortMode.entries.forEach { sm ->
                        StatusPill(
                            label = "فرز: ${sm.arabicLabel}",
                            active = sortMode == sm,
                            activeColor = MaterialTheme.colorScheme.tertiary,
                            onClick = { sortMode = sm }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Main File List / Grid
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (loading) {
                    CircularProgressIndicator(
                        color = primary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (filteredEntries.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
                        Text("المجلد فارغ أو لا توجد نتائج مطابقة", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (gridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredEntries, key = { it.name + it.isDirectory + it.sizeBytes }) { entry ->
                            FileGridTile(
                                entry = entry,
                                onClick = { openEntry(entry) },
                                onMoreClick = { selectedEntry = entry }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredEntries, key = { it.name + it.isDirectory + it.sizeBytes }) { entry ->
                            FileListRow(
                                entry = entry,
                                onClick = { openEntry(entry) },
                                onMoreClick = { selectedEntry = entry }
                            )
                        }
                    }
                }
            }

            // Bottom Quick Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showNewFolderDialog = true },
                        enabled = activeRoot is ActiveFileRoot.Workspace,
                        modifier = Modifier.testTag("files_new_folder_button")
                    ) {
                        Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("مجلد جديد")
                    }
                    OutlinedButton(
                        onClick = { showNewFileDialog = true },
                        enabled = activeRoot is ActiveFileRoot.Workspace,
                        modifier = Modifier.testTag("files_new_file_button")
                    ) {
                        Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("ملف نصي/JSON")
                    }
                    Button(
                        onClick = { importFileLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.testTag("files_import_button")
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("استيراد")
                    }
                    if (activeRoot is ActiveFileRoot.Saf) {
                        val currentUri = (activeRoot as ActiveFileRoot.Saf).treeUri
                        TextButton(onClick = {
                            onRemoveSafTreeUri(currentUri)
                            activeRoot = ActiveFileRoot.Workspace
                            workspacePath = ""
                            onNotify("تم فصل المجلد الخارجي")
                        }) {
                            Text("فصل المجلد", color = errorColor)
                        }
                    }
                }
            }
        }
    }

    // Entry Options Sheet
    val actionEntry = selectedEntry
    if (actionEntry != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedEntry = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(actionEntry.name, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Text(
                    if (actionEntry.isDirectory) "مجلد · ${actionEntry.sizeBytes} عناصر"
                    else "${FileManagerEngine.formatSize(actionEntry.sizeBytes)} · ${actionEntry.mimeType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                if (!actionEntry.isDirectory && (actionEntry.category == FileCategory.TEXT || actionEntry.category == FileCategory.IMAGE)) {
                    SheetActionRow("معاينة المحتوى", Icons.Outlined.Description) {
                        selectedEntry = null
                        openEntry(actionEntry)
                    }
                }
                if (!actionEntry.isDirectory && actionEntry.category == FileCategory.TEXT) {
                    SheetActionRow("إرسال إلى أداة MCP (HTTPS)", Icons.Outlined.Hub) {
                        selectedEntry = null
                        scope.launch {
                            val (txt, _) = FileManagerEngine.readTextPreview(context, actionEntry)
                            onSendTextToMcp(actionEntry.name, txt)
                        }
                    }
                }
                if (actionEntry.source is ManagedEntrySource.Local) {
                    if (!actionEntry.isDirectory) {
                        val localFile = File(FileManagerEngine.workspaceRoot(context), actionEntry.source.relativePath)
                        SheetActionRow("إرسال إلى PS4 (FTP)", Icons.Outlined.SportsEsports) {
                            selectedEntry = null
                            onSendFileToPs4(localFile, false)
                        }
                        if (actionEntry.extension == "bin" || actionEntry.extension == "elf") {
                            SheetActionRow("إرسال كـ Payload إلى PS4", Icons.Outlined.Memory) {
                                selectedEntry = null
                                onSendFileToPs4(localFile, true)
                            }
                        }
                    }
                    SheetActionRow("ضغط إلى أرشيف ZIP", Icons.Outlined.Archive) {
                        selectedEntry = null
                        scope.launch {
                            val res = FileManagerEngine.compressToZip(context, actionEntry)
                            onNotify(res.message)
                            refreshList()
                        }
                    }
                    if (!actionEntry.isDirectory && actionEntry.extension == "zip") {
                        SheetActionRow("فك الضغط بأمان", Icons.Outlined.Unarchive) {
                            selectedEntry = null
                            scope.launch {
                                val res = FileManagerEngine.extractZipSafely(context, actionEntry)
                                onNotify(res.message)
                                refreshList()
                            }
                        }
                    }
                }
                if (!actionEntry.isDirectory) {
                    SheetActionRow("مشاركة عبر النظام", Icons.Outlined.Share) {
                        selectedEntry = null
                        if (!FileManagerEngine.shareEntry(context, actionEntry)) {
                            onNotify("تعذر مشاركة هذا الملف")
                        }
                    }
                }
                SheetActionRow("إعادة التسمية", Icons.Outlined.DriveFileRenameOutline) {
                    renameTarget = actionEntry
                    selectedEntry = null
                }
                SheetActionRow("حذف", Icons.Outlined.DeleteOutline, isDestructive = true) {
                    deleteTarget = actionEntry
                    selectedEntry = null
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // Text / Image Preview Dialog
    val viewing = previewEntry
    if (viewing != null) {
        AlertDialog(
            onDismissRequest = { previewEntry = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(viewing.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                if (viewing.category == FileCategory.IMAGE) {
                    val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, viewing) {
                        value = withContext(Dispatchers.IO) {
                            runCatching {
                                val stream = when (val src = viewing.source) {
                                    is ManagedEntrySource.Local -> FileInputStream(File(FileManagerEngine.workspaceRoot(context), src.relativePath))
                                    is ManagedEntrySource.Saf -> context.contentResolver.openInputStream(Uri.parse(src.documentUri))
                                }
                                stream?.use { BitmapFactory.decodeStream(it) }
                            }.getOrNull()
                        }
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp!!.asImageBitmap(),
                            contentDescription = viewing.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Text("تعذر عرض معاينة الصورة", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Column(
                        modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (previewTruncated) {
                            Text(
                                "تم عرض أول 256 كيلوبايت فقط للمحافظة على السرعة.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        com.example.ui.components.LtrCodeBlock(text = previewText)
                    }
                }
            },
            confirmButton = {
                if (viewing.category == FileCategory.TEXT) {
                    Button(onClick = {
                        val name = viewing.name
                        val txt = previewText
                        previewEntry = null
                        onSendTextToMcp(name, txt)
                    }) {
                        Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("إرسال لـ MCP")
                    }
                } else {
                    Button(onClick = { previewEntry = null }) { Text("إغلاق") }
                }
            },
            dismissButton = {
                Row {
                    if (viewing.category == FileCategory.TEXT) {
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(previewText))
                            onNotify("تم نسخ المحتوى")
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("نسخ")
                        }
                    }
                    TextButton(onClick = { previewEntry = null }) { Text("إغلاق") }
                }
            }
        )
    }

    if (showNewFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("إنشاء مجلد جديد") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المجلد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    showNewFolderDialog = false
                    scope.launch {
                        val res = FileManagerEngine.createFolder(context, workspacePath, name)
                        onNotify(res.message)
                        if (res.success) refreshList()
                    }
                }, enabled = name.isNotBlank()) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showNewFileDialog) {
        var name by remember { mutableStateOf("note.txt") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("إنشاء ملف نصي / JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الملف (مثال: data.json)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("المحتوى") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    showNewFileDialog = false
                    scope.launch {
                        val res = FileManagerEngine.createOrWriteTextFile(context, workspacePath, name, body, overwrite = false)
                        onNotify(res.message)
                        if (res.success) refreshList()
                    }
                }, enabled = name.isNotBlank()) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("إلغاء") } }
        )
    }

    renameTarget?.let { entry ->
        var newName by remember(entry) { mutableStateOf(entry.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("إعادة التسمية") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true, label = { Text("الاسم الجديد") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    renameTarget = null
                    scope.launch {
                        val res = FileManagerEngine.renameEntry(context, entry, newName)
                        onNotify(res.message)
                        if (res.success) refreshList()
                    }
                }, enabled = newName.isNotBlank()) { Text("تحديث") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("إلغاء") } }
        )
    }

    deleteTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("تأكيد الحذف") },
            text = { Text("هل أنت متأكد من حذف «${entry.name}» نهائياً؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = errorColor),
                    onClick = {
                        deleteTarget = null
                        scope.launch {
                            val res = FileManagerEngine.deleteEntry(context, entry)
                            onNotify(res.message)
                            if (res.success) refreshList()
                        }
                    }
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("إلغاء") } }
        )
    }
}

private fun entryIcon(entry: ManagedFileEntry): ImageVector = when {
    entry.isDirectory -> Icons.Outlined.Folder
    entry.category == FileCategory.IMAGE -> Icons.Outlined.Image
    entry.category == FileCategory.AUDIO -> Icons.Outlined.AudioFile
    entry.category == FileCategory.ARCHIVE -> Icons.Outlined.Archive
    entry.extension in setOf("json", "kt", "java", "py", "js", "ts", "xml", "sh") -> Icons.Outlined.Code
    entry.category == FileCategory.TEXT || entry.category == FileCategory.DOCUMENT -> Icons.Outlined.Description
    else -> Icons.AutoMirrored.Outlined.InsertDriveFile
}

@Composable
private fun FileListRow(
    entry: ManagedFileEntry,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val dateStr = remember(entry.lastModifiedMs) {
        if (entry.lastModifiedMs > 0) SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(entry.lastModifiedMs)) else ""
    }
    OledCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = (if (entry.isDirectory) primary else MaterialTheme.colorScheme.secondary).copy(alpha = 0.14f),
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    imageVector = entryIcon(entry),
                    contentDescription = entry.name,
                    tint = if (entry.isDirectory) primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(9.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = if (entry.isDirectory) "${entry.sizeBytes} عنصر" else FileManagerEngine.formatSize(entry.sizeBytes)
                Text(
                    text = if (dateStr.isNotEmpty()) "$meta · $dateStr" else meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Outlined.Description, contentDescription = "خيارات الملف", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun FileGridTile(
    entry: ManagedFileEntry,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    OledCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = entryIcon(entry),
                contentDescription = entry.name,
                tint = if (entry.isDirectory) primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = entry.name,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (entry.isDirectory) "${entry.sizeBytes} عنصر" else FileManagerEngine.formatSize(entry.sizeBytes),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(onClick = onMoreClick)
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    label: String,
    icon: ImageVector,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = tint, fontWeight = FontWeight.Medium)
        }
    }
}
