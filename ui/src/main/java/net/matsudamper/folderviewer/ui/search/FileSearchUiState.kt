package net.matsudamper.folderviewer.ui.search

import androidx.compose.runtime.Immutable
import net.matsudamper.folderviewer.ui.browser.FileBrowserUiState

data class FileSearchUiState(
    val query: String,
    val visibleClearQueryButton: Boolean,
    val visibleSearchingProgress: Boolean,
    val contentState: ContentState,
    val callbacks: Callbacks,
) {
    sealed interface ContentState {
        data class Guide(val searchTargetName: String) : ContentState
        data object Searching : ContentState
        data object NotFound : ContentState
        data object Error : ContentState
        data class Found(val files: List<FileBrowserUiState.UiFileItem.File>) : ContentState
    }

    @Immutable
    interface Callbacks {
        fun onBack()
        fun onQueryChange(query: String)
        fun onClearQueryClick()
    }
}
