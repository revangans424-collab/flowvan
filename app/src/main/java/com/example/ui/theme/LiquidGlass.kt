package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dynamic ambient dark mesh gradient backdrop (midnight black #060913 + deep indigo/cobalt/cyan/violet glows)
 * that creates real visual depth behind translucent Apple Liquid Glass surfaces.
 */
@Composable
fun LiquidMeshBackground(
    darkTheme: Boolean = LocalIsDarkGlass.current,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "liquid_mesh")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mesh_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (darkTheme) MidnightBlack else LightBackground)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dx = cos(phase) * (w * 0.06f)
            val dy = sin(phase) * (h * 0.04f)

            if (darkTheme) {
                // Top-left deep cyan-cobalt aurora
                val c1 = Offset(w * 0.16f + dx, h * 0.14f + dy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to MeshCyanGlow.copy(alpha = 0.24f),
                            0.45f to MeshCobalt.copy(alpha = 0.22f),
                            1.0f to Color.Transparent
                        ),
                        center = c1,
                        radius = w * 0.85f
                    ),
                    center = c1,
                    radius = w * 0.85f
                )

                // Mid-right deep indigo & violet glow
                val c2 = Offset(w * 0.88f - dx, h * 0.42f - dy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to MeshVioletGlow.copy(alpha = 0.22f),
                            0.5f to MeshIndigo.copy(alpha = 0.28f),
                            1.0f to Color.Transparent
                        ),
                        center = c2,
                        radius = w * 0.90f
                    ),
                    center = c2,
                    radius = w * 0.90f
                )

                // Bottom-left soft emerald/cyan reflection
                val c3 = Offset(w * 0.24f - dx * 0.5f, h * 0.84f + dy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to CyanElectric.copy(alpha = 0.16f),
                            0.5f to MeshCobalt.copy(alpha = 0.18f),
                            1.0f to Color.Transparent
                        ),
                        center = c3,
                        radius = w * 0.78f
                    ),
                    center = c3,
                    radius = w * 0.78f
                )
            } else {
                // Airy iOS Light Frost mesh glows
                val c1 = Offset(w * 0.2f + dx, h * 0.15f + dy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x5538BDF8), Color.Transparent),
                        center = c1,
                        radius = w * 0.8f
                    ),
                    center = c1,
                    radius = w * 0.8f
                )
                val c2 = Offset(w * 0.85f - dx, h * 0.55f - dy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x44818CF8), Color.Transparent),
                        center = c2,
                        radius = w * 0.85f
                    ),
                    center = c2,
                    radius = w * 0.85f
                )
            }
        }
        content()
    }
}

/**
 * Applies Apple Liquid Glass surface styling:
 * - Translucent frosted tint
 * - Top inner specular sheen gradient
 * - 1.dp directional liquid edge border (bright top-left fading to soft bottom-right)
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    tintColor: Color? = null,
    isOverlay: Boolean = false,
    accentGlow: Color? = null,
    isPressed: Boolean = false,
    borderWidth: Dp = 1.dp
): Modifier = composed {
    val isDark = LocalIsDarkGlass.current
    val baseFill = tintColor ?: when {
        isOverlay -> if (isDark) Color(0xC70A1020) else Color(0xE8F8FAFC)
        isDark -> if (isPressed) Color(0x21FFFFFF) else Color(0x14FFFFFF)
        else -> if (isPressed) Color(0xD9FFFFFF) else Color(0xB3FFFFFF)
    }

    val topSheenAlpha = when {
        isPressed -> 0.18f
        isDark -> 0.11f
        else -> 0.45f
    }

    val borderStart = when {
        isPressed -> Color.White.copy(alpha = if (isDark) 0.48f else 0.90f)
        accentGlow != null -> accentGlow.copy(alpha = 0.50f)
        isDark -> Color.White.copy(alpha = 0.28f)
        else -> Color.White.copy(alpha = 0.85f)
    }
    val borderMid = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.35f)
    val borderEnd = if (isDark) Color.White.copy(alpha = 0.04f) else Color(0x1F0F172A)

    this
        .clip(shape)
        .background(baseFill)
        .drawBehind {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = topSheenAlpha),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = if (isDark) 0.12f else 0.02f)
                    )
                )
            )
            if (accentGlow != null) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentGlow.copy(alpha = if (isPressed) 0.20f else 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.15f),
                        radius = size.maxDimension * 0.7f
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.15f),
                    radius = size.maxDimension * 0.7f
                )
            }
        }
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to borderStart,
                    0.48f to borderMid,
                    1.0f to borderEnd
                )
            ),
            shape = shape
        )
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    accentGlow: Color? = null,
    isOverlay: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_card_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .liquidGlassSurface(
                    shape = shape,
                    tintColor = tintColor,
                    isOverlay = isOverlay,
                    accentGlow = accentGlow,
                    isPressed = onClick != null && isPressed
                )
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick
                        )
                    } else Modifier
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun LiquidGlassSquircleIcon(
    icon: ImageVector,
    contentDescription: String?,
    accent: Color = CyanElectric,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    cornerRadius: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.28f),
                        accent.copy(alpha = 0.10f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        accent.copy(alpha = 0.25f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = CyanElectric
) {
    val isDark = LocalIsDarkGlass.current
    val interactionSource = remember { MutableInteractionSource() }
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ios_switch_offset"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            activeColor.copy(alpha = 0.85f)
        } else {
            if (isDark) Color(0x28FFFFFF) else Color(0x330F172A)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ios_switch_track"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 54.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(54.dp)
                .height(32.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (checked) 0.55f else 0.30f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = CircleShape
                )
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(26.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White, Color(0xFFE2E8F0))
                        )
                    )
                    .border(0.5.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = CyanElectric,
    enabled: Boolean = true,
    outlined: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val isDark = LocalIsDarkGlass.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_btn_scale"
    )
    val shape = RoundedCornerShape(50)

    val fill = when {
        !enabled -> Color(0x18FFFFFF)
        outlined -> if (isPressed) Color(0x26FFFFFF) else if (isDark) Color(0x14FFFFFF) else Color(0x99FFFFFF)
        else -> accent.copy(alpha = if (isPressed) 0.95f else 0.86f)
    }

    val borderBrush = if (outlined) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPressed) 0.50f else 0.30f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.55f),
                accent.copy(alpha = 0.45f)
            )
        )
    }

    val defaultContentColor = when {
        outlined -> MaterialTheme.colorScheme.onSurface
        accent.luminance() > 0.45f -> MidnightBlack
        else -> Color.White
    }

    CompositionLocalProvider(LocalContentColor provides defaultContentColor) {
        Row(
            modifier = modifier
                .defaultMinSize(minHeight = 48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(fill)
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (outlined) 0.12f else 0.24f),
                                Color.Transparent
                            )
                        )
                    )
                }
                .border(1.dp, borderBrush, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun LiquidGlassChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accent: Color = CyanElectric
) {
    val isDark = LocalIsDarkGlass.current
    val resolvedAccent = if (!isDark && accent.luminance() > 0.72f) LightPrimary else accent
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "glass_chip_scale"
    )
    val shape = RoundedCornerShape(50)
    val fill = when {
        selected -> resolvedAccent.copy(alpha = if (isDark) 0.24f else 0.22f)
        isDark -> Color(0x12FFFFFF)
        else -> Color(0x99FFFFFF)
    }
    val borderColors = if (selected) {
        listOf(resolvedAccent.copy(alpha = 0.72f), Color.White.copy(alpha = 0.24f))
    } else {
        listOf(Color.White.copy(alpha = if (isDark) 0.26f else 0.80f), Color.White.copy(alpha = 0.05f))
    }
    val textColor = when {
        selected -> if (isDark) Color.White else resolvedAccent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fill)
            .border(1.dp, Brush.linearGradient(borderColors), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) resolvedAccent else textColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun liquidGlassTextFieldColors(): TextFieldColors {
    val isDark = LocalIsDarkGlass.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = if (isDark) Color(0x18FFFFFF) else Color(0xB3FFFFFF),
        unfocusedContainerColor = if (isDark) Color(0x0FFFFFFF) else Color(0x80FFFFFF),
        focusedBorderColor = CyanElectric.copy(alpha = 0.75f),
        unfocusedBorderColor = Color.White.copy(alpha = if (isDark) 0.20f else 0.70f),
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = CyanElectric,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = CyanElectric,
        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun liquidGlassSliderColors(accent: Color = CyanElectric): androidx.compose.material3.SliderColors {
    val isDark = LocalIsDarkGlass.current
    val resolvedAccent = if (!isDark && accent.luminance() > 0.72f) LightPrimary else accent
    return SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = resolvedAccent,
        inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color(0x290F172A)
    )
}
