package com.example.data.archive

import com.example.data.model.ArchiveEntry
import com.example.util.FormatUtils
import java.io.File
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset

/**
 * Pure Kotlin ISO 9660 / Joliet reader for listing and extracting standard .iso disc images.
 */
object IsoReader {
    private const val SECTOR_SIZE = 2048L
    private const val PVD_START_SECTOR = 16

    data class IsoRecord(
        val entry: ArchiveEntry,
        val extentLocation: Long,
        val dataLength: Long
    )

    fun readRecords(isoFile: File): List<IsoRecord> {
        RandomAccessFile(isoFile, "r").use { raf ->
            var pvdRootLba = -1L
            var pvdRootSize = -1L
            var jolietRootLba = -1L
            var jolietRootSize = -1L

            var sector = PVD_START_SECTOR
            val buf = ByteArray(SECTOR_SIZE.toInt())
            while (sector < 64) {
                val offset = sector * SECTOR_SIZE
                if (offset + SECTOR_SIZE > raf.length()) break
                raf.seek(offset)
                raf.readFully(buf)

                val magic = String(buf, 1, 5, Charsets.US_ASCII)
                if (magic != "CD001") break

                val volumeType = buf[0].toInt() and 0xFF
                if (volumeType == 255) break // Volume Descriptor Set Terminator

                if (volumeType == 1) {
                    // Primary Volume Descriptor (root directory record at offset 156)
                    pvdRootLba = readUInt32LE(buf, 156 + 2)
                    pvdRootSize = readUInt32LE(buf, 156 + 10)
                } else if (volumeType == 2) {
                    // Supplementary Volume Descriptor — check for Joliet escape sequences at offset 88
                    val esc = String(buf, 88, 3, Charsets.ISO_8859_1)
                    if (esc == "%/@" || esc == "%/C" || esc == "%/E") {
                        jolietRootLba = readUInt32LE(buf, 156 + 2)
                        jolietRootSize = readUInt32LE(buf, 156 + 10)
                    }
                }
                sector++
            }

            val useJoliet = jolietRootLba > 0 && jolietRootSize > 0
            val rootLba = if (useJoliet) jolietRootLba else pvdRootLba
            val rootSize = if (useJoliet) jolietRootSize else pvdRootSize
            if (rootLba <= 0 || rootSize <= 0) {
                throw IllegalArgumentException("Imagem ISO 9660 inválida ou não suportada.")
            }

            val results = mutableListOf<IsoRecord>()
            val visitedLbas = mutableSetOf<Long>()
            traverseDirectory(
                raf = raf,
                lba = rootLba,
                dirSize = rootSize,
                parentPath = "",
                isJoliet = useJoliet,
                out = results,
                visitedLbas = visitedLbas,
                depth = 0
            )
            return results
        }
    }

    fun copyRecordToStream(isoFile: File, record: IsoRecord, out: OutputStream, onBytes: (Long) -> Unit) {
        RandomAccessFile(isoFile, "r").use { raf ->
            raf.seek(record.extentLocation * SECTOR_SIZE)
            var remaining = record.dataLength
            val buffer = ByteArray(128 * 1024)
            while (remaining > 0) {
                val toRead = minOf(remaining, buffer.size.toLong()).toInt()
                val read = raf.read(buffer, 0, toRead)
                if (read <= 0) break
                out.write(buffer, 0, read)
                remaining -= read
                onBytes(read.toLong())
            }
        }
    }

    private fun traverseDirectory(
        raf: RandomAccessFile,
        lba: Long,
        dirSize: Long,
        parentPath: String,
        isJoliet: Boolean,
        out: MutableList<IsoRecord>,
        visitedLbas: MutableSet<Long>,
        depth: Int
    ) {
        if (depth > 32 || !visitedLbas.add(lba)) return
        val maxBytes = dirSize.coerceAtMost(8 * 1024 * 1024L).toInt()
        val offset = lba * SECTOR_SIZE
        if (offset < 0 || offset >= raf.length()) return
        val dirBytes = ByteArray(minOf(maxBytes.toLong(), raf.length() - offset).toInt())
        raf.seek(offset)
        raf.readFully(dirBytes)

        var pos = 0
        while (pos < dirBytes.size) {
            val recordLen = dirBytes[pos].toInt() and 0xFF
            if (recordLen == 0) {
                // Skip to next sector boundary
                val nextSectorOffset = ((pos / SECTOR_SIZE.toInt()) + 1) * SECTOR_SIZE.toInt()
                if (nextSectorOffset <= pos) break
                pos = nextSectorOffset
                continue
            }
            if (pos + recordLen > dirBytes.size || recordLen < 34) break

            val extentLba = readUInt32LE(dirBytes, pos + 2)
            val dataLen = readUInt32LE(dirBytes, pos + 10)
            val flags = dirBytes[pos + 25].toInt() and 0xFF
            val isDir = (flags and 0x02) != 0
            val idLen = dirBytes[pos + 32].toInt() and 0xFF

            if (pos + 33 + idLen <= dirBytes.size && idLen > 0) {
                val firstIdByte = dirBytes[pos + 33].toInt() and 0xFF
                // Skip "." (0x00) and ".." (0x01)
                if (!(idLen == 1 && (firstIdByte == 0 || firstIdByte == 1))) {
                    val charset: Charset = if (isJoliet) Charsets.UTF_16BE else Charsets.ISO_8859_1
                    val rawName = String(dirBytes, pos + 33, idLen, charset)
                    val cleanName = rawName.substringBefore(';').trimEnd('.')
                    val fullPath = FormatUtils.sanitizeEntryPath(
                        if (parentPath.isEmpty()) cleanName else "$parentPath/$cleanName"
                    )
                    if (fullPath.isNotEmpty()) {
                        val entry = ArchiveEntry(
                            fullPath = fullPath,
                            name = FormatUtils.baseNameOf(fullPath),
                            parentPath = FormatUtils.parentDirOf(fullPath),
                            isDirectory = isDir,
                            sizeBytes = if (isDir) 0L else dataLen,
                            compressedSizeBytes = if (isDir) 0L else dataLen,
                            lastModifiedMillis = 0L
                        )
                        out.add(IsoRecord(entry, extentLba, dataLen))
                        if (isDir && extentLba > 0 && dataLen > 0) {
                            traverseDirectory(
                                raf = raf,
                                lba = extentLba,
                                dirSize = dataLen,
                                parentPath = fullPath,
                                isJoliet = isJoliet,
                                out = out,
                                visitedLbas = visitedLbas,
                                depth = depth + 1
                            )
                        }
                    }
                }
            }
            pos += recordLen
        }
    }

    private fun readUInt32LE(bytes: ByteArray, offset: Int): Long {
        return ByteBuffer.wrap(bytes, offset, 4)
            .order(ByteOrder.LITTLE_ENDIAN)
            .int
            .toLong() and 0xFFFFFFFFL
    }
}
