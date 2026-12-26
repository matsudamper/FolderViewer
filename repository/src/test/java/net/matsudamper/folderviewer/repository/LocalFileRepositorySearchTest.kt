package net.matsudamper.folderviewer.repository

import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import net.matsudamper.folderviewer.common.FileObjectId
import net.matsudamper.folderviewer.common.StorageId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class LocalFileRepositorySearchTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val storageId = StorageId("storage")

    @Test
    fun findsFilesAndFoldersRecursivelyIgnoringCase() {
        createFile("Report.txt")
        createFile("other.txt")
        createFile("docs/reports/2026.txt")
        createFile("docs/my_REPORT.pdf")

        val found = search(id = FileObjectId.Root(storageId), query = "report")

        assertEquals(
            listOf(
                "Report.txt" to "",
                "docs/reports" to "docs",
                "docs/my_REPORT.pdf" to "docs",
            ),
            found.map { it.file.id.id to it.parentPathFromSearchRoot },
        )
        assertEquals(listOf(false, true, false), found.map { it.file.isDirectory })
    }

    @Test
    fun searchesOnlyUnderSpecifiedFolder() {
        createFile("note.txt")
        createFile("docs/note.txt")
        createFile("docs/inner/note.txt")

        val found = search(id = FileObjectId.Item(storageId, "docs"), query = "note")

        assertEquals(
            listOf(
                "docs/note.txt" to "",
                "docs/inner/note.txt" to "inner",
            ),
            found.map { it.file.id.id to it.parentPathFromSearchRoot },
        )
    }

    @Test
    fun doesNotFollowSymbolicLinkLoop() {
        createFile("docs/note.txt")
        Files.createSymbolicLink(
            File(temporaryFolder.root, "docs/loop").toPath(),
            temporaryFolder.root.toPath(),
        )

        val found = search(id = FileObjectId.Root(storageId), query = "note")

        assertEquals(listOf("docs/note.txt"), found.map { it.file.id.id })
    }

    private fun createFile(path: String) {
        val file = File(temporaryFolder.root, path)
        file.parentFile?.mkdirs()
        file.createNewFile()
    }

    private fun search(id: FileObjectId, query: String): List<FoundFile> = runBlocking {
        val repository = LocalFileRepository(
            config = StorageConfiguration.Local(
                id = storageId,
                name = "storage",
                rootPath = temporaryFolder.root.absolutePath,
            ),
            context = ApplicationProvider.getApplicationContext(),
        )
        repository.searchByName(id = id, query = query).toList().flatten()
    }
}
