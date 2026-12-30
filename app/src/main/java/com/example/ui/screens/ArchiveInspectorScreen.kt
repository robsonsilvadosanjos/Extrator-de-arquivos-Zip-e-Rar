package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ArchiveEntry
import com.example.ui.components.FileTypeIconBox
import com.example.ui.components.FormatBadge
import com.example.ui.theme.glassBarBrush
import com.example.ui.theme.glassSurface
import com.example.ui.viewmodel.InspectorEntryFilter
import com.example.ui.viewmodel.InspectorSortOrder
import com.example.ui.viewmodel.InspectorUiState
import com.example.util.FormatUtils

@Composable
fun ArchiveInspectorScreen(
    state: InspectorUiState,
    onBack: () -> Unit,
    onNavigateUpFolder: () -> Boolean,
    onNavigateFolder: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (InspectorEntryFilter) -> Unit,
    onSortChange: (InspectorSortOrder) -> Unit,
    onToggleViewMode: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAllVisible: (List<String>) -> Unit,
    onClearSelection: () -> Unit,
    onExtractAll: () -> Unit,
    onExtractSelected: () -> Unit,
    onShareSelected: () -> Unit,
    onOpenEntryWith: (String) -> Unit,
    onVerifyIntegrity: () -> Unit,
    onConvertClick: () -> Unit,
    onPickAnother: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (!onNavigateUpFolder()) {
            onBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        when (state) {
            is InspectorUiState.Closed -> Unit

            is InspectorUiState.Loading -> {
                InspectorTopBar(title = state.displayName, onBack = onBack)
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.inspector_analyzing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is InspectorUiState.Error -> {
                InspectorTopBar(title = stringResource(R.string.app_name), onBack = onBack)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val errShape = RoundedCornerShape(22.dp)
                    Card(
                        shape = errShape,
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        modifier = Modifier.glassSurface(shape = errShape, accent = MaterialTheme.colorScheme.error)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.inspector_error_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(18.dp))
                            Button(onClick = onPickAnother) {
                                Text(stringResource(R.string.inspector_error_retry))
                            }
                        }
                    }
                }
            }

            is InspectorUiState.Ready -> {
                val inspection = state.inspection
                val visibleEntries = remember(
                    inspection.entries,
                    state.currentFolderPath,
                    state.searchQuery,
                    state.entryFilter,
                    state.sortOrder
                ) {
                    val base = if (state.searchQuery.isNotBlank()) {
                        val q = state.searchQuery.trim().lowercase()
                        inspection.entries.filter {
                            it.name.lowercase().contains(q) || it.fullPath.lowercase().contains(q)
                        }
                    } else {
                        inspection.entries.filter { it.parentPath == state.currentFolderPath }
                    }
                    val filtered = when (state.entryFilter) {
                        InspectorEntryFilter.ALL -> base
                        InspectorEntryFilter.FOLDERS -> base.filter { it.isDirectory }
                        InspectorEntryFilter.FILES -> base.filter { !it.isDirectory }
                    }
                    val comparator: Comparator<ArchiveEntry> = when (state.sortOrder) {
                        InspectorSortOrder.NAME_ASC -> compareBy({ !it.isDirectory }, { it.name.lowercase() })
                        InspectorSortOrder.NAME_DESC -> compareBy<ArchiveEntry> { !it.isDirectory }
                            .thenByDescending { it.name.lowercase() }
                        InspectorSortOrder.SIZE_DESC -> compareBy<ArchiveEntry> { !it.isDirectory }
                            .thenByDescending { it.sizeBytes }
                            .thenBy { it.name.lowercase() }
                        InspectorSortOrder.SIZE_ASC -> compareBy<ArchiveEntry> { !it.isDirectory }
                            .thenBy { it.sizeBytes }
                            .thenBy { it.name.lowercase() }
                        InspectorSortOrder.DATE_DESC -> compareBy<ArchiveEntry> { !it.isDirectory }
                            .thenByDescending { it.lastModifiedMillis }
                            .thenBy { it.name.lowercase() }
                        InspectorSortOrder.TYPE_ASC -> compareBy<ArchiveEntry> { !it.isDirectory }
                            .thenBy { it.name.substringAfterLast('.', "").lowercase() }
                            .thenBy { it.name.lowercase() }
                    }
                    filtered.sortedWith(comparator)
                }

                InspectorTopBar(
                    title = inspection.displayName,
                    onBack = {
                        if (!onNavigateUpFolder()) onBack()
                    },
                    trailingAction = {
                        if (!inspection.isLimitedInfoOnly) {
                            Row {
                                IconButton(
                                    onClick = onToggleViewMode,
                                    modifier = Modifier.testTag("inspector_toggle_view_button")
                                ) {
                                    Icon(
                                        imageVector = if (state.isGridView) Icons.AutoMirrored.Rounded.ViewList
                                        else Icons.Outlined.GridView,
                                        contentDescription = stringResource(R.string.inspector_toggle_view_cd)
                                    )
                                }
                                IconButton(
                                    onClick = onShareSelected,
                                    modifier = Modifier.testTag("inspector_top_share_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = stringResource(R.string.cd_share)
                                    )
                                }
                            }
                        }
                    }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Archive Metrics Card
                        item {
                            val metricsShape = RoundedCornerShape(18.dp)
                            Card(
                                shape = metricsShape,
                                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassSurface(
                                        shape = metricsShape,
                                        accent = MaterialTheme.colorScheme.primary,
                                        emphasized = true
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .padding(end = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FormatBadge(format = inspection.format)
                                            if (inspection.isEncrypted) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                                    ),
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier.testTag("inspector_encrypted_badge")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Lock,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.secondary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.badge_encrypted),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.secondary,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = pluralStringResource(
                                                    R.plurals.items_count_plural,
                                                    inspection.fileCount,
                                                    inspection.fileCount
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MetricBentoTile(
                                            label = stringResource(R.string.metric_compressed),
                                            value = FormatUtils.formatBytes(inspection.archiveSizeBytes),
                                            modifier = Modifier.weight(1f)
                                        )
                                        MetricBentoTile(
                                            label = stringResource(R.string.metric_extracted),
                                            value = if (inspection.totalUncompressedBytes > 0) {
                                                FormatUtils.formatBytes(inspection.totalUncompressedBytes)
                                            } else "—",
                                            modifier = Modifier.weight(1f)
                                        )
                                        MetricBentoTile(
                                            label = stringResource(R.string.metric_savings),
                                            value = if (inspection.savingsPercent > 0) "${inspection.savingsPercent}%" else "—",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (inspection.savingsPercent > 0) {
                                        LinearProgressIndicator(
                                            progress = { (inspection.savingsPercent / 100f).coerceIn(0.05f, 1f) },
                                            color = MaterialTheme.colorScheme.secondary,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                        )
                                    }

                                    if (!inspection.isLimitedInfoOnly) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = onVerifyIntegrity,
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("inspector_verify_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.VerifiedUser,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.inspector_action_verify),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = onConvertClick,
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("inspector_convert_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Transform,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.inspector_action_convert),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (inspection.isLimitedInfoOnly) {
                            item {
                                val noticeShape = RoundedCornerShape(16.dp)
                                Surface(
                                    color = Color.Transparent,
                                    shape = noticeShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassSurface(shape = noticeShape)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(R.string.inspector_readonly_notice),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            // Search + Filter Chips
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = state.searchQuery,
                                        onValueChange = onSearchChange,
                                        placeholder = { Text(stringResource(R.string.inspector_search_hint)) },
                                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                        trailingIcon = {
                                            if (state.searchQuery.isNotEmpty()) {
                                                IconButton(onClick = { onSearchChange("") }) {
                                                    Icon(
                                                        Icons.Outlined.Close,
                                                        contentDescription = stringResource(R.string.cd_clear_search)
                                                    )
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("inspector_search_input")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            InspectorEntryFilter.entries.forEach { filter ->
                                                val labelRes = when (filter) {
                                                    InspectorEntryFilter.ALL -> R.string.inspector_filter_all
                                                    InspectorEntryFilter.FOLDERS -> R.string.inspector_filter_folders
                                                    InspectorEntryFilter.FILES -> R.string.inspector_filter_files
                                                }
                                                FilterChip(
                                                    selected = state.entryFilter == filter,
                                                    onClick = { onFilterChange(filter) },
                                                    label = { Text(stringResource(labelRes)) },
                                                    modifier = Modifier.testTag("inspector_filter_${filter.name.lowercase()}")
                                                )
                                            }
                                        }

                                        var sortMenuExpanded by remember { mutableStateOf(false) }
                                        Box {
                                            IconButton(
                                                onClick = { sortMenuExpanded = true },
                                                modifier = Modifier.testTag("inspector_sort_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                                    contentDescription = stringResource(R.string.inspector_sort_label),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = sortMenuExpanded,
                                                onDismissRequest = { sortMenuExpanded = false }
                                            ) {
                                                InspectorSortOrder.entries.forEach { order ->
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(order.labelRes)) },
                                                        leadingIcon = if (state.sortOrder == order) {
                                                            { Icon(Icons.Rounded.Check, contentDescription = null) }
                                                        } else null,
                                                        onClick = {
                                                            onSortChange(order)
                                                            sortMenuExpanded = false
                                                        },
                                                        modifier = Modifier.testTag("inspector_sort_${order.name.lowercase()}")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Breadcrumb & Selection Controls
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (state.searchQuery.isBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(rememberScrollState()),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                onClick = { onNavigateFolder("") },
                                                contentPadding = PaddingValues(horizontal = 6.dp)
                                            ) {
                                                Text(
                                                    stringResource(R.string.inspector_root_folder),
                                                    fontWeight = if (state.currentFolderPath.isEmpty()) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                            if (state.currentFolderPath.isNotEmpty()) {
                                                val segments = state.currentFolderPath.split('/')
                                                var running = ""
                                                segments.forEachIndexed { idx, seg ->
                                                    running = if (running.isEmpty()) seg else "$running/$seg"
                                                    val target = running
                                                    Icon(
                                                        Icons.Rounded.ChevronRight,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    TextButton(
                                                        onClick = { onNavigateFolder(target) },
                                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                                    ) {
                                                        Text(
                                                            seg,
                                                            maxLines = 1,
                                                            fontWeight = if (idx == segments.lastIndex) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = pluralStringResource(
                                                R.plurals.search_results_plural,
                                                visibleEntries.size,
                                                visibleEntries.size
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (visibleEntries.isNotEmpty()) {
                                        val allSelected = visibleEntries.all { state.selectedPaths.contains(it.fullPath) }
                                        TextButton(
                                            onClick = {
                                                if (allSelected) onClearSelection()
                                                else onSelectAllVisible(visibleEntries.map { it.fullPath })
                                            },
                                            modifier = Modifier.testTag("inspector_select_toggle")
                                        ) {
                                            Text(
                                                stringResource(
                                                    if (allSelected) R.string.inspector_clear_selection
                                                    else R.string.inspector_select_all
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            if (visibleEntries.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 40.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.inspector_empty_folder),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else if (state.isGridView) {
                                val chunked = visibleEntries.chunked(2)
                                items(chunked, key = { row -> row.joinToString("|") { it.fullPath } }) { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { entry ->
                                            ArchiveEntryGridCard(
                                                entry = entry,
                                                isSelected = state.selectedPaths.contains(entry.fullPath),
                                                onToggleSelect = { onToggleSelect(entry.fullPath) },
                                                onClick = {
                                                    if (entry.isDirectory) onNavigateFolder(entry.fullPath)
                                                    else onOpenEntryWith(entry.fullPath)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(visibleEntries, key = { it.fullPath }) { entry ->
                                    ArchiveEntryRow(
                                        entry = entry,
                                        isSelected = state.selectedPaths.contains(entry.fullPath),
                                        showFullPath = state.searchQuery.isNotBlank(),
                                        onToggleSelect = { onToggleSelect(entry.fullPath) },
                                        onClick = {
                                            if (entry.isDirectory) onNavigateFolder(entry.fullPath)
                                            else onOpenEntryWith(entry.fullPath)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Action Dock
                if (!inspection.isLimitedInfoOnly) {
                    Surface(
                        color = Color.Transparent,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(glassBarBrush())
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            val selCount = state.selectedPaths.size
                            FilledTonalButton(
                                onClick = onShareSelected,
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                modifier = Modifier.testTag("inspector_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.inspector_share), maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    if (selCount > 0) onExtractSelected() else onExtractAll()
                                },
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("inspector_extract_button")
                            ) {
                                Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (selCount > 0) {
                                        stringResource(R.string.inspector_extract_selected, selCount)
                                    } else {
                                        stringResource(R.string.inspector_extract_all)
                                    },
                                    maxLines = 1
                                )
                            }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorTopBar(
    title: String,
    onBack: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null
) {
    Surface(
        color = Color.Transparent,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .background(glassBarBrush())
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("inspector_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                trailingAction?.invoke()
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun MetricBentoTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ArchiveEntryRow(
    entry: ArchiveEntry,
    isSelected: Boolean,
    showFullPath: Boolean,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit
) {
    val rowShape = RoundedCornerShape(16.dp)
    Surface(
        shape = rowShape,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = rowShape,
                accent = if (isSelected) MaterialTheme.colorScheme.primary else null,
                emphasized = isSelected
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileTypeIconBox(fileName = entry.name, isDirectory = entry.isDirectory)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (showFullPath) entry.fullPath else entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val folderLabel = stringResource(R.string.inspector_entry_folder)
                val meta = buildString {
                    append(if (entry.isDirectory) folderLabel else FormatUtils.formatBytes(entry.sizeBytes))
                    if (entry.lastModifiedMillis > 0L) {
                        append(" · ")
                        append(FormatUtils.formatDate(entry.lastModifiedMillis))
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (entry.isDirectory) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
                modifier = Modifier.testTag("entry_checkbox_${entry.name}")
            )
        }
    }
}

@Composable
private fun ArchiveEntryGridCard(
    entry: ArchiveEntry,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridShape = RoundedCornerShape(16.dp)
    Surface(
        shape = gridShape,
        color = Color.Transparent,
        modifier = modifier
            .glassSurface(
                shape = gridShape,
                accent = if (isSelected) MaterialTheme.colorScheme.primary else null,
                emphasized = isSelected
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FileTypeIconBox(fileName = entry.name, isDirectory = entry.isDirectory)
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() }
                )
            }
            Column(modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (entry.isDirectory) stringResource(R.string.inspector_entry_folder)
                    else FormatUtils.formatBytes(entry.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
