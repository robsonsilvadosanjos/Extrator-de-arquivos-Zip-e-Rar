package com.example.data.archive

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.model.ArchiveEntry
import com.example.data.model.ArchiveFormat
import com.example.data.model.ArchiveInspection
import com.example.data.model.CompressionLevel
import com.example.data.model.FormatCapability
import com.example.data.model.OperationProgress
import com.example.data.model.SelectedSourceItem
import com.example.util.FormatUtils
import com.github.junrar.Archive as RarArchive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.ArchiveEntry as CcArchiveEntry
import org.apache.commons.compress.archivers.ArchiveInputStream
import org.apache.commons.compress.archivers.ar.ArArchiveEntry
import org.apache.commons.compress.archivers.ar.ArArchiveInputStream
import org.apache.commons.compress.archivers.ar.ArArchiveOutputStream
import org.apache.commons.compress.archivers.cpio.CpioArchiveEntry
import org.apache.commons.compress.archivers.cpio.CpioArchiveInputStream
import org.apache.commons.compress.archivers.cpio.CpioArchiveOutputStream
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.sevenz.SevenZMethod
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream
import org.apache.commons.compress.archivers.zip.ZipFile
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.lz4.FramedLZ4CompressorInputStream
import org.apache.commons.compress.compressors.lz4.FramedLZ4CompressorOutputStream
import org.apache.commons.compress.compressors.lzma.LZMACompressorInputStream
import org.apache.commons.compress.compressors.lzma.LZMACompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArchiveEngine(private val context: Context) {

    private fun ensureDir(dir: File): File {
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private suspend fun copyUriToTempFile(uri: Uri, suffix: String): File = withContext(Dispatchers.IO) {
        val tempDir = ensureDir(File(context.cacheDir, "inspect_temp"))
        val tempFile = File(tempDir, "arc_${System.nanoTime()}.$suffix")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                val buffer = ByteArray(IO_BUFFER_SIZE)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                }
            }
        } ?: throw IllegalStateException("Não foi possível ler o arquivo selecionado.")
        tempFile
    }

    private fun detectFormatByMagic(uri: Uri, displayName: String, mimeType: String?): ArchiveFormat {
        ArchiveFormat.detectFromName(displayName, mimeType)?.let { return it }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val header = ByteArray(8)
                val read = input.read(header)
                if (read >= 4) {
                    // ZIP: PK\x03\x04 or PK\x05\x06
                    if (header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()) return ArchiveFormat.ZIP
                    // 7Z: 37 7A BC AF 27 1C
                    if (read >= 6 &&
                        header[0] == 0x37.toByte() && header[1] == 0x7A.toByte() &&
                        header[2] == 0xBC.toByte() && header[3] == 0xAF.toByte()
                    ) return ArchiveFormat.SEVEN_Z
                    // RAR: 52 61 72 21
                    if (header[0] == 0x52.toByte() && header[1] == 0x61.toByte() &&
                        header[2] == 0x72.toByte() && header[3] == 0x21.toByte()
                    ) return ArchiveFormat.RAR
                    // GZ: 1F 8B
                    if (header[0] == 0x1F.toByte() && header[1] == 0x8B.toByte()) return ArchiveFormat.GZ
                    // BZ2: 42 5A 68
                    if (header[0] == 0x42.toByte() && header[1] == 0x5A.toByte() && header[2] == 0x68.toByte()) {
                        return ArchiveFormat.BZ2
                    }
                    // XZ: FD 37 7A 58 5A 00
                    if (read >= 6 &&
                        header[0] == 0xFD.toByte() && header[1] == 0x37.toByte() &&
                        header[2] == 0x7A.toByte() && header[3] == 0x58.toByte()
                    ) return ArchiveFormat.XZ
                    // LZ4 frame: 04 22 4D 18
                    if (header[0] == 0x04.toByte() && header[1] == 0x22.toByte() &&
                        header[2] == 0x4D.toByte() && header[3] == 0x18.toByte()
                    ) return ArchiveFormat.LZ4
                    // AR: !<arch>
                    if (read >= 7 && String(header, 0, 7, Charsets.US_ASCII) == "!<arch>") return ArchiveFormat.AR
                    // CPIO: 070701 / 070702 / 070707
                    if (read >= 6) {
                        val prefix = String(header, 0, 6, Charsets.US_ASCII)
                        if (prefix == "070701" || prefix == "070702" || prefix == "070707") {
                            return ArchiveFormat.CPIO
                        }
                    }
                }
                // Check deeper offsets for TAR ("ustar" at 257) and ISO ("CD001" at 32769)
                if (read > 0) {
                    var totalSkipped = 0L
                    val targetTar = 257L - read
                    while (totalSkipped < targetTar) {
                        val s = input.skip(targetTar - totalSkipped)
                        if (s <= 0) break
                        totalSkipped += s
                    }
                    if (totalSkipped == targetTar) {
                        val tarMagic = ByteArray(5)
                        if (input.read(tarMagic) == 5 && String(tarMagic, Charsets.US_ASCII) == "ustar") {
                            return ArchiveFormat.TAR
                        }
                        val afterTar = 257L + 5L
                        var isoSkipped = 0L
                        val targetIso = 32769L - afterTar
                        while (isoSkipped < targetIso) {
                            val s = input.skip(targetIso - isoSkipped)
                            if (s <= 0) break
                            isoSkipped += s
                        }
                        if (isoSkipped == targetIso) {
                            val isoMagic = ByteArray(5)
                            if (input.read(isoMagic) == 5 && String(isoMagic, Charsets.US_ASCII) == "CD001") {
                                return ArchiveFormat.ISO
                            }
                        }
                    }
                }
            }
        }
        return ArchiveFormat.ZIP
    }

    suspend fun inspectArchive(uri: Uri): ArchiveInspection = withContext(Dispatchers.IO) {
        val displayName = FormatUtils.queryDisplayName(context, uri)
        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val format = detectFormatByMagic(uri, displayName, mimeType)
        val archiveSize = FormatUtils.querySizeBytes(context, uri).coerceAtLeast(0L)

        if (format.capability == FormatCapability.INFO_ONLY) {
            return@withContext ArchiveInspection(
                sourceUri = uri,
                displayName = displayName,
                format = format,
                archiveSizeBytes = archiveSize,
                totalUncompressedBytes = 0L,
                entries = emptyList(),
                isLimitedInfoOnly = true
            )
        }

        val entries = mutableListOf<ArchiveEntry>()
        when (format) {
            ArchiveFormat.ZIP -> {
                val directFile = if (uri.scheme == "file") uri.path?.let { File(it) }?.takeIf(File::exists) else null
                val tempFile = if (directFile == null) copyUriToTempFile(uri, "zip") else null
                val zipFileToRead = directFile ?: tempFile!!
                try {
                    val readWithCentralDir = runCatching {
                        ZipFile(zipFileToRead).use { zf ->
                            val en = zf.entries
                            while (en.hasMoreElements()) {
                                currentCoroutineContext().ensureActive()
                                val e = en.nextElement()
                                val clean = FormatUtils.sanitizeEntryPath(e.name ?: "")
                                if (clean.isEmpty()) continue
                                entries.add(
                                    ArchiveEntry(
                                        fullPath = clean,
                                        name = FormatUtils.baseNameOf(clean),
                                        parentPath = FormatUtils.parentDirOf(clean),
                                        isDirectory = e.isDirectory,
                                        sizeBytes = if (e.isDirectory) 0L else e.size.coerceAtLeast(0L),
                                        compressedSizeBytes = if (e.isDirectory) 0L else e.compressedSize.coerceAtLeast(0L),
                                        lastModifiedMillis = runCatching { e.lastModifiedDate?.time ?: 0L }.getOrDefault(0L)
                                    )
                                )
                            }
                        }
                    }
                    if (readWithCentralDir.isFailure) {
                        entries.clear()
                        openInput(uri).use { raw ->
                            ZipArchiveInputStream(BufferedInputStream(raw, IO_BUFFER_SIZE)).use { zis ->
                                collectEntriesFromStream(zis, entries)
                            }
                        }
                    }
                } finally {
                    tempFile?.delete()
                }
            }
            ArchiveFormat.TAR -> {
                openInput(uri).use { raw ->
                    TarArchiveInputStream(BufferedInputStream(raw)).use { tis ->
                        collectEntriesFromStream(tis, entries)
                    }
                }
            }
            ArchiveFormat.TAR_GZ -> {
                openInput(uri).use { raw ->
                    GzipCompressorInputStream(BufferedInputStream(raw)).use { gz ->
                        TarArchiveInputStream(gz).use { tis -> collectEntriesFromStream(tis, entries) }
                    }
                }
            }
            ArchiveFormat.TAR_BZ2 -> {
                openInput(uri).use { raw ->
                    BZip2CompressorInputStream(BufferedInputStream(raw)).use { bz ->
                        TarArchiveInputStream(bz).use { tis -> collectEntriesFromStream(tis, entries) }
                    }
                }
            }
            ArchiveFormat.TAR_XZ -> {
                openInput(uri).use { raw ->
                    XZCompressorInputStream(BufferedInputStream(raw)).use { xz ->
                        TarArchiveInputStream(xz).use { tis -> collectEntriesFromStream(tis, entries) }
                    }
                }
            }
            ArchiveFormat.AR -> {
                openInput(uri).use { raw ->
                    ArArchiveInputStream(BufferedInputStream(raw)).use { ais ->
                        collectEntriesFromStream(ais, entries)
                    }
                }
            }
            ArchiveFormat.CPIO -> {
                openInput(uri).use { raw ->
                    CpioArchiveInputStream(BufferedInputStream(raw)).use { cis ->
                        collectEntriesFromStream(cis, entries)
                    }
                }
            }
            ArchiveFormat.SEVEN_Z -> {
                val temp = copyUriToTempFile(uri, "7z")
                try {
                    SevenZFile(temp).use { sz ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val e = sz.nextEntry ?: break
                            val clean = FormatUtils.sanitizeEntryPath(e.name ?: "")
                            if (clean.isEmpty()) continue
                            entries.add(
                                ArchiveEntry(
                                    fullPath = clean,
                                    name = FormatUtils.baseNameOf(clean),
                                    parentPath = FormatUtils.parentDirOf(clean),
                                    isDirectory = e.isDirectory,
                                    sizeBytes = if (e.isDirectory) 0L else e.size.coerceAtLeast(0L),
                                    compressedSizeBytes = 0L,
                                    lastModifiedMillis = runCatching { e.lastModifiedDate.time }.getOrDefault(0L)
                                )
                            )
                        }
                    }
                } finally {
                    temp.delete()
                }
            }
            ArchiveFormat.RAR -> {
                val temp = copyUriToTempFile(uri, "rar")
                try {
                    RarArchive(temp).use { rar ->
                        if (rar.isEncrypted) {
                            throw IllegalArgumentException("Este arquivo RAR está protegido por senha.")
                        }
                        for (header in rar.fileHeaders) {
                            currentCoroutineContext().ensureActive()
                            if (header.isEncrypted) {
                                throw IllegalArgumentException("Este arquivo RAR contém itens protegidos por senha.")
                            }
                            val clean = FormatUtils.sanitizeEntryPath(header.fileName ?: "")
                            if (clean.isEmpty()) continue
                            entries.add(
                                ArchiveEntry(
                                    fullPath = clean,
                                    name = FormatUtils.baseNameOf(clean),
                                    parentPath = FormatUtils.parentDirOf(clean),
                                    isDirectory = header.isDirectory,
                                    sizeBytes = if (header.isDirectory) 0L else header.fullUnpackSize.coerceAtLeast(0L),
                                    compressedSizeBytes = if (header.isDirectory) 0L else header.fullPackSize.coerceAtLeast(0L),
                                    lastModifiedMillis = header.mTime?.time ?: 0L
                                )
                            )
                        }
                    }
                } catch (e: com.github.junrar.exception.UnsupportedRarV5Exception) {
                    throw IllegalArgumentException("Formato RAR5 não suportado. Apenas RAR v2/v3/v4.")
                } finally {
                    temp.delete()
                }
            }
            ArchiveFormat.ISO -> {
                val temp = copyUriToTempFile(uri, "iso")
                try {
                    val records = IsoReader.readRecords(temp)
                    entries.addAll(records.map { it.entry })
                } finally {
                    temp.delete()
                }
            }
            ArchiveFormat.GZ, ArchiveFormat.BZ2, ArchiveFormat.XZ, ArchiveFormat.LZMA, ArchiveFormat.LZ4 -> {
                val innerName = deriveSingleDecompressedName(displayName, format)
                // Only pre-measure small streams (< 2 MB) to keep opening large compressed files instant
                val measuredSize = if (archiveSize in 1L..2_097_152L) {
                    runCatching {
                        openInput(uri).use { raw ->
                            openSingleDecompressor(BufferedInputStream(raw, IO_BUFFER_SIZE), format).use { stream ->
                                var count = 0L
                                val buf = ByteArray(IO_BUFFER_SIZE)
                                while (count < 32 * 1024 * 1024L) {
                                    currentCoroutineContext().ensureActive()
                                    val r = stream.read(buf)
                                    if (r <= 0) break
                                    count += r
                                }
                                count
                            }
                        }
                    }.getOrDefault(0L)
                } else {
                    0L
                }
                entries.add(
                    ArchiveEntry(
                        fullPath = innerName,
                        name = innerName,
                        parentPath = "",
                        isDirectory = false,
                        sizeBytes = measuredSize,
                        compressedSizeBytes = archiveSize,
                        lastModifiedMillis = System.currentTimeMillis()
                    )
                )
            }
            else -> Unit
        }

        val dedupedEntries = entries.associateBy { it.fullPath }.values.toList()
        val sortedEntries = synthesizeMissingDirectories(dedupedEntries).sortedWith(
            compareBy<ArchiveEntry>({ !it.isDirectory }, { it.name.lowercase() })
        )
        val totalUncompressed = sortedEntries.filterNot { it.isDirectory }.sumOf { it.sizeBytes }

        ArchiveInspection(
            sourceUri = uri,
            displayName = displayName,
            format = format,
            archiveSizeBytes = archiveSize,
            totalUncompressedBytes = totalUncompressed,
            entries = sortedEntries,
            isLimitedInfoOnly = false
        )
    }

    suspend fun extractToCache(
        inspection: ArchiveInspection,
        selectedPaths: Set<String>? = null,
        onProgress: (OperationProgress) -> Unit
    ): List<File> = withContext(Dispatchers.IO) {
        val baseDir = ensureDir(File(context.cacheDir, "shared_extracted"))
        // Keep cache neat by removing sessions older than 1 hour
        baseDir.listFiles()?.forEach { child ->
            if (System.currentTimeMillis() - child.lastModified() > 3_600_000L) {
                child.deleteRecursively()
            }
        }
        val sessionDir = ensureDir(File(baseDir, "ext_${System.currentTimeMillis()}_${System.nanoTime()}"))
        val sessionCanonicalPrefix = sessionDir.canonicalPath + File.separator
        val extractedFiles = mutableListOf<File>()

        extractInternal(
            inspection = inspection,
            selectedPaths = selectedPaths,
            outputWriter = { cleanPath, isDir, copyBody ->
                val targetFile = File(sessionDir, cleanPath)
                val targetCanonical = targetFile.canonicalPath
                if (targetCanonical != sessionDir.canonicalPath && !targetCanonical.startsWith(sessionCanonicalPrefix)) {
                    return@extractInternal // Block zip-slip traversal
                }
                if (isDir) {
                    targetFile.mkdirs()
                } else {
                    targetFile.parentFile?.mkdirs()
                    BufferedOutputStream(FileOutputStream(targetFile), IO_BUFFER_SIZE).use { buffered ->
                        copyBody(buffered)
                    }
                    extractedFiles.add(targetFile)
                }
            },
            onProgress = onProgress
        )
        extractedFiles
    }

    suspend fun extractToTreeUri(
        inspection: ArchiveInspection,
        treeUri: Uri,
        selectedPaths: Set<String>? = null,
        onProgress: (OperationProgress) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw IllegalStateException("Pasta de destino inacessível.")
        val baseFolderName = inspection.displayName
            .replace(Regex("\\.(tar\\.gz|tar\\.bz2|tar\\.xz|tgz|tbz2|txz|zip|7z|rar|tar|gz|bz2|xz|lzma|lz4|ar|cpio|iso)$", RegexOption.IGNORE_CASE), "")
            .ifBlank { "Extraido" }
        val targetRoot = rootDoc.findFile(baseFolderName)?.takeIf { it.isDirectory }
            ?: rootDoc.createDirectory(baseFolderName)
            ?: rootDoc

        val dirCache = mutableMapOf<String, DocumentFile>("" to targetRoot)
        var count = 0

        fun getOrCreateDir(relDir: String): DocumentFile {
            if (relDir.isEmpty()) return targetRoot
            dirCache[relDir]?.let { return it }
            val parent = getOrCreateDir(FormatUtils.parentDirOf(relDir))
            val name = FormatUtils.baseNameOf(relDir)
            val created = parent.findFile(name)?.takeIf { it.isDirectory }
                ?: parent.createDirectory(name)
                ?: throw IllegalStateException("Não foi possível criar a pasta '$name'.")
            dirCache[relDir] = created
            return created
        }

        extractInternal(
            inspection = inspection,
            selectedPaths = selectedPaths,
            outputWriter = { cleanPath, isDir, copyBody ->
                if (isDir) {
                    getOrCreateDir(cleanPath)
                } else {
                    val parentDoc = getOrCreateDir(FormatUtils.parentDirOf(cleanPath))
                    val fileName = FormatUtils.baseNameOf(cleanPath)
                    val mime = FormatUtils.guessMimeType(fileName)
                    parentDoc.findFile(fileName)?.delete()
                    val doc = parentDoc.createFile(mime, fileName)
                        ?: throw IllegalStateException("Não foi possível criar o arquivo '$fileName'.")
                    val rawOut = context.contentResolver.openOutputStream(doc.uri)
                        ?: throw IllegalStateException("Erro ao gravar '$fileName'.")
                    BufferedOutputStream(rawOut, IO_BUFFER_SIZE).use { buffered ->
                        copyBody(buffered)
                    }
                    count++
                }
            },
            onProgress = onProgress
        )
        count
    }

    suspend fun createArchiveToUri(
        items: List<SelectedSourceItem>,
        outputUri: Uri,
        format: ArchiveFormat,
        level: CompressionLevel,
        onProgress: (OperationProgress) -> Unit
    ): Long = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(outputUri, "wt")
            ?: throw IllegalStateException("Não foi possível criar o arquivo de destino.")
        out.use { rawOut ->
            writeArchiveInternal(items, rawOut, format, level, onProgress)
        }
        FormatUtils.querySizeBytes(context, outputUri).coerceAtLeast(0L)
    }

    suspend fun createArchiveInCache(
        items: List<SelectedSourceItem>,
        archiveName: String,
        format: ArchiveFormat,
        level: CompressionLevel,
        onProgress: (OperationProgress) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val outDir = ensureDir(File(context.cacheDir, "shared_archives"))
        outDir.listFiles()?.forEach { child ->
            if (System.currentTimeMillis() - child.lastModified() > 3_600_000L) {
                child.delete()
            }
        }
        val cleanBase = archiveName.trim().ifBlank { "pacote" }
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val ext = format.primaryExtension
        val fileName = if (cleanBase.lowercase().endsWith(".$ext")) cleanBase else "$cleanBase.$ext"
        val outFile = File(outDir, fileName)
        BufferedOutputStream(FileOutputStream(outFile), IO_BUFFER_SIZE).use { bos ->
            writeArchiveInternal(items, bos, format, level, onProgress)
        }
        outFile
    }

    suspend fun collectFolderItems(treeUri: Uri): List<SelectedSourceItem> = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
        val results = mutableListOf<SelectedSourceItem>()
        val rootName = root.name?.ifBlank { "pasta" } ?: "pasta"

        fun walk(doc: DocumentFile, prefix: String) {
            for (child in doc.listFiles()) {
                val childName = child.name ?: continue
                val rel = if (prefix.isEmpty()) childName else "$prefix/$childName"
                if (child.isDirectory) {
                    walk(child, rel)
                } else {
                    results.add(
                        SelectedSourceItem(
                            uri = child.uri,
                            relativeName = FormatUtils.sanitizeEntryPath(rel),
                            sizeBytes = child.length().coerceAtLeast(0L),
                            mimeType = child.type
                        )
                    )
                }
            }
        }
        walk(root, rootName)
        results
    }

    private suspend fun writeArchiveInternal(
        items: List<SelectedSourceItem>,
        outputStream: OutputStream,
        format: ArchiveFormat,
        level: CompressionLevel,
        onProgress: (OperationProgress) -> Unit
    ) {
        if (items.isEmpty()) throw IllegalArgumentException("Selecione ao menos um arquivo.")
        val totalItems = items.size
        val totalBytes = items.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        var processedItems = 0
        var processedBytes = 0L

        var lastProgressEmit = 0L
        fun emitProgress(progress: OperationProgress, force: Boolean = false) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (force || now - lastProgressEmit >= 65L) {
                lastProgressEmit = now
                onProgress(progress)
            }
        }

        when (format) {
            ArchiveFormat.ZIP -> {
                ZipOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE)).use { zos ->
                    zos.setLevel(level.zipLevel)
                    for (item in items) {
                        currentCoroutineContext().ensureActive()
                        emitProgress(OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes))
                        zos.putNextEntry(ZipEntry(item.relativeName))
                        openInput(item.uri).use { input ->
                            processedBytes += copyWithCancel(input, zos)
                        }
                        zos.closeEntry()
                        processedItems++
                        emitProgress(
                            OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes),
                            force = processedItems == totalItems
                        )
                    }
                }
            }
            ArchiveFormat.SEVEN_Z -> {
                val tempOut = File(ensureDir(File(context.cacheDir, "inspect_temp")), "build_${System.nanoTime()}.7z")
                try {
                    SevenZOutputFile(tempOut).use { szOut ->
                        szOut.setContentCompression(SevenZMethod.LZMA2)
                        for (item in items) {
                            currentCoroutineContext().ensureActive()
                            emitProgress(OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes))
                            val tempItem = copyUriToTempFile(item.uri, "tmp")
                            try {
                                val entry = szOut.createArchiveEntry(tempItem, item.relativeName)
                                szOut.putArchiveEntry(entry)
                                FileInputStream(tempItem).use { fis ->
                                    val buf = ByteArray(IO_BUFFER_SIZE)
                                    while (true) {
                                        currentCoroutineContext().ensureActive()
                                        val r = fis.read(buf)
                                        if (r <= 0) break
                                        szOut.write(buf, 0, r)
                                        processedBytes += r
                                    }
                                }
                                szOut.closeArchiveEntry()
                            } finally {
                                tempItem.delete()
                            }
                            processedItems++
                            emitProgress(
                                OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes),
                                force = processedItems == totalItems
                            )
                        }
                    }
                    FileInputStream(tempOut).use { fis -> copyWithCancel(fis, outputStream) }
                    outputStream.flush()
                } finally {
                    tempOut.delete()
                }
            }
            ArchiveFormat.TAR, ArchiveFormat.TAR_GZ, ArchiveFormat.TAR_BZ2, ArchiveFormat.TAR_XZ -> {
                val wrappedOut: OutputStream = when (format) {
                    ArchiveFormat.TAR_GZ -> GzipCompressorOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE))
                    ArchiveFormat.TAR_BZ2 -> BZip2CompressorOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE))
                    ArchiveFormat.TAR_XZ -> XZCompressorOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE))
                    else -> BufferedOutputStream(outputStream, IO_BUFFER_SIZE)
                }
                wrappedOut.use { compOut ->
                    TarArchiveOutputStream(compOut).use { tos ->
                        tos.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
                        tos.setBigNumberMode(TarArchiveOutputStream.BIGNUMBER_POSIX)
                        for (item in items) {
                            currentCoroutineContext().ensureActive()
                            emitProgress(OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes))
                            val directFile = if (item.uri.scheme == "file") item.uri.path?.let { File(it) }?.takeIf(File::exists) else null
                            if (directFile != null) {
                                val entry = TarArchiveEntry(item.relativeName).apply { size = directFile.length() }
                                tos.putArchiveEntry(entry)
                                FileInputStream(directFile).use { fis -> processedBytes += copyWithCancel(fis, tos) }
                                tos.closeArchiveEntry()
                            } else {
                                val tmp = copyUriToTempFile(item.uri, "taritem")
                                try {
                                    val entry = TarArchiveEntry(item.relativeName).apply { size = tmp.length() }
                                    tos.putArchiveEntry(entry)
                                    FileInputStream(tmp).use { fis -> processedBytes += copyWithCancel(fis, tos) }
                                    tos.closeArchiveEntry()
                                } finally {
                                    tmp.delete()
                                }
                            }
                            processedItems++
                            emitProgress(
                                OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes),
                                force = processedItems == totalItems
                            )
                        }
                    }
                }
            }
            ArchiveFormat.CPIO -> {
                CpioArchiveOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE)).use { cos ->
                    for (item in items) {
                        currentCoroutineContext().ensureActive()
                        emitProgress(OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes))
                        val tempItem = copyUriToTempFile(item.uri, "cpio")
                        try {
                            val entry = CpioArchiveEntry(tempItem, item.relativeName)
                            cos.putArchiveEntry(entry)
                            FileInputStream(tempItem).use { fis -> processedBytes += copyWithCancel(fis, cos) }
                            cos.closeArchiveEntry()
                        } finally {
                            tempItem.delete()
                        }
                        processedItems++
                        emitProgress(
                            OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes),
                            force = processedItems == totalItems
                        )
                    }
                }
            }
            ArchiveFormat.AR -> {
                ArArchiveOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE)).use { aos ->
                    aos.setLongFileMode(ArArchiveOutputStream.LONGFILE_BSD)
                    for (item in items) {
                        currentCoroutineContext().ensureActive()
                        emitProgress(OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes))
                        val tempItem = copyUriToTempFile(item.uri, "ar")
                        try {
                            val entryName = FormatUtils.baseNameOf(item.relativeName)
                            val entry = ArArchiveEntry(tempItem, entryName)
                            aos.putArchiveEntry(entry)
                            FileInputStream(tempItem).use { fis -> processedBytes += copyWithCancel(fis, aos) }
                            aos.closeArchiveEntry()
                        } finally {
                            tempItem.delete()
                        }
                        processedItems++
                        emitProgress(
                            OperationProgress(false, item.relativeName, processedItems, totalItems, processedBytes, totalBytes),
                            force = processedItems == totalItems
                        )
                    }
                }
            }
            ArchiveFormat.GZ, ArchiveFormat.BZ2, ArchiveFormat.XZ, ArchiveFormat.LZMA, ArchiveFormat.LZ4 -> {
                val item = items.first()
                emitProgress(OperationProgress(false, item.relativeName, 0, 1, 0, item.sizeBytes), force = true)
                val compOut: OutputStream = when (format) {
                    ArchiveFormat.GZ -> GzipCompressorOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE))
                    ArchiveFormat.BZ2 -> BZip2CompressorOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE))
                    ArchiveFormat.XZ -> XZCompressorOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE))
                    ArchiveFormat.LZMA -> LZMACompressorOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE))
                    ArchiveFormat.LZ4 -> FramedLZ4CompressorOutputStream(BufferedOutputStream(outputStream, IO_BUFFER_SIZE))
                }
                compOut.use { out ->
                    openInput(item.uri).use { input ->
                        processedBytes = copyWithCancel(input, out)
                    }
                }
                emitProgress(OperationProgress(false, item.relativeName, 1, 1, processedBytes, totalBytes), force = true)
            }
            else -> throw IllegalArgumentException("Criação ainda não disponível para ${format.label}.")
        }
    }

    private suspend fun extractInternal(
        inspection: ArchiveInspection,
        selectedPaths: Set<String>?,
        outputWriter: (cleanPath: String, isDir: Boolean, copyBody: (OutputStream) -> Unit) -> Unit,
        onProgress: (OperationProgress) -> Unit
    ) {
        val targetTotal = if (selectedPaths.isNullOrEmpty()) inspection.fileCount.coerceAtLeast(1) else selectedPaths.size
        val totalBytes = inspection.totalUncompressedBytes
        var processedItems = 0
        var processedBytes = 0L

        fun shouldExtract(cleanPath: String): Boolean {
            if (selectedPaths.isNullOrEmpty()) return true
            return selectedPaths.contains(cleanPath) ||
                selectedPaths.any { sel -> cleanPath.startsWith("$sel/") }
        }

        var lastProgressEmit = 0L
        fun emitProgress(progress: OperationProgress, force: Boolean = false) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (force || now - lastProgressEmit >= 65L) {
                lastProgressEmit = now
                onProgress(progress)
            }
        }

        suspend fun extractFromStream(ais: ArchiveInputStream) {
            val buf = ByteArray(IO_BUFFER_SIZE)
            while (true) {
                currentCoroutineContext().ensureActive()
                val e = ais.nextEntry ?: break
                val clean = FormatUtils.sanitizeEntryPath(e.name ?: "")
                if (clean.isEmpty() || !shouldExtract(clean)) continue
                emitProgress(OperationProgress(true, clean, processedItems, targetTotal, processedBytes, totalBytes))
                val ctx = currentCoroutineContext()
                outputWriter(clean, e.isDirectory) { out ->
                    while (true) {
                        ctx.ensureActive()
                        val r = ais.read(buf)
                        if (r <= 0) break
                        out.write(buf, 0, r)
                        processedBytes += r
                    }
                }
                if (!e.isDirectory) {
                    processedItems++
                    emitProgress(
                        OperationProgress(true, clean, processedItems, targetTotal, processedBytes, totalBytes),
                        force = processedItems == targetTotal
                    )
                }
            }
        }

        when (inspection.format) {
            ArchiveFormat.ZIP -> {
                openInput(inspection.sourceUri).use { raw ->
                    ZipArchiveInputStream(BufferedInputStream(raw, IO_BUFFER_SIZE)).use { extractFromStream(it) }
                }
            }
            ArchiveFormat.TAR -> {
                openInput(inspection.sourceUri).use { raw ->
                    TarArchiveInputStream(BufferedInputStream(raw, IO_BUFFER_SIZE)).use { extractFromStream(it) }
                }
            }
            ArchiveFormat.TAR_GZ -> {
                openInput(inspection.sourceUri).use { raw ->
                    GzipCompressorInputStream(BufferedInputStream(raw, IO_BUFFER_SIZE)).use { gz ->
                        TarArchiveInputStream(gz).use { extractFromStream(it) }
                    }
                }
            }
            ArchiveFormat.TAR_BZ2 -> {
                openInput(inspection.sourceUri).use { raw ->
                    BZip2CompressorInputStream(BufferedInputStream(raw, IO_BUFFER_SIZE)).use { bz ->
                        TarArchiveInputStream(bz).use { extractFromStream(it) }
                    }
                }
            }
            ArchiveFormat.TAR_XZ -> {
                openInput(inspection.sourceUri).use { raw ->
                    XZCompressorInputStream(BufferedInputStream(raw, IO_BUFFER_SIZE)).use { xz ->
                        TarArchiveInputStream(xz).use { extractFromStream(it) }
                    }
                }
            }
            ArchiveFormat.AR -> {
                openInput(inspection.sourceUri).use { raw ->
                    ArArchiveInputStream(BufferedInputStream(raw, IO_BUFFER_SIZE)).use { extractFromStream(it) }
                }
            }
            ArchiveFormat.CPIO -> {
                openInput(inspection.sourceUri).use { raw ->
                    CpioArchiveInputStream(BufferedInputStream(raw, IO_BUFFER_SIZE)).use { extractFromStream(it) }
                }
            }
            ArchiveFormat.SEVEN_Z -> {
                val temp = copyUriToTempFile(inspection.sourceUri, "7z")
                try {
                    SevenZFile(temp).use { sz ->
                        val buf = ByteArray(IO_BUFFER_SIZE)
                        while (true) {
                            val ctx = currentCoroutineContext()
                            ctx.ensureActive()
                            val e = sz.nextEntry ?: break
                            val clean = FormatUtils.sanitizeEntryPath(e.name ?: "")
                            if (clean.isEmpty() || !shouldExtract(clean)) continue
                            emitProgress(OperationProgress(true, clean, processedItems, targetTotal, processedBytes, totalBytes))
                            outputWriter(clean, e.isDirectory) { out ->
                                while (true) {
                                    ctx.ensureActive()
                                    val r = sz.read(buf)
                                    if (r <= 0) break
                                    out.write(buf, 0, r)
                                    processedBytes += r
                                }
                            }
                            if (!e.isDirectory) {
                                processedItems++
                                emitProgress(
                                    OperationProgress(true, clean, processedItems, targetTotal, processedBytes, totalBytes),
                                    force = processedItems == targetTotal
                                )
                            }
                        }
                    }
                } finally {
                    temp.delete()
                }
            }
            ArchiveFormat.RAR -> {
                val temp = copyUriToTempFile(inspection.sourceUri, "rar")
                try {
                    RarArchive(temp).use { rar ->
                        if (rar.isEncrypted) {
                            throw IllegalArgumentException("Este arquivo RAR está protegido por senha.")
                        }
                        for (header in rar.fileHeaders) {
                            currentCoroutineContext().ensureActive()
                            if (header.isEncrypted) {
                                throw IllegalArgumentException("Este arquivo RAR contém itens protegidos por senha.")
                            }
                            val clean = FormatUtils.sanitizeEntryPath(header.fileName ?: "")
                            if (clean.isEmpty() || !shouldExtract(clean)) continue
                            emitProgress(OperationProgress(true, clean, processedItems, targetTotal, processedBytes, totalBytes))
                            outputWriter(clean, header.isDirectory) { out ->
                                rar.extractFile(header, out)
                                processedBytes += header.fullUnpackSize.coerceAtLeast(0L)
                            }
                            if (!header.isDirectory) {
                                processedItems++
                                emitProgress(
                                    OperationProgress(true, clean, processedItems, targetTotal, processedBytes, totalBytes),
                                    force = processedItems == targetTotal
                                )
                            }
                        }
                    }
                } catch (e: com.github.junrar.exception.UnsupportedRarV5Exception) {
                    throw IllegalArgumentException("Formato RAR5 não suportado. Apenas RAR v2/v3/v4.")
                } finally {
                    temp.delete()
                }
            }
            ArchiveFormat.ISO -> {
                val temp = copyUriToTempFile(inspection.sourceUri, "iso")
                try {
                    val records = IsoReader.readRecords(temp)
                    for (record in records) {
                        currentCoroutineContext().ensureActive()
                        val clean = record.entry.fullPath
                        if (!shouldExtract(clean)) continue
                        emitProgress(OperationProgress(true, clean, processedItems, targetTotal, processedBytes, totalBytes))
                        outputWriter(clean, record.entry.isDirectory) { out ->
                            IsoReader.copyRecordToStream(temp, record, out) { bytes ->
                                processedBytes += bytes
                            }
                        }
                        if (!record.entry.isDirectory) {
                            processedItems++
                            emitProgress(
                                OperationProgress(true, clean, processedItems, targetTotal, processedBytes, totalBytes),
                                force = processedItems == targetTotal
                            )
                        }
                    }
                } finally {
                    temp.delete()
                }
            }
            ArchiveFormat.GZ, ArchiveFormat.BZ2, ArchiveFormat.XZ, ArchiveFormat.LZMA, ArchiveFormat.LZ4 -> {
                val innerName = deriveSingleDecompressedName(inspection.displayName, inspection.format)
                emitProgress(OperationProgress(true, innerName, 0, 1, 0, totalBytes), force = true)
                val ctx = currentCoroutineContext()
                openInput(inspection.sourceUri).use { raw ->
                    openSingleDecompressor(BufferedInputStream(raw, IO_BUFFER_SIZE), inspection.format).use { decomp ->
                        outputWriter(innerName, false) { out ->
                            val buf = ByteArray(IO_BUFFER_SIZE)
                            while (true) {
                                ctx.ensureActive()
                                val r = decomp.read(buf)
                                if (r <= 0) break
                                out.write(buf, 0, r)
                                processedBytes += r
                            }
                        }
                    }
                }
                emitProgress(OperationProgress(true, innerName, 1, 1, processedBytes, totalBytes), force = true)
            }
            else -> throw IllegalArgumentException("Extração ainda não disponível para ${inspection.format.label}.")
        }
    }

    private suspend fun collectEntriesFromStream(ais: ArchiveInputStream, out: MutableList<ArchiveEntry>) {
        while (true) {
            currentCoroutineContext().ensureActive()
            val e: CcArchiveEntry = ais.nextEntry ?: break
            val clean = FormatUtils.sanitizeEntryPath(e.name ?: "")
            if (clean.isEmpty()) continue
            val compressedSize = if (e is ZipArchiveEntry) e.compressedSize.coerceAtLeast(0L) else 0L
            out.add(
                ArchiveEntry(
                    fullPath = clean,
                    name = FormatUtils.baseNameOf(clean),
                    parentPath = FormatUtils.parentDirOf(clean),
                    isDirectory = e.isDirectory,
                    sizeBytes = if (e.isDirectory) 0L else e.size.coerceAtLeast(0L),
                    compressedSizeBytes = compressedSize,
                    lastModifiedMillis = runCatching { e.lastModifiedDate?.time ?: 0L }.getOrDefault(0L)
                )
            )
        }
    }

    private fun synthesizeMissingDirectories(entries: List<ArchiveEntry>): List<ArchiveEntry> {
        val knownDirs = entries.filter { it.isDirectory }.map { it.fullPath }.toMutableSet()
        val result = entries.toMutableList()
        for (entry in entries) {
            var parent = entry.parentPath
            while (parent.isNotEmpty() && knownDirs.add(parent)) {
                result.add(
                    ArchiveEntry(
                        fullPath = parent,
                        name = FormatUtils.baseNameOf(parent),
                        parentPath = FormatUtils.parentDirOf(parent),
                        isDirectory = true,
                        sizeBytes = 0L,
                        compressedSizeBytes = 0L,
                        lastModifiedMillis = 0L
                    )
                )
                parent = FormatUtils.parentDirOf(parent)
            }
        }
        return result
    }

    private fun openSingleDecompressor(input: InputStream, format: ArchiveFormat): InputStream {
        return when (format) {
            ArchiveFormat.GZ -> GzipCompressorInputStream(input)
            ArchiveFormat.BZ2 -> BZip2CompressorInputStream(input)
            ArchiveFormat.XZ -> XZCompressorInputStream(input)
            ArchiveFormat.LZMA -> LZMACompressorInputStream(input)
            ArchiveFormat.LZ4 -> FramedLZ4CompressorInputStream(input)
            else -> input
        }
    }

    private fun deriveSingleDecompressedName(archiveName: String, format: ArchiveFormat): String {
        val lower = archiveName.lowercase()
        val matchedExt = format.extensions.firstOrNull { lower.endsWith(".$it") }
        return if (matchedExt != null) {
            archiveName.dropLast(matchedExt.length + 1).ifBlank { "arquivo_extraido" }
        } else {
            "${archiveName}_extraido"
        }
    }

    private fun openInput(uri: Uri): InputStream {
        return context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Não foi possível abrir o arquivo selecionado.")
    }

    private suspend fun copyWithCancel(input: InputStream, output: OutputStream): Long {
        val buffer = ByteArray(IO_BUFFER_SIZE)
        var total = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read <= 0) break
            output.write(buffer, 0, read)
            total += read
        }
        return total
    }

    companion object {
        private const val IO_BUFFER_SIZE = 128 * 1024
    }
}
