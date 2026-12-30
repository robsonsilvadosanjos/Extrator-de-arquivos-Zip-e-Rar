package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.ArchiveBackgroundCoordinator
import com.example.ui.components.ArchivePasswordDialog
import com.example.ui.components.ConvertArchiveDialog
import com.example.ui.components.ExtractorBrandEmblem
import com.example.ui.components.FilePreviewDialog
import com.example.ui.components.IntegrityReportDialog
import com.example.ui.components.OperationProgressDialog
import com.example.ui.components.OperationResultDialog
import com.example.ui.screens.ArchiveInspectorScreen
import com.example.ui.screens.CreateArchiveScreen
import com.example.ui.screens.FormatsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.FrostedGlassBackdrop
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZipRarExtractorTheme
import com.example.ui.theme.glassBarBrush
import com.example.ui.theme.glassSurface
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.ui.viewmodel.InspectorUiState
import com.example.ui.viewmodel.UiEvent
import com.example.util.FormatUtils
import kotlinx.coroutines.launch

private class OpenArchiveInitialUriContract : ActivityResultContract<Uri?, Uri?>() {
    override fun createIntent(context: Context, input: Uri?): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            if (input != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, input)
            }
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK) intent?.data else null
    }
}

private val DOWNLOADS_INITIAL_URI: Uri =
    Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload")

class MainActivity : ComponentActivity() {
    private val viewModel: ArchiveViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            ZipRarExtractorTheme(themeMode = uiState.themeMode) {
                ZipRarExtractorApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshNotificationsStatus()
        ArchiveBackgroundCoordinator.dismissCompletionNotification(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val incomingUri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            else -> null
        }
        if (incomingUri != null) {
            viewModel.openArchiveUri(incomingUri)
        }
    }
}

@Composable
private fun ZipRarExtractorApp(viewModel: ArchiveViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // SAF Launchers (Zero-permission, Play Policy compliant)
    val openArchiveLauncher = rememberLauncherForActivityResult(
        contract = OpenArchiveInitialUriContract()
    ) { uri ->
        if (uri != null) {
            viewModel.openArchiveUri(uri)
        }
    }

    val pickSourceFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addSourceUris(uris)
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addSourceUris(uris)
        }
    }

    val pickSourceFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.addSourceFolder(uri)
        }
    }

    val pickExtractDestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.extractToDestinationTree(uri)
        }
    }

    val pickSplitZipDestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.createSplitZipToTreeUri(uri)
        }
    }

    val saveArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(uiState.createState.selectedFormat.mimeType)
    ) { uri ->
        if (uri != null) {
            viewModel.createArchiveToUri(uri)
        }
    }

    val notificationPrefs = remember(context) {
        context.getSharedPreferences("zip_rar_ui_prefs", Context.MODE_PRIVATE)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshNotificationsStatus()
        scope.launch {
            snackbarHostState.showSnackbar(
                context.getString(
                    if (granted) R.string.notif_permission_granted
                    else R.string.notif_permission_denied
                )
            )
        }
    }

    fun requestOrOpenNotificationSettings() {
        val needsRuntimeGrant = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ArchiveBackgroundCoordinator.hasRuntimePostNotificationsGrant(context)
        val promptedOnce = notificationPrefs.getBoolean("notif_prompted_once", false)
        val activity = context as? Activity
        val showRationale = activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)

        if (needsRuntimeGrant && (!promptedOnce || showRationale)) {
            notificationPrefs.edit().putBoolean("notif_prompted_once", true).apply()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val settingsIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            }
            val launched = runCatching { context.startActivity(settingsIntent) }.isSuccess
            if (!launched) {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                runCatching { context.startActivity(fallback) }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.RequestExtractDestination -> pickExtractDestLauncher.launch(null)
                is UiEvent.RequestSplitZipDestination -> pickSplitZipDestLauncher.launch(null)
                is UiEvent.RequestNotificationPermissionIfNeeded -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !ArchiveBackgroundCoordinator.hasRuntimePostNotificationsGrant(context) &&
                        !notificationPrefs.getBoolean("notif_prompted_once", false)
                    ) {
                        notificationPrefs.edit().putBoolean("notif_prompted_once", true).apply()
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                is UiEvent.ShareFiles -> {
                    val ok = FormatUtils.shareFiles(context, event.files, event.title)
                    if (!ok) {
                        snackbarHostState.showSnackbar(context.getString(R.string.msg_no_share_app))
                    }
                }
                is UiEvent.OpenFileWith -> {
                    val ok = FormatUtils.openFileWith(context, event.file)
                    if (!ok) {
                        snackbarHostState.showSnackbar(context.getString(R.string.msg_no_share_app))
                    }
                }
            }
        }
    }

    // Active Modal Dialogs
    uiState.activeProgress?.let { progress ->
        OperationProgressDialog(
            progress = progress,
            onCancel = viewModel::cancelActiveOperation,
            notificationsEnabled = uiState.notificationsEnabled,
            onEnableNotifications = ::requestOrOpenNotificationSettings
        )
    }

    uiState.operationResult?.let { result ->
        OperationResultDialog(
            result = result,
            onDismiss = viewModel::dismissResult,
            onShare = {
                val title = if (result.isExtraction) {
                    context.getString(R.string.result_share_extracted)
                } else {
                    context.getString(R.string.result_share_archive)
                }
                val ok = FormatUtils.shareFiles(context, result.shareableFiles, title)
                if (!ok) {
                    viewModel.dismissResult()
                }
            }
        )
    }

    uiState.passwordPrompt?.let { prompt ->
        ArchivePasswordDialog(
            prompt = prompt,
            onDismiss = viewModel::dismissPasswordPrompt,
            onConfirm = viewModel::submitPassword
        )
    }

    uiState.integrityReport?.let { report ->
        IntegrityReportDialog(
            report = report,
            onDismiss = viewModel::dismissIntegrityReport
        )
    }

    if (uiState.showConvertDialog) {
        val ready = uiState.inspectorState as? InspectorUiState.Ready
        if (ready != null) {
            ConvertArchiveDialog(
                sourceName = ready.inspection.displayName,
                onDismiss = viewModel::dismissConvertDialog,
                onConfirm = { targetFormat, targetPassword ->
                    viewModel.convertActiveArchive(targetFormat, targetPassword)
                }
            )
        }
    }

    uiState.filePreview?.let { preview ->
        FilePreviewDialog(
            preview = preview,
            onDismiss = viewModel::dismissFilePreview,
            onOpenWith = { file ->
                if (!FormatUtils.openFileWith(context, file)) {
                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.msg_no_share_app)) }
                }
            },
            onShare = { file ->
                if (!FormatUtils.shareFiles(context, listOf(file), context.getString(R.string.inspector_share))) {
                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.msg_no_share_app)) }
                }
            }
        )
    }

    FrostedGlassBackdrop(modifier = Modifier.fillMaxSize()) {
        if (uiState.inspectorState !is InspectorUiState.Closed) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = Color.Transparent
            ) { _ ->
                ArchiveInspectorScreen(
                    state = uiState.inspectorState,
                    onBack = viewModel::closeInspector,
                    onNavigateUpFolder = viewModel::navigateInspectorUp,
                    onNavigateFolder = viewModel::navigateInspectorFolder,
                    onSearchChange = viewModel::updateInspectorSearch,
                    onFilterChange = viewModel::setInspectorFilter,
                    onSortChange = viewModel::setInspectorSortOrder,
                    onToggleViewMode = viewModel::toggleInspectorViewMode,
                    onToggleSelect = viewModel::toggleEntrySelection,
                    onSelectAllVisible = viewModel::selectAllVisibleEntries,
                    onClearSelection = viewModel::clearEntrySelection,
                    onExtractAll = { viewModel.requestExtractToFolder(selectedOnly = false) },
                    onExtractSelected = { viewModel.requestExtractToFolder(selectedOnly = true) },
                    onShareSelected = {
                        val ready = uiState.inspectorState as? InspectorUiState.Ready
                        val selection = ready?.selectedPaths?.takeIf { it.isNotEmpty() }
                        viewModel.extractAndShare(selectedPaths = selection)
                    },
                    onOpenEntryWith = { path ->
                        viewModel.previewOrOpenEntry(fullPath = path)
                    },
                    onVerifyIntegrity = { viewModel.verifyActiveArchive() },
                    onConvertClick = viewModel::openConvertDialog,
                    onPickAnother = {
                        openArchiveLauncher.launch(null)
                    }
                )
            }
        } else {
            val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
                Crossfade(
                    targetState = uiState.activeTab,
                    animationSpec = tween(durationMillis = 160),
                    label = "tab_crossfade",
                    modifier = contentModifier
                ) { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            recentHistory = recentHistory,
                            cacheSizeBytes = uiState.cacheSizeBytes,
                            onOpenMenuClick = { scope.launch { drawerState.open() } },
                            onUnpackDownloadsClick = { openArchiveLauncher.launch(DOWNLOADS_INITIAL_URI) },
                            onUnpackOtherFolderClick = { openArchiveLauncher.launch(null) },
                            onArchiveFilesClick = { pickSourceFilesLauncher.launch(arrayOf("*/*")) },
                            onArchiveFoldersClick = { pickSourceFolderLauncher.launch(null) },
                            onArchiveMediaClick = {
                                pickMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            onFormatsClick = { viewModel.selectTab(AppTab.FORMATS) },
                            onHistoryItemClick = viewModel::openHistoryItem,
                            onDeleteHistoryItem = viewModel::deleteHistoryItem,
                            onClearHistory = viewModel::clearHistory,
                            onClearCache = viewModel::clearCache,
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        )

                        AppTab.CREATE -> CreateArchiveScreen(
                            state = uiState.createState,
                            onBack = { viewModel.selectTab(AppTab.HOME) },
                            onAddFilesClick = { pickSourceFilesLauncher.launch(arrayOf("*/*")) },
                            onAddMediaClick = {
                                pickMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            onAddFolderClick = { pickSourceFolderLauncher.launch(null) },
                            onRemoveItem = viewModel::removeSourceItem,
                            onClearAll = viewModel::clearSourceItems,
                            onNameChange = viewModel::updateArchiveName,
                            onPasswordChange = viewModel::updateCreatePassword,
                            onFormatSelect = viewModel::selectCreateFormat,
                            onCompressionSelect = viewModel::selectCompressionLevel,
                            onSplitSizeSelect = viewModel::selectSplitSizeOption,
                            onSaveClick = {
                                if (!viewModel.requestSaveArchive()) {
                                    saveArchiveLauncher.launch(viewModel.suggestedOutputFileName())
                                }
                            },
                            onShareClick = viewModel::createAndShareArchive,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        )

                        AppTab.FORMATS -> FormatsScreen(
                            themeMode = uiState.themeMode,
                            onBack = { viewModel.selectTab(AppTab.HOME) },
                            onSelectThemeMode = viewModel::setThemeMode,
                            onCreateWithFormat = viewModel::openCreateWithFormat,
                            onShareApp = { FormatUtils.shareApp(context) },
                            onSendFeedback = { FormatUtils.sendFeedback(context) },
                            notificationsEnabled = uiState.notificationsEnabled,
                            onEnableNotifications = ::requestOrOpenNotificationSettings,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        )
                    }
                }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    AppDrawerSheet(
                        activeTab = uiState.activeTab,
                        themeMode = uiState.themeMode,
                        onSelectTab = { tab ->
                            viewModel.selectTab(tab)
                            scope.launch { drawerState.close() }
                        },
                        onCycleTheme = viewModel::cycleThemeMode,
                        onShareApp = {
                            scope.launch { drawerState.close() }
                            FormatUtils.shareApp(context)
                        }
                    )
                }
            ) {
                BackHandler(enabled = drawerState.isOpen) {
                    scope.launch { drawerState.close() }
                }
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 840.dp
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        containerColor = Color.Transparent
                    ) { _ ->
                        if (useNavRail) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                AppNavigationRail(
                                    activeTab = uiState.activeTab,
                                    onSelectTab = viewModel::selectTab
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    mainContent(Modifier.fillMaxSize())
                                }
                            }
                        } else {
                            mainContent(Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppDrawerSheet(
    activeTab: AppTab,
    themeMode: ThemeMode,
    onSelectTab: (AppTab) -> Unit,
    onCycleTheme: () -> Unit,
    onShareApp: () -> Unit
) {
    val greenAccent = MaterialTheme.colorScheme.primary
    val orangeAccent = MaterialTheme.colorScheme.secondary
    val themeLabel = when (themeMode) {
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    }

    val drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)

    ModalDrawerSheet(
        modifier = Modifier
            .widthIn(max = 280.dp)
            .glassSurface(shape = drawerShape, emphasized = true),
        drawerContainerColor = Color.Transparent,
        drawerShape = drawerShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                ExtractorBrandEmblem(
                    color = greenAccent,
                    cutoutColor = MaterialTheme.colorScheme.surface,
                    size = 34.dp
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = greenAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.drawer_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 2.dp)
            )

            DrawerMenuCard(
                label = stringResource(R.string.nav_home),
                icon = if (activeTab == AppTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                accentColor = greenAccent,
                selected = activeTab == AppTab.HOME,
                onClick = { onSelectTab(AppTab.HOME) },
                modifier = Modifier.testTag("drawer_home")
            )
            DrawerMenuCard(
                label = stringResource(R.string.nav_create),
                icon = if (activeTab == AppTab.CREATE) Icons.Rounded.AddBox else Icons.Outlined.AddBox,
                accentColor = orangeAccent,
                selected = activeTab == AppTab.CREATE,
                onClick = { onSelectTab(AppTab.CREATE) },
                modifier = Modifier.testTag("drawer_create")
            )
            DrawerMenuCard(
                label = stringResource(R.string.nav_formats),
                icon = if (activeTab == AppTab.FORMATS) Icons.Rounded.GridView else Icons.Outlined.GridView,
                accentColor = greenAccent,
                selected = activeTab == AppTab.FORMATS,
                onClick = { onSelectTab(AppTab.FORMATS) },
                modifier = Modifier.testTag("drawer_formats")
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(vertical = 2.dp)
            )

            DrawerMenuCard(
                label = stringResource(R.string.drawer_theme_label),
                trailingBadge = themeLabel,
                icon = Icons.Outlined.DarkMode,
                accentColor = MaterialTheme.colorScheme.primary,
                selected = false,
                onClick = onCycleTheme,
                modifier = Modifier.testTag("drawer_theme_toggle")
            )
            DrawerMenuCard(
                label = stringResource(R.string.about_share_app),
                icon = Icons.Outlined.Share,
                accentColor = orangeAccent,
                selected = false,
                onClick = onShareApp,
                modifier = Modifier.testTag("drawer_share_app")
            )
        }
    }
}

@Composable
private fun DrawerMenuCard(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null
) {
    val cardShape = RoundedCornerShape(14.dp)

    Surface(
        onClick = onClick,
        shape = cardShape,
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .glassSurface(
                shape = cardShape,
                accent = if (selected) accentColor else null,
                emphasized = selected
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(accentColor)
                )
                Spacer(Modifier.width(7.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accentColor.copy(alpha = if (selected) 0.22f else 0.12f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailingBadge != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AppNavigationRail(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationRail(
        containerColor = Color.Transparent,
        modifier = Modifier
            .background(glassBarBrush())
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        NavigationRailItem(
            selected = activeTab == AppTab.HOME,
            onClick = { onSelectTab(AppTab.HOME) },
            icon = {
                Icon(
                    imageVector = if (activeTab == AppTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = stringResource(R.string.nav_home)
                )
            },
            label = { Text(stringResource(R.string.nav_home)) },
            modifier = Modifier.testTag("rail_home")
        )
        NavigationRailItem(
            selected = activeTab == AppTab.CREATE,
            onClick = { onSelectTab(AppTab.CREATE) },
            icon = {
                Icon(
                    imageVector = if (activeTab == AppTab.CREATE) Icons.Rounded.AddBox else Icons.Outlined.AddBox,
                    contentDescription = stringResource(R.string.nav_create)
                )
            },
            label = { Text(stringResource(R.string.nav_create)) },
            modifier = Modifier.testTag("rail_create")
        )
        NavigationRailItem(
            selected = activeTab == AppTab.FORMATS,
            onClick = { onSelectTab(AppTab.FORMATS) },
            icon = {
                Icon(
                    imageVector = if (activeTab == AppTab.FORMATS) Icons.Rounded.GridView else Icons.Outlined.GridView,
                    contentDescription = stringResource(R.string.nav_formats)
                )
            },
            label = { Text(stringResource(R.string.nav_formats)) },
            modifier = Modifier.testTag("rail_formats")
        )
    }
}
