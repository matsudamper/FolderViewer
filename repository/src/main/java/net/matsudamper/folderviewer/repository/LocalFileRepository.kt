package net.matsudamper.folderviewer.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.matsudamper.folderviewer.common.FileObjectId

internal class LocalFileRepository(
    private val config: StorageConfiguration.Local,
    private val context: Context,
) : RandomAccessFileRepository, SearchableFileRepository {
    override suspend fun getFiles(id: FileObjectId): List<FileItem> = withContext(Dispatchers.IO) {
        val path = when (id) {
            is FileObjectId.Root -> ""
            is FileObjectId.Item -> id.id
        }
        val targetDir = buildAbsoluteFile(path)

        if (!targetDir.exists() || !targetDir.canRead()) {
            return@withContext listOf()
        }

        targetDir.listFiles()?.mapNotNull { file ->
            val relativePath = if (path.isEmpty()) {
                file.name
            } else {
                "$path/${file.name}"
            }

            createFileItem(file = file, id = FileObjectId.Item(storageId = config.id, id = relativePath))
        }?.sortedWith(
            compareBy<FileItem> { !it.isDirectory }
                .thenBy { it.displayPath.lowercase() },
        ).orEmpty()
    }

    override suspend fun getFileContent(fileId: FileObjectId.Item): InputStream = withContext(Dispatchers.IO) {
        val file = buildAbsoluteFile(fileId.id)

        require(file.exists() && file.canRead()) { "File not found or cannot read: ${fileId.id}" }

        FileInputStream(file)
    }

    override suspend fun getFileSize(fileId: FileObjectId.Item): Long = withContext(Dispatchers.IO) {
        val file = buildAbsoluteFile(fileId.id)
        require(file.exists() && file.canRead()) { "File not found or cannot read: ${fileId.id}" }
        file.length()
    }

    override suspend fun getFileInfo(fileId: FileObjectId.Item): FileItem = withContext(Dispatchers.IO) {
        val file = buildAbsoluteFile(fileId.id)
        require(file.exists() && file.canRead()) { "File not found or cannot read: ${fileId.id}" }
        createFileItem(file = file, id = fileId)
    }

    override suspend fun deleteFile(fileId: FileObjectId.Item): Unit = withContext(Dispatchers.IO) {
        val file = buildAbsoluteFile(fileId.id)
        require(file.exists()) { "File not found: ${fileId.id}" }
        require(file.delete()) { "Failed to delete file: ${fileId.id}" }
        notifyMediaScanner(listOf(file.absolutePath))
    }

    override suspend fun deleteDirectory(dirId: FileObjectId.Item): Unit = withContext(Dispatchers.IO) {
        val dir = buildAbsoluteFile(dirId.id)
        require(dir.exists() && dir.isDirectory) { "Directory not found: ${dirId.id}" }
        require(dir.delete()) { "Failed to delete directory: ${dirId.id}" }
        notifyMediaScanner(listOf(dir.absolutePath))
    }

    override suspend fun rename(fileId: FileObjectId.Item, newName: String): Unit = withContext(Dispatchers.IO) {
        val source = buildAbsoluteFile(fileId.id)
        require(source.exists()) { "File not found: ${fileId.id}" }
        val destination = File(source.parentFile, newName)
        require(destination.parentFile == source.parentFile && newName != "." && newName != "..") {
            "Invalid file name: $newName"
        }
        require(!destination.exists()) { "A file with the same name already exists: $newName" }
        require(source.renameTo(destination)) { "Failed to rename: ${fileId.id}" }
        notifyMediaScanner(listOf(source.absolutePath, destination.absolutePath))
    }

    override suspend fun getThumbnail(fileId: FileObjectId.Item, thumbnailSize: Int): InputStream = withContext(Dispatchers.IO) {
        try {
            val file = buildAbsoluteFile(fileId.id)

            if (!file.exists() || !file.canRead()) {
                return@withContext getFileContent(fileId)
            }

            FileInputStream(file).use { stream ->
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                stream.use { BitmapFactory.decodeStream(it, null, options) }

                val width = options.outWidth
                val height = options.outHeight

                if (width <= 0 || height <= 0) {
                    return@withContext getFileContent(fileId)
                }

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(minOf(width, height), thumbnailSize)
                }

                FileInputStream(file).use { decodeStream ->
                    val bitmap = BitmapFactory.decodeStream(decodeStream, null, decodeOptions)
                        ?: return@withContext getFileContent(fileId)

                    val bos = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, bos)
                    bitmap.recycle()

                    ByteArrayInputStream(bos.toByteArray())
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            getFileContent(fileId)
        }
    }

    private fun notifyMediaScanner(paths: List<String>) {
        MediaScannerConnection.scanFile(context, paths.toTypedArray(), null, null)
    }

    private fun createFileItem(file: File, id: FileObjectId.Item): FileItem {
        return FileItem(
            id = id,
            displayPath = file.name,
            isDirectory = file.isDirectory,
            size = if (file.isDirectory) 0 else file.length(),
            lastModified = file.lastModified(),
            cacheKey = "${file.lastModified()}:${file.length()}",
        )
    }

    private fun buildAbsoluteFile(path: String): File {
        return if (path.isEmpty()) {
            File(config.rootPath)
        } else {
            File(config.rootPath, path.replace("/", File.separator))
        }
    }

    private fun calculateInSampleSize(size: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (size > reqSize) {
            val halfSize = size / 2
            while (halfSize / inSampleSize >= reqSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    override suspend fun uploadFile(
        id: FileObjectId,
        fileName: String,
        inputStream: InputStream,
        size: Long,
        onRead: FlowCollector<Long>,
        overwrite: Boolean,
    ): Unit = withContext(Dispatchers.IO) {
        val path = when (id) {
            is FileObjectId.Root -> ""
            is FileObjectId.Item -> id.id
        }
        val destinationDir = buildAbsoluteFile(path)

        require(destinationDir.exists() && destinationDir.isDirectory && destinationDir.canWrite()) {
            "Destination directory not found or cannot write: $path"
        }

        val destinationFile = File(destinationDir, fileName)

        if (!overwrite && destinationFile.exists()) {
            throw FileAlreadyExistsException(destinationFile)
        }

        coroutineScope {
            val progressInputStream = ProgressInputStream(inputStream)
            val job = launch {
                progressInputStream.onRead.collect(onRead)
            }

            destinationFile.outputStream().use { output ->
                progressInputStream.copyTo(output)
            }
            job.cancel()
        }
        notifyMediaScanner(listOf(destinationFile.absolutePath))
    }

    override suspend fun uploadFolder(
        id: FileObjectId,
        folderName: String,
        files: List<FileToUpload>,
        onRead: FlowCollector<UploadProgress>,
    ): Unit = withContext(Dispatchers.IO) {
        val path = when (id) {
            is FileObjectId.Root -> ""
            is FileObjectId.Item -> id.id
        }
        val destinationDir = buildAbsoluteFile(path)

        require(destinationDir.exists() && destinationDir.isDirectory && destinationDir.canWrite()) {
            "Destination directory not found or cannot write: $path"
        }

        val folderDir = File(destinationDir, folderName)
        folderDir.mkdirs()

        val writtenPaths = mutableListOf<String>()
        coroutineScope {
            var uploadedSize = 0L
            var completedFiles = 0
            files.forEach { fileToUpload ->
                val targetFile = File(folderDir, fileToUpload.relativePath.replace("/", File.separator))

                targetFile.parentFile?.mkdirs()

                val progressInputStream = ProgressInputStream(fileToUpload.inputStream)
                val job = launch {
                    progressInputStream.onRead.collect { fileReadSize ->
                        onRead.emit(UploadProgress(uploadedSize + fileReadSize, completedFiles))
                    }
                }

                progressInputStream.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                job.cancel()
                writtenPaths.add(targetFile.absolutePath)
                uploadedSize += fileToUpload.size ?: 0L
                completedFiles++
            }
        }
        if (writtenPaths.isNotEmpty()) {
            notifyMediaScanner(writtenPaths)
        }
    }

    override suspend fun getViewSourceUri(fileId: FileObjectId.Item): ViewSourceUri {
        val file = buildAbsoluteFile(fileId.id)
        return ViewSourceUri.LocalFile(file.absolutePath)
    }

    override suspend fun createDirectory(
        id: FileObjectId,
        directoryName: String,
    ): FileObjectId.Item = withContext(Dispatchers.IO) {
        val path = when (id) {
            is FileObjectId.Root -> ""
            is FileObjectId.Item -> id.id
        }
        val parentDir = buildAbsoluteFile(path)

        require(parentDir.exists() && parentDir.isDirectory && parentDir.canWrite()) {
            "Parent directory not found or cannot write: $path"
        }

        val newDir = File(parentDir, directoryName)
        if (!newDir.exists()) {
            val created = newDir.mkdir()
            require(created) { "Failed to create directory: $directoryName" }
        } else {
            require(newDir.isDirectory) { "A file with the same name already exists: $directoryName" }
        }
        notifyMediaScanner(listOf(newDir.absolutePath))

        val relativePath = if (path.isEmpty()) directoryName else "$path/$directoryName"
        FileObjectId.Item(config.id, relativePath)
    }

    override suspend fun openRandomAccess(fileId: FileObjectId.Item): RandomAccessSource {
        return withContext(Dispatchers.IO) {
            val file = buildAbsoluteFile(fileId.id)
            if (!file.exists() || !file.canRead()) {
                throw IllegalStateException("File not found or cannot read: ${fileId.id}")
            }

            RandomAccessSourceImpl(
                RandomAccessFile(file, "r"),
            )
        }
    }

    override fun searchByName(id: FileObjectId, query: String): Flow<List<FoundFile>> = flow {
        val storageRoot = buildAbsoluteFile("")
        val searchRoot = when (id) {
            is FileObjectId.Root -> storageRoot
            is FileObjectId.Item -> buildAbsoluteFile(id.id)
        }
        val unvisitedDirectories = ArrayDeque(listOf(searchRoot))
        while (unvisitedDirectories.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            val directory = unvisitedDirectories.removeFirst()
            val children = directory.listFiles().orEmpty().sortedBy { it.name.lowercase() }

            val foundFiles = children
                .filter { it.name.contains(query, ignoreCase = true) }
                .map { file ->
                    FoundFile(
                        file = createFileItem(
                            file = file,
                            id = FileObjectId.Item(
                                storageId = config.id,
                                id = file.toRelativeString(storageRoot).replace(File.separator, "/"),
                            ),
                        ),
                        parentPathFromSearchRoot = directory.toRelativeString(searchRoot).replace(File.separator, "/"),
                    )
                }
                .sortedBy { !it.file.isDirectory }
            if (foundFiles.isNotEmpty()) {
                emit(foundFiles)
            }

            unvisitedDirectories.addAll(
                children.filter { it.isDirectory && !Files.isSymbolicLink(it.toPath()) },
            )
        }
    }.flowOn(Dispatchers.IO)

    private class RandomAccessSourceImpl(
        private val randomAccessFile: RandomAccessFile,
    ) : RandomAccessSource {
        override val size: Long = randomAccessFile.length()

        override fun readAt(offset: Long, buffer: ByteArray, bufferOffset: Int, length: Int): Int {
            return try {
                randomAccessFile.seek(offset)
                val bytesRead = randomAccessFile.read(buffer, bufferOffset, length)
                bytesRead
            } catch (_: Exception) {
                -1
            }
        }

        override fun close() {
            randomAccessFile.close()
        }
    }

    companion object
}
