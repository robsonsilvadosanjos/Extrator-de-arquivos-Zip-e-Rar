package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ArchiveFormat
import com.example.data.model.CompressionLevel
import com.example.data.model.SplitSizeOption
import com.example.ui.components.FileTypeIconBox
import com.example.ui.components.FormatBadge
import com.example.ui.theme.accentColor
import com.example.ui.theme.glassBarBrush
import com.example.ui.theme.glassSurface
import com.example.ui.viewmodel.CreateUiState
import com.example.util.FormatUtils

@Composable
fun CreateArchiveScreen(
    state: CreateUiState,
    onBack: () -> Unit,
    onAddFilesClick: () -> Unit,
    onAddMediaClick: () -> Unit,
    onAddFolderClick: () -> Unit,
    onRemoveItem: (android.net.Uri) -> Unit,
    onClearAll: () -> Unit,
    onNameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onFormatSelect: (ArchiveFormat) -> Unit,
    onCompressionSelect: (CompressionLevel) -> Unit,
    onSplitSizeSelect: (SplitSizeOption) -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var passwordVisible by remember { mutableStateOf(false) }

    val orangeAccent = MaterialTheme.colorScheme.secondary
    val greenAccent = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Surface(
            color = Color.Transparent,
            modifier = Modifier.background(glassBarBrush())
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("create_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = orangeAccent
                        )
                    }
                    Text(
                        text = stringResource(R.string.create_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = orangeAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.create_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Step 1: Source Picker Outlined Cards
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SourceOutlineCard(
                            title = stringResource(R.string.create_add_files),
                            subtitle = stringResource(R.string.create_add_files_sub),
                            icon = Icons.Outlined.AttachFile,
                            tint = orangeAccent,
                            onClick = onAddFilesClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_add_files_button")
                        )
                        SourceOutlineCard(
                            title = stringResource(R.string.create_add_media),
                            subtitle = stringResource(R.string.create_add_media_sub),
                            icon = Icons.Outlined.PhotoLibrary,
                            tint = orangeAccent,
                            onClick = onAddMediaClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_add_media_button")
                        )
                        SourceOutlineCard(
                            title = stringResource(R.string.create_add_folder),
                            subtitle = stringResource(R.string.create_add_folder_sub),
                            icon = Icons.Outlined.CreateNewFolder,
                            tint = greenAccent,
                            onClick = onAddFolderClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_add_folder_button")
                        )
                    }
                }

                // Step 2: Output Configuration Card
                item {
                    val configShape = RoundedCornerShape(18.dp)
                    Surface(
                        shape = configShape,
                        color = Color.Transparent,
                        modifier = Modifier.glassSurface(
                            shape = configShape,
                            accent = orangeAccent,
                            emphasized = true
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.create_output_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${state.archiveName.ifBlank { "meu_pacote" }}.${state.selectedFormat.primaryExtension}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = orangeAccent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = state.archiveName,
                                onValueChange = onNameChange,
                                label = { Text(stringResource(R.string.create_name_label)) },
                                placeholder = { Text(stringResource(R.string.create_name_placeholder)) },
                                suffix = {
                                    Text(
                                        text = ".${state.selectedFormat.primaryExtension}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = orangeAccent
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_name_input")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.create_format_label),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(ArchiveFormat.creatableFormats, key = { it.id }) { format ->
                                        val isSelected = state.selectedFormat == format
                                        val accent = format.accentColor()
                                        val formatShape = RoundedCornerShape(12.dp)
                                        Surface(
                                            onClick = { onFormatSelect(format) },
                                            shape = formatShape,
                                            color = Color.Transparent,
                                            modifier = Modifier
                                                .width(134.dp)
                                                .glassSurface(
                                                    shape = formatShape,
                                                    accent = if (isSelected) accent else null,
                                                    emphasized = isSelected
                                                )
                                                .testTag("format_chip_${format.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    FormatBadge(format = format, compact = true)
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            tint = accent,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = format.compressionProfile,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = state.selectedFormat == ArchiveFormat.ZIP) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = stringResource(R.string.create_compression_label),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    val levels = CompressionLevel.entries
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        levels.forEachIndexed { index, level ->
                                            SegmentedButton(
                                                selected = state.compressionLevel == level,
                                                onClick = { onCompressionSelect(level) },
                                                shape = SegmentedButtonDefaults.itemShape(index = index, count = levels.size),
                                                modifier = Modifier.testTag("compression_level_${level.name.lowercase()}")
                                            ) {
                                                Text(stringResource(level.labelRes), maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = state.password,
                                onValueChange = onPasswordChange,
                                label = { Text(stringResource(R.string.create_password_label)) },
                                placeholder = { Text(stringResource(R.string.create_password_placeholder)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = if (state.passwordFormatConflict) MaterialTheme.colorScheme.error
                                        else if (state.password.isNotEmpty()) orangeAccent
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible },
                                        modifier = Modifier.testTag("create_password_toggle_visibility")
                                    ) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff
                                            else Icons.Outlined.Visibility,
                                            contentDescription = stringResource(
                                                if (passwordVisible) R.string.cd_hide_password
                                                else R.string.cd_show_password
                                            )
                                        )
                                    }
                                },
                                supportingText = {
                                    Text(
                                        text = stringResource(
                                            if (state.passwordFormatConflict) R.string.create_password_format_warning
                                            else R.string.create_password_hint
                                        ),
                                        color = if (state.passwordFormatConflict) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                isError = state.passwordFormatConflict,
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None
                                else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_password_input")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.create_split_label),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SplitSizeOption.entries.forEach { option ->
                                        FilterChip(
                                            selected = state.splitSizeOption == option,
                                            onClick = { onSplitSizeSelect(option) },
                                            label = { Text(stringResource(option.labelRes), maxLines = 1) },
                                            modifier = Modifier.testTag("create_split_${option.name.lowercase()}")
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(
                                        if (state.splitFormatConflict) R.string.create_split_format_warning
                                        else R.string.create_split_hint
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.splitFormatConflict) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = !state.selectedFormat.supportsMultipleFiles) {
                                Surface(
                                    color = if (state.singleFileConflict) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = if (state.singleFileConflict) MaterialTheme.colorScheme.error
                                            else greenAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(
                                                if (state.singleFileConflict) R.string.single_file_warning
                                                else R.string.create_single_file_hint
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (state.singleFileConflict) MaterialTheme.colorScheme.onErrorContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 3: Action CTAs
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onShareClick,
                            enabled = state.canBuild,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.5.dp, if (state.canBuild) orangeAccent else MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(vertical = 15.dp, horizontal = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.create_btn_share), maxLines = 1)
                        }
                        Button(
                            onClick = onSaveClick,
                            enabled = state.canBuild,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = orangeAccent,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 15.dp, horizontal = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_save_button")
                        ) {
                            Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (state.isSplitZipActive) R.string.create_btn_save_parts
                                    else R.string.create_btn_save
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Selected items header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.create_selected_items, state.selectedItems.size),
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (state.selectedItems.isNotEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.create_total_original,
                                        FormatUtils.formatBytes(state.totalSizeBytes)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (state.selectedItems.isNotEmpty()) {
                            TextButton(onClick = onClearAll, modifier = Modifier.testTag("create_clear_all_button")) {
                                Text(stringResource(R.string.create_clear_all))
                            }
                        }
                    }
                }

                if (state.selectedItems.isEmpty()) {
                    item {
                        val emptyShape = RoundedCornerShape(16.dp)
                        Surface(
                            color = Color.Transparent,
                            shape = emptyShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(shape = emptyShape)
                        ) {
                            Text(
                                text = stringResource(R.string.create_empty_items),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(state.selectedItems, key = { it.uri.toString() }) { item ->
                        val itemShape = RoundedCornerShape(14.dp)
                        Surface(
                            shape = itemShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(shape = itemShape)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FileTypeIconBox(fileName = item.relativeName, isDirectory = false)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.relativeName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = FormatUtils.formatBytes(item.sizeBytes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                IconButton(onClick = { onRemoveItem(item.uri) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cd_remove),
                                        modifier = Modifier.size(19.dp)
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
private fun SourceOutlineCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        shape = cardShape,
        color = Color.Transparent,
        modifier = modifier.glassSurface(shape = cardShape, accent = tint, emphasized = true)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(tint.copy(alpha = 0.12f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
