package com.example.data.model

import android.net.Uri

enum class FormatCapability {
    READ_WRITE,
    READ_ONLY,
    INFO_ONLY
}

enum class ArchiveFormat(
    val id: String,
    val label: String,
    val extensions: List<String>,
    val primaryExtension: String,
    val mimeType: String,
    val capability: FormatCapability,
    val supportsMultipleFiles: Boolean,
    val summaryPt: String,
    val detailsPt: String,
    val compressionProfile: String
) {
    ZIP(
        id = "zip",
        label = "ZIP",
        extensions = listOf("zip", "jar", "epub", "cbz"),
        primaryExtension = "zip",
        mimeType = "application/zip",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = true,
        summaryPt = "Universal e compatível com qualquer sistema.",
        detailsPt = "O formato mais popular para documentos, fotos e pacotes multiplataforma. Ótimo equilíbrio entre velocidade e taxa de compressão.",
        compressionProfile = "Rápida · Equilibrada"
    ),
    SEVEN_Z(
        id = "7z",
        label = "7Z",
        extensions = listOf("7z"),
        primaryExtension = "7z",
        mimeType = "application/x-7z-compressed",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = true,
        summaryPt = "Taxa de compressão extremamente alta (LZMA2).",
        detailsPt = "Ideal para reduzir ao máximo o tamanho de coleções grandes de documentos, código ou backups antes de compartilhar.",
        compressionProfile = "Ultra · Máxima economia"
    ),
    RAR(
        id = "rar",
        label = "RAR",
        extensions = listOf("rar"),
        primaryExtension = "rar",
        mimeType = "application/vnd.rar",
        capability = FormatCapability.READ_ONLY,
        supportsMultipleFiles = true,
        summaryPt = "Extração de pacotes RAR v2/v3/v4.",
        detailsPt = "Muito usado na web para downloads compactados. Suporta inspeção e extração local de arquivos RAR v2/v3/v4 sem senha.",
        compressionProfile = "Alta · Leitura"
    ),
    TAR_GZ(
        id = "tar_gz",
        label = "TAR.GZ",
        extensions = listOf("tar.gz", "tgz"),
        primaryExtension = "tar.gz",
        mimeType = "application/gzip",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = true,
        summaryPt = "Padrão Unix/Linux para múltiplos arquivos.",
        detailsPt = "Empacota uma árvore de pastas com TAR e comprime com GZIP. Excelente velocidade para código-fonte e backups.",
        compressionProfile = "Rápida · Padrão Linux"
    ),
    TAR_BZ2(
        id = "tar_bz2",
        label = "TAR.BZ2",
        extensions = listOf("tar.bz2", "tbz2", "tbz"),
        primaryExtension = "tar.bz2",
        mimeType = "application/x-bzip2",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = true,
        summaryPt = "Pacote TAR comprimido com BZip2.",
        detailsPt = "Combina múltiplas pastas com a alta compressão de texto do BZip2. Indicado para arquivos de código e logs.",
        compressionProfile = "Alta · Média velocidade"
    ),
    TAR_XZ(
        id = "tar_xz",
        label = "TAR.XZ",
        extensions = listOf("tar.xz", "txz"),
        primaryExtension = "tar.xz",
        mimeType = "application/x-xz",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = true,
        summaryPt = "Pacote TAR com compressão LZMA2 (XZ).",
        detailsPt = "Fornece excelente compactação para pacotes Linux modernos, firmwares e backups de longa duração.",
        compressionProfile = "Muito alta · LZMA2"
    ),
    TAR(
        id = "tar",
        label = "TAR",
        extensions = listOf("tar"),
        primaryExtension = "tar",
        mimeType = "application/x-tar",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = true,
        summaryPt = "Agrupa múltiplos arquivos sem perda de velocidade.",
        detailsPt = "Contêiner puro sem compressão interna. Instantâneo para empacotar vídeos, fotos já comprimidas e backups.",
        compressionProfile = "Instantânea · Sem compressão"
    ),
    ISO(
        id = "iso",
        label = "ISO",
        extensions = listOf("iso"),
        primaryExtension = "iso",
        mimeType = "application/x-iso9660-image",
        capability = FormatCapability.READ_ONLY,
        supportsMultipleFiles = true,
        summaryPt = "Inspeção e extração de imagens ISO 9660.",
        detailsPt = "Permite abrir imagens de disco padrão ISO 9660/Joliet e extrair arquivos individuais ou todo o conteúdo.",
        compressionProfile = "Imagem de disco · Leitura"
    ),
    GZ(
        id = "gz",
        label = "GZ",
        extensions = listOf("gz", "gzip"),
        primaryExtension = "gz",
        mimeType = "application/gzip",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = false,
        summaryPt = "Compressão GZIP rápida de arquivo único.",
        detailsPt = "Compacta ou descompacta um único arquivo de forma muito rápida usando o algoritmo DEFLATE/GZIP.",
        compressionProfile = "Rápida · Arquivo único"
    ),
    BZ2(
        id = "bz2",
        label = "BZ2",
        extensions = listOf("bz2", "bzip2"),
        primaryExtension = "bz2",
        mimeType = "application/x-bzip2",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = false,
        summaryPt = "Compressão BZip2 de alta eficiência para texto.",
        detailsPt = "Utiliza Burrows-Wheeler para comprimir logs, bancos de dados e textos com taxa superior à do GZIP.",
        compressionProfile = "Alta · Arquivo único"
    ),
    XZ(
        id = "xz",
        label = "XZ",
        extensions = listOf("xz"),
        primaryExtension = "xz",
        mimeType = "application/x-xz",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = false,
        summaryPt = "Compressão LZMA2 moderna para arquivo único.",
        detailsPt = "Oferece excelente relação de compactação mantendo descompressão rápida e íntegra.",
        compressionProfile = "Muito alta · Arquivo único"
    ),
    LZMA(
        id = "lzma",
        label = "LZMA",
        extensions = listOf("lzma"),
        primaryExtension = "lzma",
        mimeType = "application/x-lzma",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = false,
        summaryPt = "Algoritmo de compressão de alta taxa LZMA.",
        detailsPt = "Muito eficiente para compactar arquivos individuais grandes com baixa pegada de memória na leitura.",
        compressionProfile = "Alta · Arquivo único"
    ),
    LZ4(
        id = "lz4",
        label = "LZ4",
        extensions = listOf("lz4"),
        primaryExtension = "lz4",
        mimeType = "application/x-lz4",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = false,
        summaryPt = "Velocidade extrema em compressão e extração.",
        detailsPt = "Desenvolvido para máxima vazão de dados em backups temporários, logs e caches em tempo real.",
        compressionProfile = "Ultrarrápida · Arquivo único"
    ),
    AR(
        id = "ar",
        label = "AR",
        extensions = listOf("ar", "a", "deb"),
        primaryExtension = "ar",
        mimeType = "application/x-archive",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = true,
        summaryPt = "Formato clássico de empacotamento Unix e .deb.",
        detailsPt = "Utilizado para bibliotecas estáticas e pacotes Debian (.deb). Suporta criação e extração direta.",
        compressionProfile = "Contêiner · Sem compressão"
    ),
    CPIO(
        id = "cpio",
        label = "CPIO",
        extensions = listOf("cpio"),
        primaryExtension = "cpio",
        mimeType = "application/x-cpio",
        capability = FormatCapability.READ_WRITE,
        supportsMultipleFiles = true,
        summaryPt = "Empacotamento sequencial clássico POSIX/Unix.",
        detailsPt = "Frequentemente encontrado em initramfs, backups de sistema e pacotes RPM.",
        compressionProfile = "Contêiner · Sem compressão"
    ),
    CAB(
        id = "cab",
        label = "CAB",
        extensions = listOf("cab"),
        primaryExtension = "cab",
        mimeType = "application/vnd.ms-cab-compressed",
        capability = FormatCapability.INFO_ONLY,
        supportsMultipleFiles = true,
        summaryPt = "Formato Microsoft Cabinet (suporte planejado).",
        detailsPt = "Usado em instaladores e drivers do Windows. A extração nativa requer decodificadores LZX/Quantum adicionais planejados para futuras versões.",
        compressionProfile = "Windows · Em breve"
    ),
    LZIP(
        id = "lzip",
        label = "LZIP",
        extensions = listOf("lz", "lzip"),
        primaryExtension = "lz",
        mimeType = "application/x-lzip",
        capability = FormatCapability.INFO_ONLY,
        supportsMultipleFiles = false,
        summaryPt = "Compressão LZMA com verificação CRC-32.",
        detailsPt = "Formato voltado para arquivamento de longo prazo. Suporte nativo à extração previsto para atualizações futuras.",
        compressionProfile = "Arquivamento · Em breve"
    ),
    LZOP(
        id = "lzop",
        label = "LZOP",
        extensions = listOf("lzo", "lzop"),
        primaryExtension = "lzo",
        mimeType = "application/x-lzop",
        capability = FormatCapability.INFO_ONLY,
        supportsMultipleFiles = false,
        summaryPt = "Compressão LZO focada em velocidade.",
        detailsPt = "Otimizado para compactação em tempo real em sistemas Unix. Suporte completo planejado para futuras versões.",
        compressionProfile = "Rápida · Em breve"
    );

    companion object {
        val creatableFormats: List<ArchiveFormat>
            get() = listOf(ZIP, SEVEN_Z, TAR_GZ, TAR_BZ2, TAR_XZ, TAR, CPIO, AR, GZ, BZ2, XZ, LZMA, LZ4)

        val quickStripFormats: List<ArchiveFormat>
            get() = listOf(ZIP, SEVEN_Z, RAR, ISO, TAR_GZ, GZ, BZ2, XZ, LZ4, LZMA, AR, CPIO, CAB, LZIP, LZOP)

        fun detectFromName(fileName: String, mimeType: String? = null): ArchiveFormat? {
            val lower = fileName.lowercase()
            // Match compound extensions first
            val compound = listOf(
                ".tar.gz" to TAR_GZ,
                ".tgz" to TAR_GZ,
                ".tar.bz2" to TAR_BZ2,
                ".tbz2" to TAR_BZ2,
                ".tbz" to TAR_BZ2,
                ".tar.xz" to TAR_XZ,
                ".txz" to TAR_XZ
            )
            compound.firstOrNull { lower.endsWith(it.first) }?.let { return it.second }

            val ext = lower.substringAfterLast('.', "")
            if (ext.isNotEmpty()) {
                entries.firstOrNull { it.extensions.contains(ext) }?.let { return it }
            }

            if (!mimeType.isNullOrBlank()) {
                val lowerMime = mimeType.lowercase()
                when {
                    lowerMime.contains("zip") -> return ZIP
                    lowerMime.contains("7z") -> return SEVEN_Z
                    lowerMime.contains("rar") -> return RAR
                    lowerMime.contains("iso9660") -> return ISO
                    lowerMime.contains("gzip") -> return GZ
                    lowerMime.contains("bzip2") -> return BZ2
                    lowerMime.contains("x-xz") -> return XZ
                    lowerMime.contains("x-lzma") -> return LZMA
                    lowerMime.contains("x-lz4") -> return LZ4
                    lowerMime.contains("x-tar") -> return TAR
                    lowerMime.contains("x-cpio") -> return CPIO
                    lowerMime.contains("x-archive") -> return AR
                    lowerMime.contains("cab") -> return CAB
                }
            }
            return null
        }
    }
}

enum class CompressionLevel(val labelRes: Int, val zipLevel: Int) {
    FAST(com.example.R.string.create_level_fast, 1),
    NORMAL(com.example.R.string.create_level_normal, 6),
    MAX(com.example.R.string.create_level_max, 9)
}

data class ArchiveEntry(
    val fullPath: String,
    val name: String,
    val parentPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val compressedSizeBytes: Long,
    val lastModifiedMillis: Long
)

data class ArchiveInspection(
    val sourceUri: Uri,
    val displayName: String,
    val format: ArchiveFormat,
    val archiveSizeBytes: Long,
    val totalUncompressedBytes: Long,
    val entries: List<ArchiveEntry>,
    val isLimitedInfoOnly: Boolean = false,
    val isEncrypted: Boolean = false
) {
    val fileCount: Int get() = entries.count { !it.isDirectory }
    val savingsPercent: Int
        get() {
            if (totalUncompressedBytes <= 0 || archiveSizeBytes <= 0) return 0
            val diff = totalUncompressedBytes - archiveSizeBytes
            if (diff <= 0) return 0
            return ((diff.toDouble() / totalUncompressedBytes.toDouble()) * 100.0).toInt().coerceIn(0, 99)
        }
}

data class SelectedSourceItem(
    val uri: Uri,
    val relativeName: String,
    val sizeBytes: Long,
    val mimeType: String?
)

data class OperationProgress(
    val isExtracting: Boolean,
    val currentFileName: String,
    val processedItems: Int,
    val totalItems: Int,
    val processedBytes: Long,
    val totalBytes: Long,
    val statusLabel: String? = null
) {
    val fraction: Float?
        get() = when {
            totalItems > 1 && processedItems > 0 -> (processedItems.toFloat() / totalItems.toFloat()).coerceIn(0f, 1f)
            totalBytes > 0 -> (processedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            totalItems > 0 -> (processedItems.toFloat() / totalItems.toFloat()).coerceIn(0f, 1f)
            else -> null
        }
}

data class OperationResult(
    val isExtraction: Boolean,
    val title: String,
    val itemCount: Int,
    val outputSizeBytes: Long,
    val elapsedMillis: Long,
    val destinationLabel: String,
    val shareableFiles: List<java.io.File> = emptyList(),
    val primaryArchiveFile: java.io.File? = null
)

enum class HistoryOperationType {
    INSPECTED,
    EXTRACTED,
    CREATED
}

enum class SplitSizeOption(val bytes: Long, val labelRes: Int) {
    NONE(0L, com.example.R.string.split_none),
    MB_10(10L * 1024L * 1024L, com.example.R.string.split_10mb),
    MB_25(25L * 1024L * 1024L, com.example.R.string.split_25mb),
    MB_50(50L * 1024L * 1024L, com.example.R.string.split_50mb),
    MB_100(100L * 1024L * 1024L, com.example.R.string.split_100mb)
}

data class IntegrityReport(
    val displayName: String,
    val ok: Boolean,
    val checkedItems: Int,
    val checkedBytes: Long,
    val elapsedMillis: Long,
    val errorMessage: String? = null
)
