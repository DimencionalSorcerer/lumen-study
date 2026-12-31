package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

private data class TutorialStep(
    val title: String,
    val body: String,
    val icon: ImageVector
)

private val TutorialSteps = listOf(
    TutorialStep(
        title = "Inicio",
        body = "Consulta tus tarjetas pendientes de hoy, cambia de período desde la esquina superior derecha y desliza tus mazos en el carrusel. Debajo tienes tu resumen general con acceso a Progreso.",
        icon = Icons.Outlined.Home
    ),
    TutorialStep(
        title = "Repaso",
        body = "Toca la tarjeta para voltearla y ver la respuesta. Después desliza a la derecha si la sabías o a la izquierda para repetirla pronto; también puedes usar los botones.",
        icon = Icons.Outlined.Style
    ),
    TutorialStep(
        title = "Feynman",
        body = "Elige un tema, explícalo con tus propias palabras y compáralo con sus puntos clave. Los puntos que falten se pueden convertir en tarjetas automáticamente.",
        icon = Icons.Outlined.AutoAwesome
    ),
    TutorialStep(
        title = "Crear",
        body = "Crea mazos, tarjetas y temas Feynman desde un solo lugar. También incluye Importar para pegar varias tarjetas de texto de una vez.",
        icon = Icons.Outlined.AddCircleOutline
    )
)

@Composable
fun TutorialDialog(
    onFinish: () -> Unit
) {
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeIndex = stepIndex.coerceIn(0, TutorialSteps.lastIndex)
    val isLastStep = safeIndex == TutorialSteps.lastIndex

    Dialog(
        onDismissRequest = onFinish,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(28.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(MidnightElevated, MidnightSurface)),
                    shape
                )
                .border(1.dp, GlassBorderBright.copy(alpha = 0.25f), shape)
                .padding(22.dp)
                .testTag("tutorial_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Paso ${safeIndex + 1} de ${TutorialSteps.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = AccentCyan
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TutorialSteps.indices.forEach { idx ->
                            val active = idx == safeIndex
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (active) 20.dp else 6.dp)
                                    .background(
                                        color = if (active) AccentCyan else TextTertiary.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedContent(
                    targetState = safeIndex,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tutorial_step"
                ) { index ->
                    val step = TutorialSteps[index]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            GradientIconTile(
                                icon = step.icon,
                                contentDescription = null,
                                size = 48.dp
                            )
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = step.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tutorial_skip_button")
                    ) {
                        Text(
                            text = "Saltar",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                    GradientButton(
                        text = if (isLastStep) "Empezar" else "Siguiente",
                        onClick = {
                            if (isLastStep) onFinish() else stepIndex = safeIndex + 1
                        },
                        height = 48.dp,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("tutorial_next_button")
                    )
                }
            }
        }
    }
}
