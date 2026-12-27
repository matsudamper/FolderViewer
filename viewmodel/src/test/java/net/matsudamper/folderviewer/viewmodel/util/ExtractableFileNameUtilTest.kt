package net.matsudamper.folderviewer.viewmodel.util

import net.matsudamper.folderviewer.viewmodel.browser.ExtractableFileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

internal class ExtractableFileNameUtilTest {
    @Test
    fun detect_returnsZipForZipExtension() {
        assertEquals(ExtractableFileType.Zip, ExtractableFileNameUtil.detect("archive.zip"))
    }

    @Test
    fun detect_returnsTarGzForTarGzExtension() {
        assertEquals(
            ExtractableFileType.TarGz,
            ExtractableFileNameUtil.detect("archive.tar.gz"),
        )
        assertEquals(
            ExtractableFileType.TarGz,
            ExtractableFileNameUtil.detect("archive.tgz"),
        )
    }

    @Test
    fun detect_returnsTarZstForTarZstExtension() {
        assertEquals(
            ExtractableFileType.TarZst,
            ExtractableFileNameUtil.detect("archive.tar.zst"),
        )
    }

    @Test
    fun detect_returnsTarXzForTarXzExtension() {
        assertEquals(
            ExtractableFileType.TarXz,
            ExtractableFileNameUtil.detect("archive.tar.xz"),
        )
    }

    @Test
    fun detect_returnsXzForApkXzApkSuffix() {
        assertEquals(
            ExtractableFileType.Compressed(CompressedFileUtil.Format.Xz),
            ExtractableFileNameUtil.detect("foo.apk.xz.apk"),
        )
    }

    @Test
    fun detect_returnsNullForUnsupportedExtension() {
        assertNull(ExtractableFileNameUtil.detect("archive.txt"))
    }

    @Test
    fun defaultOutputName_removesZipExtension() {
        assertEquals(
            "archive",
            ExtractableFileNameUtil.defaultOutputName(
                fileName = "archive.zip",
                type = ExtractableFileType.Zip,
            ),
        )
    }

    @Test
    fun defaultOutputName_returnsApkForApkXz() {
        assertEquals(
            "foo.apk",
            ExtractableFileNameUtil.defaultOutputName(
                fileName = "foo.apk.xz",
                type = ExtractableFileType.Compressed(CompressedFileUtil.Format.Xz),
            ),
        )
    }

    @Test
    fun defaultOutputName_returnsApkForApkXzApk() {
        assertEquals(
            "foo.apk",
            ExtractableFileNameUtil.defaultOutputName(
                fileName = "foo.apk.xz.apk",
                type = ExtractableFileType.Compressed(CompressedFileUtil.Format.Xz),
            ),
        )
    }

    @Test
    fun defaultOutputName_removesTarGzExtension() {
        assertEquals(
            "archive",
            ExtractableFileNameUtil.defaultOutputName(
                fileName = "archive.tar.gz",
                type = ExtractableFileType.TarGz,
            ),
        )
        assertEquals(
            "archive",
            ExtractableFileNameUtil.defaultOutputName(
                fileName = "archive.tgz",
                type = ExtractableFileType.TarGz,
            ),
        )
    }

    @Test
    fun defaultOutputName_removesTarXzExtension() {
        assertEquals(
            "archive",
            ExtractableFileNameUtil.defaultOutputName(
                fileName = "archive.tar.xz",
                type = ExtractableFileType.TarXz,
            ),
        )
    }

    @Test
    fun defaultOutputName_movesDuplicateCounterBeforeExtension() {
        mapOf(
            "foo.apk (1).zst" to "foo (1).apk",
            "foo.apk.zst (1)" to "foo (1).apk",
            "foo.apk.zst (1).apk" to "foo (1).apk",
            "foo (1).apk.zst" to "foo (1).apk",
            "foo.apk (12).xz" to "foo (12).apk",
            "movie.mp4 (1).zst" to "movie (1).mp4",
            "foo.apk (1).zst (1)" to "foo (1) (1).apk",
            "foo.apk (1) (2).xz" to "foo (1) (2).apk",
            "foo.apk.zst (1) (2)" to "foo (1) (2).apk",
        ).forEach { (fileName, expected) ->
            assertEquals(fileName, expected, detectAndGetOutputName(fileName))
        }
    }

    @Test
    fun defaultOutputName_keepsDuplicateCounterAtEndWithoutExtension() {
        mapOf(
            "foo (1).zst" to "foo (1)",
            "data-1.2 (1).zst" to "data-1.2 (1)",
            "release-1.2 (1).zip" to "release-1.2 (1)",
            "archive.zip (1)" to "archive (1)",
            "archive.tar.gz (1)" to "archive (1)",
        ).forEach { (fileName, expected) ->
            assertEquals(fileName, expected, detectAndGetOutputName(fileName))
        }
    }

    @Test
    fun detect_returnsNullForDuplicatedUncompressedFile() {
        assertNull(ExtractableFileNameUtil.detect("foo (1).apk"))
        assertNull(ExtractableFileNameUtil.detect("foo.apk (1)"))
    }

    private fun detectAndGetOutputName(fileName: String): String? {
        return ExtractableFileNameUtil.detect(fileName)
            ?.let { ExtractableFileNameUtil.defaultOutputName(fileName, it) }
    }
}
