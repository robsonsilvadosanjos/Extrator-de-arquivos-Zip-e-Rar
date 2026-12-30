package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.archive.ArchiveEngine
import com.example.data.archive.ArchivePasswordRequiredException
import com.example.data.model.ArchiveFormat
import com.example.data.model.CompressionLevel
import com.example.data.model.SelectedSourceItem
import com.example.ui.viewmodel.CreateUiState
import kotlinx.coroutines.test.runTest
import net.lingala.zip4j.ZipFile as Zip4jFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArchivePasswordRobolectricTest {

    @Test
    fun createInspectAndExtractAes256PasswordZip() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = ArchiveEngine(context)
        val tempDir = File(context.cacheDir, "pwd_test_${System.nanoTime()}").apply { mkdirs() }
        try {
            val textContent = "Olá, compactação protegida com senha AES-256! çãéíóú 🚀".toByteArray(Charsets.UTF_8)
            val binaryContent = ByteArray(16_384) { (it * 31 + 7).toByte() }
            val textFile = File(tempDir, "mensagem.txt").apply { writeBytes(textContent) }
            val binFile = File(tempDir, "dados.bin").apply { writeBytes(binaryContent) }

            val items = listOf(
                SelectedSourceItem(Uri.fromFile(textFile), "docs/mensagem.txt", textFile.length(), "text/plain"),
                SelectedSourceItem(Uri.fromFile(binFile), "dados.bin", binFile.length(), "application/octet-stream")
            )

            val secret = "SenhaForte@2026"
            val archive = engine.createArchiveInCache(
                items = items,
                archiveName = "protegido_aes",
                format = ArchiveFormat.ZIP,
                level = CompressionLevel.NORMAL,
                password = secret,
                onProgress = {}
            )
            assertTrue(archive.exists() && archive.length() > 0)

            val inspection = engine.inspectArchive(Uri.fromFile(archive))
            assertTrue("Expected encrypted flag on AES ZIP", inspection.isEncrypted)
            assertEquals(2, inspection.fileCount)

            // Extracting without password must fail with wrongPassword = false
            try {
                engine.extractToCache(inspection, password = null, onProgress = {})
                fail("Expected ArchivePasswordRequiredException without password")
            } catch (e: ArchivePasswordRequiredException) {
                assertFalse(e.wrongPassword)
            }

            // Extracting with wrong password must fail with wrongPassword = true
            try {
                engine.extractToCache(inspection, password = "senha_errada", onProgress = {})
                fail("Expected ArchivePasswordRequiredException with wrong password")
            } catch (e: ArchivePasswordRequiredException) {
                assertTrue(e.wrongPassword)
            }

            // Extracting with correct password must return exact original bytes
            val extracted = engine.extractToCache(inspection, password = secret, onProgress = {})
            assertEquals(2, extracted.size)
            val outText = extracted.first { it.name == "mensagem.txt" }
            val outBin = extracted.first { it.name == "dados.bin" }
            assertArrayEquals(textContent, outText.readBytes())
            assertArrayEquals(binaryContent, outBin.readBytes())

            // Selective extraction with correct password
            val selected = engine.extractToCache(
                inspection = inspection,
                selectedPaths = setOf("docs/mensagem.txt"),
                password = secret,
                onProgress = {}
            )
            assertEquals(1, selected.size)
            assertArrayEquals(textContent, selected.first().readBytes())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun extractZipCryptoPasswordArchive() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = ArchiveEngine(context)
        val tempDir = File(context.cacheDir, "zipcrypto_test_${System.nanoTime()}").apply { mkdirs() }
        try {
            val payload = "Arquivo clássico ZipCrypto com acentuação.".toByteArray(Charsets.UTF_8)
            val src = File(tempDir, "nota.txt").apply { writeBytes(payload) }
            val zipFile = File(tempDir, "classico.zip")
            val secret = "abc123"
            Zip4jFile(zipFile, secret.toCharArray()).use { zf ->
                val params = ZipParameters().apply {
                    fileNameInZip = "nota.txt"
                    isEncryptFiles = true
                    encryptionMethod = EncryptionMethod.ZIP_STANDARD
                }
                zf.addFile(src, params)
            }

            val inspection = engine.inspectArchive(Uri.fromFile(zipFile))
            assertTrue(inspection.isEncrypted)

            try {
                engine.extractToCache(inspection, password = "wrong", onProgress = {})
                fail("Expected ArchivePasswordRequiredException for wrong ZipCrypto password")
            } catch (e: ArchivePasswordRequiredException) {
                assertTrue(e.wrongPassword)
            }

            val extracted = engine.extractToCache(inspection, password = secret, onProgress = {})
            assertEquals(1, extracted.size)
            assertArrayEquals(payload, extracted.first().readBytes())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun createArchiveRejectsPasswordForNonZipFormat() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = ArchiveEngine(context)
        val tempDir = File(context.cacheDir, "conflict_test_${System.nanoTime()}").apply { mkdirs() }
        try {
            val src = File(tempDir, "a.txt").apply { writeText("conteudo") }
            val items = listOf(SelectedSourceItem(Uri.fromFile(src), "a.txt", src.length(), "text/plain"))
            try {
                engine.createArchiveInCache(
                    items = items,
                    archiveName = "nao_suportado",
                    format = ArchiveFormat.TAR_GZ,
                    level = CompressionLevel.NORMAL,
                    password = "1234",
                    onProgress = {}
                )
                fail("Expected IllegalArgumentException for password on TAR_GZ")
            } catch (_: IllegalArgumentException) {
                // Expected
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun createUiStatePasswordFormatConflictValidation() {
        val item = SelectedSourceItem(Uri.parse("file:///tmp/a.txt"), "a.txt", 10L, "text/plain")
        val tarWithPassword = CreateUiState(
            selectedItems = listOf(item),
            archiveName = "pacote",
            selectedFormat = ArchiveFormat.TAR_GZ,
            password = "1234"
        )
        assertTrue(tarWithPassword.passwordFormatConflict)
        assertFalse(tarWithPassword.canBuild)

        val zipWithPassword = tarWithPassword.copy(selectedFormat = ArchiveFormat.ZIP)
        assertFalse(zipWithPassword.passwordFormatConflict)
        assertTrue(zipWithPassword.canBuild)

        val tarWithoutPassword = tarWithPassword.copy(password = "")
        assertFalse(tarWithoutPassword.passwordFormatConflict)
        assertTrue(tarWithoutPassword.canBuild)
    }
}
