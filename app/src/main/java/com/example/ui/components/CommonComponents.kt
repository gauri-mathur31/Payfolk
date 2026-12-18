package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AttendanceStatus
import com.example.ui.theme.AbsentBorder
import com.example.ui.theme.AbsentContainer
import com.example.ui.theme.AbsentContent
import com.example.ui.theme.AbsentDot
import com.example.ui.theme.FullDayContainer
import com.example.ui.theme.FullDayContent
import com.example.ui.theme.FullDayDot
import com.example.ui.theme.HalfDayBorder
import com.example.ui.theme.HalfDayContainer
import com.example.ui.theme.HalfDayContent
import com.example.ui.theme.HalfDayDot
import com.example.ui.theme.OtFullBorder
import com.example.ui.theme.OtFullContainer
import com.example.ui.theme.OtFullContent
import com.example.ui.theme.OtFullDot
import com.example.ui.theme.OtHalfBorder
import com.example.ui.theme.OtHalfContainer
import com.example.ui.theme.OtHalfContent
import com.example.ui.theme.OtHalfDot
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftSurfaceVariant
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

data class StatusStyle(
    val container: Color,
    val content: Color,
    val border: Color,
    val dot: Color
)

fun attendanceStatusStyle(status: AttendanceStatus): StatusStyle {
    return when (status) {
        AttendanceStatus.FULL_DAY -> StatusStyle(
            container = FullDayContainer,
            content = FullDayContent,
            border = FullDayContainer,
            dot = FullDayDot
        )
        AttendanceStatus.HALF_DAY -> StatusStyle(
            container = HalfDayContainer,
            content = HalfDayContent,
            border = HalfDayBorder,
            dot = HalfDayDot
        )
        AttendanceStatus.ABSENT -> StatusStyle(
            container = AbsentContainer,
            content = AbsentContent,
            border = AbsentBorder,
            dot = AbsentDot
        )
        AttendanceStatus.OT_FULL -> StatusStyle(
            container = OtFullContainer,
            content = OtFullContent,
            border = OtFullBorder,
            dot = OtFullDot
        )
        AttendanceStatus.OT_HALF -> StatusStyle(
            container = OtHalfContainer,
            content = OtHalfContent,
            border = OtHalfBorder,
            dot = OtHalfDot
        )
    }
}

private val avatarPalettes = listOf(
    Color(0xFFE0F0EE) to Color(0xFF0F5C54),
    Color(0xFFF3ECE0) to Color(0xFF7D5517),
    Color(0xFFE7EEF6) to Color(0xFF28537A),
    Color(0xFFF2E8EE) to Color(0xFF7A385C),
    Color(0xFFE9F2E4) to Color(0xFF2D652E)
)

@Composable
fun MemberAvatar(
    fullName: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val initials = when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
    val palette = avatarPalettes[abs(fullName.hashCode()) % avatarPalettes.size]

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.first),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = palette.second,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceStatusPillSelector(
    selectedStatus: AttendanceStatus,
    memberId: Long,
    onSelect: (AttendanceStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AttendanceStatus.entries.forEach { status ->
            val isSelected = status == selectedStatus
            val style = attendanceStatusStyle(status)

            Surface(
                onClick = { onSelect(status) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("status_pill_${memberId}_${status.code}"),
                shape = RoundedCornerShape(50),
                color = if (isSelected) style.container else SoftSurfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) style.border else SoftBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = style.content,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(style.dot)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) style.content else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SummaryMetricCard(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    innerPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SoftBorder)
    ) {
        Column(modifier = Modifier.padding(innerPadding)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
