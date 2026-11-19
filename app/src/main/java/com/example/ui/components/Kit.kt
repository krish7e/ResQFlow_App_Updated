package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.Severity
import com.example.ui.theme.ResQColors
import kotlin.math.roundToInt

fun timeAgo(epochMs: Long): String {
    val m = ((System.currentTimeMillis() - epochMs) / 60_000.0).roundToInt()
    if (m < 1) return "just now"
    if (m < 60) return "$m min ago"
    val h = m / 60.0
    if (h < 24) return if (h < 10) "${String.format("%.1f", h)} h ago" else "${h.roundToInt()} h ago"
    return "${(h / 24.0).roundToInt()} d ago"
}

@Composable
fun ResQPanel(
    modifier: Modifier = Modifier,
    border: BorderStroke? = BorderStroke(1.dp, ResQColors.Border),
    containerColor: Color = ResQColors.Card,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = border,
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = ResQColors.Foreground,
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun PillBadge(
    text: String,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bgColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (leadingIcon != null) leadingIcon()
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
            )
        }
    }
}

@Composable
fun SevBadge(severity: Severity, modifier: Modifier = Modifier) {
    val fg = ResQColors.forSeverity(severity)
    val bg = when (severity) {
        Severity.CRITICAL -> ResQColors.SevCritical.copy(alpha = 0.14f)
        Severity.HIGH -> ResQColors.SevHigh.copy(alpha = 0.14f)
        Severity.MEDIUM -> ResQColors.SevMedium.copy(alpha = 0.22f)
        Severity.LOW -> ResQColors.SevLow.copy(alpha = 0.14f)
        Severity.UNKNOWN -> ResQColors.SevUnknown.copy(alpha = 0.18f)
    }
    val textColor = if (severity == Severity.MEDIUM) Color(0xFF785300) else fg
    PillBadge(text = severity.label, bgColor = bg, fgColor = textColor, modifier = modifier)
}

@Composable
fun SimBadge(label: String = "Simulated", modifier: Modifier = Modifier) {
    PillBadge(
        text = label,
        bgColor = ResQColors.SimBg,
        fgColor = ResQColors.SimFg,
        modifier = modifier,
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Science,
                contentDescription = null,
                tint = ResQColors.SimFg,
                modifier = Modifier.size(12.dp),
            )
        },
    )
}

@Composable
fun VerifiedBadge(verified: Boolean, modifier: Modifier = Modifier) {
    if (verified) {
        PillBadge(
            text = "Verified",
            bgColor = ResQColors.Success.copy(alpha = 0.14f),
            fgColor = ResQColors.Success,
            modifier = modifier,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = ResQColors.Success,
                    modifier = Modifier.size(12.dp),
                )
            },
        )
    } else {
        PillBadge(
            text = "Unverified",
            bgColor = ResQColors.Muted,
            fgColor = ResQColors.MutedForeground,
            modifier = modifier,
        )
    }
}

enum class MeterTone { PRIMARY, EMERGENCY, SUCCESS, WARNING }

@Composable
fun MeterBar(
    value: Double,
    tone: MeterTone = MeterTone.PRIMARY,
    modifier: Modifier = Modifier,
) {
    val color = when (tone) {
        MeterTone.PRIMARY -> ResQColors.Primary
        MeterTone.EMERGENCY -> ResQColors.Emergency
        MeterTone.SUCCESS -> ResQColors.Success
        MeterTone.WARNING -> ResQColors.Warning
    }
    val clamped = value.coerceIn(0.0, 1.0).toFloat()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(ResQColors.Muted),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(8.dp)
                .clip(CircleShape)
                .background(color),
        )
    }
}

@Composable
fun RowScope.StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
) {
    ResQPanel(modifier = modifier.weight(1f)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ResQColors.MutedForeground,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = ResQColors.Foreground,
        )
        if (sub != null) {
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = ResQColors.MutedForeground,
            )
        }
    }
}

data class ChipOption<T>(val value: T, val label: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> FilterChipGroup(
    options: List<ChipOption<T>>,
    selected: List<T>,
    onSelectionChange: (List<T>) -> Unit,
    multiSelect: Boolean = false,
    scrollable: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val content: @Composable () -> Unit = {
        options.forEach { opt ->
            val isSelected = opt.value in selected
            Surface(
                modifier = Modifier
                    .testTag("chip_${opt.label.lowercase().replace(" ", "_")}")
                    .clip(CircleShape)
                    .clickable {
                        if (multiSelect) {
                            val next = if (isSelected) selected - opt.value else selected + opt.value
                            onSelectionChange(next)
                        } else {
                            onSelectionChange(listOf(opt.value))
                        }
                    },
                shape = CircleShape,
                color = if (isSelected) ResQColors.Primary else ResQColors.Card,
                border = BorderStroke(1.dp, if (isSelected) ResQColors.Primary else ResQColors.Border),
            ) {
                Text(
                    text = opt.label,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) Color.White else ResQColors.Foreground,
                )
            }
        }
    }

    if (scrollable) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content()
        }
    } else {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content()
        }
    }
}
