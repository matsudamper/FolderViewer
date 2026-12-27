package net.matsudamper.folderviewer.ui.extract

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import net.matsudamper.folderviewer.ui.browser.ExtractDialogMode
import net.matsudamper.folderviewer.ui.browser.ExtractDialogUiState
import net.matsudamper.folderviewer.ui.browser.FileBrowserExtractDialog
import net.matsudamper.folderviewer.ui.theme.FolderViewerTheme

@Composable
fun ExternalExtractScreen(
    uiState: ExternalExtractUiState,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        uiState.dialog.callbacks.onDismissRequest()
    }

    Box(modifier = modifier.fillMaxSize()) {
        FileBrowserExtractDialog(uiState = uiState.dialog)
    }
}

@Preview
@Composable
private fun ExternalExtractScreenPreview() {
    FolderViewerTheme(dynamicColor = false, darkTheme = false) {
        ExternalExtractScreen(
            uiState = ExternalExtractUiState(
                dialog = ExtractDialogUiState(
                    defaultName = "archive",
                    mode = ExtractDialogMode.ZipFolder,
                    hintMessage = null,
                    nameInputVisible = false,
                    progressVisible = false,
                    progress = null,
                    progressText = null,
                    statusMessage = "archiveに展開しました",
                    statusMessageLinkText = null,
                    deleteSourceCheckboxVisible = true,
                    resultButtonsVisible = true,
                    resultButtonsEnabled = true,
                    openButtonEnabled = true,
                    callbacks = object : ExtractDialogUiState.Callbacks {
                        override fun onDismissRequest() = Unit

                        override fun onClose() = Unit

                        override fun onConfirm(outputName: String) = Unit

                        override fun onOpenResult() = Unit

                        override fun onOpenDetail() = Unit

                        override fun onDeleteSourceRequested() = Unit

                        override fun onStatusMessageLinkClick() = Unit
                    },
                ),
            ),
        )
    }
}
