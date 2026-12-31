package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.archive.ArchiveEngine
import com.example.data.archive.ArchivePasswordRequiredException
import com.example.data.db.ArchiveHistoryEntity
import com.example.data.db.HistoryDatabase
import com.example.data.model.ArchiveFormat
import com.example.data.model.ArchiveInspection
import com.example.data.model.CompressionLevel
import com.example.data.model.HistoryOperationType
import com.example.data.model.IntegrityReport
import com.example.data.model.OperationProgress
import com.example.data.model.OperationResult
import com.example.data.model.SelectedSourceItem
import com.example.data.model.SplitSizeOption
import com.example.service.ArchiveBackgroundCoordinator
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
    HOME("home"),
    CREATE("create"),
    FORMATS("formats"),
    SETTINGS("settings")
}

enum class InspectorEntryFilter {
    ALL,
    FOLDERS,
    FILES
}

enum class InspectorSortOrder(val labelRes: Int) {
    NAME_ASC(R.string.sort_name_asc),
    NAME_DESC(R.string.sort_name_desc),
    SIZE_DESC(R.string.sort_size_desc),
    SIZE_ASC(R.string.sort_size_asc),
    DATE_DESC(R.string.sort_date_desc),
    TYPE_ASC(R.string.sort_type_asc)
}

data class FilePreviewState(
    val file: java.io.File,
    val displayName: String,
    val sizeBytes: Long,
    val isImage: Boolean,
    val textContent: String? = null,
    val isTruncated: Boolean = false
)

sealed interface InspectorUiState {
    data object Closed : InspectorUiState
    data class Loading(val displayName: String) : InspectorUiState
    data class Ready(
        val inspection: ArchiveInspection,
        val currentFolderPath: String = "",
        val searchQuery: String = "",
        val selectedPaths: Set<String> = emptySet(),
        val entryFilter: InspectorEntryFilter = InspectorEntryFilter.ALL,
        val sortOrder: InspectorSortOrder = InspectorSortOrder.NAME_ASC,
        val isGridView: Boolean = false
    ) : InspectorUiState
    data class Error(val message: String) : InspectorUiState
}

data class PasswordPromptState(
    val displayName: String,
    val errorMessage: String? = null
)

private sealed interface PendingPasswordAction {
    data class Inspect(val uri: Uri) : PendingPasswordAction
    data class RequestExtractDest(val selectedPaths: Set<String>?) : PendingPasswordAction
    data class ExtractToTree(val treeUri: Uri, val selectedPaths: Set<String>?) : PendingPasswordAction
    data class ExtractAndShare(val selectedPaths: Set<String>?, val openSingleWith: Boolean) : PendingPasswordAction
    data object Verify : PendingPasswordAction
    data class Convert(val targetFormat: ArchiveFormat, val targetPassword: String?) : PendingPasswordAction
    data class PreviewEntry(val fullPath: String) : PendingPasswordAction
}

data class CreateUiState(
    val selectedItems: List<SelectedSourceItem> = emptyList(),
    val archiveName: String = "meu_pacote",
    val selectedFormat: ArchiveFormat = ArchiveFormat.ZIP,
    val compressionLevel: CompressionLevel = CompressionLevel.NORMAL,
    val password: String = "",
    val splitSizeOption: SplitSizeOption = SplitSizeOption.NONE
) {
    val totalSizeBytes: Long get() = selectedItems.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    val singleFileConflict: Boolean get() = !selectedFormat.supportsMultipleFiles && selectedItems.size > 1
    val supportsPassword: Boolean get() = selectedFormat == ArchiveFormat.ZIP
    val passwordFormatConflict: Boolean get() = password.isNotEmpty() && !supportsPassword
    val splitFormatConflict: Boolean get() = splitSizeOption != SplitSizeOption.NONE && selectedFormat != ArchiveFormat.ZIP
    val isSplitZipActive: Boolean get() = selectedFormat == ArchiveFormat.ZIP && splitSizeOption != SplitSizeOption.NONE
    val canBuild: Boolean
        get() = selectedItems.isNotEmpty() &&
            !singleFileConflict &&
            !passwordFormatConflict &&
            !splitFormatConflict &&
            archiveName.isNotBlank()
}

data class MainUiState(
    val activeTab: AppTab = AppTab.HOME,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val inspectorState: InspectorUiState = InspectorUiState.Closed,
    val createState: CreateUiState = CreateUiState(),
    val activeProgress: OperationProgress? = null,
    val operationResult: OperationResult? = null,
    val passwordPrompt: PasswordPromptState? = null,
    val integrityReport: IntegrityReport? = null,
    val showConvertDialog: Boolean = false,
    val filePreview: FilePreviewState? = null,
    val cacheSizeBytes: Long = 0L,
    val notificationsEnabled: Boolean = true
)

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data class ShareFiles(val files: List<java.io.File>, val title: String) : UiEvent
    data class OpenFileWith(val file: java.io.File) : UiEvent
    data class RequestExtractDestination(val selectedPaths: Set<String>?) : UiEvent
    data object RequestSplitZipDestination : UiEvent
    data object RequestNotificationPermissionIfNeeded : UiEvent
}

class ArchiveViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("zip_rar_ui_prefs", android.content.Context.MODE_PRIVATE)
    private val engine = ArchiveEngine(application)
    private val historyDao = HistoryDatabase.getInstance(application).archiveHistoryDao()

    private val _uiState = MutableStateFlow(
        MainUiState(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name)
            }.getOrDefault(ThemeMode.LIGHT)
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val recentHistory: StateFlow<List<ArchiveHistoryEntity>> = historyDao.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private var activeOperationJob: Job? = null
    private var inspectJob: Job? = null
    private var pendingExtractSelection: Set<String>? = null
    private var activeArchivePassword: String? = null
    private var pendingPasswordAction: PendingPasswordAction? = null

    init {
        ArchiveBackgroundCoordinator.initLifecycleTracking(application)
        refreshCacheSize()
        refreshNotificationsStatus()
    }

    fun refreshNotificationsStatus() {
        val enabled = ArchiveBackgroundCoordinator.hasNotificationPermission(getApplication())
        _uiState.update { it.copy(notificationsEnabled = enabled) }
    }

    private fun startBgTracking(title: String, isExtracting: Boolean) {
        ArchiveBackgroundCoordinator.startOperation(
            context = getApplication(),
            title = title,
            isExtracting = isExtracting,
            onCancel = ::cancelActiveOperation
        )
        _events.tryEmit(UiEvent.RequestNotificationPermissionIfNeeded)
    }

    private fun reportBgProgress(progress: OperationProgress) {
        _uiState.update { it.copy(activeProgress = progress) }
        ArchiveBackgroundCoordinator.updateProgress(getApplication(), progress)
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
        when (tab) {
            AppTab.HOME -> refreshCacheSize()
            AppTab.SETTINGS -> refreshNotificationsStatus()
            else -> Unit
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun cycleThemeMode() {
        val next = when (_uiState.value.themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.SYSTEM
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        setThemeMode(next)
    }

    fun openCreateWithFormat(format: ArchiveFormat) {
        _uiState.update {
            it.copy(
                activeTab = AppTab.CREATE,
                createState = it.createState.copy(selectedFormat = format)
            )
        }
    }

    fun openArchiveUri(uri: Uri, password: String? = null) {
        val ctx = getApplication<Application>()
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val name = FormatUtils.queryDisplayName(ctx, uri)
        if (password == null) {
            activeArchivePassword = null
        } else {
            activeArchivePassword = password
        }
        inspectJob?.cancel()
        _uiState.update { it.copy(inspectorState = InspectorUiState.Loading(name)) }

        inspectJob = viewModelScope.launch {
            try {
                val inspection = engine.inspectArchive(uri, password = password)
                _uiState.update {
                    it.copy(
                        inspectorState = InspectorUiState.Ready(inspection = inspection),
                        passwordPrompt = null
                    )
                }
                historyDao.insert(
                    ArchiveHistoryEntity(
                        fileName = inspection.displayName,
                        formatId = inspection.format.id,
                        operationType = HistoryOperationType.INSPECTED.name,
                        uriString = uri.toString(),
                        sizeBytes = inspection.archiveSizeBytes,
                        itemCount = inspection.fileCount,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (pe: ArchivePasswordRequiredException) {
                if (pe.wrongPassword) {
                    activeArchivePassword = null
                }
                pendingPasswordAction = PendingPasswordAction.Inspect(uri)
                _uiState.update {
                    it.copy(
                        inspectorState = InspectorUiState.Error(
                            ctx.getString(
                                if (pe.wrongPassword) R.string.password_dialog_wrong_error
                                else R.string.badge_encrypted
                            )
                        ),
                        passwordPrompt = PasswordPromptState(
                            displayName = name,
                            errorMessage = if (pe.wrongPassword) ctx.getString(R.string.password_dialog_wrong_error) else null
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        inspectorState = InspectorUiState.Error(
                            e.localizedMessage ?: ctx.getString(R.string.msg_invalid_archive)
                        )
                    )
                }
            }
        }
    }

    fun closeInspector() {
        inspectJob?.cancel()
        activeArchivePassword = null
        pendingPasswordAction = null
        _uiState.update { it.copy(inspectorState = InspectorUiState.Closed, passwordPrompt = null) }
    }

    fun submitPassword(password: String) {
        val ctx = getApplication<Application>()
        if (password.isEmpty()) {
            _uiState.update { state ->
                val prompt = state.passwordPrompt ?: return@update state
                state.copy(
                    passwordPrompt = prompt.copy(
                        errorMessage = ctx.getString(R.string.password_dialog_empty_error)
                    )
                )
            }
            return
        }
        val action = pendingPasswordAction
        pendingPasswordAction = null
        activeArchivePassword = password
        _uiState.update { it.copy(passwordPrompt = null) }

        when (action) {
            is PendingPasswordAction.Inspect -> openArchiveUri(action.uri, password = password)
            is PendingPasswordAction.RequestExtractDest -> {
                pendingExtractSelection = action.selectedPaths
                _events.tryEmit(UiEvent.RequestExtractDestination(action.selectedPaths))
            }
            is PendingPasswordAction.ExtractToTree -> {
                pendingExtractSelection = action.selectedPaths
                extractToDestinationTree(action.treeUri, overridePassword = password)
            }
            is PendingPasswordAction.ExtractAndShare -> {
                extractAndShare(
                    selectedPaths = action.selectedPaths,
                    openSingleWith = action.openSingleWith,
                    overridePassword = password
                )
            }
            is PendingPasswordAction.Verify -> verifyActiveArchive(overridePassword = password)
            is PendingPasswordAction.Convert -> convertActiveArchive(
                targetFormat = action.targetFormat,
                targetPassword = action.targetPassword,
                overrideSourcePassword = password
            )
            is PendingPasswordAction.PreviewEntry -> previewOrOpenEntry(
                fullPath = action.fullPath,
                overridePassword = password
            )
            null -> Unit
        }
    }

    fun dismissPasswordPrompt() {
        pendingPasswordAction = null
        _uiState.update { it.copy(passwordPrompt = null) }
    }

    fun navigateInspectorFolder(folderPath: String) {
        _uiState.update { state ->
            val ready = state.inspectorState as? InspectorUiState.Ready ?: return@update state
            state.copy(inspectorState = ready.copy(currentFolderPath = folderPath))
        }
    }

    fun navigateInspectorUp(): Boolean {
        val ready = _uiState.value.inspectorState as? InspectorUiState.Ready ?: return false
        if (ready.currentFolderPath.isEmpty()) return false
        val parent = FormatUtils.parentDirOf(ready.currentFolderPath)
        navigateInspectorFolder(parent)
        return true
    }

    fun updateInspectorSearch(query: String) {
        _uiState.update { state ->
            val ready = state.inspectorState as? InspectorUiState.Ready ?: return@update state
            state.copy(inspectorState = ready.copy(searchQuery = query))
        }
    }

    fun setInspectorFilter(filter: InspectorEntryFilter) {
        _uiState.update { state ->
            val ready = state.inspectorState as? InspectorUiState.Ready ?: return@update state
            state.copy(inspectorState = ready.copy(entryFilter = filter))
        }
    }

    fun setInspectorSortOrder(sortOrder: InspectorSortOrder) {
        _uiState.update { state ->
            val ready = state.inspectorState as? InspectorUiState.Ready ?: return@update state
            state.copy(inspectorState = ready.copy(sortOrder = sortOrder))
        }
    }

    fun toggleInspectorViewMode() {
        _uiState.update { state ->
            val ready = state.inspectorState as? InspectorUiState.Ready ?: return@update state
            state.copy(inspectorState = ready.copy(isGridView = !ready.isGridView))
        }
    }

    fun toggleEntrySelection(fullPath: String) {
        _uiState.update { state ->
            val ready = state.inspectorState as? InspectorUiState.Ready ?: return@update state
            val updated = ready.selectedPaths.toMutableSet().apply {
                if (!add(fullPath)) remove(fullPath)
            }
            state.copy(inspectorState = ready.copy(selectedPaths = updated))
        }
    }

    fun selectAllVisibleEntries(paths: List<String>) {
        _uiState.update { state ->
            val ready = state.inspectorState as? InspectorUiState.Ready ?: return@update state
            val updated = ready.selectedPaths + paths
            state.copy(inspectorState = ready.copy(selectedPaths = updated))
        }
    }

    fun clearEntrySelection() {
        _uiState.update { state ->
            val ready = state.inspectorState as? InspectorUiState.Ready ?: return@update state
            state.copy(inspectorState = ready.copy(selectedPaths = emptySet()))
        }
    }

    fun requestExtractToFolder(selectedOnly: Boolean) {
        val ready = _uiState.value.inspectorState as? InspectorUiState.Ready ?: return
        val selection = if (selectedOnly && ready.selectedPaths.isNotEmpty()) ready.selectedPaths else null
        if (ready.inspection.isEncrypted && activeArchivePassword.isNullOrEmpty()) {
            pendingPasswordAction = PendingPasswordAction.RequestExtractDest(selection)
            _uiState.update {
                it.copy(passwordPrompt = PasswordPromptState(displayName = ready.inspection.displayName))
            }
            return
        }
        pendingExtractSelection = selection
        _events.tryEmit(UiEvent.RequestExtractDestination(selection))
    }

    fun extractToDestinationTree(treeUri: Uri, overridePassword: String? = null) {
        val ready = _uiState.value.inspectorState as? InspectorUiState.Ready ?: return
        val selection = pendingExtractSelection
        val ctx = getApplication<Application>()
        val started = System.currentTimeMillis()
        val destName = FormatUtils.queryDisplayName(ctx, treeUri)
        val passwordToUse = overridePassword ?: activeArchivePassword

        activeOperationJob?.cancel()
        startBgTracking(ctx.getString(R.string.progress_extracting), isExtracting = true)
        activeOperationJob = viewModelScope.launch {
            var keepSelectionForRetry = false
            try {
                val count = engine.extractToTreeUri(
                    inspection = ready.inspection,
                    treeUri = treeUri,
                    selectedPaths = selection,
                    password = passwordToUse,
                    onProgress = ::reportBgProgress
                )
                val elapsed = System.currentTimeMillis() - started
                val extractedBytes = if (selection.isNullOrEmpty()) {
                    ready.inspection.totalUncompressedBytes
                } else {
                    ready.inspection.entries
                        .filter { entry ->
                            !entry.isDirectory && (
                                selection.contains(entry.fullPath) ||
                                    selection.any { sel -> entry.fullPath.startsWith("$sel/") }
                                )
                        }
                        .sumOf { it.sizeBytes.coerceAtLeast(0L) }
                }
                historyDao.insert(
                    ArchiveHistoryEntity(
                        fileName = ready.inspection.displayName,
                        formatId = ready.inspection.format.id,
                        operationType = HistoryOperationType.EXTRACTED.name,
                        uriString = ready.inspection.sourceUri.toString(),
                        sizeBytes = extractedBytes,
                        itemCount = count,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.result_extract_title),
                    body = ctx.getString(R.string.notif_done_extract_body, destName, count)
                )
                _uiState.update {
                    it.copy(
                        activeProgress = null,
                        inspectorState = ready.copy(selectedPaths = emptySet()),
                        operationResult = OperationResult(
                            isExtraction = true,
                            title = ctx.getString(R.string.result_extract_title),
                            itemCount = count,
                            outputSizeBytes = extractedBytes,
                            elapsedMillis = elapsed,
                            destinationLabel = destName
                        )
                    )
                }
            } catch (_: CancellationException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (pe: ArchivePasswordRequiredException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                keepSelectionForRetry = true
                if (pe.wrongPassword) activeArchivePassword = null
                pendingPasswordAction = PendingPasswordAction.ExtractToTree(treeUri, selection)
                _uiState.update {
                    it.copy(
                        activeProgress = null,
                        passwordPrompt = PasswordPromptState(
                            displayName = ready.inspection.displayName,
                            errorMessage = if (pe.wrongPassword) ctx.getString(R.string.password_dialog_wrong_error) else null
                        )
                    )
                }
            } catch (e: Exception) {
                val errMsg = ctx.getString(
                    R.string.msg_error_generic,
                    e.localizedMessage ?: ctx.getString(R.string.msg_extract_failed)
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.notif_done_error_title),
                    body = errMsg,
                    isError = true
                )
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(errMsg))
            } finally {
                if (!keepSelectionForRetry) {
                    pendingExtractSelection = null
                }
            }
        }
    }

    fun extractAndShare(
        selectedPaths: Set<String>?,
        openSingleWith: Boolean = false,
        overridePassword: String? = null
    ) {
        val ready = _uiState.value.inspectorState as? InspectorUiState.Ready ?: return
        val ctx = getApplication<Application>()
        val started = System.currentTimeMillis()
        val passwordToUse = overridePassword ?: activeArchivePassword

        if (ready.inspection.isEncrypted && passwordToUse.isNullOrEmpty()) {
            pendingPasswordAction = PendingPasswordAction.ExtractAndShare(selectedPaths, openSingleWith)
            _uiState.update {
                it.copy(passwordPrompt = PasswordPromptState(displayName = ready.inspection.displayName))
            }
            return
        }

        activeOperationJob?.cancel()
        startBgTracking(ctx.getString(R.string.progress_extracting), isExtracting = true)
        activeOperationJob = viewModelScope.launch {
            try {
                val files = engine.extractToCache(
                    inspection = ready.inspection,
                    selectedPaths = selectedPaths,
                    password = passwordToUse,
                    onProgress = ::reportBgProgress
                )
                val totalBytes = files.sumOf { it.length() }
                val elapsed = System.currentTimeMillis() - started
                _uiState.update { it.copy(activeProgress = null) }

                if (files.isEmpty()) {
                    ArchiveBackgroundCoordinator.stopOperation(ctx)
                    _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_no_files_to_extract)))
                    return@launch
                }

                historyDao.insert(
                    ArchiveHistoryEntity(
                        fileName = ready.inspection.displayName,
                        formatId = ready.inspection.format.id,
                        operationType = HistoryOperationType.EXTRACTED.name,
                        uriString = ready.inspection.sourceUri.toString(),
                        sizeBytes = totalBytes,
                        itemCount = files.size,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.result_extract_title),
                    body = ctx.getString(R.string.notif_done_extract_body, ready.inspection.displayName, files.size)
                )

                if (openSingleWith && files.size == 1) {
                    _events.tryEmit(UiEvent.OpenFileWith(files.first()))
                } else if (openSingleWith.not() && selectedPaths != null) {
                    _events.tryEmit(UiEvent.ShareFiles(files, ctx.getString(R.string.inspector_share)))
                } else {
                    _uiState.update {
                        it.copy(
                            operationResult = OperationResult(
                                isExtraction = true,
                                title = ctx.getString(R.string.result_extract_title),
                                itemCount = files.size,
                                outputSizeBytes = totalBytes,
                                elapsedMillis = elapsed,
                                destinationLabel = ctx.getString(R.string.msg_temp_ready_to_share),
                                shareableFiles = files
                            )
                        )
                    }
                }
            } catch (_: CancellationException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (pe: ArchivePasswordRequiredException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                if (pe.wrongPassword) activeArchivePassword = null
                pendingPasswordAction = PendingPasswordAction.ExtractAndShare(selectedPaths, openSingleWith)
                _uiState.update {
                    it.copy(
                        activeProgress = null,
                        passwordPrompt = PasswordPromptState(
                            displayName = ready.inspection.displayName,
                            errorMessage = if (pe.wrongPassword) ctx.getString(R.string.password_dialog_wrong_error) else null
                        )
                    )
                }
            } catch (e: Exception) {
                val errMsg = ctx.getString(
                    R.string.msg_error_generic,
                    e.localizedMessage ?: ctx.getString(R.string.msg_extract_error)
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.notif_done_error_title),
                    body = errMsg,
                    isError = true
                )
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(errMsg))
            }
        }
    }

    // --- Create Archive Builder ---

    fun addSourceUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        val newItems = uris.map { uri ->
            SelectedSourceItem(
                uri = uri,
                relativeName = FormatUtils.sanitizeEntryPath(FormatUtils.queryDisplayName(ctx, uri)).ifBlank { "arquivo" },
                sizeBytes = FormatUtils.querySizeBytes(ctx, uri).coerceAtLeast(0L),
                mimeType = runCatching { ctx.contentResolver.getType(uri) }.getOrNull()
            )
        }
        _uiState.update { state ->
            val usedNames = state.createState.selectedItems.mapTo(mutableSetOf()) { it.relativeName.lowercase() }
            val existingUris = state.createState.selectedItems.mapTo(mutableSetOf()) { it.uri }
            val dedupedNew = newItems
                .filter { existingUris.add(it.uri) }
                .map { item ->
                    item.copy(relativeName = FormatUtils.deduplicateRelativeName(item.relativeName, usedNames))
                }
            val merged = state.createState.selectedItems + dedupedNew
            val suggestedName = if (state.createState.selectedItems.isEmpty() && merged.size == 1) {
                merged.first().relativeName.substringBeforeLast('.').ifBlank { "meu_pacote" }
            } else {
                state.createState.archiveName
            }
            state.copy(
                activeTab = AppTab.CREATE,
                createState = state.createState.copy(selectedItems = merged, archiveName = suggestedName)
            )
        }
    }

    fun addSourceFolder(treeUri: Uri) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val items = engine.collectFolderItems(treeUri)
            if (items.isEmpty()) {
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_empty_folder)))
                return@launch
            }
            val folderName = FormatUtils.queryDisplayName(ctx, treeUri).ifBlank { "pasta_compactada" }
            _uiState.update { state ->
                val usedNames = state.createState.selectedItems.mapTo(mutableSetOf()) { it.relativeName.lowercase() }
                val existingUris = state.createState.selectedItems.mapTo(mutableSetOf()) { it.uri }
                val dedupedNew = items
                    .filter { existingUris.add(it.uri) }
                    .map { item ->
                        item.copy(relativeName = FormatUtils.deduplicateRelativeName(item.relativeName, usedNames))
                    }
                val merged = state.createState.selectedItems + dedupedNew
                state.copy(
                    activeTab = AppTab.CREATE,
                    createState = state.createState.copy(
                        selectedItems = merged,
                        archiveName = if (state.createState.selectedItems.isEmpty()) folderName else state.createState.archiveName
                    )
                )
            }
        }
    }

    fun removeSourceItem(uri: Uri) {
        _uiState.update { state ->
            state.copy(
                createState = state.createState.copy(
                    selectedItems = state.createState.selectedItems.filterNot { it.uri == uri }
                )
            )
        }
    }

    fun clearSourceItems() {
        _uiState.update { state ->
            state.copy(createState = state.createState.copy(selectedItems = emptyList()))
        }
    }

    fun updateArchiveName(name: String) {
        _uiState.update { state ->
            state.copy(createState = state.createState.copy(archiveName = name))
        }
    }

    fun selectCreateFormat(format: ArchiveFormat) {
        _uiState.update { state ->
            state.copy(createState = state.createState.copy(selectedFormat = format))
        }
    }

    fun selectCompressionLevel(level: CompressionLevel) {
        _uiState.update { state ->
            state.copy(createState = state.createState.copy(compressionLevel = level))
        }
    }

    fun updateCreatePassword(password: String) {
        _uiState.update { state ->
            state.copy(createState = state.createState.copy(password = password))
        }
    }

    fun selectSplitSizeOption(option: SplitSizeOption) {
        _uiState.update { state ->
            state.copy(createState = state.createState.copy(splitSizeOption = option))
        }
    }

    fun requestSaveArchive(): Boolean {
        val cs = _uiState.value.createState
        if (!cs.canBuild) return false
        return if (cs.isSplitZipActive) {
            _events.tryEmit(UiEvent.RequestSplitZipDestination)
            true
        } else {
            false
        }
    }

    fun suggestedOutputFileName(): String {
        val cs = _uiState.value.createState
        val base = cs.archiveName.trim().ifBlank { "meu_pacote" }
        val ext = cs.selectedFormat.primaryExtension
        return if (base.lowercase().endsWith(".$ext")) base else "$base.$ext"
    }

    fun createArchiveToUri(outputUri: Uri) {
        val cs = _uiState.value.createState
        if (!cs.canBuild) return
        val ctx = getApplication<Application>()
        val started = System.currentTimeMillis()
        val displayName = FormatUtils.queryDisplayName(ctx, outputUri)

        activeOperationJob?.cancel()
        startBgTracking(ctx.getString(R.string.progress_compressing), isExtracting = false)
        activeOperationJob = viewModelScope.launch {
            try {
                val outputSize = engine.createArchiveToUri(
                    items = cs.selectedItems,
                    outputUri = outputUri,
                    format = cs.selectedFormat,
                    level = cs.compressionLevel,
                    password = cs.password.ifEmpty { null },
                    onProgress = ::reportBgProgress
                )
                val elapsed = System.currentTimeMillis() - started
                historyDao.insert(
                    ArchiveHistoryEntity(
                        fileName = displayName,
                        formatId = cs.selectedFormat.id,
                        operationType = HistoryOperationType.CREATED.name,
                        uriString = outputUri.toString(),
                        sizeBytes = outputSize,
                        itemCount = cs.selectedItems.size,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.result_compress_title),
                    body = ctx.getString(R.string.notif_done_compress_body, displayName, FormatUtils.formatBytes(outputSize))
                )
                _uiState.update {
                    it.copy(
                        activeProgress = null,
                        operationResult = OperationResult(
                            isExtraction = false,
                            title = ctx.getString(R.string.result_compress_title),
                            itemCount = cs.selectedItems.size,
                            outputSizeBytes = outputSize,
                            elapsedMillis = elapsed,
                            destinationLabel = displayName
                        )
                    )
                }
            } catch (_: CancellationException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (e: Exception) {
                val errMsg = ctx.getString(
                    R.string.msg_error_generic,
                    e.localizedMessage ?: ctx.getString(R.string.msg_compress_failed)
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.notif_done_error_title),
                    body = errMsg,
                    isError = true
                )
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(errMsg))
            }
        }
    }

    fun createSplitZipToTreeUri(treeUri: Uri) {
        val cs = _uiState.value.createState
        if (!cs.canBuild || !cs.isSplitZipActive) return
        val ctx = getApplication<Application>()
        val started = System.currentTimeMillis()
        val destName = FormatUtils.queryDisplayName(ctx, treeUri)

        activeOperationJob?.cancel()
        startBgTracking(ctx.getString(R.string.progress_compressing), isExtracting = false)
        activeOperationJob = viewModelScope.launch {
            try {
                val (savedNames, totalSize) = engine.createSplitZipToTreeUri(
                    items = cs.selectedItems,
                    treeUri = treeUri,
                    archiveName = cs.archiveName,
                    level = cs.compressionLevel,
                    password = cs.password.ifEmpty { null },
                    splitLengthBytes = cs.splitSizeOption.bytes,
                    onProgress = ::reportBgProgress
                )
                val elapsed = System.currentTimeMillis() - started
                refreshCacheSize()
                val label = "$destName (${savedNames.size} partes)"
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.result_compress_title),
                    body = ctx.getString(R.string.notif_done_compress_body, label, FormatUtils.formatBytes(totalSize))
                )
                _uiState.update {
                    it.copy(
                        activeProgress = null,
                        operationResult = OperationResult(
                            isExtraction = false,
                            title = ctx.getString(R.string.result_compress_title),
                            itemCount = savedNames.size,
                            outputSizeBytes = totalSize,
                            elapsedMillis = elapsed,
                            destinationLabel = label
                        )
                    )
                }
            } catch (_: CancellationException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (e: Exception) {
                val errMsg = ctx.getString(
                    R.string.msg_error_generic,
                    e.localizedMessage ?: ctx.getString(R.string.msg_compress_failed)
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.notif_done_error_title),
                    body = errMsg,
                    isError = true
                )
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(errMsg))
            }
        }
    }

    fun createAndShareArchive() {
        val cs = _uiState.value.createState
        if (!cs.canBuild) return
        val ctx = getApplication<Application>()
        val started = System.currentTimeMillis()

        activeOperationJob?.cancel()
        startBgTracking(ctx.getString(R.string.progress_compressing), isExtracting = false)
        activeOperationJob = viewModelScope.launch {
            try {
                if (cs.isSplitZipActive) {
                    val parts = engine.createSplitZipInCache(
                        items = cs.selectedItems,
                        archiveName = cs.archiveName,
                        level = cs.compressionLevel,
                        password = cs.password.ifEmpty { null },
                        splitLengthBytes = cs.splitSizeOption.bytes,
                        onProgress = ::reportBgProgress
                    )
                    val elapsed = System.currentTimeMillis() - started
                    val totalSize = parts.sumOf { it.length() }
                    val mainFile = parts.firstOrNull { it.name.lowercase().endsWith(".zip") } ?: parts.first()
                    refreshCacheSize()
                    val label = "${mainFile.name} (${parts.size} partes)"
                    ArchiveBackgroundCoordinator.completeOperation(
                        context = ctx,
                        title = ctx.getString(R.string.result_compress_title),
                        body = ctx.getString(R.string.notif_done_compress_body, label, FormatUtils.formatBytes(totalSize))
                    )
                    _uiState.update {
                        it.copy(
                            activeProgress = null,
                            operationResult = OperationResult(
                                isExtraction = false,
                                title = ctx.getString(R.string.result_compress_title),
                                itemCount = parts.size,
                                outputSizeBytes = totalSize,
                                elapsedMillis = elapsed,
                                destinationLabel = label,
                                shareableFiles = parts,
                                primaryArchiveFile = mainFile
                            )
                        )
                    }
                } else {
                    val archiveFile = engine.createArchiveInCache(
                        items = cs.selectedItems,
                        archiveName = cs.archiveName,
                        format = cs.selectedFormat,
                        level = cs.compressionLevel,
                        password = cs.password.ifEmpty { null },
                        onProgress = ::reportBgProgress
                    )
                    val elapsed = System.currentTimeMillis() - started
                    historyDao.insert(
                        ArchiveHistoryEntity(
                            fileName = archiveFile.name,
                            formatId = cs.selectedFormat.id,
                            operationType = HistoryOperationType.CREATED.name,
                            uriString = Uri.fromFile(archiveFile).toString(),
                            sizeBytes = archiveFile.length(),
                            itemCount = cs.selectedItems.size,
                            timestampMillis = System.currentTimeMillis()
                        )
                    )
                    refreshCacheSize()
                    ArchiveBackgroundCoordinator.completeOperation(
                        context = ctx,
                        title = ctx.getString(R.string.result_compress_title),
                        body = ctx.getString(
                            R.string.notif_done_compress_body,
                            archiveFile.name,
                            FormatUtils.formatBytes(archiveFile.length())
                        )
                    )
                    _uiState.update {
                        it.copy(
                            activeProgress = null,
                            operationResult = OperationResult(
                                isExtraction = false,
                                title = ctx.getString(R.string.result_compress_title),
                                itemCount = cs.selectedItems.size,
                                outputSizeBytes = archiveFile.length(),
                                elapsedMillis = elapsed,
                                destinationLabel = archiveFile.name,
                                shareableFiles = listOf(archiveFile),
                                primaryArchiveFile = archiveFile
                            )
                        )
                    }
                }
            } catch (_: CancellationException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (e: Exception) {
                val errMsg = ctx.getString(
                    R.string.msg_error_generic,
                    e.localizedMessage ?: ctx.getString(R.string.msg_compress_failed)
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.notif_done_error_title),
                    body = errMsg,
                    isError = true
                )
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(errMsg))
            }
        }
    }

    fun cancelActiveOperation() {
        activeOperationJob?.cancel()
        ArchiveBackgroundCoordinator.stopOperation(getApplication())
        _uiState.update { it.copy(activeProgress = null) }
    }

    fun dismissResult() {
        _uiState.update { it.copy(operationResult = null) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyDao.clearAll()
            _events.tryEmit(UiEvent.ShowMessage(getApplication<Application>().getString(R.string.msg_history_cleared)))
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            historyDao.deleteById(id)
        }
    }

    // --- Integrity Verification ---

    fun verifyActiveArchive(overridePassword: String? = null) {
        val ready = _uiState.value.inspectorState as? InspectorUiState.Ready ?: return
        val ctx = getApplication<Application>()
        val passwordToUse = overridePassword ?: activeArchivePassword
        if (ready.inspection.isEncrypted && passwordToUse.isNullOrEmpty()) {
            pendingPasswordAction = PendingPasswordAction.Verify
            _uiState.update {
                it.copy(passwordPrompt = PasswordPromptState(displayName = ready.inspection.displayName))
            }
            return
        }
        activeOperationJob?.cancel()
        startBgTracking(ctx.getString(R.string.progress_verifying), isExtracting = true)
        activeOperationJob = viewModelScope.launch {
            try {
                val report = engine.verifyIntegrity(
                    inspection = ready.inspection,
                    password = passwordToUse,
                    statusLabel = ctx.getString(R.string.progress_verifying),
                    onProgress = ::reportBgProgress
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(
                        if (report.ok) R.string.inspector_verify_title_ok
                        else R.string.inspector_verify_title_fail
                    ),
                    body = if (report.ok) {
                        ctx.getString(R.string.inspector_verify_body_ok, report.displayName)
                    } else {
                        ctx.getString(R.string.inspector_verify_body_fail, report.displayName, report.errorMessage.orEmpty())
                    },
                    isError = !report.ok
                )
                _uiState.update { it.copy(activeProgress = null, integrityReport = report) }
            } catch (_: CancellationException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (pe: ArchivePasswordRequiredException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                if (pe.wrongPassword) activeArchivePassword = null
                pendingPasswordAction = PendingPasswordAction.Verify
                _uiState.update {
                    it.copy(
                        activeProgress = null,
                        passwordPrompt = PasswordPromptState(
                            displayName = ready.inspection.displayName,
                            errorMessage = if (pe.wrongPassword) ctx.getString(R.string.password_dialog_wrong_error) else null
                        )
                    )
                }
            } catch (e: Exception) {
                val errMsg = ctx.getString(
                    R.string.msg_error_generic,
                    e.localizedMessage ?: ctx.getString(R.string.msg_extract_failed)
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.notif_done_error_title),
                    body = errMsg,
                    isError = true
                )
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(errMsg))
            }
        }
    }

    fun dismissIntegrityReport() {
        _uiState.update { it.copy(integrityReport = null) }
    }

    // --- Format Converter ---

    fun openConvertDialog() {
        _uiState.update { it.copy(showConvertDialog = true) }
    }

    fun dismissConvertDialog() {
        _uiState.update { it.copy(showConvertDialog = false) }
    }

    fun convertActiveArchive(
        targetFormat: ArchiveFormat,
        targetPassword: String?,
        overrideSourcePassword: String? = null
    ) {
        val ready = _uiState.value.inspectorState as? InspectorUiState.Ready ?: return
        val ctx = getApplication<Application>()
        val sourcePassword = overrideSourcePassword ?: activeArchivePassword
        _uiState.update { it.copy(showConvertDialog = false) }

        if (ready.inspection.isEncrypted && sourcePassword.isNullOrEmpty()) {
            pendingPasswordAction = PendingPasswordAction.Convert(targetFormat, targetPassword)
            _uiState.update {
                it.copy(passwordPrompt = PasswordPromptState(displayName = ready.inspection.displayName))
            }
            return
        }

        val started = System.currentTimeMillis()
        activeOperationJob?.cancel()
        startBgTracking(ctx.getString(R.string.progress_converting), isExtracting = false)
        activeOperationJob = viewModelScope.launch {
            try {
                val outputFile = engine.convertArchiveToCache(
                    inspection = ready.inspection,
                    targetFormat = targetFormat,
                    sourcePassword = sourcePassword,
                    targetPassword = targetPassword,
                    statusLabel = ctx.getString(R.string.progress_converting),
                    onProgress = ::reportBgProgress
                )
                val elapsed = System.currentTimeMillis() - started
                historyDao.insert(
                    ArchiveHistoryEntity(
                        fileName = outputFile.name,
                        formatId = targetFormat.id,
                        operationType = HistoryOperationType.CREATED.name,
                        uriString = Uri.fromFile(outputFile).toString(),
                        sizeBytes = outputFile.length(),
                        itemCount = ready.inspection.fileCount,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
                refreshCacheSize()
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.result_convert_title),
                    body = ctx.getString(
                        R.string.notif_done_compress_body,
                        outputFile.name,
                        FormatUtils.formatBytes(outputFile.length())
                    )
                )
                _uiState.update {
                    it.copy(
                        activeProgress = null,
                        operationResult = OperationResult(
                            isExtraction = false,
                            title = ctx.getString(R.string.result_convert_title),
                            itemCount = ready.inspection.fileCount,
                            outputSizeBytes = outputFile.length(),
                            elapsedMillis = elapsed,
                            destinationLabel = outputFile.name,
                            shareableFiles = listOf(outputFile),
                            primaryArchiveFile = outputFile
                        )
                    )
                }
            } catch (_: CancellationException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (pe: ArchivePasswordRequiredException) {
                ArchiveBackgroundCoordinator.stopOperation(ctx)
                if (pe.wrongPassword) activeArchivePassword = null
                pendingPasswordAction = PendingPasswordAction.Convert(targetFormat, targetPassword)
                _uiState.update {
                    it.copy(
                        activeProgress = null,
                        passwordPrompt = PasswordPromptState(
                            displayName = ready.inspection.displayName,
                            errorMessage = if (pe.wrongPassword) ctx.getString(R.string.password_dialog_wrong_error) else null
                        )
                    )
                }
            } catch (e: Exception) {
                val errMsg = ctx.getString(
                    R.string.msg_error_generic,
                    e.localizedMessage ?: ctx.getString(R.string.msg_compress_failed)
                )
                ArchiveBackgroundCoordinator.completeOperation(
                    context = ctx,
                    title = ctx.getString(R.string.notif_done_error_title),
                    body = errMsg,
                    isError = true
                )
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(errMsg))
            }
        }
    }

    // --- Quick In-App File Preview ---

    fun previewOrOpenEntry(fullPath: String, overridePassword: String? = null) {
        val ext = fullPath.substringAfterLast('.', "").lowercase()
        val isImage = ext in IMAGE_PREVIEW_EXTS
        val isText = ext in TEXT_PREVIEW_EXTS
        if (!isImage && !isText) {
            extractAndShare(selectedPaths = setOf(fullPath), openSingleWith = true, overridePassword = overridePassword)
            return
        }
        val ready = _uiState.value.inspectorState as? InspectorUiState.Ready ?: return
        val ctx = getApplication<Application>()
        val passwordToUse = overridePassword ?: activeArchivePassword
        if (ready.inspection.isEncrypted && passwordToUse.isNullOrEmpty()) {
            pendingPasswordAction = PendingPasswordAction.PreviewEntry(fullPath)
            _uiState.update {
                it.copy(passwordPrompt = PasswordPromptState(displayName = ready.inspection.displayName))
            }
            return
        }
        activeOperationJob?.cancel()
        activeOperationJob = viewModelScope.launch {
            try {
                val files = engine.extractToCache(
                    inspection = ready.inspection,
                    selectedPaths = setOf(fullPath),
                    password = passwordToUse,
                    onProgress = { progress ->
                        _uiState.update { it.copy(activeProgress = progress) }
                    }
                )
                val file = files.firstOrNull()
                if (file == null) {
                    _uiState.update { it.copy(activeProgress = null) }
                    _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_no_files_to_extract)))
                    return@launch
                }
                val previewState = withContext(Dispatchers.IO) {
                    if (isImage) {
                        FilePreviewState(
                            file = file,
                            displayName = file.name,
                            sizeBytes = file.length(),
                            isImage = true
                        )
                    } else {
                        val maxBytes = 64 * 1024
                        val rawLen = file.length()
                        val bytes = file.inputStream().use { input ->
                            val buf = ByteArray(minOf(rawLen.coerceAtLeast(0L), maxBytes.toLong()).toInt())
                            var read = 0
                            while (read < buf.size) {
                                val r = input.read(buf, read, buf.size - read)
                                if (r <= 0) break
                                read += r
                            }
                            if (read == buf.size) buf else buf.copyOf(read)
                        }
                        FilePreviewState(
                            file = file,
                            displayName = file.name,
                            sizeBytes = rawLen,
                            isImage = false,
                            textContent = String(bytes, Charsets.UTF_8),
                            isTruncated = rawLen > maxBytes
                        )
                    }
                }
                refreshCacheSize()
                _uiState.update { it.copy(activeProgress = null, filePreview = previewState) }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (pe: ArchivePasswordRequiredException) {
                if (pe.wrongPassword) activeArchivePassword = null
                pendingPasswordAction = PendingPasswordAction.PreviewEntry(fullPath)
                _uiState.update {
                    it.copy(
                        activeProgress = null,
                        passwordPrompt = PasswordPromptState(
                            displayName = ready.inspection.displayName,
                            errorMessage = if (pe.wrongPassword) ctx.getString(R.string.password_dialog_wrong_error) else null
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(
                    UiEvent.ShowMessage(
                        ctx.getString(
                            R.string.msg_error_generic,
                            e.localizedMessage ?: ctx.getString(R.string.msg_extract_error)
                        )
                    )
                )
            }
        }
    }

    fun dismissFilePreview() {
        _uiState.update { it.copy(filePreview = null) }
    }

    // --- Cache Management ---

    fun refreshCacheSize() {
        viewModelScope.launch {
            val size = engine.getTempCacheSizeBytes()
            _uiState.update { it.copy(cacheSizeBytes = size) }
        }
    }

    fun clearCache() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val freed = engine.clearTempCache()
            _uiState.update { it.copy(cacheSizeBytes = 0L) }
            val msg = if (freed > 0L) {
                ctx.getString(R.string.msg_cache_cleared, FormatUtils.formatBytes(freed))
            } else {
                ctx.getString(R.string.msg_cache_already_clean)
            }
            _events.tryEmit(UiEvent.ShowMessage(msg))
        }
    }

    fun openHistoryItem(item: ArchiveHistoryEntity) {
        val uri = runCatching { Uri.parse(item.uriString) }.getOrNull()
        if (uri == null) {
            _events.tryEmit(UiEvent.ShowMessage(getApplication<Application>().getString(R.string.msg_file_unavailable)))
            return
        }
        openArchiveUri(uri)
    }

    companion object {
        private val IMAGE_PREVIEW_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
        private val TEXT_PREVIEW_EXTS = setOf(
            "txt", "md", "json", "xml", "csv", "log", "kt", "kts", "java",
            "py", "js", "ts", "html", "htm", "css", "ini", "conf", "yaml",
            "yml", "sh", "sql", "properties", "gradle", "toml", "cfg", "c", "cpp", "h"
        )
    }
}
