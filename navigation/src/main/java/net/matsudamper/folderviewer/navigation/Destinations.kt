package net.matsudamper.folderviewer.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import net.matsudamper.folderviewer.common.FileObjectId
import net.matsudamper.folderviewer.common.StorageId

@Serializable
object Home : NavKey

@Serializable
object Settings : NavKey

@Serializable
object StorageTypeSelection : NavKey

@Serializable
object PermissionRequest : NavKey

@Serializable
data class SmbAdd(val storageId: StorageId? = null) : NavKey

@Serializable
data class SharePointAdd(val storageId: StorageId? = null) : NavKey

@Serializable
data class FileBrowser(val displayPath: String?, val fileId: FileObjectId) : NavKey

@Serializable
data class FolderBrowser(val displayPath: String?, val fileId: FileObjectId) : NavKey

@Serializable
data class FileSearch(val displayPath: String, val fileId: FileObjectId) : NavKey

@Serializable
data class ImageViewer(val fileId: FileObjectId.Item, val images: List<ImageViewerImage>) : NavKey

@Serializable
data class ImageViewerImage(val fileId: FileObjectId.Item, val cacheKey: String?)

@Serializable
object UploadProgress : NavKey

@Serializable
data class UploadDetail(val workerId: String) : NavKey

@Serializable
data class PasteDetail(val jobId: Long) : NavKey

@Serializable
data class DeleteDetail(val operationId: Long) : NavKey

@Serializable
data class ExtractDetail(val operationId: Long) : NavKey

@Serializable
data class ExternalFilePicker(
    val allowMultiple: Boolean,
    val displayPath: String?,
    val fileId: FileObjectId,
    val acceptedMimeTypes: List<String> = listOf(),
) : NavKey

@Serializable
object ExternalFilePickerSelectedList : NavKey

@Serializable
data class ShareUploadDestination(val displayPath: String?, val fileId: FileObjectId) : NavKey
