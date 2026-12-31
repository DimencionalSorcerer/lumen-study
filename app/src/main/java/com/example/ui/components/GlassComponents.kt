package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.ActivePillGradient
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderBrush
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassCardBrush
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.PrimaryButtonGradient
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Full-screen deep midnight blue canvas with a diagonal luminous blue beam
 * and subtle top radial glow matching the glassmorphic dark UI aesthetic.
 */
@Composable
fun MidnightAtmosphereBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightBg)
            .drawBehind {
                val w = size.width
                val h = size.height

                // Diagonal luminous blue polygon accent inspired by reference dark UI
                val beamPath = Path().apply {
                    moveTo(w * 0.58f, 0f)
                    lineTo(w * 1.15f, h * 0.14f)
                    lineTo(w * 0.52f, h * 0.92f)
                    lineTo(w * -0.08f, h * 0.72f)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            AccentCyan.copy(alpha = 0.24f),
                            AccentBlue.copy(alpha = 0.20f),
                            AccentIndigo.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        start = Offset(w * 0.85f, h * 0.05f),
                        end = Offset(w * 0.1f, h * 0.85f)
                    )
                )

                // Soft cyan upper-right ambient orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentCyan.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.92f, h * 0.12f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.92f, h * 0.12f)
                )

                // Soft indigo lower-left ambient orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentIndigo.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.08f, h * 0.78f),
                        radius = w * 0.8f
                    ),
                    radius = w * 0.8f,
                    center = Offset(w * 0.08f, h * 0.78f)
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    brush: Brush = GlassCardBrush,
    borderBrush: Brush = GlassBorderBrush,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = AccentCyan.copy(alpha = 0.28f)),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush = brush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    shape: Shape = RoundedCornerShape(18.dp),
    brush: Brush = PrimaryButtonGradient
) {
    val alpha = if (enabled) 1f else 0.45f
    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = AccentCyan.copy(alpha = 0.35f),
                spotColor = AccentIndigo.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                brush = if (enabled) brush else Brush.linearGradient(
                    listOf(Color(0xFF334155), Color(0xFF1E293B))
                ),
                shape = shape
            )
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.22f) else GlassBorderMid,
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White.copy(alpha = 0.3f)),
                onClick = onClick
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = alpha),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = alpha),
                maxLines = 1
            )
        }
    }
}

@Composable
fun GradientIconTile(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    gradientColors: List<Color> = listOf(AccentCyan, AccentIndigo),
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(14.dp)
    val baseModifier = if (onClick != null) {
        modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .size(size)
            .clip(shape)
    }

    Box(
        modifier = baseModifier
            .background(Brush.linearGradient(gradientColors), shape)
            .border(1.dp, Color.White.copy(alpha = 0.24f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

@Composable
fun GlassIconTile(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = TextPrimary,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(14.dp)
    val baseModifier = if (onClick != null) {
        modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .size(size)
            .clip(shape)
    }

    Box(
        modifier = baseModifier
            .background(Color(0xB826324A), shape)
            .border(1.dp, GlassBorderBright.copy(alpha = 0.16f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun GlassPillChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    dotColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(14.dp)
    val bgBrush = if (selected) {
        ActivePillGradient
    } else {
        Brush.verticalGradient(listOf(Color(0xA6253047), Color(0x8A1B2336)))
    }
    val clickMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(clickMod)
            .background(bgBrush, shape)
            .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.28f) else GlassBorderMid,
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null && !selected) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(dotColor, CircleShape)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else TextSecondary,
                maxLines = 1
            )
        }
    }
}

enum class AppTab(
    val route: String,
    val label: String,
    val outlinedIcon: ImageVector,
    val filledIcon: ImageVector,
    val testTag: String
) {
    HOME("home", "Inicio", Icons.Outlined.Home, Icons.Rounded.Home, "nav_home"),
    REVIEW("review", "Repaso", Icons.Outlined.Style, Icons.Rounded.Style, "nav_review"),
    FEYNMAN("feynman", "Feynman", Icons.Outlined.AutoAwesome, Icons.Rounded.AutoAwesome, "nav_feynman"),
    CREATE("create", "Crear", Icons.Outlined.AddCircleOutline, Icons.Rounded.AddCircle, "nav_create")
}

@Composable
fun GlassBottomNavBar(
    currentTab: AppTab,
    pendingCount: Int,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = Color.Black.copy(alpha = 0.4f),
                    spotColor = AccentIndigo.copy(alpha = 0.25f)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xE020293F),
                            MidnightDeep.copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = GlassBorderBrush,
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val contentColor by animateColorAsState(
                    targetValue = if (selected) Color.White else TextSecondary,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "nav_tint"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag(tab.testTag)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = AccentCyan.copy(alpha = 0.25f)),
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 34.dp)
                                    .then(
                                        if (selected) {
                                            Modifier
                                                .background(
                                                    brush = ActivePillGradient,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .border(
                                                    1.dp,
                                                    Color.White.copy(alpha = 0.24f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            if (tab == AppTab.REVIEW && pendingCount > 0 && !selected) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(AccentCyan, CircleShape)
                                        .border(1.5.dp, MidnightDeep, CircleShape)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) TextPrimary else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
