package net.matsudamper.folderviewer.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import net.matsudamper.folderviewer.common.StorageId
import net.matsudamper.folderviewer.ui.theme.FolderViewerTheme

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    FolderViewerTheme(dynamicColor = false, darkTheme = false) {
        HomeScreen(
            uiState = HomeUiState(
                storages = listOf(
                    UiStorageConfiguration.Smb(
                        id = StorageId("1"),
                        name = "My NAS",
                        ip = "192.168.1.10",
                        username = "user",
                    ),
                    UiStorageConfiguration.External(
                        id = StorageId("external:1234-ABCD"),
                        name = "USBドライブ",
                        rootPath = "/storage/1234-ABCD",
                    ),
                ),
                callbacks = object : HomeUiState.Callbacks {
                    override fun onNavigateToSettings() = Unit
                    override fun onNavigateToUploadProgress() = Unit
                    override fun onAddStorageClick() = Unit
                    override fun onStorageClick(storage: UiStorageConfiguration) = Unit
                    override fun onEditStorageClick(storage: UiStorageConfiguration) = Unit
                    override fun onDeleteStorageClick(id: StorageId) = Unit
                },
            ),
        )
    }
}
