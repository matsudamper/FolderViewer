package net.matsudamper.folderviewer.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import net.matsudamper.folderviewer.ui.R
import net.matsudamper.folderviewer.ui.browser.FileBrowserUiState
import net.matsudamper.folderviewer.ui.browser.FileMediumListItem
import net.matsudamper.folderviewer.ui.theme.FolderViewerTheme
import net.matsudamper.folderviewer.ui.theme.MyTopAppBarDefaults
import net.matsudamper.folderviewer.ui.util.showDismissibleSnackbar

@Composable
fun FileSearchScreen(
    uiState: FileSearchUiState,
    uiEvent: Flow<FileSearchUiEvent>,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        uiState.callbacks.onBack()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiEvent) {
        uiEvent.collect { event ->
            when (event) {
                is FileSearchUiEvent.ShowSnackbar -> {
                    snackbarHostState.showDismissibleSnackbar(event.message)
                }
            }
        }
    }

    val queryFocusRequester = remember { FocusRequester() }
    var initialFocusRequested by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!initialFocusRequested) {
            initialFocusRequested = true
            queryFocusRequester.requestFocus()
        }
    }

    FileSearchScreenContent(
        modifier = modifier,
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        queryFocusRequester = queryFocusRequester,
    )
}

@Composable
private fun FileSearchScreenContent(
    uiState: FileSearchUiState,
    snackbarHostState: SnackbarHostState,
    queryFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            FileSearchTopBar(
                query = uiState.query,
                visibleClearQueryButton = uiState.visibleClearQueryButton,
                queryFocusRequester = queryFocusRequester,
                onBack = uiState.callbacks::onBack,
                onQueryChange = uiState.callbacks::onQueryChange,
                onClearQueryClick = uiState.callbacks::onClearQueryClick,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            FileSearchBody(
                contentState = uiState.contentState,
                contentPadding = innerPadding,
            )
            if (uiState.visibleSearchingProgress) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = innerPadding.calculateTopPadding())
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileSearchTopBar(
    query: String,
    visibleClearQueryButton: Boolean,
    queryFocusRequester: FocusRequester,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearQueryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    TopAppBar(
        modifier = modifier,
        colors = MyTopAppBarDefaults.topAppBarColors(),
        title = {
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(queryFocusRequester),
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.file_search_query_placeholder),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        actions = {
            if (visibleClearQueryButton) {
                IconButton(
                    onClick = {
                        onClearQueryClick()
                        queryFocusRequester.requestFocus()
                    },
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = stringResource(R.string.file_search_clear_query),
                    )
                }
            }
        },
    )
}

@Composable
private fun FileSearchBody(
    contentState: FileSearchUiState.ContentState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    when (contentState) {
        is FileSearchUiState.ContentState.Guide -> {
            FileSearchMessage(
                modifier = modifier,
                text = stringResource(R.string.file_search_guide, contentState.searchTargetName),
                contentPadding = contentPadding,
            )
        }

        is FileSearchUiState.ContentState.Searching -> Unit

        is FileSearchUiState.ContentState.NotFound -> {
            FileSearchMessage(
                modifier = modifier,
                text = stringResource(R.string.file_search_not_found),
                contentPadding = contentPadding,
            )
        }

        is FileSearchUiState.ContentState.Error -> {
            FileSearchMessage(
                modifier = modifier,
                text = stringResource(R.string.file_search_error),
                contentPadding = contentPadding,
            )
        }

        is FileSearchUiState.ContentState.Found -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = contentPadding,
            ) {
                items(
                    items = contentState.files,
                    key = { it.key },
                ) { file ->
                    FileMediumListItem(
                        file = file,
                        textOverflow = TextOverflow.Ellipsis,
                        isSelectionMode = false,
                        isPasteMode = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun FileSearchMessage(
    text: String,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
@Preview
private fun FileSearchGuidePreview() {
    FileSearchPreviewContent(
        query = "",
        visibleSearchingProgress = false,
        contentState = FileSearchUiState.ContentState.Guide(searchTargetName = "ローカルストレージ/Download"),
    )
}

@Composable
@Preview
private fun FileSearchFoundPreview() {
    FileSearchPreviewContent(
        query = "旅行",
        visibleSearchingProgress = true,
        contentState = FileSearchUiState.ContentState.Found(
            files = listOf(
                previewFile(name = "旅行", isDirectory = true, parentDisplayPath = "ローカルストレージ"),
                previewFile(name = "旅行の予定.txt", isDirectory = false, parentDisplayPath = "ローカルストレージ/Documents"),
                previewFile(name = "2026_旅行_しおり.pdf", isDirectory = false, parentDisplayPath = "ローカルストレージ/Download/2026/夏"),
            ),
        ),
    )
}

@Composable
@Preview
private fun FileSearchNotFoundPreview() {
    FileSearchPreviewContent(
        query = "存在しない名前",
        visibleSearchingProgress = false,
        contentState = FileSearchUiState.ContentState.NotFound,
    )
}

@Composable
private fun FileSearchPreviewContent(
    query: String,
    visibleSearchingProgress: Boolean,
    contentState: FileSearchUiState.ContentState,
) {
    FolderViewerTheme {
        FileSearchScreenContent(
            uiState = FileSearchUiState(
                query = query,
                visibleClearQueryButton = query.isNotEmpty(),
                visibleSearchingProgress = visibleSearchingProgress,
                contentState = contentState,
                callbacks = object : FileSearchUiState.Callbacks {
                    override fun onBack() = Unit
                    override fun onQueryChange(query: String) = Unit
                    override fun onClearQueryClick() = Unit
                },
            ),
            snackbarHostState = remember { SnackbarHostState() },
            queryFocusRequester = remember { FocusRequester() },
        )
    }
}

private fun previewFile(
    name: String,
    isDirectory: Boolean,
    parentDisplayPath: String,
): FileBrowserUiState.UiFileItem.File {
    return FileBrowserUiState.UiFileItem.File(
        name = name,
        key = "$parentDisplayPath/$name",
        isDirectory = isDirectory,
        subText = parentDisplayPath,
        thumbnail = null,
        isSelected = false,
        isLastOpened = false,
        enabled = true,
        callbacks = object : FileBrowserUiState.UiFileItem.File.Callbacks {
            override fun onClick() = Unit
            override fun onLongClick() = Unit
            override fun onCheckedChange(checked: Boolean) = Unit
        },
    )
}
