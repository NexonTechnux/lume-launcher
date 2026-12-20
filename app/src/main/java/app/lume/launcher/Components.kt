package app.lume.launcher

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.blur

/** Press feedback: a soft scale-down, no ripple. */
fun Modifier.pressable(scaleDown: Float = 0.96f, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    this
        .graphicsLayerScale(scale)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

private fun Modifier.graphicsLayerScale(s: Float): Modifier =
    this.graphicsLayer(scaleX = s, scaleY = s)

/** Tap or long-press with a springy press-down, for icons and cells. */
fun Modifier.gesturePressable(
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    scaleDown: Float = 0.9f,
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "gesturePress",
    )
    this
        .graphicsLayerScale(scale)
        .pointerInput(onTap, onLongPress) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                },
                onTap = { onTap() },
                onLongPress = onLongPress?.let { action ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        action()
                    }
                },
            )
        }
}

/**
 * The liquid glass surface: it repaints the wallpaper under itself, blurs it,
 * tints it and traces a light border around the edge.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = 28.dp,
    blurRadius: Dp = 26.dp,
    tint: Float = 1f,
    showBorder: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalThemeStyle.current == 1) {
        // Pure Material 3: a tonal surface, no glass.
        val shape = RoundedCornerShape(corner)
        Box(
            modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f), shape)
        ) {
            Column(Modifier.padding(contentPadding), content = content)
        }
        return
    }
    val wall = LocalWallpaper.current
    val root = LocalWallSize.current
    val glass = LocalGlass.current
    val dark = LocalDark.current
    var pos by remember { mutableStateOf(Offset.Zero) }
    val shape = RoundedCornerShape(corner)
    val canBlur = Build.VERSION.SDK_INT >= 31

    Box(
        modifier
            .clip(shape)
            .onGloballyPositioned { pos = it.positionInRoot() }
    ) {
        if (canBlur && root != IntSize.Zero) {
            Canvas(Modifier.matchParentSize().blur(blurRadius)) {
                translate(-pos.x, -pos.y) {
                    drawWallpaper(wall, root.width.toFloat(), root.height.toFloat())
                }
            }
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = (if (dark) 0.13f else 0.52f) * glass * tint),
                            Color.White.copy(alpha = (if (dark) 0.06f else 0.34f) * glass * tint),
                        )
                    )
                )
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.06f),
                        ),
                        start = Offset.Zero,
                        end = Offset(1200f, 2400f),
                    )
                )
        )
        if (showBorder) {
            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = 0.18f),
                            )
                        ),
                        shape = shape,
                    )
            )
        }
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** A glass card that also draws a soft specular gleam in its top-left corner. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    corner: Dp = 28.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) = GlassCard(modifier, corner, tint = 1.05f, contentPadding = contentPadding, content = content)

@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val accent = LocalAccent.current
    val dark = LocalDark.current
    val haptics = LocalHapticFeedback.current
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF0C0C12) else Color.White
    val bg = if (primary) {
        Brush.horizontalGradient(listOf(accent, lerp(accent, Color.White, 0.25f)))
    } else {
        Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.10f else 0.55f),
                Color.White.copy(alpha = if (dark) 0.05f else 0.35f),
            )
        )
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .pressable {
                if (enabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
            }
            .clip(CircleShape)
            .background(bg)
            .then(
                if (!primary) Modifier.border(
                    1.dp,
                    Color.White.copy(alpha = if (dark) 0.20f else 0.7f),
                    CircleShape
                ) else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (primary) onAccent else fg(dark),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.1.sp,
        )
    }
}

@Composable
fun Toggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val accent = LocalAccent.current
    val dark = LocalDark.current
    val offset by animateDpAsState(if (checked) 20.dp else 2.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "thumb")
    val track by animateColorAsState(if (checked) accent else Color.White.copy(alpha = if (dark) 0.16f else 0.3f), label = "track")
    Box(
        Modifier
            .size(width = 48.dp, height = 30.dp)
            .clip(CircleShape)
            .background(track)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
    ) {
        Box(
            Modifier
                .offset(x = offset, y = 2.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    val dark = LocalDark.current
    val accent = LocalAccent.current
    Row(
        modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (dark) 0.08f else 0.5f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            val bg by animateColorAsState(if (sel) accent else Color.Transparent, label = "seg")
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(bg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (sel) Color(0xFF0C0C12) else fg(dark),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SectionRow(
    icon: LIcon,
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val dark = LocalDark.current
    val accent = LocalAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = if (dark) 0.16f else 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            LumeIcon(icon, accent, Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = fg(dark))
            if (subtitle != null) Text(subtitle, fontSize = 12.5.sp, color = muted(dark))
        }
        if (trailing != null) trailing()
        else if (onClick != null) {
            LumeIcon(LIcon.CHEVRON_RIGHT, muted(dark).copy(alpha = 0.7f), Modifier.size(18.dp))
        }
    }
}

@Composable
fun PageDots(count: Int, selected: Int, modifier: Modifier = Modifier, onLight: Boolean = false) {
    val accent = LocalAccent.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val w by animateDpAsState(if (i == selected) 20.dp else 6.dp, spring(stiffness = Spring.StiffnessMedium), label = "dot")
            Box(
                Modifier
                    .height(6.dp)
                    .width(w)
                    .clip(CircleShape)
                    .background(
                        if (i == selected) accent
                        else if (onLight) Color.Black.copy(alpha = 0.28f)
                        else Color.White.copy(alpha = 0.45f)
                    )
            )
        }
    }
}

@Composable
fun AppLabel(text: String, dark: Boolean, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        color = if (dark) Color.White.copy(alpha = 0.92f) else Color(0xFF141419),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun LanguageCard(lang: Lang, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = LocalAccent.current
    val dark = LocalDark.current
    val bg by animateColorAsState(
        if (selected) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = if (dark) 0.06f else 0.45f),
        label = "langbg"
    )
    val border by animateColorAsState(if (selected) accent else Color.White.copy(alpha = 0.10f), label = "langborder")
    Row(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (selected) accent else Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                lang.code.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color(0xFF0C0C12) else fg(dark),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(lang.native, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
            if (lang.native != lang.english) {
                Text(lang.english, fontSize = 11.sp, color = muted(dark))
            }
        }
    }
}

@Composable
fun WallpaperThumb(spec: WallpaperSpec, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(18.dp)
    val border by animateColorAsState(if (selected) accent else Color.Transparent, label = "wb")
    Box(
        modifier
            .clip(shape)
            .border(2.dp, border, shape)
            .padding(3.dp)
            .clip(RoundedCornerShape(15.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Wallpaper(spec, Modifier.matchParentSize())
        if (selected) {
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.08f)))
        }
    }
}

@Composable
fun AccentSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    val ring by animateFloatAsState(if (selected) 1f else 0f, spring(stiffness = Spring.StiffnessMedium), label = "ring")
    Box(
        Modifier
            .size(46.dp)
            .pressable(scaleDown = 0.9f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(44.dp)) {
            val r = size.minDimension / 2f
            if (ring > 0f) {
                drawCircle(Color.White.copy(alpha = 0.55f * ring), r, style = Stroke(width = 2f * density))
            }
            drawCircle(color, r - 5f * density)
        }
    }
}

@Composable
fun WallpaperDot(spec: WallpaperSpec, selected: Boolean, onClick: () -> Unit) {
    val shape = CircleShape
    Box(
        Modifier
            .size(34.dp)
            .clip(shape)
            .border(2.dp, if (selected) LocalAccent.current else Color.Transparent, shape)
            .padding(3.dp)
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Wallpaper(spec, Modifier.matchParentSize())
    }
}

/** Five little bars that fill up as the setup advances. */
@Composable
fun StepProgress(step: Int, total: Int, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            val fill by animateFloatAsState(
                if (i < step) 1f else if (i == step) 0.55f else 0f,
                spring(stiffness = Spring.StiffnessLow),
                label = "progress"
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (fill > 0f) accent.copy(alpha = 0.4f + 0.6f * fill) else Color.White.copy(alpha = 0.16f))
            )
        }
    }
}

// Small utility: perceived luminance, used to pick readable text over a color.
fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** Formats a pattern with positional args, for the few strings that have them. */
fun String.formatArgs(vararg args: Any): String = try {
    String.format(java.util.Locale.ROOT, this, *args)
} catch (_: Exception) {
    this
}
