package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ArchiveFormat
import com.example.data.model.FormatCapability
import com.example.data.model.OperationProgress
import com.example.data.model.OperationResult
import com.example.ui.theme.accentColor
import com.example.ui.theme.glassDialogColor
import com.example.ui.viewmodel.PasswordPromptState
import com.example.util.FormatUtils

@Composable
fun FormatBadge(
    format: ArchiveFormat,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = format.accentColor()
    Surface(
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(if (compact) 7.dp else 10.dp),
        modifier = modifier
    ) {
        Text(
            text = format.label,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 3.dp else 5.dp
            )
        )
    }
}

@Composable
fun CapabilityPill(
    capability: FormatCapability,
    modifier: Modifier = Modifier
) {
    val (labelRes, tint) = when (capability) {
        FormatCapability.READ_WRITE -> R.string.badge_read_write to MaterialTheme.colorScheme.secondary
        FormatCapability.READ_ONLY -> R.string.badge_read_only to MaterialTheme.colorScheme.primary
        FormatCapability.INFO_ONLY -> R.string.badge_info_only to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

fun fileIconFor(name: String, isDirectory: Boolean): Pair<ImageVector, Color> {
    if (isDirectory) return Icons.Outlined.Folder to Color(0xFFD97706)
    val ext = name.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "svg" -> Icons.Outlined.Image to Color(0xFF0E7C7B)
        "mp4", "mkv", "mov", "avi", "webm" -> Icons.Outlined.VideoFile to Color(0xFF7B3FE4)
        "mp3", "wav", "flac", "aac", "ogg", "m4a" -> Icons.Outlined.AudioFile to Color(0xFFDB2777)
        "pdf" -> Icons.Outlined.PictureAsPdf to Color(0xFFDC2626)
        "zip", "7z", "rar", "tar", "gz", "bz2", "xz", "lzma", "lz4", "iso", "ar", "cpio" -> Icons.Outlined.FolderZip to Color(0xFF1A4FD6)
        "kt", "java", "py", "js", "ts", "html", "css", "json", "xml", "yaml", "yml", "c", "cpp", "cs" -> Icons.Outlined.Code to Color(0xFF0284C7)
        "txt", "md", "doc", "docx", "rtf", "csv", "log", "xls", "xlsx", "ppt", "pptx" -> Icons.Outlined.Description to Color(0xFF475569)
        else -> Icons.AutoMirrored.Outlined.InsertDriveFile to Color(0xFF64748B)
    }
}

@Composable
fun FileTypeIconBox(
    fileName: String,
    isDirectory: Boolean,
    modifier: Modifier = Modifier
) {
    val (icon, tint) = fileIconFor(fileName, isDirectory)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.12f))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun OperationProgressDialog(
    progress: OperationProgress,
    onCancel: () -> Unit,
    notificationsEnabled: Boolean = true,
    onEnableNotifications: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = { },
        containerColor = glassDialogColor(),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = progress.statusLabel ?: stringResource(
                        if (progress.isExtracting) R.string.progress_extracting
                        else R.string.progress_compressing
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = progress.currentFileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val fraction = progress.fraction
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val safeTotal = progress.totalItems.coerceAtLeast(1)
                    Text(
                        text = "${progress.processedItems}/${pluralStringResource(R.plurals.items_count_plural, safeTotal, safeTotal)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatBytes(progress.processedBytes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!notificationsEnabled && onEnableNotifications != null) {
                    TextButton(
                        onClick = onEnableNotifications,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("progress_enable_notifications")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.notif_progress_banner_cta),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("progress_cancel_button")
            ) {
                Text(stringResource(R.string.progress_cancel))
            }
        }
    )
}

@Composable
fun OperationResultDialog(
    result: OperationResult,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogColor(),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        title = {
            Text(text = result.title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.result_saved_to, result.destinationLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(stringResource(R.string.metric_files), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${result.itemCount}", style = MaterialTheme.typography.titleMedium)
                        }
                        Column {
                            Text(stringResource(R.string.metric_size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatBytes(result.outputSizeBytes), style = MaterialTheme.typography.titleMedium)
                        }
                        Column {
                            Text(stringResource(R.string.metric_time), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (result.elapsedMillis < 1000) "${result.elapsedMillis} ms"
                                else "${String.format(Locale.forLanguageTag("pt-BR"), "%.1f", result.elapsedMillis / 1000.0)} s",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (result.shareableFiles.isNotEmpty()) {
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("result_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (result.isExtraction) R.string.result_share_extracted
                            else R.string.result_share_archive
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("result_done_button")
            ) {
                Text(stringResource(R.string.result_done))
            }
        }
    )
}

@Composable
fun ArchivePasswordDialog(
    prompt: PasswordPromptState,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember(prompt.displayName) { mutableStateOf("") }
    var passwordVisible by remember(prompt.displayName) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogColor(),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.password_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.password_dialog_body, prompt.displayName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.password_dialog_hint)) },
                    singleLine = true,
                    isError = prompt.errorMessage != null,
                    supportingText = prompt.errorMessage?.let { msg ->
                        {
                            Text(
                                text = msg,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("password_dialog_error")
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onConfirm(password) }
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("password_dialog_toggle_visibility")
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
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_dialog_input")
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("password_dialog_cancel")
            ) {
                Text(stringResource(R.string.password_dialog_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(password) },
                modifier = Modifier.testTag("password_dialog_confirm")
            ) {
                Text(stringResource(R.string.password_dialog_confirm))
            }
        }
    )
}

