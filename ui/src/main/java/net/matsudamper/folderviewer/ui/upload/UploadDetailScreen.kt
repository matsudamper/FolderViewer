package net.matsudamper.folderviewer.ui.upload

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.matsudamper.folderviewer.ui.R
import net.matsudamper.folderviewer.ui.theme.FolderViewerTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UploadDetailScreen(
    uiState: UploadDetailUiState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.upload_detail_title))
                },
                navigationIcon = {
                    IconButton(onClick = { uiState.callbacks.onBackClick() }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (uiState.uploadStatus) {
                UploadDetailUiState.UploadStatus.UPLOADING -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (uiState.progress == null) {
                                    CircularWavyProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = stringResource(R.string.upload_detail_uploading),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier,
                                )
                            }
                            if (uiState.progress != null) {
                                LinearWavyProgressIndicator(
                                    progress = { uiState.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            if (uiState.progressText != null) {
                                Text(
                                    text = "${stringResource(R.string.upload_detail_overall_progress)}: ${uiState.progressText}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                UploadDetailUiState.UploadStatus.SUCCEEDED -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Row {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.upload_detail_upload_succeeded),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                }

                UploadDetailUiState.UploadStatus.FAILED -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Row {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_close),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Text(
                                    text = stringResource(R.string.upload_detail_upload_failed),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            InfoCard(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.upload_detail_file_info),
            ) {
                InfoRow(
                    label = stringResource(R.string.upload_detail_name),
                    value = uiState.name,
                )
                InfoRow(
                    label = stringResource(R.string.upload_detail_type),
                    value = if (uiState.isFolder) {
                        stringResource(R.string.upload_detail_type_folder)
                    } else {
                        stringResource(R.string.upload_detail_type_file)
                    },
                )
                InfoRow(
                    label = stringResource(R.string.upload_detail_storage),
                    value = uiState.storageName,
                )
                InfoRow(
                    label = stringResource(R.string.upload_detail_path),
                    value = uiState.displayPath,
                )
            }

            if (uiState.currentUploadFile != null) {
                InfoCard(
                    modifier = Modifier.fillMaxWidth(),
                    title = stringResource(R.string.upload_detail_current_file),
                ) {
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = uiState.currentUploadFile.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (uiState.currentUploadFile.progress != null) {
                        LinearWavyProgressIndicator(
                            progress = { uiState.currentUploadFile.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (uiState.currentUploadFile.progressText != null) {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = uiState.currentUploadFile.progressText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (uiState.uploadStatus == UploadDetailUiState.UploadStatus.FAILED) {
                InfoCard(
                    title = stringResource(R.string.upload_detail_error_info),
                ) {
                    if (uiState.errorMessage != null) {
                        InfoRow(
                            label = stringResource(R.string.upload_detail_error_message),
                            value = uiState.errorMessage,
                        )
                    }
                    if (uiState.errorCause != null) {
                        InfoRow(
                            label = stringResource(R.string.upload_detail_error_cause),
                            value = uiState.errorCause,
                        )
                    }
                    if (uiState.errorMessage == null && uiState.errorCause == null) {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = stringResource(R.string.upload_detail_no_error_info),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.operation_file_list_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            OperationFileListColumn(
                modifier = Modifier.fillMaxWidth(),
                files = uiState.files,
                filter = uiState.fileFilter,
            )

            Button(
                onClick = { uiState.callbacks.onNavigateToDirectoryClick() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.upload_detail_navigate_to_directory))
            }
        }
    }
}

private val previewCallbacks = object : UploadDetailUiState.Callbacks {
    override fun onBackClick() = Unit
    override fun onNavigateToDirectoryClick() = Unit
}

private val previewUploadFileFilter = OperationFileFilter(
    showCompleted = true,
    showPending = true,
    showFailed = true,
    onToggleCompleted = {},
    onTogglePending = {},
    onToggleFailed = {},
)

private val previewUploadFiles = listOf(
    OperationFileRow(
        key = "1",
        fileName = "photo1.jpg",
        sourcePath = null,
        destinationPath = "/storage/smb/backup/photo1.jpg",
        status = OperationFileStatus.COMPLETED,
        errorMessage = null,
    ),
    OperationFileRow(
        key = "2",
        fileName = "photo2.jpg",
        sourcePath = null,
        destinationPath = "/storage/smb/backup/photo2.jpg",
        status = OperationFileStatus.FAILED,
        errorMessage = "Connection timed out",
    ),
)

@Preview(showBackground = true)
@Composable
private fun UploadDetailScreenUploadingPreview() {
    FolderViewerTheme(dynamicColor = false, darkTheme = false) {
        UploadDetailScreen(
            uiState = UploadDetailUiState(
                name = "test_file.txt",
                isFolder = false,
                displayPath = "/storage/smb/documents",
                storageName = "NAS",
                uploadStatus = UploadDetailUiState.UploadStatus.UPLOADING,
                errorMessage = null,
                errorCause = null,
                progressText = null,
                progress = null,
                currentUploadFile = null,
                files = previewUploadFiles,
                fileFilter = previewUploadFileFilter,
                callbacks = previewCallbacks,
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun UploadDetailScreenFolderUploadingPreview() {
    FolderViewerTheme(dynamicColor = false, darkTheme = false) {
        UploadDetailScreen(
            uiState = UploadDetailUiState(
                name = "photos",
                isFolder = true,
                displayPath = "/storage/smb/backup",
                storageName = "NAS",
                uploadStatus = UploadDetailUiState.UploadStatus.UPLOADING,
                errorMessage = null,
                errorCause = null,
                progressText = "50.0MB/200.0MB",
                progress = 0.25f,
                currentUploadFile = UploadDetailUiState.CurrentUploadFile(
                    name = "photo2.jpg",
                    progressText = "25.0MB/75.0MB",
                    progress = 0.33f,
                ),
                files = previewUploadFiles,
                fileFilter = previewUploadFileFilter,
                callbacks = previewCallbacks,
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun UploadDetailScreenErrorPreview() {
    FolderViewerTheme(dynamicColor = false, darkTheme = false) {
        UploadDetailScreen(
            uiState = UploadDetailUiState(
                name = "test_file.txt",
                isFolder = false,
                displayPath = "/storage/smb/documents",
                storageName = "NAS",
                uploadStatus = UploadDetailUiState.UploadStatus.FAILED,
                errorMessage = "Connection timed out",
                errorCause = "java.net.SocketTimeoutException: connect timed out",
                progressText = null,
                progress = null,
                currentUploadFile = null,
                files = previewUploadFiles,
                fileFilter = previewUploadFileFilter,
                callbacks = previewCallbacks,
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun UploadDetailScreenSuccessPreview() {
    FolderViewerTheme(dynamicColor = false, darkTheme = false) {
        UploadDetailScreen(
            uiState = UploadDetailUiState(
                name = "photos",
                isFolder = true,
                displayPath = "/storage/smb/backup",
                storageName = "SharePoint",
                uploadStatus = UploadDetailUiState.UploadStatus.SUCCEEDED,
                errorMessage = null,
                errorCause = null,
                progressText = null,
                progress = null,
                currentUploadFile = null,
                files = previewUploadFiles,
                fileFilter = previewUploadFileFilter,
                callbacks = previewCallbacks,
            ),
        )
    }
}
