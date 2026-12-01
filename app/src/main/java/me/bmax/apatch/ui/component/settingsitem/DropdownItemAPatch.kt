package me.bmax.apatch.ui.component.settingsitem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.bmax.apatch.ui.component.APDropdownMenu
import me.bmax.apatch.ui.component.APDropdownMenuItem
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.ActionItem
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
fun DropdownItemAPatch(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    valueColor: Color? = null,
    itemColors: List<Color>? = null,
) {
    val colors = APatchTheme.colors
    val density = LocalDensity.current
    val windowHeightPx = LocalWindowInfo.current.containerSize.height.toFloat()
    var expanded by remember { mutableStateOf(false) }
    var rowTopPx by remember { mutableFloatStateOf(0f) }
    var rowHeightPx by remember { mutableFloatStateOf(0f) }
    val openAbove = rowHeightPx > 0f &&
            rowTopPx + rowHeightPx / 2f > windowHeightPx / 2f
    val anchorHeight = if (rowHeightPx > 0f) with(density) { rowHeightPx.toDp() } else 62.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordinates ->
                rowTopPx = coordinates.positionInWindow().y
                rowHeightPx = coordinates.size.height.toFloat()
            }
    ) {
        ActionItem(
            icon = icon,
            title = title,
            summary = summary,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (valueColor != null) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(valueColor)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    APText(
                        text = items.getOrElse(selectedIndex) { "" },
                        style = APatchTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    APIcon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            onClick = { expanded = true },
        )

        APDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchorHeight = anchorHeight,
            openAbove = openAbove,
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                items.forEachIndexed { index, item ->
                    APDropdownMenuItem(
                        text = item,
                        onClick = {
                            expanded = false
                            onSelectedIndexChange(index)
                        },
                        leading = itemColors?.getOrNull(index)?.let { color ->
                            {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        },
                        trailing = if (index == selectedIndex) {
                            {
                                APIcon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}
