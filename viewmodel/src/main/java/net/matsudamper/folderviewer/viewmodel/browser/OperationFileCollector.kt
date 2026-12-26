package net.matsudamper.folderviewer.viewmodel.browser

import net.matsudamper.folderviewer.repository.DeleteJobRepository
import net.matsudamper.folderviewer.repository.FileItem
import net.matsudamper.folderviewer.repository.FileRepository
import net.matsudamper.folderviewer.repository.PasteJobRepository

internal object OperationFileCollector {
    suspend fun collectDeleteFiles(
        repo: FileRepository,
        item: FileItem,
        parentRelativePath: String,
    ): List<DeleteJobRepository.NewDeleteFile> {
        return if (item.isDirectory) {
            val children = repo.getFiles(item.id)
            val dirPath = if (parentRelativePath.isEmpty()) item.displayPath else "$parentRelativePath/${item.displayPath}"
            val childFiles = children.flatMap { child -> collectDeleteFiles(repo, child, dirPath) }
            childFiles + DeleteJobRepository.NewDeleteFile(
                sourceFileId = item.id,
                fileName = item.displayPath,
                fileSize = 0,
                isDirectory = true,
                relativePath = parentRelativePath,
            )
        } else {
            listOf(
                DeleteJobRepository.NewDeleteFile(
                    sourceFileId = item.id,
                    fileName = item.displayPath,
                    fileSize = item.size,
                    isDirectory = false,
                    relativePath = parentRelativePath,
                ),
            )
        }
    }

    suspend fun collectPasteFiles(
        repo: FileRepository,
        item: FileItem,
        destinationRelativePath: String,
    ): List<PasteJobRepository.NewPasteFile> {
        return if (item.isDirectory) {
            val dirPath = if (destinationRelativePath.isEmpty()) {
                item.displayPath
            } else {
                "$destinationRelativePath/${item.displayPath}"
            }
            val children = repo.getFiles(item.id)
            listOf(
                PasteJobRepository.NewPasteFile(
                    sourceFileId = item.id,
                    fileName = item.displayPath,
                    fileSize = 0,
                    relativePath = destinationRelativePath,
                    isDirectory = true,
                ),
            ) + children.flatMap { child -> collectPasteFiles(repo, child, dirPath) }
        } else {
            listOf(
                PasteJobRepository.NewPasteFile(
                    sourceFileId = item.id,
                    fileName = item.displayPath,
                    fileSize = item.size,
                    relativePath = destinationRelativePath,
                ),
            )
        }
    }
}
