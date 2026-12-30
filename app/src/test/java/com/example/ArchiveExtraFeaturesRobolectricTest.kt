package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.archive.ArchiveEngine
import com.example.data.model.ArchiveFormat
import com.example.data.model.CompressionLevel
import com.example.data.model.SelectedSourceItem
import com.example.data.model.SplitSizeOption
import com.example.ui.viewmodel.CreateUiState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArchiveExtraFeaturesRobolectricTest {

    @Test
    fun verifyIntegrityPassesValidZipAndFailsCorruptedZip() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = ArchiveEngine(context)
        val tempDir = File(context.cacheDir, "extra_verify_${System.nanoTime()}").apply { mkdirs() }
        try {
            val payload = ByteArray(12_000) { (it * 17 + 3).toByte() }
            val src = File(tempDir, "relatorio.bin").apply { writeBytes(payload) }
            val items = listOf(SelectedSourceItem(Uri.fromFile(src), "relatorio.bin", src.length(), "application/octet-stream"))

            val zip = engine.createArchiveInCache(
                items = items,
                archiveName = "ok_test",
                format = ArchiveFormat.ZIP,
                level = CompressionLevel.NORMAL,
                onProgress = {}
            )
            val inspection = engine.inspectArchive(Uri.fromFile(zip))
            val reportOk = engine.verifyIntegrity(inspection, onProgress = {})
            assertTrue("Expected valid ZIP to pass integrity check", reportOk.ok)
            assertEquals(1, reportOk.checkedItems)
            assertEquals(payload.size.toLong(), reportOk.checkedBytes)

            // Corrupt bytes in the middle of the compressed stream
            val rawBytes = zip.readBytes()
            val mid = (rawBytes.size / 3).coerceAtLeast(32)
            for (i in mid until (mid + 24).coerceAtMost(rawBytes.size)) {
                rawBytes[i] = (rawBytes[i].toInt() xor 0xFF).toByte()
            }
            val corruptZip = File(tempDir, "corrupt.zip").apply { writeBytes(rawBytes) }
            val corruptInspection = inspection.copy(sourceUri = Uri.fromFile(corruptZip), displayName = "corrupt.zip")
            val reportBad = engine.verifyIntegrity(corruptInspection, onProgress = {})
            assertFalse("Expected corrupted ZIP to fail integrity check", reportBad.ok)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun createSplitZipProducesMultipleParts() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = ArchiveEngine(context)
        val tempDir = File(context.cacheDir, "extra_split_${System.nanoTime()}").apply { mkdirs() }
        try {
            // Incompressible random bytes so the archive exceeds 64 KB and produces at least 2 split parts
            val randomBytes = Random(42).nextBytes(150_000)
            val src = File(tempDir, "video_mock.bin").apply { writeBytes(randomBytes) }
            val items = listOf(SelectedSourceItem(Uri.fromFile(src), "midia/video_mock.bin", src.length(), "application/octet-stream"))

            val parts = engine.createSplitZipInCache(
                items = items,
                archiveName = "dividido",
                level = CompressionLevel.FAST,
                splitLengthBytes = 65_536L,
                onProgress = {}
            )
            assertTrue("Expected at least 2 split parts, got ${parts.size}: ${parts.map { it.name }}", parts.size >= 2)
            assertTrue("Expected a .zip part", parts.any { it.name.endsWith(".zip", ignoreCase = true) })
            assertTrue("Expected a .z01 part", parts.any { it.name.endsWith(".z01", ignoreCase = true) })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun convertZipToTarGzAndClearCache() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = ArchiveEngine(context)
        val tempDir = File(context.cacheDir, "extra_convert_${System.nanoTime()}").apply { mkdirs() }
        try {
            val content = "Conteúdo para conversão ZIP -> TAR.GZ!".toByteArray(Charsets.UTF_8)
            val src = File(tempDir, "nota.txt").apply { writeBytes(content) }
            val items = listOf(SelectedSourceItem(Uri.fromFile(src), "docs/nota.txt", src.length(), "text/plain"))

            val zip = engine.createArchiveInCache(
                items = items,
                archiveName = "origem",
                format = ArchiveFormat.ZIP,
                level = CompressionLevel.NORMAL,
                onProgress = {}
            )
            val inspection = engine.inspectArchive(Uri.fromFile(zip))
            val converted = engine.convertArchiveToCache(
                inspection = inspection,
                targetFormat = ArchiveFormat.TAR_GZ,
                sourcePassword = null,
                targetPassword = null,
                onProgress = {}
            )
            assertTrue(converted.exists() && converted.name.endsWith(".tar.gz"))
            val convertedInspection = engine.inspectArchive(Uri.fromFile(converted))
            assertEquals(ArchiveFormat.TAR_GZ, convertedInspection.format)
            assertEquals(1, convertedInspection.fileCount)

            val sizeBefore = engine.getTempCacheSizeBytes()
            assertTrue("Expected temp cache size > 0", sizeBefore > 0L)
            val freed = engine.clearTempCache()
            assertTrue("Expected freed bytes > 0", freed > 0L)
            assertEquals(0L, engine.getTempCacheSizeBytes())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun splitFormatConflictBlocksNonZipBuild() {
        val state = CreateUiState(
            selectedItems = listOf(SelectedSourceItem(Uri.parse("file:///tmp/a.txt"), "a.txt", 10L, "text/plain")),
            selectedFormat = ArchiveFormat.SEVEN_Z,
            splitSizeOption = SplitSizeOption.MB_10
        )
        assertTrue(state.splitFormatConflict)
        assertFalse(state.canBuild)
    }
}
