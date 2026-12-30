package com.example

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.archive.ArchiveEngine
import com.example.data.model.ArchiveFormat
import com.example.data.model.CompressionLevel
import com.example.data.model.SelectedSourceItem
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.ui.viewmodel.InspectorEntryFilter
import com.example.ui.viewmodel.InspectorUiState
import com.example.util.FormatUtils
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArchiveEngineRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var app: Application
    private lateinit var engine: ArchiveEngine

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        engine = ArchiveEngine(app)
    }

    private fun createSampleItem(relativeName: String, content: ByteArray): SelectedSourceItem {
        val file = File(tempFolder.root, relativeName.replace('/', '_'))
        file.parentFile?.mkdirs()
        file.writeBytes(content)
        return SelectedSourceItem(
            uri = Uri.fromFile(file),
            relativeName = relativeName,
            sizeBytes = content.size.toLong(),
            mimeType = FormatUtils.guessMimeType(relativeName)
        )
    }

    private fun createSampleItemWithReportedSize(
        relativeName: String,
        content: ByteArray,
        reportedSize: Long
    ): SelectedSourceItem {
        val file = File(tempFolder.root, "mismatch_${System.nanoTime()}_${relativeName.replace('/', '_')}")
        file.writeBytes(content)
        return SelectedSourceItem(
            uri = Uri.fromFile(file),
            relativeName = relativeName,
            sizeBytes = reportedSize,
            mimeType = FormatUtils.guessMimeType(relativeName)
        )
    }

    @Test
    fun roundTrip_allMultiFileFormats_preserveExactBytes() = runTest {
        val multiFormats = listOf(
            ArchiveFormat.ZIP,
            ArchiveFormat.SEVEN_Z,
            ArchiveFormat.TAR,
            ArchiveFormat.TAR_GZ,
            ArchiveFormat.TAR_BZ2,
            ArchiveFormat.TAR_XZ,
            ArchiveFormat.CPIO,
            ArchiveFormat.AR
        )

        val item1Bytes = ("Olá mundo! Texto de teste para compactação. ".repeat(120)).toByteArray(Charsets.UTF_8)
        val item2Bytes = ByteArray(4096) { i -> ((i * 31 + 7) and 0xFF).toByte() }
        val item3Bytes = ByteArray(0) // empty file edge case

        val items = listOf(
            createSampleItem("docs/relatorio.txt", item1Bytes),
            createSampleItem("dados/binario.dat", item2Bytes),
            createSampleItem("vazio.txt", item3Bytes)
        )

        for (format in multiFormats) {
            val archiveFile = engine.createArchiveInCache(
                items = items,
                archiveName = "teste_${format.id}",
                format = format,
                level = CompressionLevel.NORMAL,
                onProgress = {}
            )
            assertTrue("Archive should exist for ${format.label}", archiveFile.exists() && archiveFile.length() > 0)

            val inspection = engine.inspectArchive(Uri.fromFile(archiveFile))
            assertEquals("Format mismatch for ${format.label}", format, inspection.format)
            assertFalse("Should not be info-only for ${format.label}", inspection.isLimitedInfoOnly)
            assertEquals("File count mismatch for ${format.label}", 3, inspection.fileCount)

            val extracted = engine.extractToCache(inspection = inspection, selectedPaths = null, onProgress = {})
            assertEquals("Extracted count mismatch for ${format.label}", 3, extracted.size)

            val byName = extracted.associateBy { it.name }
            assertArrayEquals("Text mismatch for ${format.label}", item1Bytes, byName["relatorio.txt"]!!.readBytes())
            assertArrayEquals("Binary mismatch for ${format.label}", item2Bytes, byName["binario.dat"]!!.readBytes())
            assertArrayEquals("Empty file mismatch for ${format.label}", item3Bytes, byName["vazio.txt"]!!.readBytes())
        }
    }

    @Test
    fun roundTrip_allSingleFileFormats_preserveExactBytes() = runTest {
        val singleFormats = listOf(
            ArchiveFormat.GZ,
            ArchiveFormat.BZ2,
            ArchiveFormat.XZ,
            ArchiveFormat.LZ4
        )
        val payload = ("Compactação individual em Kotlin e Android! ".repeat(200)).toByteArray(Charsets.UTF_8)
        val item = createSampleItem("notas.txt", payload)

        for (format in singleFormats) {
            val archiveFile = engine.createArchiveInCache(
                items = listOf(item),
                archiveName = "notas.txt",
                format = format,
                level = CompressionLevel.NORMAL,
                onProgress = {}
            )
            assertTrue("Single archive should exist for ${format.label}", archiveFile.exists() && archiveFile.length() > 0)

            val inspection = engine.inspectArchive(Uri.fromFile(archiveFile))
            assertEquals("Format mismatch for ${format.label}", format, inspection.format)
            assertEquals("Single archive fileCount for ${format.label}", 1, inspection.fileCount)
            assertEquals("Measured size mismatch for ${format.label}", payload.size.toLong(), inspection.totalUncompressedBytes)
            assertEquals("Inner filename mismatch for ${format.label}", "notas.txt", inspection.entries.first().name)

            val extracted = engine.extractToCache(inspection = inspection, selectedPaths = null, onProgress = {})
            assertEquals("Single extracted count for ${format.label}", 1, extracted.size)
            assertEquals("notas.txt", extracted.first().name)
            assertArrayEquals("Payload mismatch for ${format.label}", payload, extracted.first().readBytes())
        }
    }

    @Test
    fun zip_compressionLevels_allProduceValidArchives() = runTest {
        val payload = "A".repeat(10_000).toByteArray(Charsets.UTF_8)
        val item = createSampleItem("repetido.txt", payload)

        val sizes = CompressionLevel.entries.associateWith { level ->
            val file = engine.createArchiveInCache(listOf(item), "lvl_${level.name}", ArchiveFormat.ZIP, level) {}
            val inspection = engine.inspectArchive(Uri.fromFile(file))
            assertEquals(1, inspection.fileCount)
            val extracted = engine.extractToCache(inspection, null) {}
            assertArrayEquals(payload, extracted.single().readBytes())
            file.length()
        }
        assertTrue("MAX compression should be <= FAST compression", sizes[CompressionLevel.MAX]!! <= sizes[CompressionLevel.FAST]!!)
    }

    @Test
    fun selectiveExtraction_fileAndFolder_extractOnlyRequestedEntries() = runTest {
        val items = listOf(
            createSampleItem("pastaA/a1.txt", "conteudo A1".toByteArray()),
            createSampleItem("pastaA/sub/a2.txt", "conteudo A2".toByteArray()),
            createSampleItem("pastaB/b1.txt", "conteudo B1".toByteArray()),
            createSampleItem("raiz.txt", "conteudo raiz".toByteArray())
        )
        val zipFile = engine.createArchiveInCache(items, "seletivo", ArchiveFormat.ZIP, CompressionLevel.NORMAL) {}
        val inspection = engine.inspectArchive(Uri.fromFile(zipFile))

        val onlyOne = engine.extractToCache(inspection, setOf("raiz.txt")) {}
        assertEquals(1, onlyOne.size)
        assertEquals("raiz.txt", onlyOne.single().name)

        val folderA = engine.extractToCache(inspection, setOf("pastaA")) {}
        assertEquals(2, folderA.size)
        assertTrue(folderA.any { it.name == "a1.txt" })
        assertTrue(folderA.any { it.name == "a2.txt" })
    }

    @Test
    fun createArchiveToUri_fileUri_returnsActualByteSize() = runTest {
        val item = createSampleItem("arq.txt", "teste de escrita direta".toByteArray())
        val destFile = File(tempFolder.root, "saida.zip")
        val reportedSize = engine.createArchiveToUri(
            items = listOf(item),
            outputUri = Uri.fromFile(destFile),
            format = ArchiveFormat.ZIP,
            level = CompressionLevel.NORMAL,
            onProgress = {}
        )
        assertTrue("Output file should be non-empty", destFile.length() > 0L)
        assertEquals("Returned size should match real file length", destFile.length(), reportedSize)
    }

    @Test
    fun createZipAndTar_withInaccurateReportedSize_doNotCrash() = runTest {
        val payload = "Conteúdo real diferente do tamanho reportado pelo provider.".toByteArray(Charsets.UTF_8)
        val wrongSizeItem = createSampleItemWithReportedSize("errado.txt", payload, reportedSize = payload.size + 50L)

        val zipFile = engine.createArchiveInCache(listOf(wrongSizeItem), "zip_wrong_size", ArchiveFormat.ZIP, CompressionLevel.NORMAL) {}
        val zipInspect = engine.inspectArchive(Uri.fromFile(zipFile))
        val zipExtracted = engine.extractToCache(zipInspect, null) {}
        assertArrayEquals(payload, zipExtracted.single().readBytes())

        val tarFile = engine.createArchiveInCache(listOf(wrongSizeItem), "tar_wrong_size", ArchiveFormat.TAR, CompressionLevel.NORMAL) {}
        val tarInspect = engine.inspectArchive(Uri.fromFile(tarFile))
        val tarExtracted = engine.extractToCache(tarInspect, null) {}
        assertArrayEquals(payload, tarExtracted.single().readBytes())
    }

    @Test
    fun inspectZip_withDataDescriptors_reportsTrueUncompressedSize() = runTest {
        val payload = "Texto compactado com data descriptor via ZipOutputStream!".toByteArray(Charsets.UTF_8)
        val zipFile = File(tempFolder.root, "desc.zip")
        ZipOutputStream(zipFile.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("mensagem.txt"))
            zos.write(payload)
            zos.closeEntry()
        }
        val inspection = engine.inspectArchive(Uri.fromFile(zipFile))
        assertEquals(ArchiveFormat.ZIP, inspection.format)
        assertEquals(1, inspection.fileCount)
        assertEquals("Uncompressed size should match real payload", payload.size.toLong(), inspection.totalUncompressedBytes)
    }

    @Test
    fun magicByteDetection_worksWithoutFileExtension() = runTest {
        val payload = "Detectando formato por bytes mágicos!".toByteArray()
        val item = createSampleItem("hello.txt", payload)

        val formatsToTest = listOf(
            ArchiveFormat.ZIP,
            ArchiveFormat.SEVEN_Z,
            ArchiveFormat.TAR,
            ArchiveFormat.GZ,
            ArchiveFormat.BZ2,
            ArchiveFormat.XZ,
            ArchiveFormat.LZ4,
            ArchiveFormat.CPIO,
            ArchiveFormat.AR
        )
        for (fmt in formatsToTest) {
            val built = engine.createArchiveInCache(listOf(item), "semext_${fmt.id}", fmt, CompressionLevel.NORMAL) {}
            val noExt = File(tempFolder.root, "arquivo_sem_extensao_${fmt.id}")
            built.copyTo(noExt, overwrite = true)

            val inspection = engine.inspectArchive(Uri.fromFile(noExt))
            assertEquals("Magic detection failed for ${fmt.label}", fmt, inspection.format)
        }

        // ISO 9660 magic detection without .iso extension
        val isoFile = buildSyntheticIso(tempFolder.root, "README.TXT", "iso magic".toByteArray())
        val isoNoExt = File(tempFolder.root, "disco_sem_extensao")
        isoFile.copyTo(isoNoExt, overwrite = true)
        assertEquals(ArchiveFormat.ISO, engine.inspectArchive(Uri.fromFile(isoNoExt)).format)
    }

    @Test
    fun isoReader_inspectAndExtractSyntheticIso9660() = runTest {
        val isoContent = "Conteúdo dentro de uma imagem ISO 9660!".toByteArray(Charsets.ISO_8859_1)
        val isoFile = buildSyntheticIso(tempFolder.root, "HELLO.TXT", isoContent)

        val inspection = engine.inspectArchive(Uri.fromFile(isoFile))
        assertEquals(ArchiveFormat.ISO, inspection.format)
        assertEquals(1, inspection.fileCount)
        assertEquals("HELLO.TXT", inspection.entries.single().name)
        assertEquals(isoContent.size.toLong(), inspection.totalUncompressedBytes)

        val extracted = engine.extractToCache(inspection, null) {}
        assertEquals(1, extracted.size)
        assertArrayEquals(isoContent, extracted.single().readBytes())
    }

    @Test
    fun infoOnlyFormats_returnLimitedInspectionWithoutCrashing() = runTest {
        for (ext in listOf("cab", "lz", "lzo")) {
            val dummy = File(tempFolder.root, "pacote.$ext").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
            val inspection = engine.inspectArchive(Uri.fromFile(dummy))
            assertTrue("Expected info-only for .$ext", inspection.isLimitedInfoOnly)
            assertEquals(0, inspection.fileCount)
        }
    }

    @Test
    fun formatUtils_sanitizeAndQueryFileSize() {
        assertEquals("etc/passwd", FormatUtils.sanitizeEntryPath("../../etc/passwd"))
        assertEquals("a/b/c.txt", FormatUtils.sanitizeEntryPath("\\a\\./b/../c.txt".replace("../", "../")))
        assertEquals("a/b/c.txt", FormatUtils.sanitizeEntryPath("a\\b\\c.txt"))
        assertEquals("dir", FormatUtils.parentDirOf("dir/file.txt"))
        assertEquals("", FormatUtils.parentDirOf("file.txt"))
        assertEquals("file.txt", FormatUtils.baseNameOf("dir/file.txt"))

        val f = File(tempFolder.root, "size_check.bin").apply { writeBytes(ByteArray(1234)) }
        assertEquals(1234L, FormatUtils.querySizeBytes(app, Uri.fromFile(f)))
        assertEquals("application/zip", FormatUtils.guessMimeType("a.zip"))
        assertEquals("application/x-7z-compressed", FormatUtils.guessMimeType("a.7z"))
        assertEquals("application/vnd.rar", FormatUtils.guessMimeType("a.rar"))
        assertEquals("application/x-iso9660-image", FormatUtils.guessMimeType("a.iso"))
    }

    @Test
    fun viewModel_deduplicatesNames_andHandlesControlsAndFilters() = runTest {
        val vm = ArchiveViewModel(app)

        // Tabs & theme
        assertEquals(AppTab.HOME, vm.uiState.value.activeTab)
        vm.openCreateWithFormat(ArchiveFormat.SEVEN_Z)
        assertEquals(AppTab.CREATE, vm.uiState.value.activeTab)
        assertEquals(ArchiveFormat.SEVEN_Z, vm.uiState.value.createState.selectedFormat)

        vm.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, vm.uiState.value.themeMode)
        vm.cycleThemeMode()
        assertEquals(ThemeMode.LIGHT, vm.uiState.value.themeMode)

        // Duplicate filenames from different directories must NOT collide
        val dir1 = File(tempFolder.root, "d1").apply { mkdirs() }
        val dir2 = File(tempFolder.root, "d2").apply { mkdirs() }
        val f1 = File(dir1, "foto.jpg").apply { writeBytes("img1".toByteArray()) }
        val f2 = File(dir2, "foto.jpg").apply { writeBytes("img2".toByteArray()) }

        vm.addSourceUris(listOf(Uri.fromFile(f1), Uri.fromFile(f2)))
        val items = vm.uiState.value.createState.selectedItems
        assertEquals(2, items.size)
        assertEquals("Duplicate filenames must be unique", 2, items.map { it.relativeName }.distinct().size)

        // Verify creating ZIP with those deduplicated items actually succeeds
        val zipFile = engine.createArchiveInCache(items, "dup_test", ArchiveFormat.ZIP, CompressionLevel.NORMAL) {}
        assertEquals(2, engine.inspectArchive(Uri.fromFile(zipFile)).fileCount)

        // Single-file conflict check
        vm.selectCreateFormat(ArchiveFormat.GZ)
        assertTrue(vm.uiState.value.createState.singleFileConflict)
        assertFalse(vm.uiState.value.createState.canBuild)

        vm.removeSourceItem(Uri.fromFile(f2))
        assertFalse(vm.uiState.value.createState.singleFileConflict)
        assertTrue(vm.uiState.value.createState.canBuild)

        // Suggested filename
        vm.updateArchiveName("backup")
        assertEquals("backup.gz", vm.suggestedOutputFileName())

        // Inspector filter & view toggle (using closed check safety + open real zip)
        assertEquals(InspectorUiState.Closed, vm.uiState.value.inspectorState)
        vm.setInspectorFilter(InspectorEntryFilter.FOLDERS) // safe no-op when closed
        vm.clearSourceItems()
        assertFalse(vm.uiState.value.createState.canBuild)
    }

    @Test
    fun corruptArchive_throwsOnInspectOrExtract() = runTest {
        val corruptZip = File(tempFolder.root, "quebrado.zip").apply {
            writeBytes("isto não é um arquivo zip válido!".toByteArray())
        }
        val zipRes = runCatching { engine.inspectArchive(Uri.fromFile(corruptZip)) }
        assertTrue(
            "Corrupt ZIP should fail inspection or return 0 entries",
            zipRes.isFailure || zipRes.getOrThrow().fileCount == 0
        )

        val corrupt7z = File(tempFolder.root, "quebrado.7z").apply {
            writeBytes("lixo-7z-invalido".toByteArray())
        }
        val res7z = runCatching { engine.inspectArchive(Uri.fromFile(corrupt7z)) }
        assertTrue("Corrupt 7Z should fail inspection", res7z.isFailure)

        val corruptIso = File(tempFolder.root, "quebrado.iso").apply {
            writeBytes("lixo-iso-invalido".toByteArray())
        }
        val resIso = runCatching { engine.inspectArchive(Uri.fromFile(corruptIso)) }
        assertTrue("Corrupt ISO should fail inspection", resIso.isFailure)
        assertNotNull(resIso.exceptionOrNull()?.message)
    }

    private fun buildSyntheticIso(dir: File, fileName: String, content: ByteArray): File {
        val sectorSize = 2048
        val isoFile = File(dir, "synthetic.iso")
        val pvdSector = 16
        val terminatorSector = 17
        val rootDirSector = 18
        val fileSector = 19

        val totalSectors = 20
        val image = ByteArray(totalSectors * sectorSize)

        fun putU32LE(offset: Int, value: Int) {
            val bb = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()
            System.arraycopy(bb, 0, image, offset, 4)
        }

        // Primary Volume Descriptor at sector 16
        val pvd = pvdSector * sectorSize
        image[pvd] = 1
        "CD001".toByteArray(Charsets.US_ASCII).copyInto(image, pvd + 1)
        image[pvd + 6] = 1
        // Root directory record at pvd + 156
        val rr = pvd + 156
        image[rr] = 34
        putU32LE(rr + 2, rootDirSector)
        putU32LE(rr + 10, sectorSize)
        image[rr + 25] = 0x02 // directory flag
        image[rr + 32] = 1
        image[rr + 33] = 0

        // Volume Descriptor Set Terminator at sector 17
        val term = terminatorSector * sectorSize
        image[term] = 0xFF.toByte()
        "CD001".toByteArray(Charsets.US_ASCII).copyInto(image, term + 1)
        image[term + 6] = 1

        // Root directory entries at sector 18
        var pos = rootDirSector * sectorSize
        // "." entry
        image[pos] = 34
        putU32LE(pos + 2, rootDirSector)
        putU32LE(pos + 10, sectorSize)
        image[pos + 25] = 0x02
        image[pos + 32] = 1
        image[pos + 33] = 0
        pos += 34

        // ".." entry
        image[pos] = 34
        putU32LE(pos + 2, rootDirSector)
        putU32LE(pos + 10, sectorSize)
        image[pos + 25] = 0x02
        image[pos + 32] = 1
        image[pos + 33] = 1
        pos += 34

        // File entry ("HELLO.TXT;1")
        val idBytes = "$fileName;1".toByteArray(Charsets.ISO_8859_1)
        val recLen = 33 + idBytes.size + if ((33 + idBytes.size) % 2 == 1) 1 else 0
        image[pos] = recLen.toByte()
        putU32LE(pos + 2, fileSector)
        putU32LE(pos + 10, content.size)
        image[pos + 25] = 0x00 // file flag
        image[pos + 32] = idBytes.size.toByte()
        idBytes.copyInto(image, pos + 33)

        // File data at sector 19
        content.copyInto(image, fileSector * sectorSize)

        RandomAccessFile(isoFile, "rw").use { it.write(image) }
        return isoFile
    }
}
