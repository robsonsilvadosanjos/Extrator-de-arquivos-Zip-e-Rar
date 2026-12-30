package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.archive.ArchiveEngine
import com.example.data.db.ArchiveHistoryEntity
import com.example.data.db.HistoryDatabase
import com.example.data.model.ArchiveFormat
import com.example.data.model.ArchiveInspection
import com.example.data.model.CompressionLevel
import com.example.data.model.HistoryOperationType
import com.example.data.model.OperationProgress
import com.example.data.model.OperationResult
import com.example.data.model.SelectedSourceItem
import com.example.ui.theme.ThemeMode
import com.example.util.FormatUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
    FORMATS("formats")
}

enum class InspectorEntryFilter {
    ALL,
    FOLDERS,
    FILES
}

sealed interface InspectorUiState {
    data object Closed : InspectorUiState
    data class Loading(val displayName: String) : InspectorUiState
    data class Ready(
        val inspection: ArchiveInspection,
        val currentFolderPath: String = "",
        val searchQuery: String = "",
        val selectedPaths: Set<String> = emptySet(),
        val entryFilter: InspectorEntryFilter = InspectorEntryFilter.ALL,
        val isGridView: Boolean = false
    ) : InspectorUiState
    data class Error(val message: String) : InspectorUiState
}

data class CreateUiState(
    val selectedItems: List<SelectedSourceItem> = emptyList(),
    val archiveName: String = "meu_pacote",
    val selectedFormat: ArchiveFormat = ArchiveFormat.ZIP,
    val compressionLevel: CompressionLevel = CompressionLevel.NORMAL
) {
    val totalSizeBytes: Long get() = selectedItems.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    val singleFileConflict: Boolean get() = !selectedFormat.supportsMultipleFiles && selectedItems.size > 1
    val canBuild: Boolean get() = selectedItems.isNotEmpty() && !singleFileConflict && archiveName.isNotBlank()
}

data class MainUiState(
    val activeTab: AppTab = AppTab.HOME,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val inspectorState: InspectorUiState = InspectorUiState.Closed,
    val createState: CreateUiState = CreateUiState(),
    val activeProgress: OperationProgress? = null,
    val operationResult: OperationResult? = null
)

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data class ShareFiles(val files: List<java.io.File>, val title: String) : UiEvent
    data class OpenFileWith(val file: java.io.File) : UiEvent
    data class RequestExtractDestination(val selectedPaths: Set<String>?) : UiEvent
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

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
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

    fun openArchiveUri(uri: Uri) {
        val ctx = getApplication<Application>()
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val name = FormatUtils.queryDisplayName(ctx, uri)
        inspectJob?.cancel()
        _uiState.update { it.copy(inspectorState = InspectorUiState.Loading(name)) }

        inspectJob = viewModelScope.launch {
            try {
                val inspection = engine.inspectArchive(uri)
                _uiState.update {
                    it.copy(inspectorState = InspectorUiState.Ready(inspection = inspection))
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
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        inspectorState = InspectorUiState.Error(
                            e.localizedMessage ?: "Formato inválido ou arquivo corrompido."
                        )
                    )
                }
            }
        }
    }

    fun closeInspector() {
        inspectJob?.cancel()
        _uiState.update { it.copy(inspectorState = InspectorUiState.Closed) }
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
        pendingExtractSelection = selection
        _events.tryEmit(UiEvent.RequestExtractDestination(selection))
    }

    fun extractToDestinationTree(treeUri: Uri) {
        val ready = _uiState.value.inspectorState as? InspectorUiState.Ready ?: return
        val selection = pendingExtractSelection
        val ctx = getApplication<Application>()
        val started = System.currentTimeMillis()
        val destName = FormatUtils.queryDisplayName(ctx, treeUri)

        activeOperationJob?.cancel()
        activeOperationJob = viewModelScope.launch {
            try {
                val count = engine.extractToTreeUri(
                    inspection = ready.inspection,
                    treeUri = treeUri,
                    selectedPaths = selection,
                    onProgress = { progress ->
                        _uiState.update { it.copy(activeProgress = progress) }
                    }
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
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (e: Exception) {
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_error_generic, e.localizedMessage ?: "Falha na extração")))
            } finally {
                pendingExtractSelection = null
            }
        }
    }

    fun extractAndShare(selectedPaths: Set<String>?, openSingleWith: Boolean = false) {
        val ready = _uiState.value.inspectorState as? InspectorUiState.Ready ?: return
        val ctx = getApplication<Application>()
        val started = System.currentTimeMillis()

        activeOperationJob?.cancel()
        activeOperationJob = viewModelScope.launch {
            try {
                val files = engine.extractToCache(
                    inspection = ready.inspection,
                    selectedPaths = selectedPaths,
                    onProgress = { progress ->
                        _uiState.update { it.copy(activeProgress = progress) }
                    }
                )
                val totalBytes = files.sumOf { it.length() }
                val elapsed = System.currentTimeMillis() - started
                _uiState.update { it.copy(activeProgress = null) }

                if (files.isEmpty()) {
                    _events.tryEmit(UiEvent.ShowMessage("Nenhum arquivo encontrado para extrair."))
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
                                destinationLabel = "Área temporária pronta para envio",
                                shareableFiles = files
                            )
                        )
                    }
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (e: Exception) {
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_error_generic, e.localizedMessage ?: "Erro ao extrair")))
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
                _events.tryEmit(UiEvent.ShowMessage("A pasta selecionada está vazia."))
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
        activeOperationJob = viewModelScope.launch {
            try {
                val outputSize = engine.createArchiveToUri(
                    items = cs.selectedItems,
                    outputUri = outputUri,
                    format = cs.selectedFormat,
                    level = cs.compressionLevel,
                    onProgress = { progress ->
                        _uiState.update { it.copy(activeProgress = progress) }
                    }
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
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (e: Exception) {
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_error_generic, e.localizedMessage ?: "Erro ao compactar")))
            }
        }
    }

    fun createAndShareArchive() {
        val cs = _uiState.value.createState
        if (!cs.canBuild) return
        val ctx = getApplication<Application>()
        val started = System.currentTimeMillis()

        activeOperationJob?.cancel()
        activeOperationJob = viewModelScope.launch {
            try {
                val archiveFile = engine.createArchiveInCache(
                    items = cs.selectedItems,
                    archiveName = cs.archiveName,
                    format = cs.selectedFormat,
                    level = cs.compressionLevel,
                    onProgress = { progress ->
                        _uiState.update { it.copy(activeProgress = progress) }
                    }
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
            } catch (_: CancellationException) {
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_cancelled)))
            } catch (e: Exception) {
                _uiState.update { it.copy(activeProgress = null) }
                _events.tryEmit(UiEvent.ShowMessage(ctx.getString(R.string.msg_error_generic, e.localizedMessage ?: "Erro ao compactar")))
            }
        }
    }

    fun cancelActiveOperation() {
        activeOperationJob?.cancel()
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

    fun openHistoryItem(item: ArchiveHistoryEntity) {
        val uri = runCatching { Uri.parse(item.uriString) }.getOrNull()
        if (uri == null) {
            _events.tryEmit(UiEvent.ShowMessage(getApplication<Application>().getString(R.string.msg_file_unavailable)))
            return
        }
        openArchiveUri(uri)
    }
}
