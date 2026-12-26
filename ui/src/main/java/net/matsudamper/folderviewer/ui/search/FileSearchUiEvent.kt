package net.matsudamper.folderviewer.ui.search

sealed interface FileSearchUiEvent {
    data class ShowSnackbar(val message: String) : FileSearchUiEvent
}
