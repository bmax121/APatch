package me.bmax.apatch.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.bmax.apatch.ui.theme.LocalEnableBlur
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.ui.theme.apatch.LocalAPContentColor
import me.bmax.apatch.ui.theme.blurEffect
import me.bmax.apatch.ui.theme.rememberBlurBackdrop
import me.bmax.apatch.ui.theme.withBackdrop
import me.bmax.apatch.util.ui.LocalAPBottomBarPadding
import me.bmax.apatch.util.ui.LocalAPBottomBarVisible

@Composable
fun APText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalAPContentColor.current,
    style: TextStyle = APatchTheme.typography.bodyMedium,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    textDecoration: TextDecoration? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    fontSize: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    val resolvedStyle = style.copy(
        color = color,
        fontWeight = fontWeight ?: style.fontWeight,
        fontSize = if (fontSize == TextUnit.Unspecified) style.fontSize else fontSize,
        lineHeight = if (lineHeight == TextUnit.Unspecified) style.lineHeight else lineHeight,
        textAlign = textAlign ?: style.textAlign,
        textDecoration = textDecoration ?: style.textDecoration,
    )
    BasicText(
        text = text,
        modifier = modifier,
        style = resolvedStyle,
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap,
    )
}

@Composable
fun APIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalAPContentColor.current,
) {
    APIcon(
        painter = rememberVectorPainter(imageVector),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
    )
}

@Composable
fun APIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalAPContentColor.current,
) {
    val colorFilter = if (tint == Color.Unspecified) null else ColorFilter.tint(tint)
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier.defaultMinSize(22.dp, 22.dp),
        contentScale = ContentScale.Fit,
        colorFilter = colorFilter,
    )
}

@Composable
fun APSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color = APatchTheme.colors.surface,
    contentColor: Color = APatchTheme.colors.textPrimary,
    border: BorderStroke? = BorderStroke(1.dp, APatchTheme.colors.border),
    shadowElevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = APatchTheme.colors
    val appliedModifier = modifier
        .then(
            if (shadowElevation > 0.dp) {
                Modifier.shadow(
                    elevation = shadowElevation,
                    shape = shape,
                    ambientColor = colors.scrim,
                    spotColor = colors.scrim,
                )
            } else Modifier
        )
        .clip(shape)
        .background(color, shape)
        .then(if (border != null) Modifier.border(border, shape) else Modifier)

    CompositionLocalProvider(LocalAPContentColor provides contentColor) {
        Box(modifier = appliedModifier, content = content)
    }
}

@Composable
fun APCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    containerColor: Color = APatchTheme.colors.surface,
    contentColor: Color = APatchTheme.colors.textPrimary,
    borderColor: Color = APatchTheme.colors.border,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = APatchTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cardScale",
    )
    val animatedBg by animateColorAsState(
        targetValue = if (onClick != null && isPressed) colors.surfacePressed else containerColor,
        animationSpec = tween(120),
        label = "cardBg",
    )

    val cardModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (!colors.isDark) {
                Modifier.shadow(
                    elevation = 2.dp,
                    shape = shape,
                    ambientColor = Color(0x140F172A),
                    spotColor = Color(0x140F172A),
                )
            } else Modifier
        )
        .clip(shape)
        .background(animatedBg, shape)
        .border(1.dp, borderColor, shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick,
                )
            } else Modifier
        )

    CompositionLocalProvider(LocalAPContentColor provides contentColor) {
        Column(
            modifier = cardModifier.padding(contentPadding),
            content = content,
        )
    }
}

enum class APButtonVariant {
    Primary,
    Secondary,
    Tonal,
    Danger,
    Ghost,
}

@Composable
fun APButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: APButtonVariant = APButtonVariant.Primary,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val colors = APatchTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btnScale",
    )

    val (bg, fg, border) = when (variant) {
        APButtonVariant.Primary -> Triple(
            if (enabled) colors.accent else colors.surfaceVariant,
            if (enabled) colors.onAccent else colors.textTertiary,
            null,
        )
        APButtonVariant.Secondary -> Triple(
            if (enabled) colors.surfaceVariant else colors.surfaceVariant.copy(alpha = 0.5f),
            if (enabled) colors.textPrimary else colors.textTertiary,
            BorderStroke(1.dp, colors.borderStrong),
        )
        APButtonVariant.Tonal -> Triple(
            if (enabled) colors.accentSubtle else colors.surfaceVariant.copy(alpha = 0.5f),
            if (enabled) colors.accent else colors.textTertiary,
            BorderStroke(1.dp, if (enabled) colors.accentBorder else colors.border),
        )
        APButtonVariant.Danger -> Triple(
            if (enabled) colors.danger else colors.surfaceVariant,
            if (enabled) colors.onDanger else colors.textTertiary,
            null,
        )
        APButtonVariant.Ghost -> Triple(
            Color.Transparent,
            if (enabled) colors.accent else colors.textTertiary,
            null,
        )
    }

    val animatedBg by animateColorAsState(
        targetValue = if (isPressed && enabled && bg != Color.Transparent) {
            bg.copy(alpha = (bg.alpha * 0.85f).coerceIn(0f, 1f))
        } else if (isPressed && enabled && variant == APButtonVariant.Ghost) {
            colors.accentSubtle
        } else {
            bg
        },
        animationSpec = tween(100),
        label = "btnBg",
    )

    CompositionLocalProvider(LocalAPContentColor provides fg) {
        Row(
            modifier = modifier
                .scale(scale)
                .clip(shape)
                .background(animatedBg, shape)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick,
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun APIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = APatchTheme.colors.surfaceVariant.copy(alpha = 0.65f),
    contentColor: Color = APatchTheme.colors.textPrimary,
    borderColor: Color = APatchTheme.colors.border,
    size: Dp = 40.dp,
    shape: Shape = RoundedCornerShape(13.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "iconBtnScale",
    )
    val fg = if (enabled) contentColor else APatchTheme.colors.textTertiary

    CompositionLocalProvider(LocalAPContentColor provides fg) {
        Box(
            modifier = modifier
                .size(size)
                .scale(scale)
                .clip(shape)
                .background(containerColor, shape)
                .border(1.dp, borderColor, shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@Composable
fun APFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    tonal: Boolean = false,
    icon: @Composable () -> Unit,
) {
    val colors = APatchTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "fabScale",
    )
    val shape = RoundedCornerShape(18.dp)
    val background = if (tonal) colors.surface else colors.accent
    val foreground = if (tonal) colors.textPrimary else colors.onAccent

    CompositionLocalProvider(LocalAPContentColor provides foreground) {
        Row(
            modifier = modifier
                .then(if (text == null) Modifier.size(if (tonal) 48.dp else 56.dp) else Modifier)
                .scale(scale)
                .shadow(
                    elevation = if (tonal) 6.dp else 10.dp,
                    shape = shape,
                    ambientColor = if (tonal) colors.scrim else colors.accent.copy(alpha = 0.4f),
                    spotColor = if (tonal) colors.scrim else colors.accent.copy(alpha = 0.45f),
                )
                .clip(shape)
                .background(background, shape)
                .border(1.dp, if (tonal) colors.border else Color.White.copy(alpha = 0.18f), shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
                .then(
                    if (text != null) {
                        Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    } else {
                        Modifier
                    }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            icon()
            if (text != null) {
                Spacer(Modifier.width(10.dp))
                APText(
                    text = text,
                    style = APatchTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = foreground,
                )
            }
        }
    }
}

@Composable
fun APSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = APatchTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled && checked -> colors.accent.copy(alpha = 0.4f)
            !enabled -> colors.surfaceVariant.copy(alpha = 0.5f)
            checked -> colors.accent
            else -> colors.surfacePressed
        },
        animationSpec = tween(180),
        label = "switchTrack",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            checked -> Color.Transparent
            else -> colors.borderStrong
        },
        animationSpec = tween(180),
        label = "switchBorder",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "switchThumb",
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed && enabled) 23.dp else 20.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "switchThumbWidth",
    )
    val thumbColor = when {
        !enabled -> Color.White.copy(alpha = 0.6f)
        checked -> colors.onAccent
        colors.isDark -> Color(0xFFD0D7E4)
        else -> Color.White
    }

    val clickModifier = if (onCheckedChange != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = { onCheckedChange(!checked) },
        )
    } else Modifier

    Box(
        modifier = modifier
            .width(46.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor, CircleShape)
            .border(1.dp, borderColor, CircleShape)
            .then(clickModifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        val offset = if (checked && isPressed && enabled) thumbOffset - 3.dp else thumbOffset
        Box(
            modifier = Modifier
                .padding(start = offset)
                .width(thumbWidth)
                .height(20.dp)
                .shadow(2.dp, CircleShape)
                .background(thumbColor, CircleShape)
        )
    }
}

@Composable
fun APRadioIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = APatchTheme.colors
    val ringColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.borderStrong,
        animationSpec = tween(160),
        label = "radioRing",
    )
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "radioDot",
    )

    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(2.dp, ringColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (dotScale > 0.01f) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .scale(dotScale)
                    .background(colors.accent, CircleShape)
            )
        }
    }
}

@Composable
fun APBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = APatchTheme.colors.accentSubtle,
    contentColor: Color = APatchTheme.colors.accent,
    borderColor: Color = Color.Transparent,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(containerColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, RoundedCornerShape(7.dp))
                } else Modifier
            )
            .padding(horizontal = 7.dp, vertical = 2.5.dp),
    ) {
        APText(
            text = text,
            style = APatchTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun APFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = APatchTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.surface,
        animationSpec = tween(150),
        label = "chipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.textSecondary,
        animationSpec = tween(150),
        label = "chipFg",
    )
    val border = if (selected) colors.accent else colors.border

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        APText(
            text = label,
            style = APatchTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = fg,
        )
    }
}

@Composable
fun APTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    isError: Boolean = false,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val colors = APatchTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> colors.danger
            isFocused -> colors.accent
            else -> colors.borderStrong
        },
        animationSpec = tween(150),
        label = "fieldBorder",
    )

    Column(modifier = modifier) {
        if (label != null) {
            APText(
                text = label,
                style = APatchTheme.typography.labelMedium,
                color = when {
                    isError -> colors.danger
                    isFocused -> colors.accent
                    else -> colors.textSecondary
                },
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
        }
        val shape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfaceVariant, shape)
                .border(1.2.dp, borderColor, shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder != null) {
                    APText(
                        text = placeholder,
                        style = APatchTheme.typography.bodyMedium,
                        color = colors.textTertiary,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = singleLine,
                    textStyle = APatchTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    interactionSource = interactionSource,
                )
            }
            if (trailingContent != null) {
                Spacer(Modifier.width(8.dp))
                trailingContent()
            }
        }
    }
}

@Composable
fun APDivider(
    modifier: Modifier = Modifier,
    color: Color = APatchTheme.colors.divider,
    thickness: Dp = 1.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color)
    )
}

@Composable
fun APCircularProgress(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    strokeWidth: Dp = 3.dp,
    color: Color = APatchTheme.colors.accent,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spinner")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing)
        ),
        label = "spinAngle",
    )
    val trackColor = color.copy(alpha = 0.18f)

    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        val inset = strokeWidth.toPx() / 2f
        val arcSize = Size(this.size.width - strokeWidth.toPx(), this.size.height - strokeWidth.toPx())
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = stroke,
        )
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = stroke,
        )
    }
}

@Composable
fun APLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = APatchTheme.colors.accent,
) {
    val colors = APatchTheme.colors
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(180),
        label = "linearProgress",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(CircleShape)
            .background(colors.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(7.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun APTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    navigationContent: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = APatchTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                APIconButton(onClick = onBack) {
                    APIcon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
            } else if (navigationContent != null) {
                navigationContent()
                Spacer(Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                APText(
                    text = title,
                    style = APatchTheme.typography.headline,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    APText(
                        text = subtitle,
                        style = APatchTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

@Composable
fun APScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable (() -> Unit)? = null,
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    containerColor: Color = APatchTheme.colors.background,
    content: @Composable (PaddingValues) -> Unit,
) {
    val colors = APatchTheme.colors
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current, containerColor)
    val topBarBackground = if (backdrop != null) {
        Modifier.blurEffect(backdrop, blendColor = containerColor.copy(alpha = 0.8f))
    } else {
        Modifier.background(containerColor)
    }
    val density = LocalDensity.current
    val dockPadding = LocalAPBottomBarPadding.current
    val dockVisible = LocalAPBottomBarVisible.current
    val floatingBottomPadding by animateDpAsState(
        if (dockVisible) dockPadding else 0.dp,
        animationSpec = tween(if (dockVisible) 250 else 210),
        label = "floatingBottomPadding",
    )
    var topBarHeightDp by remember { mutableStateOf(0.dp) }
    var bottomBarHeightDp by remember { mutableStateOf(0.dp) }

    CompositionLocalProvider(LocalAPContentColor provides colors.textPrimary) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(containerColor)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom)
                )
        ) {
            Box(Modifier.matchParentSize().withBackdrop(backdrop)) {
                content(
                    PaddingValues(
                        top = topBarHeightDp,
                        bottom = dockPadding + if (bottomBar != null) bottomBarHeightDp else 0.dp,
                    )
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .then(topBarBackground)
                    .onSizeChanged {
                        topBarHeightDp = with(density) { it.height.toDp() }
                    }
            ) {
                topBar()
            }

            if (bottomBar != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(containerColor)
                        .onSizeChanged { bottomBarHeightDp = with(density) { it.height.toDp() } },
                ) {
                    bottomBar()
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(end = 16.dp, bottom = floatingBottomPadding + 16.dp)
            ) {
                floatingActionButton()
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = floatingBottomPadding + 14.dp)
            ) {
                snackbarHost()
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    APText(
        text = title.uppercase(),
        style = APatchTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.Bold,
        ),
        color = APatchTheme.colors.textTertiary,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}
