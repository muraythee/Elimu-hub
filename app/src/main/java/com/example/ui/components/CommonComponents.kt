package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.CbcAssessment
import com.example.data.model.CbcLevel
import com.example.data.model.Student
import com.example.data.model.SyncMetadata
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.example.ui.theme.CbcAeBar
import com.example.ui.theme.CbcAeBg
import com.example.ui.theme.CbcAeBgDark
import com.example.ui.theme.CbcAeFg
import com.example.ui.theme.CbcAeFgDark
import com.example.ui.theme.CbcBeBar
import com.example.ui.theme.CbcBeBg
import com.example.ui.theme.CbcBeBgDark
import com.example.ui.theme.CbcBeFg
import com.example.ui.theme.CbcBeFgDark
import com.example.ui.theme.CbcEeBar
import com.example.ui.theme.CbcEeBg
import com.example.ui.theme.CbcEeBgDark
import com.example.ui.theme.CbcEeFg
import com.example.ui.theme.CbcEeFgDark
import com.example.ui.theme.CbcMeBar
import com.example.ui.theme.CbcMeBg
import com.example.ui.theme.CbcMeBgDark
import com.example.ui.theme.CbcMeFg
import com.example.ui.theme.CbcMeFgDark
import com.example.ui.theme.ColorPalettePreset
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusAbsentFg
import com.example.ui.theme.StatusExcusedBg
import com.example.ui.theme.StatusExcusedFg
import com.example.ui.theme.StatusLateBg
import com.example.ui.theme.StatusLateFg
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusPresentFg
import com.example.ui.theme.ThemeMode
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

@Composable
fun cbcColors(level: CbcLevel): Triple<Color, Color, Color> {
    val dark = LocalIsDarkTheme.current
    return when (level) {
        CbcLevel.EE -> Triple(if (dark) CbcEeBgDark else CbcEeBg, if (dark) CbcEeFgDark else CbcEeFg, CbcEeBar)
        CbcLevel.ME -> Triple(if (dark) CbcMeBgDark else CbcMeBg, if (dark) CbcMeFgDark else CbcMeFg, CbcMeBar)
        CbcLevel.AE -> Triple(if (dark) CbcAeBgDark else CbcAeBg, if (dark) CbcAeFgDark else CbcAeFg, CbcAeBar)
        CbcLevel.BE -> Triple(if (dark) CbcBeBgDark else CbcBeBg, if (dark) CbcBeFgDark else CbcBeFg, CbcBeBar)
    }
}

@Composable
fun attendanceColors(status: AttendanceStatus): Pair<Color, Color> {
    val dark = LocalIsDarkTheme.current
    return when (status) {
        AttendanceStatus.PRESENT -> if (dark) Color(0xFF064E3B) to Color(0xFFA7F3D0) else StatusPresentBg to StatusPresentFg
        AttendanceStatus.LATE -> if (dark) Color(0xFF78350F) to Color(0xFFFDE68A) else StatusLateBg to StatusLateFg
        AttendanceStatus.ABSENT -> if (dark) Color(0xFF7F1D1D) to Color(0xFFFECACA) else StatusAbsentBg to StatusAbsentFg
        AttendanceStatus.EXCUSED -> if (dark) Color(0xFF0C4A6E) to Color(0xFFBAE6FD) else StatusExcusedBg to StatusExcusedFg
    }
}

@Composable
fun CbcLevelBadge(
    level: CbcLevel,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (bg, fg, _) = cbcColors(level)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = if (compact) level.code else "${level.code} • ${level.shortTitle}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AttendanceStatusPill(
    status: AttendanceStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = attendanceColors(status)
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RoleBadge(
    role: WorkspaceRole,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    extraRoleCount: Int = 0
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("role_badge_button")
    ) {
        Text(
            text = if (extraRoleCount > 0) "${role.shortBadge} +$extraRoleCount" else role.shortBadge,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun OfflineStatusChip(
    syncMetadata: SyncMetadata,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalIsDarkTheme.current
    val (icon, label, bg, fg) = when {
        !syncMetadata.isOnline -> Quad(
            Icons.Rounded.CloudOff,
            if (syncMetadata.pendingCount > 0) "Offline • ${syncMetadata.pendingCount}" else "Offline",
            if (dark) CbcBeBgDark else CbcBeBg,
            if (dark) CbcBeFgDark else CbcBeFg
        )
        syncMetadata.hasPendingWrites -> Quad(
            Icons.Rounded.CloudSync,
            "Syncing ${syncMetadata.pendingCount}",
            if (dark) CbcAeBgDark else CbcAeBg,
            if (dark) CbcAeFgDark else CbcAeFg
        )
        else -> Quad(
            Icons.Rounded.CloudDone,
            "Synced",
            if (dark) CbcEeBgDark else CbcEeBg,
            if (dark) CbcEeFgDark else CbcEeFg
        )
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("sync_status_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun CompetencyDistributionBar(
    assessments: List<CbcAssessment>,
    modifier: Modifier = Modifier
) {
    val counts = CbcCurriculum.distribution(assessments)
    val total = assessments.size.coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            if (assessments.isEmpty()) {
                drawRoundRect(
                    color = Color(0xFFE0D9CC),
                    size = size,
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            } else {
                var x = 0f
                val segments = listOf(
                    CbcLevel.EE to CbcEeBar,
                    CbcLevel.ME to CbcMeBar,
                    CbcLevel.AE to CbcAeBar,
                    CbcLevel.BE to CbcBeBar
                )
                segments.forEach { (lvl, color) ->
                    val w = (counts[lvl] ?: 0).toFloat() / total.toFloat() * size.width
                    if (w > 0f) {
                        drawRect(color = color, topLeft = Offset(x, 0f), size = Size(w, size.height))
                        x += w
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CbcLevel.entries.forEach { level ->
                val (_, fg, dotColor) = cbcColors(level)
                val count = counts[level] ?: 0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${level.code}: $count",
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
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

@Composable
fun ThemeControlsCard(
    themeMode: ThemeMode,
    colorPalette: ColorPalettePreset,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (ColorPalettePreset) -> Unit,
    rainbowAutoShift: Boolean = true,
    rainbowHue: Float = 200f,
    onToggleRainbowAutoShift: (Boolean) -> Unit = {},
    onRainbowHueChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val rainbowBrush = Brush.sweepGradient(
        colors = listOf(
            Color(0xFFEF4444),
            Color(0xFFF59E0B),
            Color(0xFF10B981),
            Color(0xFF06B6D4),
            Color(0xFF3B82F6),
            Color(0xFF8B5CF6),
            Color(0xFFEC4899),
            Color(0xFFEF4444)
        )
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Display Mode",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = themeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectThemeMode(mode) },
                        leadingIcon = {
                            Icon(
                                imageVector = when (mode) {
                                    ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(mode.shortLabel, maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Color Theme",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ColorPalettePreset.entries.forEach { preset ->
                    val selected = colorPalette == preset
                    val swatch = if (isDark) preset.swatchDark else preset.swatchLight
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onSelectPalette(preset) }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag("palette_${preset.name.lowercase()}")
                    ) {
                        val boxMod = if (preset == ColorPalettePreset.RAINBOW) {
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(rainbowBrush)
                        } else {
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        }
                        Box(
                            modifier = boxMod,
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "${preset.label} selected",
                                    tint = if (isDark && preset != ColorPalettePreset.RAINBOW) Color(0xFF0A0A0A) else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (colorPalette == ColorPalettePreset.RAINBOW) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Shift rainbow automatically",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (rainbowAutoShift) "Gently glides across the full spectrum"
                                else "Paused — pick your favorite color below",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = rainbowAutoShift,
                            onCheckedChange = onToggleRainbowAutoShift,
                            modifier = Modifier.testTag("rainbow_auto_shift_switch")
                        )
                    }
                    if (!rainbowAutoShift) {
                        val spectrumBrush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFEF4444),
                                Color(0xFFF59E0B),
                                Color(0xFF22C55E),
                                Color(0xFF06B6D4),
                                Color(0xFF3B82F6),
                                Color(0xFF8B5CF6),
                                Color(0xFFEC4899),
                                Color(0xFFEF4444)
                            )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(spectrumBrush)
                        )
                        Slider(
                            value = rainbowHue,
                            onValueChange = onRainbowHueChange,
                            valueRange = 0f..360f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = Color.Transparent,
                                inactiveTrackColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rainbow_hue_slider")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceBottomSheet(
    themeMode: ThemeMode,
    colorPalette: ColorPalettePreset,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (ColorPalettePreset) -> Unit,
    rainbowAutoShift: Boolean = true,
    rainbowHue: Float = 200f,
    onToggleRainbowAutoShift: (Boolean) -> Unit = {},
    onRainbowHueChange: (Float) -> Unit = {},
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column {
                Text("Appearance & Colors", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Follows your device theme first. Pick Rainbow to shift colors smoothly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ThemeControlsCard(
                themeMode = themeMode,
                colorPalette = colorPalette,
                onSelectThemeMode = onSelectThemeMode,
                onSelectPalette = onSelectPalette,
                rainbowAutoShift = rainbowAutoShift,
                rainbowHue = rainbowHue,
                onToggleRainbowAutoShift = onToggleRainbowAutoShift,
                onRainbowHueChange = onRainbowHueChange
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector = Icons.Rounded.Inbox
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(onClick = onAction, shape = RoundedCornerShape(12.dp)) {
                    Text(actionLabel)
                }
            }
        }
    }
}

fun formatKes(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    return "KES ${nf.format(amount)}"
}

object ReportCardExporter {
    fun buildShareText(
        profile: UserProfile,
        student: Student,
        assessments: List<CbcAssessment>,
        attendance: List<AttendanceRecord>
    ): String {
        val sb = StringBuilder()
        val overall = CbcCurriculum.aggregateLevel(assessments)
        val present = attendance.count { it.statusEnum == AttendanceStatus.PRESENT || it.statusEnum == AttendanceStatus.LATE }
        val totalDays = attendance.size
        sb.appendLine("══════════════════════════════")
        sb.appendLine(profile.schoolName.uppercase(Locale.getDefault()))
        sb.appendLine("${profile.schoolCategoryEnum.label} (${profile.schoolCategoryEnum.gradeRange})")
        sb.appendLine("KENYA CBC LEARNER REPORT CARD")
        sb.appendLine("${profile.county} County • ${profile.currentTerm} ${profile.academicYear}")
        sb.appendLine("══════════════════════════════")
        sb.appendLine("Learner: ${student.fullName}")
        sb.appendLine("NEMIS UPI: ${student.upiNumber}")
        sb.appendLine("Level: ${student.gradeLevel} ${student.stream} (${student.pathway})")
        sb.appendLine("Overall Performance: ${overall.code} — ${overall.title}")
        sb.appendLine("Attendance: $present / $totalDays school days")
        sb.appendLine("------------------------------")
        assessments.groupBy { it.learningArea }.forEach { (area, list) ->
            val areaLevel = CbcCurriculum.aggregateLevel(list)
            val avg = list.map { it.numericScore.toInt() }.average().toInt()
            sb.appendLine("• $area: ${areaLevel.code} ($avg%) — ${areaLevel.shortTitle}")
            list.forEach { a ->
                sb.appendLine("   - ${a.strand}: ${a.levelEnum.code} (${a.numericScore}%)")
            }
        }
        sb.appendLine("------------------------------")
        sb.appendLine("Key: EE = Exceeding (80-100%) | ME = Meeting (60-79%) | AE = Approaching (40-59%) | BE = Below (0-39%)")
        sb.appendLine("Generated via ElimuHub")
        return sb.toString()
    }

    fun shareAsText(
        context: Context,
        profile: UserProfile,
        student: Student,
        assessments: List<CbcAssessment>,
        attendance: List<AttendanceRecord>
    ) {
        val text = buildShareText(profile, student, assessments, attendance)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${student.fullName} — CBC Report Card (${profile.currentTerm})")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share CBC Report Card"))
    }

    fun printReportCardPdf(
        context: Context,
        profile: UserProfile,
        student: Student,
        assessments: List<CbcAssessment>,
        attendance: List<AttendanceRecord>
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "CBC_Report_${student.fullName.replace(" ", "_")}_${profile.currentTerm}"
        printManager.print(jobName, object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                val pdf = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas

                val headerBg = Paint().apply { color = android.graphics.Color.parseColor("#0E4D45") }
                canvas.drawRect(0f, 0f, 595f, 108f, headerBg)

                val titlePaint = Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 20f
                    isFakeBoldText = true
                }
                val subPaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#D1ECE7")
                    textSize = 11f
                }
                canvas.drawText(profile.schoolName.uppercase(Locale.getDefault()), 36f, 46f, titlePaint)
                canvas.drawText("${profile.schoolCategoryEnum.label.uppercase(Locale.getDefault())} (${profile.schoolCategoryEnum.gradeRange})  •  KENYA CBC LEARNER REPORT CARD", 36f, 68f, subPaint)
                canvas.drawText("${profile.county} County  •  ${profile.currentTerm} ${profile.academicYear}  •  Code: ${profile.schoolCode}", 36f, 88f, subPaint)

                val bodyPaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#17211F")
                    textSize = 11f
                }
                val boldPaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#0E4D45")
                    textSize = 11.5f
                    isFakeBoldText = true
                }
                val linePaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#DDD5C7")
                    strokeWidth = 1f
                }

                var y = 140f
                canvas.drawText("Learner Name: ${student.fullName}", 36f, y, boldPaint)
                canvas.drawText("NEMIS UPI: ${student.upiNumber}", 360f, y, bodyPaint)
                y += 18f
                canvas.drawText("Grade / Stream: ${student.gradeLevel} ${student.stream} (${student.pathway})", 36f, y, bodyPaint)
                val present = attendance.count { it.statusEnum == AttendanceStatus.PRESENT || it.statusEnum == AttendanceStatus.LATE }
                canvas.drawText("Attendance: $present / ${attendance.size} days", 360f, y, bodyPaint)

                val overall = CbcCurriculum.aggregateLevel(assessments)
                y += 28f
                canvas.drawText("Overall CBC Performance: ${overall.code} — ${overall.title}", 36f, y, boldPaint)
                y += 16f
                canvas.drawLine(36f, y, 559f, y, linePaint)
                y += 20f

                canvas.drawText("LEARNING AREA", 36f, y, boldPaint)
                canvas.drawText("STRAND", 190f, y, boldPaint)
                canvas.drawText("SCORE", 390f, y, boldPaint)
                canvas.drawText("LEVEL", 455f, y, boldPaint)
                y += 8f
                canvas.drawLine(36f, y, 559f, y, linePaint)
                y += 18f

                assessments.take(18).forEach { a ->
                    if (y < 720f) {
                        canvas.drawText(a.learningArea.take(24), 36f, y, bodyPaint)
                        canvas.drawText(a.strand.take(30), 190f, y, bodyPaint)
                        canvas.drawText("${a.numericScore}%", 390f, y, bodyPaint)
                        canvas.drawText(a.levelEnum.code, 455f, y, boldPaint)
                        y += 18f
                    }
                }

                y += 14f
                canvas.drawLine(36f, y, 559f, y, linePaint)
                y += 22f
                canvas.drawText("CBC KEY:  EE = Exceeding (80-100%)   ME = Meeting (60-79%)   AE = Approaching (40-59%)   BE = Below (0-39%)", 36f, y, bodyPaint)
                y += 30f
                canvas.drawText("Class Facilitator Signature: ___________________", 36f, y, bodyPaint)
                canvas.drawText("Head Teacher Stamp: ___________________", 320f, y, bodyPaint)

                pdf.finishPage(page)
                try {
                    FileOutputStream(destination!!.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                } finally {
                    pdf.close()
                }
            }
        }, null)
    }
}
