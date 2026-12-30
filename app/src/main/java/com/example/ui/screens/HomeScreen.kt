package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Launch
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.ArchiveHistoryEntity
import com.example.data.model.ArchiveFormat
import com.example.data.model.HistoryOperationType
import com.example.ui.components.CubeOperationIconType
import com.example.ui.components.ExtractorBrandEmblem
import com.example.ui.components.FormatBadge
import com.example.ui.components.IsometricCubeOperationIcon
import com.example.ui.components.drawSubtleWatermarkPattern
import com.example.util.FormatUtils

@Composable
fun HomeScreen(
    recentHistory: List<ArchiveHistoryEntity>,
    onOpenMenuClick: () -> Unit,
    onShareAppClick: () -> Unit,
    onUnpackDownloadsClick: () -> Unit,
    onUnpackOtherFolderClick: () -> Unit,
    onArchiveFilesClick: () -> Unit,
    onArchiveFoldersClick: () -> Unit,
    onArchiveMediaClick: () -> Unit,
    onFormatsClick: () -> Unit,
    onHistoryItemClick: (ArchiveHistoryEntity) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greenAccent = MaterialTheme.colorScheme.primary
    val orangeAccent = MaterialTheme.colorScheme.secondary
    val watermarkTint = MaterialTheme.colorScheme.onBackground

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawSubtleWatermarkPattern(watermarkTint) },
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Classic Reference Top Header: Hamburger + Cube Emblem + Green Brand Title + Orange Share Icon
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenMenuClick,
                            modifier = Modifier.testTag("home_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = stringResource(R.string.cd_open_menu),
                                tint = greenAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        ExtractorBrandEmblem(
                            color = greenAccent,
                            cutoutColor = MaterialTheme.colorScheme.background,
                            size = 32.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = greenAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onShareAppClick,
                        modifier = Modifier.testTag("home_top_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Launch,
                            contentDescription = stringResource(R.string.cd_share),
                            tint = orangeAccent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Section Title ("selecione uma nova operação")
            item {
                Text(
                    text = stringResource(R.string.home_select_operation),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )
            }

            // 1. Green Outlined Card — extrair de downloads
            item {
                OperationOutlineCard(
                    label = stringResource(R.string.op_unpack_downloads),
                    accentColor = greenAccent,
                    iconType = CubeOperationIconType.UNPACK_DOWNLOADS,
                    onClick = onUnpackDownloadsClick,
                    modifier = Modifier.testTag("home_unpack_downloads_card")
                )
            }

            // 2. Green Outlined Card — extrair de outra pasta
            item {
                OperationOutlineCard(
                    label = stringResource(R.string.op_unpack_other),
                    accentColor = greenAccent,
                    iconType = CubeOperationIconType.UNPACK_OTHER,
                    onClick = onUnpackOtherFolderClick,
                    modifier = Modifier.testTag("home_unpack_other_card")
                )
            }

            // 3. Orange Outlined Card — compactar arquivos
            item {
                OperationOutlineCard(
                    label = stringResource(R.string.op_archive_files),
                    accentColor = orangeAccent,
                    iconType = CubeOperationIconType.ARCHIVE_FILES,
                    onClick = onArchiveFilesClick,
                    modifier = Modifier.testTag("home_archive_files_card")
                )
            }

            // 4. Orange Outlined Card — compactar pastas
            item {
                OperationOutlineCard(
                    label = stringResource(R.string.op_archive_folders),
                    accentColor = orangeAccent,
                    iconType = CubeOperationIconType.ARCHIVE_FOLDERS,
                    onClick = onArchiveFoldersClick,
                    modifier = Modifier.testTag("home_archive_folders_card")
                )
            }

            // Compact Utility Row: Photo Picker shortcut + Supported Formats count
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onArchiveMediaClick,
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, orangeAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_media_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = orangeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.home_quick_media),
                                style = MaterialTheme.typography.bodySmall,
                                color = orangeAccent,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = onFormatsClick,
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, greenAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_see_all_formats_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${ArchiveFormat.entries.size} formatos suportados",
                                style = MaterialTheme.typography.bodySmall,
                                color = greenAccent,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Recent Activity Section
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_recent_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    AnimatedVisibility(
                        visible = recentHistory.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("home_clear_history_button")
                        ) {
                            Text(stringResource(R.string.home_recent_clear))
                        }
                    }
                }
            }

            if (recentHistory.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.home_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.home_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(recentHistory, key = { it.id }) { item ->
                    HistoryOutlineRow(
                        item = item,
                        onClick = { onHistoryItemClick(item) },
                        onDelete = { onDeleteHistoryItem(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OperationOutlineCard(
    label: String,
    accentColor: Color,
    iconType: CubeOperationIconType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.8.dp, accentColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IsometricCubeOperationIcon(
                type = iconType,
                color = accentColor,
                size = 62.dp
            )
            Spacer(Modifier.width(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal),
                color = accentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoryOutlineRow(
    item: ArchiveHistoryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val format = ArchiveFormat.entries.firstOrNull { it.id == item.formatId } ?: ArchiveFormat.ZIP
    val opLabel = when (item.operationType) {
        HistoryOperationType.EXTRACTED.name -> stringResource(R.string.op_extracted)
        HistoryOperationType.CREATED.name -> stringResource(R.string.op_created)
        else -> stringResource(R.string.op_inspected)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_item_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FormatBadge(format = format, compact = true)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(opLabel)
                        append(" · ")
                        append(FormatUtils.formatBytes(item.sizeBytes))
                        if (item.itemCount > 0) {
                            append(" · ")
                            append("${item.itemCount} itens")
                        }
                        append(" · ")
                        append(FormatUtils.formatRelativeTime(item.timestampMillis))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_remove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
