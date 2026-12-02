package me.bmax.apatch.ui.component.labeltext

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.bmax.apatch.ui.component.APSurface
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
fun LabelTextAPatch(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color
) {
    APSurface(
        modifier = Modifier
            .padding(end = 4.dp)
            .then(modifier),
        shape = RoundedCornerShape(4.dp),
        color = containerColor
    ) {
        APText(
            text = label,
            style = APatchTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
