package net.matsudamper.folderviewer.viewmodel.util

import android.os.Build
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 同名ファイルの連番の付き方は、OSのバージョンと、拡張子に対応するMIMEタイプの登録状況で変わる。
 * 入力名を固定せず、各バージョンのOS実装が実際に付けた名前から解凍後の名前を検証する。
 */
@RunWith(RobolectricTestRunner::class)
@Config(minSdk = Build.VERSION_CODES.P)
internal class DuplicateDownloadExtractNameTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun zstSavedAsZstdKeepsApkExtension() {
        assertExtractedNames(downloadName = "app.apk.zst", savedMimeType = "application/zstd")
    }

    @Test
    fun zstSavedAsOctetStreamKeepsApkExtension() {
        assertExtractedNames(downloadName = "app.apk.zst", savedMimeType = "application/octet-stream")
    }

    @Test
    fun zstSavedAsApkKeepsApkExtension() {
        assertExtractedNames(downloadName = "app.apk.zst", savedMimeType = "application/vnd.android.package-archive")
    }

    @Test
    fun xzSavedAsXzKeepsApkExtension() {
        assertExtractedNames(downloadName = "app.apk.xz", savedMimeType = "application/x-xz")
    }

    @Test
    fun xzSavedAsOctetStreamKeepsApkExtension() {
        assertExtractedNames(downloadName = "app.apk.xz", savedMimeType = "application/octet-stream")
    }

    @Test
    fun xzSavedAsApkKeepsApkExtension() {
        assertExtractedNames(downloadName = "app.apk.xz", savedMimeType = "application/vnd.android.package-archive")
    }

    private fun assertExtractedNames(downloadName: String, savedMimeType: String) {
        val savedNames = List(3) {
            val file = buildUniqueFileByOs(temporaryFolder.root, savedMimeType, downloadName)
            assertTrue(file.createNewFile())
            file.name
        }

        assertEquals(
            "OSが付けた保存名: $savedNames",
            listOf("app.apk", "app (1).apk", "app (2).apk"),
            savedNames.map { savedName ->
                ExtractableFileNameUtil.detect(savedName)
                    ?.let { ExtractableFileNameUtil.defaultOutputName(savedName, it) }
            },
        )
    }

    private fun buildUniqueFileByOs(directory: File, mimeType: String, displayName: String): File {
        return Class.forName("android.os.FileUtils")
            .getMethod("buildUniqueFile", File::class.java, String::class.java, String::class.java)
            .invoke(null, directory, mimeType, displayName) as File
    }
}
