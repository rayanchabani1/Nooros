package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Wifi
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
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.files.FileManagerEngine
import com.example.ps4.PkgCatalogItem
import com.example.ps4.PkgLinkStatus
import com.example.ps4.PkgRegion
import com.example.ps4.PkgSource
import com.example.ps4.PkgSourceSort
import com.example.ps4.PkgSourcesStore
import com.example.ps4.Ps4DeviceProfile
import com.example.ps4.Ps4QueueController
import com.example.ps4.Ps4TransferStore
import com.example.ui.components.LtrContainer
import com.example.ui.components.OledCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono

@Composable
fun PkgSourcesHubTab(
    queueController: Ps4QueueController,
    activeProfile: Ps4DeviceProfile?,
    onJumpToQueue: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    val sources by queueController.pkgSources.collectAsStateWithLifecycle()
    val items by queueController.pkgItems.collectAsStateWithLifecycle()
    val cacheUpdatedMs by queueController.pkgCacheUpdatedMs.collectAsStateWithLifecycle()
    val searchHistory by queueController.pkgSearchHistory.collectAsStateWithLifecycle()
    val syncBusy by queueController.pkgSyncBusy.collectAsStateWithLifecycle()
    val checkProgress by queueController.pkgCheckProgress.collectAsStateWithLifecycle()
    val networkKind = remember(items.size, syncBusy) { queueController.currentNetworkKind() }
    val stagingBytes = remember(items.size, syncBusy) { Ps4TransferStore.stagingSizeBytes(context) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(PkgRegion.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var healthyOnly by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(PkgSourceSort.NEWEST) }

    var editingSource by remember { mutableStateOf<PkgSource?>(null) }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showManualItemDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var browserTarget by remember { mutableStateOf<PkgSource?>(null) }
    var diagnosticReport by remember { mutableStateOf<String?>(null) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(queueController.exportHubJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess { onNotify("تم تصدير مصادر وفهرس PKG بنجاح") }
                .onFailure { onNotify("تعذّر التصدير: ${it.message}") }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val added = queueController.importCatalogJsonText(raw, "ملف SAF")
                onNotify("تم استيراد $added عنصر/مصدر من JSON")
            }.onFailure { onNotify("تعذّر قراءة ملف JSON") }
        }
    }

    val filteredItems = remember(items, searchQuery, selectedRegion, favoritesOnly, healthyOnly, sortMode) {
        val q = searchQuery.trim().lowercase()
        val base = items.filter { item ->
            val matchesQ = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.titleId.lowercase().contains(q) ||
                item.url.lowercase().contains(q) ||
                item.sourceName.lowercase().contains(q) ||
                item.tags.any { it.lowercase().contains(q) }
            val matchesRegion = selectedRegion == PkgRegion.ALL || item.region == selectedRegion
            val matchesFav = !favoritesOnly || item.isFavorite
            val matchesHealth = !healthyOnly || item.linkStatus == PkgLinkStatus.OK || item.linkStatus == PkgLinkStatus.REDIRECT
            matchesQ && matchesRegion && matchesFav && matchesHealth
        }
        val sorted = when (sortMode) {
            PkgSourceSort.NEWEST -> base.sortedByDescending { it.createdAtMs }
            PkgSourceSort.NAME -> base.sortedBy { it.title.lowercase() }
            PkgSourceSort.SIZE -> base.sortedByDescending { it.sizeBytes }
            PkgSourceSort.STATUS -> base.sortedBy { it.linkStatus.ordinal }
        }
        // Always pin favorites at top
        sorted.sortedByDescending { it.isFavorite }
    }

    val hasDefaultPsPkg = remember(sources) {
        sources.any { it.id == PkgSourcesStore.DEFAULT_PSPKG_ID || it.url.equals(PkgSourcesStore.DEFAULT_PSPKG_URL, true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Network + 6-hour Cache + Staging Status Card
        item {
            OledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (networkKind.isMeteredRisk) Icons.Outlined.WarningAmber else Icons.Outlined.Wifi,
                                contentDescription = null,
                                tint = if (networkKind.isMeteredRisk) errorColor else primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "الشبكة: ${networkKind.arabicLabel}" + if (networkKind.isMeteredRisk) " (تنبيه حجم كبير)" else " • تقسيم x4 (> 8MB)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (networkKind.isMeteredRisk) errorColor else primary
                            )
                        }
                        if (syncBusy) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    }

                    Text(
                        "كاش الفهرس: ${PkgSourcesStore.formatCacheAge(cacheUpdatedMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    checkProgress?.let { prog ->
                        LtrContainer {
                            Text(prog, style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp), color = primary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = "تحديث المصادر",
                            active = false,
                            onClick = { queueController.syncHttpsSources(force = true) },
                            modifier = Modifier.testTag("pkg_hub_sync_btn")
                        )
                        StatusPill(
                            label = "تصفير الكاش",
                            active = false,
                            onClick = { queueController.clearCatalogCache() }
                        )
                        if (stagingBytes > 0L) {
                            StatusPill(
                                label = "حذف المؤقت ${FileManagerEngine.formatSize(stagingBytes)}",
                                active = false,
                                onClick = {
                                    val (cnt, freed) = Ps4TransferStore.clearStaging(context)
                                    onNotify("حُذف $cnt ملف مؤقت (${FileManagerEngine.formatSize(freed)})")
                                }
                            )
                        }
                    }
                }
            }
        }

        // Sources Section (PSPKG Arabic Default + Custom)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("المصادر (${sources.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!hasDefaultPsPkg) {
                        TextButton(onClick = { queueController.restoreDefaultPsPkgSource() }) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("استعادة PSPKG")
                        }
                    }
                    TextButton(
                        onClick = { editingSource = null; showSourceDialog = true },
                        modifier = Modifier.testTag("pkg_hub_add_source_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("مصدر")
                    }
                }
            }
        }

        items(sources, key = { it.id }) { src ->
            OledCard(
                highlighted = src.isDefault,
                modifier = Modifier.fillMaxWidth().testTag("pkg_source_card_${src.id}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(src.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                src.type.arabicLabel + if (src.isDefault) " • افتراضي قابل للتعديل" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = primary
                            )
                        }
                        IconButton(onClick = { editingSource = src; showSourceDialog = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل المصدر", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { queueController.deleteSource(src.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف المصدر", tint = errorColor, modifier = Modifier.size(18.dp))
                        }
                    }
                    LtrContainer {
                        Text(
                            src.url,
                            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (src.description.isNotBlank()) {
                        Text(
                            src.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    src.lastError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = errorColor)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { browserTarget = src },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("open_pkg_source_browser_${src.id}")
                        ) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("فتح المتصفح المدمج", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(src.url))
                                onNotify("تم نسخ رابط ${src.name}")
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Quick Add / Import / Export Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showManualItemDialog = true },
                    modifier = Modifier.testTag("pkg_hub_add_manual_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("حزمة يدوية")
                }
                OutlinedButton(onClick = { showImportDialog = true }) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("لصق JSON / روابط")
                }
                OutlinedButton(onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/*")) }) {
                    Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ملف JSON")
                }
                OutlinedButton(onClick = { exportJsonLauncher.launch("nooros-pkg-hub-v0.1.4.json") }) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تصدير JSON")
                }
            }
        }

        // Search & Filter Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث بالاسم، CUSAxxxxx، الوسم أو الرابط...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = {
                                queueController.pushSearchHistory(searchQuery)
                                searchQuery = ""
                            }) {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pkg_hub_search_input")
                )

                if (searchHistory.isNotEmpty() && searchQuery.isBlank()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        searchHistory.forEach { term ->
                            StatusPill(label = term, active = false, onClick = { searchQuery = term })
                        }
                        TextButton(onClick = { queueController.clearSearchHistory() }) {
                            Text("مسح السجل", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(label = "المفضلة", active = favoritesOnly, onClick = { favoritesOnly = !favoritesOnly })
                    StatusPill(label = "سليم فقط", active = healthyOnly, onClick = { healthyOnly = !healthyOnly })
                    PkgRegion.entries.filter { it != PkgRegion.UNKNOWN }.forEach { r ->
                        StatusPill(label = r.arabicLabel, active = selectedRegion == r, onClick = { selectedRegion = r })
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PkgSourceSort.entries.forEach { s ->
                            StatusPill(label = s.arabicLabel, active = sortMode == s, onClick = { sortMode = s })
                        }
                    }
                    if (filteredItems.isNotEmpty()) {
                        TextButton(
                            enabled = !syncBusy,
                            onClick = {
                                if (searchQuery.isNotBlank()) queueController.pushSearchHistory(searchQuery)
                                queueController.validateVisibleItems(filteredItems.map { it.id })
                            }
                        ) {
                            Icon(Icons.Outlined.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("فحص الكل")
                        }
                    }
                }
            }
        }

        // Catalog Items
        if (filteredItems.isEmpty()) {
            item {
                OledCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "لا توجد حزم مطابقة حالياً. افتح «PSPKG Arabic» في المتصفح المدمج لالتقاط روابط .pkg التي تختارها، أو أضف مصدر JSON HTTPS أو حزمة يدوياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val statusColor = when (item.linkStatus) {
                    PkgLinkStatus.OK -> primary
                    PkgLinkStatus.REDIRECT, PkgLinkStatus.INDIRECT -> MaterialTheme.colorScheme.tertiary
                    PkgLinkStatus.DEAD -> errorColor
                    PkgLinkStatus.UNCHECKED -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                OledCard(
                    highlighted = item.isFavorite,
                    modifier = Modifier.fillMaxWidth().testTag("pkg_item_card_${item.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        item.region.arabicLabel + (if (item.sizeBytes > 0L) " • ${FileManagerEngine.formatSize(item.sizeBytes)}" else ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.titleId.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = primary.copy(alpha = 0.14f)
                                        ) {
                                            LtrContainer {
                                                Text(
                                                    item.titleId,
                                                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = primary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (item.acceptsRanges) {
                                        LtrContainer {
                                            Text("x4", style = TextStyle(fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold), color = primary)
                                        }
                                    }
                                }
                            }
                            IconButton(onClick = { queueController.toggleFavorite(item.id) }) {
                                Icon(
                                    imageVector = if (item.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "مفضلة",
                                    tint = if (item.isFavorite) primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        LtrContainer {
                            Text(
                                item.url,
                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val icon = when (item.linkStatus) {
                                        PkgLinkStatus.OK -> Icons.Outlined.CheckCircle
                                        PkgLinkStatus.DEAD -> Icons.Outlined.ErrorOutline
                                        PkgLinkStatus.REDIRECT, PkgLinkStatus.INDIRECT -> Icons.Outlined.WarningAmber
                                        PkgLinkStatus.UNCHECKED -> Icons.Outlined.NetworkCheck
                                    }
                                    Icon(icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(12.dp))
                                    Text(item.linkStatus.arabicLabel, style = MaterialTheme.typography.labelSmall, color = statusColor)
                                }
                            }
                            if (item.statusNote.isNotBlank()) {
                                Text(
                                    item.statusNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                enabled = activeProfile != null,
                                onClick = {
                                    if (activeProfile != null) {
                                        if (searchQuery.isNotBlank()) queueController.pushSearchHistory(searchQuery)
                                        queueController.enqueueCatalogItem(item, activeProfile)
                                        onJumpToQueue()
                                    } else {
                                        onNotify("اختر جهاز PS4 أولاً من تبويب الأجهزة")
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("إرسال إلى الطابور", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = {
                                queueController.validateCatalogItem(item.id) { res ->
                                    onNotify(res.note)
                                }
                            }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "فحص الرابط")
                            }
                            IconButton(onClick = {
                                diagnosticReport = queueController.sourcesClient.formatDiagnosticReport(item)
                            }) {
                                Icon(Icons.Outlined.Assessment, contentDescription = "تقرير تشخيص")
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(item.url))
                                onNotify("تم نسخ الرابط")
                            }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ الرابط")
                            }
                            IconButton(onClick = { queueController.deleteCatalogItem(item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = errorColor)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSourceDialog) {
        PkgSourceEditorDialog(
            existing = editingSource,
            onSave = { src ->
                queueController.upsertSource(src)
                showSourceDialog = false
            },
            onDismiss = { showSourceDialog = false }
        )
    }

    if (showManualItemDialog) {
        PkgManualItemDialog(
            client = queueController.sourcesClient,
            onAdd = { item ->
                queueController.addManualCatalogItem(item)
                showManualItemDialog = false
            },
            onDismiss = { showManualItemDialog = false }
        )
    }

    if (showImportDialog) {
        PkgJsonImportDialog(
            onImportJson = { raw ->
                val count = queueController.importCatalogJsonText(raw)
                onNotify("تم استيراد $count عنصر/مصدر")
                showImportDialog = false
            },
            onImportBatchUrls = { raw ->
                queueController.addBatchUrlsToCatalog(raw)
                showImportDialog = false
            },
            onNotify = onNotify,
            onDismiss = { showImportDialog = false }
        )
    }

    browserTarget?.let { src ->
        PkgSafeBrowserDialog(
            initialUrl = src.url,
            sourceName = src.name,
            onEnqueueUrl = { url ->
                if (activeProfile != null) {
                    queueController.enqueueUrls(listOf(url), activeProfile)
                    browserTarget = null
                    onJumpToQueue()
                } else {
                    onNotify("اختر جهاز PS4 أولاً من تبويب الأجهزة")
                }
            },
            onSaveUrlToCatalog = { url ->
                val item = queueController.sourcesClient.itemFromUrl(url, src.id, src.name)
                queueController.addManualCatalogItem(item)
                queueController.validateCatalogItem(item.id)
            },
            onNotify = onNotify,
            onDismiss = { browserTarget = null }
        )
    }

    diagnosticReport?.let { report ->
        PkgDiagnosticDialog(
            report = report,
            onCopy = {
                clipboard.setText(AnnotatedString(report))
                onNotify("تم نسخ تقرير التشخيص")
            },
            onDismiss = { diagnosticReport = null }
        )
    }
}
