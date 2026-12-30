package com.example

import org.apache.commons.compress.compressors.lzma.LZMACompressorInputStream
import org.apache.commons.compress.compressors.lzma.LZMACompressorOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * Pure JVM test (no Robolectric android-all bootclasspath shadow) verifying LZMA round-trip
 * using the exact Commons Compress 1.21 + Tukaani XZ 1.9 artifacts shipped in the APK.
 */
class ArchiveLzmaJvmTest {

    @Test
    fun lzma_roundTrip_preservesExactBytes() {
        val payload = ("Compactação LZMA pura na JVM! ".repeat(250)).toByteArray(Charsets.UTF_8)
        val compressedOut = ByteArrayOutputStream()
        LZMACompressorOutputStream(compressedOut).use { lzmaOut ->
            lzmaOut.write(payload)
        }
        val compressed = compressedOut.toByteArray()
        assertTrue("LZMA output should be smaller than repetitive payload", compressed.size < payload.size)

        val decompressedOut = ByteArrayOutputStream()
        LZMACompressorInputStream(ByteArrayInputStream(compressed)).use { lzmaIn ->
            lzmaIn.copyTo(decompressedOut)
        }
        assertArrayEquals(payload, decompressedOut.toByteArray())
    }
}
