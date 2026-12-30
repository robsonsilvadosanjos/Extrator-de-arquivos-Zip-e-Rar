package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ArchiveFormat

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

private val LightColorScheme = lightColorScheme(
    primary = LeafGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = LeafGreenContainer,
    onPrimaryContainer = LeafGreenOnContainer,
    secondary = TangerineOrange,
    onSecondary = Color.White,
    secondaryContainer = TangerineContainer,
    onSecondaryContainer = TangerineOnContainer,
    tertiary = TangerineOrange,
    onTertiary = Color.White,
    tertiaryContainer = TangerineContainer,
    onTertiaryContainer = TangerineOnContainer,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineLight.copy(alpha = 0.85f)
)

private val DarkColorScheme = darkColorScheme(
    primary = LeafGreenDarkMode,
    onPrimary = Color(0xFF1A2D00),
    primaryContainer = LeafGreenContainerDark,
    onPrimaryContainer = LeafGreenOnContainerDark,
    secondary = TangerineOrangeDarkMode,
    onSecondary = Color(0xFF3A1A00),
    secondaryContainer = TangerineContainerDark,
    onSecondaryContainer = TangerineOnContainerDark,
    tertiary = TangerineOrangeDarkMode,
    onTertiary = Color(0xFF3A1A00),
    tertiaryContainer = TangerineContainerDark,
    onTertiaryContainer = TangerineOnContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineDark.copy(alpha = 0.85f)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

fun ArchiveFormat.accentColor(): Color = when (this) {
    ArchiveFormat.ZIP -> FormatZipColor
    ArchiveFormat.SEVEN_Z -> Format7zColor
    ArchiveFormat.RAR -> FormatRarColor
    ArchiveFormat.TAR, ArchiveFormat.TAR_GZ, ArchiveFormat.TAR_BZ2, ArchiveFormat.TAR_XZ -> FormatTarColor
    ArchiveFormat.ISO -> FormatIsoColor
    ArchiveFormat.GZ, ArchiveFormat.BZ2, ArchiveFormat.XZ, ArchiveFormat.LZMA, ArchiveFormat.LZ4 -> FormatStreamColor
    ArchiveFormat.AR, ArchiveFormat.CPIO -> FormatUnixColor
    ArchiveFormat.CAB, ArchiveFormat.LZIP, ArchiveFormat.LZOP -> FormatInfoColor
}

@Composable
fun ZipRarExtractorTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
