package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ArchiveFormat
import com.example.data.model.FormatCapability
import com.example.ui.components.CapabilityPill
import com.example.ui.components.FormatBadge
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.glassBarBrush
import com.example.ui.theme.glassSurface

private enum class FormatFilter(val labelRes: Int, val capability: FormatCapability?) {
    ALL(R.string.formats_filter_all, null),
    READ_WRITE(R.string.formats_filter_rw, FormatCapability.READ_WRITE),
    READ_ONLY(R.string.formats_filter_ro, FormatCapability.READ_ONLY),
    INFO(R.string.formats_filter_info, FormatCapability.INFO_ONLY)
}

@Composable
fun FormatsScreen(
    themeMode: ThemeMode,
    onBack: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onCreateWithFormat: (ArchiveFormat) -> Unit,
    onShareApp: () -> Unit,
    onSendFeedback: () -> Unit,
    modifier: Modifier = Modifier,
    notificationsEnabled: Boolean = true,
    onEnableNotifications: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(FormatFilter.ALL) }

    val greenAccent = MaterialTheme.colorScheme.primary
    val orangeAccent = MaterialTheme.colorScheme.secondary

    val rwCount = remember { ArchiveFormat.entries.count { it.capability == FormatCapability.READ_WRITE } }
    val roCount = remember { ArchiveFormat.entries.count { it.capability == FormatCapability.READ_ONLY } }
    val infoCount = remember { ArchiveFormat.entries.count { it.capability == FormatCapability.INFO_ONLY } }

    val filteredFormats = remember(searchQuery, activeFilter) {
        ArchiveFormat.entries.filter { fmt ->
            val matchesFilter = activeFilter.capability == null || fmt.capability == activeFilter.capability
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                fmt.label.lowercase().contains(q) ||
                fmt.extensions.any { it.contains(q) } ||
                fmt.summaryPt.lowercase().contains(q) ||
                fmt.detailsPt.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("formats_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = greenAccent
                        )
                    }
                    Text(
                        text = stringResource(R.string.formats_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = greenAccent,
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.formats_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Summary Stat Cards
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FormatSummaryOutlineCard(
                            count = "$rwCount",
                            label = stringResource(R.string.badge_read_write),
                            accent = greenAccent,
                            selected = activeFilter == FormatFilter.READ_WRITE,
                            onClick = {
                                activeFilter = if (activeFilter == FormatFilter.READ_WRITE) FormatFilter.ALL
                                else FormatFilter.READ_WRITE
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FormatSummaryOutlineCard(
                            count = "$roCount",
                            label = stringResource(R.string.badge_read_only),
                            accent = orangeAccent,
                            selected = activeFilter == FormatFilter.READ_ONLY,
                            onClick = {
                                activeFilter = if (activeFilter == FormatFilter.READ_ONLY) FormatFilter.ALL
                                else FormatFilter.READ_ONLY
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FormatSummaryOutlineCard(
                            count = "$infoCount",
                            label = stringResource(R.string.badge_info_only),
                            accent = MaterialTheme.colorScheme.onSurfaceVariant,
                            selected = activeFilter == FormatFilter.INFO,
                            onClick = {
                                activeFilter = if (activeFilter == FormatFilter.INFO) FormatFilter.ALL
                                else FormatFilter.INFO
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.formats_search_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("formats_search_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FormatFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(stringResource(filter.labelRes)) },
                                modifier = Modifier.testTag("formats_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                items(filteredFormats, key = { it.id }) { format ->
                    val cardShape = RoundedCornerShape(16.dp)
                    Surface(
                        shape = cardShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSurface(shape = cardShape)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FormatBadge(format = format)
                                    Text(
                                        text = format.extensions.joinToString(", ") { ".$it" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                CapabilityPill(capability = format.capability)
                            }
                            Text(
                                text = format.summaryPt,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = format.detailsPt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = format.compressionProfile,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = greenAccent
                                )
                                if (format.capability == FormatCapability.READ_WRITE) {
                                    FilledTonalButton(
                                        onClick = { onCreateWithFormat(format) },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("format_create_shortcut_${format.id}")
                                    ) {
                                        Icon(Icons.Rounded.AddBox, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.formats_use_format, format.label),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Theme & About Card
                item {
                    val aboutShape = RoundedCornerShape(18.dp)
                    Surface(
                        shape = aboutShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSurface(shape = aboutShape, accent = greenAccent, emphasized = true)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.theme_mode_label),
                                style = MaterialTheme.typography.titleSmall
                            )
                            val modes = listOf(
                                ThemeMode.LIGHT to R.string.theme_light,
                                ThemeMode.DARK to R.string.theme_dark,
                                ThemeMode.SYSTEM to R.string.theme_system
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                modes.forEachIndexed { idx, (mode, labelRes) ->
                                    SegmentedButton(
                                        selected = themeMode == mode,
                                        onClick = { onSelectThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                                        modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                    ) {
                                        Text(stringResource(labelRes), maxLines = 1)
                                    }
                                }
                            }

                            val notifAccent = if (notificationsEnabled) greenAccent else orangeAccent
                            val notifShape = RoundedCornerShape(14.dp)
                            Surface(
                                shape = notifShape,
                                color = notifAccent.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_notifications_row")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (notificationsEnabled) {
                                            Icons.Outlined.NotificationsActive
                                        } else {
                                            Icons.Outlined.NotificationsOff
                                        },
                                        contentDescription = null,
                                        tint = notifAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.notif_enable_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(
                                                if (notificationsEnabled) R.string.notif_status_enabled
                                                else R.string.notif_status_disabled
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (notificationsEnabled) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = stringResource(R.string.notif_status_enabled),
                                            tint = greenAccent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        FilledTonalButton(
                                            onClick = onEnableNotifications,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("settings_enable_notifications_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.notif_action_enable),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = greenAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.about_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = stringResource(R.string.about_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onShareApp,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("about_share_app_button")
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.about_share_app), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onSendFeedback,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("about_feedback_button")
                                ) {
                                    Icon(Icons.Outlined.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.about_rate_app), maxLines = 1)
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
private fun FormatSummaryOutlineCard(
    count: String,
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statShape = RoundedCornerShape(14.dp)
    Surface(
        onClick = onClick,
        shape = statShape,
        color = Color.Transparent,
        modifier = modifier.glassSurface(
            shape = statShape,
            accent = if (selected) accent else null,
            emphasized = selected
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
