package com.example.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class FileCategory(val arabicLabel: String) {
    ALL("الكل"),
    TEXT("نصوص وكود"),
    IMAGE("صور"),
    DOCUMENT("مستندات"),
    AUDIO("صوت"),
    ARCHIVE("مضغوط")
}

enum class FileSortMode(val arabicLabel: String) {
    NAME("الاسم"),
    SIZE("الحجم"),
    MODIFIED("الأحدث")
}

sealed interface ManagedEntrySource {
    data class Local(val relativePath: String) : ManagedEntrySource
    data class Saf(val treeUri: String, val documentUri: String, val parentDocId: String, val docId: String) : ManagedEntrySource
}

data class ManagedFileEntry(
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeType: String,
    val source: ManagedEntrySource
) {
    val extension: String
        get() = name.substringAfterLast('.', "").lowercase(Locale.US)

    val category: FileCategory
        get() = when {
            isDirectory -> FileCategory.ALL
            extension in setOf("txt", "md", "json", "xml", "kt", "java", "py", "js", "ts", "sh", "prop", "csv", "log", "yml", "yaml", "html", "css", "ini") -> FileCategory.TEXT
            extension in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp") -> FileCategory.IMAGE
            extension in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "rtf") -> FileCategory.DOCUMENT
            extension in setOf("mp3", "wav", "m4a", "ogg", "flac", "aac") -> FileCategory.AUDIO
            extension in setOf("zip", "tar", "gz", "7z", "rar") -> FileCategory.ARCHIVE
            else -> FileCategory.ALL
        }
}

data class FileOpResult(
    val success: Boolean,
    val message: String,
    val createdRelativePath: String? = null
)

/**
 * Play-Policy compliant Advanced File Manager Engine for NoorOS v0.0.8:
 * - Zero broad storage permissions: uses app-private workspace (`filesDir/noor_workspace`)
 *   plus user-selected Android SAF folders (`OpenDocumentTree`).
 * - Strict path confinement (`canonicalPath`) preventing traversal outside the workspace.
 * - Zip Slip & zip-bomb hardened ZIP compression/extraction.
 */
object FileManagerEngine {

    private const val WORKSPACE_FOLDER_NAME = "noor_workspace"
    private const val MAX_PREVIEW_BYTES = 256 * 1024 // 256 KB
    private const val MAX_UNZIP_TOTAL_BYTES = 100L * 1024L * 1024L // 100 MB
    private const val MAX_UNZIP_ENTRIES = 2_000

    fun workspaceRoot(context: Context): File {
        val dir = File(context.filesDir, WORKSPACE_FOLDER_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
            // Seed a tiny helpful welcome note only once on first workspace creation
            runCatching {
                File(dir, "مرحباً_في_NoorOS.txt").writeText(
                    "مرحباً بك في مدير ملفات NoorOS v0.0.9!\n" +
                        "• هذه المساحة الخاصة تعمل فوراً دون أي أذونات تخزين واسعة.\n" +
                        "• يمكنك إضافة مجلدات جهازك من زر «إضافة مجلد (SAF)».\n" +
                        "• يمكنك إرسال أي ملف نصي أو JSON مباشرة إلى أدوات MCP عبر HTTPS.\n"
                )
            }
        }
        return dir
    }

    fun isSafeName(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") return false
        if (trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains('\u0000')) return false
        if (trimmed.contains("..")) return false
        return trimmed.length <= 180
    }

    private fun resolveWorkspaceFile(context: Context, relativePath: String): File? {
        val root = workspaceRoot(context).canonicalFile
        val cleanRel = relativePath.trim().trimStart('/').trimEnd('/')
        if (cleanRel.isEmpty()) return root
        val candidate = File(root, cleanRel).canonicalFile
        val rootPrefix = root.path + File.separator
        return if (candidate.path == root.path || candidate.path.startsWith(rootPrefix)) candidate else null
    }

    fun storageStats(): Pair<Long, Long> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.coerceAtLeast(1L)
            val free = stat.availableBytes.coerceIn(0L, total)
            free to total
        } catch (_: Exception) {
            0L to 1L
        }
    }

    suspend fun listWorkspace(context: Context, relativeDir: String): List<ManagedFileEntry> =
        withContext(Dispatchers.IO) {
            val dir = resolveWorkspaceFile(context, relativeDir) ?: return@withContext emptyList()
            if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
            val rootPath = workspaceRoot(context).canonicalFile.path
            dir.listFiles().orEmpty().mapNotNull { file ->
                val canon = file.canonicalFile
                if (!canon.path.startsWith(rootPath + File.separator)) return@mapNotNull null
                val rel = canon.path.removePrefix(rootPath + File.separator)
                ManagedFileEntry(
                    name = file.name,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) file.list()?.size?.toLong() ?: 0L else file.length(),
                    lastModifiedMs = file.lastModified(),
                    mimeType = guessMime(file.name),
                    source = ManagedEntrySource.Local(rel)
                )
            }
        }

    suspend fun listSafFolder(
        context: Context,
        treeUriString: String,
        parentDocId: String? = null
    ): Pair<List<ManagedFileEntry>, String?> = withContext(Dispatchers.IO) {
        return@withContext try {
            val treeUri = Uri.parse(treeUriString)
            val resolvedParentId = parentDocId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, resolvedParentId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            val results = mutableListOf<ManagedFileEntry>()
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idxId = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val idxName = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val idxMime = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val idxSize = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val idxMod = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                while (cursor.moveToNext()) {
                    val docId = if (idxId >= 0) cursor.getString(idxId) ?: continue else continue
                    val name = if (idxName >= 0) cursor.getString(idxName) ?: "ملف" else "ملف"
                    val mime = if (idxMime >= 0) cursor.getString(idxMime) ?: "application/octet-stream" else "application/octet-stream"
                    val size = if (idxSize >= 0 && !cursor.isNull(idxSize)) cursor.getLong(idxSize) else 0L
                    val mod = if (idxMod >= 0 && !cursor.isNull(idxMod)) cursor.getLong(idxMod) else 0L
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    results += ManagedFileEntry(
                        name = name,
                        isDirectory = isDir,
                        sizeBytes = size,
                        lastModifiedMs = mod,
                        mimeType = mime,
                        source = ManagedEntrySource.Saf(
                            treeUri = treeUriString,
                            documentUri = docUri.toString(),
                            parentDocId = resolvedParentId,
                            docId = docId
                        )
                    )
                }
            }
            results to resolvedParentId
        } catch (_: SecurityException) {
            emptyList<ManagedFileEntry>() to null
        } catch (_: Exception) {
            emptyList<ManagedFileEntry>() to null
        }
    }

    suspend fun createFolder(context: Context, parentRelDir: String, folderName: String): FileOpResult =
        withContext(Dispatchers.IO) {
            if (!isSafeName(folderName)) {
                return@withContext FileOpResult(false, "اسم المجلد غير صالح (تجنب الرموز / \\ ..)")
            }
            val parent = resolveWorkspaceFile(context, parentRelDir)
                ?: return@withContext FileOpResult(false, "مسار غير مسموح")
            val target = File(parent, folderName.trim()).canonicalFile
            val rootPrefix = workspaceRoot(context).canonicalFile.path + File.separator
            if (!target.path.startsWith(rootPrefix)) {
                return@withContext FileOpResult(false, "المسار خارج نطاق المساحة الآمنة")
            }
            if (target.exists()) return@withContext FileOpResult(false, "المجلد موجود مسبقاً")
            return@withContext if (target.mkdirs()) {
                FileOpResult(true, "تم إنشاء المجلد «${target.name}»")
            } else {
                FileOpResult(false, "تعذر إنشاء المجلد")
            }
        }

    suspend fun createOrWriteTextFile(
        context: Context,
        parentRelDir: String,
        fileName: String,
        content: String,
        overwrite: Boolean = false
    ): FileOpResult = withContext(Dispatchers.IO) {
        if (!isSafeName(fileName)) {
            return@withContext FileOpResult(false, "اسم الملف غير صالح")
        }
        val parent = resolveWorkspaceFile(context, parentRelDir)
            ?: return@withContext FileOpResult(false, "مسار غير مسموح")
        val target = File(parent, fileName.trim()).canonicalFile
        val rootPath = workspaceRoot(context).canonicalFile.path
        if (!target.path.startsWith(rootPath + File.separator)) {
            return@withContext FileOpResult(false, "المسار خارج نطاق المساحة الآمنة")
        }
        if (target.exists() && !overwrite) {
            return@withContext FileOpResult(false, "الملف موجود مسبقاً")
        }
        return@withContext try {
            target.writeText(content, Charsets.UTF_8)
            val rel = target.path.removePrefix(rootPath + File.separator)
            FileOpResult(true, "تم حفظ الملف «${target.name}»", createdRelativePath = rel)
        } catch (e: Exception) {
            FileOpResult(false, "تعذر الحفظ: ${e.message ?: "خطأ"}")
        }
    }

    suspend fun saveTextToWorkspace(
        context: Context,
        fileName: String,
        content: String
    ): FileOpResult {
        val safeBase = fileName.trim().ifEmpty { "mcp_output_${System.currentTimeMillis()}.txt" }
            .replace(Regex("[/\\\\]"), "_")
            .replace("..", "_")
        val unique = if (resolveWorkspaceFile(context, safeBase)?.exists() == true) {
            val dot = safeBase.lastIndexOf('.')
            if (dot > 0) {
                "${safeBase.substring(0, dot)}_${System.currentTimeMillis() % 10000}${safeBase.substring(dot)}"
            } else {
                "${safeBase}_${System.currentTimeMillis() % 10000}"
            }
        } else safeBase
        return createOrWriteTextFile(context, "", unique, content, overwrite = true)
    }

    suspend fun renameEntry(context: Context, entry: ManagedFileEntry, newName: String): FileOpResult =
        withContext(Dispatchers.IO) {
            if (!isSafeName(newName)) return@withContext FileOpResult(false, "الاسم الجديد غير صالح")
            return@withContext when (val src = entry.source) {
                is ManagedEntrySource.Local -> {
                    val file = resolveWorkspaceFile(context, src.relativePath)
                        ?: return@withContext FileOpResult(false, "مسار غير صالح")
                    val dest = File(file.parentFile ?: return@withContext FileOpResult(false, "خطأ"), newName.trim()).canonicalFile
                    val rootPrefix = workspaceRoot(context).canonicalFile.path + File.separator
                    if (!dest.path.startsWith(rootPrefix)) {
                        return@withContext FileOpResult(false, "مسار غير مسموح")
                    }
                    if (dest.exists()) return@withContext FileOpResult(false, "يوجد عنصر بنفس الاسم")
                    if (file.renameTo(dest)) FileOpResult(true, "تمت إعادة التسمية إلى «${dest.name}»")
                    else FileOpResult(false, "فشلت إعادة التسمية")
                }
                is ManagedEntrySource.Saf -> try {
                    val docUri = Uri.parse(src.documentUri)
                    val renamed = DocumentsContract.renameDocument(context.contentResolver, docUri, newName.trim())
                    if (renamed != null) FileOpResult(true, "تمت إعادة التسمية بنجاح")
                    else FileOpResult(false, "لا يدعم هذا المجلد إعادة التسمية")
                } catch (e: Exception) {
                    FileOpResult(false, "فشلت إعادة التسمية: ${e.message ?: "خطأ"}")
                }
            }
        }

    suspend fun deleteEntry(context: Context, entry: ManagedFileEntry): FileOpResult =
        withContext(Dispatchers.IO) {
            return@withContext when (val src = entry.source) {
                is ManagedEntrySource.Local -> {
                    val file = resolveWorkspaceFile(context, src.relativePath)
                        ?: return@withContext FileOpResult(false, "مسار غير صالح")
                    val root = workspaceRoot(context).canonicalFile
                    if (file.canonicalFile.path == root.path) {
                        return@withContext FileOpResult(false, "لا يمكن حذف المجلد الجذر")
                    }
                    val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
                    if (ok) FileOpResult(true, "تم حذف «${entry.name}»") else FileOpResult(false, "تعذر الحذف")
                }
                is ManagedEntrySource.Saf -> try {
                    val ok = DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(src.documentUri))
                    if (ok) FileOpResult(true, "تم حذف «${entry.name}»") else FileOpResult(false, "تعذر الحذف")
                } catch (e: Exception) {
                    FileOpResult(false, "تعذر الحذف: ${e.message ?: "صلاحية غير كافية"}")
                }
            }
        }

    suspend fun readTextPreview(context: Context, entry: ManagedFileEntry): Pair<String, Boolean> =
        withContext(Dispatchers.IO) {
            return@withContext try {
                val stream = when (val src = entry.source) {
                    is ManagedEntrySource.Local -> {
                        val file = resolveWorkspaceFile(context, src.relativePath) ?: return@withContext ("مسار غير مسموح" to false)
                        FileInputStream(file)
                    }
                    is ManagedEntrySource.Saf -> {
                        context.contentResolver.openInputStream(Uri.parse(src.documentUri))
                            ?: return@withContext ("تعذر فتح الملف" to false)
                    }
                }
                stream.use { input ->
                    val buf = ByteArray(MAX_PREVIEW_BYTES + 1)
                    var total = 0
                    while (total < buf.size) {
                        val r = input.read(buf, total, buf.size - total)
                        if (r <= 0) break
                        total += r
                    }
                    val truncated = total > MAX_PREVIEW_BYTES
                    val text = String(buf, 0, minOf(total, MAX_PREVIEW_BYTES), Charsets.UTF_8)
                    text to truncated
                }
            } catch (e: Exception) {
                "تعذر قراءة المحتوى: ${e.message ?: "خطأ"}" to false
            }
        }

    suspend fun importUriToWorkspace(context: Context, uri: Uri, targetRelDir: String): FileOpResult =
        withContext(Dispatchers.IO) {
            return@withContext try {
                val displayName = resolveDisplayName(context, uri) ?: "imported_${System.currentTimeMillis()}"
                val safeName = displayName.replace(Regex("[/\\\\]"), "_").replace("..", "_")
                val dir = resolveWorkspaceFile(context, targetRelDir)
                    ?: return@withContext FileOpResult(false, "مسار غير صالح")
                val dest = File(dir, safeName).canonicalFile
                val rootPrefix = workspaceRoot(context).canonicalFile.path + File.separator
                if (!dest.path.startsWith(rootPrefix)) {
                    return@withContext FileOpResult(false, "مسار غير مسموح")
                }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { out ->
                        input.copyTo(out)
                    }
                } ?: return@withContext FileOpResult(false, "تعذر قراءة الملف المختار")
                FileOpResult(true, "تم استيراد «${dest.name}» بنجاح")
            } catch (e: Exception) {
                FileOpResult(false, "فشل الاستيراد: ${e.message ?: "خطأ"}")
            }
        }

    suspend fun compressToZip(context: Context, entry: ManagedFileEntry): FileOpResult =
        withContext(Dispatchers.IO) {
            val src = entry.source as? ManagedEntrySource.Local
                ?: return@withContext FileOpResult(false, "الضغط المباشر متاح داخل المساحة الخاصة")
            val target = resolveWorkspaceFile(context, src.relativePath)
                ?: return@withContext FileOpResult(false, "مسار غير صالح")
            val parent = target.parentFile ?: return@withContext FileOpResult(false, "خطأ بالمسار")
            val zipName = "${target.nameWithoutExtension.ifBlank { target.name }}.zip"
            val zipFile = File(parent, zipName).canonicalFile
            val rootPrefix = workspaceRoot(context).canonicalFile.path + File.separator
            if (!zipFile.path.startsWith(rootPrefix)) {
                return@withContext FileOpResult(false, "مسار غير مسموح")
            }
            return@withContext try {
                ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                    fun addRec(file: File, basePrefix: String) {
                        val entryName = if (basePrefix.isEmpty()) file.name else "$basePrefix/${file.name}"
                        if (file.isDirectory) {
                            file.listFiles().orEmpty().forEach { addRec(it, entryName) }
                        } else {
                            zos.putNextEntry(ZipEntry(entryName))
                            BufferedInputStream(FileInputStream(file)).use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                    addRec(target, "")
                }
                FileOpResult(true, "تم إنشاء الأرشيف «${zipFile.name}»")
            } catch (e: Exception) {
                runCatching { zipFile.delete() }
                FileOpResult(false, "فشل الضغط: ${e.message ?: "خطأ"}")
            }
        }

    /**
     * Hardened ZIP extraction with strict Zip Slip canonical-path boundary checks
     * and size/entry count limits to prevent zip bombs.
     */
    suspend fun extractZipSafely(context: Context, entry: ManagedFileEntry): FileOpResult =
        withContext(Dispatchers.IO) {
            val src = entry.source as? ManagedEntrySource.Local
                ?: return@withContext FileOpResult(false, "فك الضغط متاح داخل المساحة الخاصة (استورد الملف أولاً)")
            val zipFile = resolveWorkspaceFile(context, src.relativePath)
                ?: return@withContext FileOpResult(false, "مسار غير صالح")
            val parent = zipFile.parentFile ?: return@withContext FileOpResult(false, "خطأ بالمسار")
            val outDirName = zipFile.nameWithoutExtension.ifBlank { "extracted" }
            val outDir = File(parent, outDirName).canonicalFile
            val rootPrefix = workspaceRoot(context).canonicalFile.path + File.separator
            if (!outDir.path.startsWith(rootPrefix)) {
                return@withContext FileOpResult(false, "مسار غير مسموح")
            }
            outDir.mkdirs()
            val outPrefix = outDir.path + File.separator
            var entriesExtracted = 0
            var bytesExtracted = 0L

            return@withContext try {
                ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                    val buffer = ByteArray(8 * 1024)
                    var ze = zis.nextEntry
                    while (ze != null) {
                        entriesExtracted++
                        if (entriesExtracted > MAX_UNZIP_ENTRIES) {
                            return@withContext FileOpResult(false, "الأرشيف يحتوي عدداً كبيراً جداً من الملفات")
                        }
                        val destFile = File(outDir, ze.name).canonicalFile
                        // Strict Zip Slip confinement check
                        if (!destFile.path.startsWith(outPrefix)) {
                            return@withContext FileOpResult(false, "تم حظر مسار غير آمن داخل الأرشيف")
                        }
                        if (ze.isDirectory) {
                            destFile.mkdirs()
                        } else {
                            destFile.parentFile?.mkdirs()
                            FileOutputStream(destFile).use { fos ->
                                while (true) {
                                    val count = zis.read(buffer)
                                    if (count <= 0) break
                                    bytesExtracted += count
                                    if (bytesExtracted > MAX_UNZIP_TOTAL_BYTES) {
                                        return@withContext FileOpResult(false, "حجم الملفات المفكوكة تجاوز الحد الآمن (100MB)")
                                    }
                                    fos.write(buffer, 0, count)
                                }
                            }
                        }
                        zis.closeEntry()
                        ze = zis.nextEntry
                    }
                }
                FileOpResult(true, "تم فك الضغط بأمان داخل «${outDir.name}» ($entriesExtracted عنصر)")
            } catch (e: Exception) {
                FileOpResult(false, "فشل فك الضغط: ${e.message ?: "ملف تالف"}")
            }
        }

    fun getShareUri(context: Context, entry: ManagedFileEntry): Uri? {
        return try {
            when (val src = entry.source) {
                is ManagedEntrySource.Local -> {
                    val file = resolveWorkspaceFile(context, src.relativePath) ?: return null
                    if (file.isDirectory) return null
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
                is ManagedEntrySource.Saf -> Uri.parse(src.documentUri)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun shareEntry(context: Context, entry: ManagedFileEntry): Boolean {
        val uri = getShareUri(context, entry) ?: return false
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = entry.mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة ${entry.name}"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    fun guessMime(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext.isEmpty()) return "application/octet-stream"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (ext) {
                "md", "kt", "log", "prop", "sh", "yml", "yaml" -> "text/plain"
                "json" -> "application/json"
                "zip" -> "application/zip"
                else -> "application/octet-stream"
            }
    }

    fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}
