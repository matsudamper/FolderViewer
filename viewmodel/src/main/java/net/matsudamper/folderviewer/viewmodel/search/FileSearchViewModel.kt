package net.matsudamper.folderviewer.viewmodel.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import net.matsudamper.folderviewer.coil.FileImageSource
import net.matsudamper.folderviewer.common.FileObjectId
import net.matsudamper.folderviewer.navigation.FileSearch
import net.matsudamper.folderviewer.navigation.ImageViewerImage
import net.matsudamper.folderviewer.repository.FileItem
import net.matsudamper.folderviewer.repository.FoundFile
import net.matsudamper.folderviewer.repository.SearchableFileRepository
import net.matsudamper.folderviewer.repository.StorageRepository
import net.matsudamper.folderviewer.repository.ViewSourceUri
import net.matsudamper.folderviewer.ui.browser.FileBrowserUiState
import net.matsudamper.folderviewer.ui.search.FileSearchUiEvent
import net.matsudamper.folderviewer.ui.search.FileSearchUiState
import net.matsudamper.folderviewer.viewmodel.util.FileUtil

@HiltViewModel(assistedFactory = FileSearchViewModel.Companion.Factory::class)
class FileSearchViewModel @AssistedInject constructor(
    private val storageRepository: StorageRepository,
    @Assisted private val arg: FileSearch,
) : ViewModel() {
    private val viewModelEventChannel = Channel<ViewModelEvent>(Channel.UNLIMITED)
    val viewModelEventFlow: Flow<ViewModelEvent> = viewModelEventChannel.receiveAsFlow()

    private val uiEventChannel = Channel<FileSearchUiEvent>(Channel.UNLIMITED)
    val uiEvent: Flow<FileSearchUiEvent> = uiEventChannel.receiveAsFlow()

    private val callbacks: FileSearchUiState.Callbacks = object : FileSearchUiState.Callbacks {
        override fun onBack() {
            viewModelEventChannel.trySend(ViewModelEvent.PopBackStack)
        }

        override fun onQueryChange(query: String) {
            viewModelStateFlow.update { it.copy(query = query) }
        }

        override fun onClearQueryClick() {
            viewModelStateFlow.update { it.copy(query = "") }
        }
    }

    private val viewModelStateFlow: MutableStateFlow<ViewModelState> = MutableStateFlow(
        ViewModelState(
            query = "",
            searchStatus = SearchStatus.NotStarted,
            results = listOf(),
        ),
    )

    val uiState: StateFlow<FileSearchUiState> = MutableStateFlow(
        createUiState(viewModelStateFlow.value),
    ).also { mutableUiState ->
        viewModelScope.launch {
            viewModelStateFlow.collect { viewModelState ->
                mutableUiState.value = createUiState(viewModelState)
            }
        }
    }.asStateFlow()

    init {
        viewModelScope.launch {
            viewModelStateFlow
                .map { it.query.trim() }
                .distinctUntilChanged()
                .collectLatest { query -> search(query) }
        }
    }

    private suspend fun search(query: String) {
        if (query.isEmpty()) {
            viewModelStateFlow.update { it.copy(searchStatus = SearchStatus.NotStarted, results = listOf()) }
            return
        }
        delay(SearchDelay)
        viewModelStateFlow.update { it.copy(searchStatus = SearchStatus.Searching, results = listOf()) }
        try {
            getRepository().searchByName(id = arg.fileId, query = query)
                .map { foundFiles -> foundFiles.map { createSearchResult(it) } }
                .flowOn(Dispatchers.Default)
                .collect { results ->
                    viewModelStateFlow.update { it.copy(results = it.results + results) }
                }
            viewModelStateFlow.update { it.copy(searchStatus = SearchStatus.Completed) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            viewModelStateFlow.update { it.copy(searchStatus = SearchStatus.Failed) }
        }
    }

    private suspend fun getRepository(): SearchableFileRepository {
        val repository = storageRepository.getFileRepository(arg.fileId.storageId)
        return repository as? SearchableFileRepository
            ?: throw IllegalStateException("Storage is not found or not searchable")
    }

    private fun createSearchResult(foundFile: FoundFile): SearchResult {
        val fileItem = foundFile.file
        val parentDisplayPath = if (foundFile.parentPathFromSearchRoot.isEmpty()) {
            arg.displayPath
        } else {
            "${arg.displayPath}/${foundFile.parentPathFromSearchRoot}"
        }
        return SearchResult(
            fileItem = fileItem,
            uiItem = FileBrowserUiState.UiFileItem.File(
                name = fileItem.displayPath,
                key = fileItem.id.id,
                isDirectory = fileItem.isDirectory,
                subText = parentDisplayPath,
                thumbnail = if (isImage(fileItem)) {
                    FileImageSource.Thumbnail(fileId = fileItem.id, cacheKey = fileItem.cacheKey)
                } else {
                    null
                },
                isSelected = false,
                isLastOpened = false,
                enabled = true,
                callbacks = FileItemCallbacks(
                    fileItem = fileItem,
                    displayPath = "$parentDisplayPath/${fileItem.displayPath}",
                ),
            ),
        )
    }

    private fun createUiState(viewModelState: ViewModelState): FileSearchUiState {
        return FileSearchUiState(
            query = viewModelState.query,
            visibleClearQueryButton = viewModelState.query.isNotEmpty(),
            visibleSearchingProgress = viewModelState.searchStatus == SearchStatus.Searching,
            contentState = if (viewModelState.results.isNotEmpty()) {
                FileSearchUiState.ContentState.Found(files = viewModelState.results.map { it.uiItem })
            } else {
                when (viewModelState.searchStatus) {
                    SearchStatus.NotStarted -> FileSearchUiState.ContentState.Guide(searchTargetName = arg.displayPath)
                    SearchStatus.Searching -> FileSearchUiState.ContentState.Searching
                    SearchStatus.Completed -> FileSearchUiState.ContentState.NotFound
                    SearchStatus.Failed -> FileSearchUiState.ContentState.Error
                }
            },
            callbacks = callbacks,
        )
    }

    private fun isImage(fileItem: FileItem): Boolean {
        return !fileItem.isDirectory && FileUtil.isImage(fileItem.displayPath)
    }

    private fun openImage(fileItem: FileItem) {
        val images = viewModelStateFlow.value.results.map { it.fileItem }.filter { isImage(it) }
        val openedIndex = images.indexOfFirst { it.id == fileItem.id }.takeIf { it >= 0 } ?: return
        val nearbyImages = images.subList(
            fromIndex = (openedIndex - MaxSwipeableImagesPerSide).coerceAtLeast(0),
            toIndex = (openedIndex + MaxSwipeableImagesPerSide + 1).coerceAtMost(images.size),
        )
        viewModelEventChannel.trySend(
            ViewModelEvent.NavigateToImageViewer(
                fileId = fileItem.id,
                images = nearbyImages.map { ImageViewerImage(fileId = it.id, cacheKey = it.cacheKey) },
            ),
        )
    }

    private suspend fun openWithExternalPlayer(fileItem: FileItem) {
        try {
            viewModelEventChannel.send(
                ViewModelEvent.OpenWithExternalPlayer(
                    viewSourceUri = getRepository().getViewSourceUri(fileItem.id),
                    fileName = fileItem.displayPath,
                    mimeType = FileUtil.getMimeType(fileItem.displayPath),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            uiEventChannel.send(FileSearchUiEvent.ShowSnackbar("ファイルを開けませんでした"))
        }
    }

    private inner class FileItemCallbacks(
        private val fileItem: FileItem,
        private val displayPath: String,
    ) : FileBrowserUiState.UiFileItem.File.Callbacks {
        override fun onClick() {
            when {
                fileItem.isDirectory -> {
                    viewModelEventChannel.trySend(
                        ViewModelEvent.NavigateToFileBrowser(fileId = fileItem.id, displayPath = displayPath),
                    )
                }

                isImage(fileItem) -> openImage(fileItem)

                else -> viewModelScope.launch { openWithExternalPlayer(fileItem) }
            }
        }

        override fun onLongClick() = Unit
        override fun onCheckedChange(checked: Boolean) = Unit
    }

    private data class ViewModelState(
        val query: String,
        val searchStatus: SearchStatus,
        val results: List<SearchResult>,
    )

    private data class SearchResult(
        val fileItem: FileItem,
        val uiItem: FileBrowserUiState.UiFileItem.File,
    )

    private enum class SearchStatus {
        NotStarted,
        Searching,
        Completed,
        Failed,
    }

    sealed interface ViewModelEvent {
        data object PopBackStack : ViewModelEvent

        data class NavigateToFileBrowser(
            val fileId: FileObjectId.Item,
            val displayPath: String,
        ) : ViewModelEvent

        data class NavigateToImageViewer(
            val fileId: FileObjectId.Item,
            val images: List<ImageViewerImage>,
        ) : ViewModelEvent

        data class OpenWithExternalPlayer(
            val viewSourceUri: ViewSourceUri,
            val fileName: String,
            val mimeType: String?,
        ) : ViewModelEvent
    }

    companion object {
        private const val MaxSwipeableImagesPerSide = 200
        private val SearchDelay = 300.milliseconds

        @AssistedFactory
        interface Factory {
            fun create(arguments: FileSearch): FileSearchViewModel
        }
    }
}
