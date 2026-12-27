package net.matsudamper.folderviewer.viewmodel.util

internal enum class CompressArchiveKind {
    Zip,
    TarGz,
    TarXz,
    TarZst,
    Zst,
    Xz,
}

internal object CompressArchiveFileNameUtil {
    private val trailingDuplicateCounter = Regex("""( \(\d+\))+$""")
    private val extensionBeforeDuplicateCounter = Regex("""^(.+)(\.(?=\d*[A-Za-z])[A-Za-z0-9]+)((?: \(\d+\))+)$""")

    fun normalizeFileName(fileName: String): String {
        if (!fileName.endsWith(".apk", ignoreCase = true)) {
            return fileName
        }
        val withoutApk = fileName.dropLast(4)
        return if (detectKindOnNormalizedName(withoutApk) != null) {
            withoutApk
        } else {
            fileName
        }
    }

    fun detectKind(fileName: String): CompressArchiveKind? {
        return detectKindOnNormalizedName(normalizeFileName(fileName))
    }

    fun defaultOutputName(fileName: String, kind: CompressArchiveKind): String {
        val normalized = normalizeFileName(fileName)
        val duplicateCounter = trailingDuplicateCounter.find(normalized)?.value.orEmpty()
        val archiveName = normalized.removeSuffix(duplicateCounter)
        return when (kind) {
            CompressArchiveKind.Zip -> ZipFileUtil.zipFileDefaultFolderName(archiveName) + duplicateCounter

            CompressArchiveKind.TarGz -> dropSuffixes(archiveName, ".tar.gz", ".tgz") + duplicateCounter

            CompressArchiveKind.TarXz -> dropSuffixes(archiveName, ".tar.xz", ".txz") + duplicateCounter

            CompressArchiveKind.TarZst -> archiveName.dropLast(".tar.zst".length) + duplicateCounter

            CompressArchiveKind.Zst -> moveDuplicateCounterBeforeExtension(
                archiveName.dropLast(".zst".length) + duplicateCounter,
            )

            CompressArchiveKind.Xz -> moveDuplicateCounterBeforeExtension(
                archiveName.dropLast(".xz".length) + duplicateCounter,
            )
        }
    }

    private fun moveDuplicateCounterBeforeExtension(fileName: String): String {
        return fileName.replace(extensionBeforeDuplicateCounter, "$1$3$2")
    }

    private fun detectKindOnNormalizedName(normalizedName: String): CompressArchiveKind? {
        val fileName = normalizedName.replace(trailingDuplicateCounter, "")
        return when {
            fileName.endsWith(".tar.gz", ignoreCase = true) ||
                fileName.endsWith(".tgz", ignoreCase = true) -> CompressArchiveKind.TarGz

            fileName.endsWith(".tar.xz", ignoreCase = true) ||
                fileName.endsWith(".txz", ignoreCase = true) -> CompressArchiveKind.TarXz

            fileName.endsWith(".tar.zst", ignoreCase = true) -> CompressArchiveKind.TarZst

            fileName.endsWith(".zip", ignoreCase = true) -> CompressArchiveKind.Zip

            fileName.endsWith(".zst", ignoreCase = true) -> CompressArchiveKind.Zst

            fileName.endsWith(".xz", ignoreCase = true) -> CompressArchiveKind.Xz

            else -> null
        }
    }

    private fun dropSuffixes(fileName: String, vararg suffixes: String): String {
        val matched = suffixes.firstOrNull { fileName.endsWith(it, ignoreCase = true) }
            ?: return fileName
        return fileName.dropLast(matched.length)
    }
}
