package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SubjectEntity
import com.example.data.SubjectStatus
import com.example.ui.CurriculumRelationUi
import com.example.ui.StudyLinkUi
import com.example.ui.SubjectDetailUiState
import com.example.ui.components.ConnectionModalMode
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconTile
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GradientButton
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.HighlightCardGradient
import com.example.ui.theme.MissedCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarningAmber

@Composable
fun SubjectDetailScreen(
    state: SubjectDetailUiState,
    onBack: () -> Unit,
    onUnlockEditing: () -> Unit,
    onEditSubject: (SubjectEntity) -> Unit,
    onOpenDeck: (Long) -> Unit,
    onOpenFeynmanTopic: (Long) -> Unit,
    onOpenStatsForSubject: (Long) -> Unit,
    onOpenLinkedSubjectReadOnly: (targetSubjectId: Long, originSubjectName: String) -> Unit,
    onRequestAddConnection: (ConnectionModalMode, SubjectEntity) -> Unit,
    onDeleteRelation: (Long) -> Unit,
    onToggleStudyLinkActive: (Long, Boolean) -> Unit,
    onDeleteStudyLink: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    when (state) {
        SubjectDetailUiState.Idle, SubjectDetailUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentCyan)
            }
        }

        is SubjectDetailUiState.Error -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.message, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    GlassPillChip(text = "Volver", onClick = onBack)
                }
            }
        }

        is SubjectDetailUiState.Ready -> {
            val subject = state.subject
            val isReadOnly = state.readOnlyFromSubjectName != null
            val statusColor = when (subject.subjectStatus()) {
                SubjectStatus.IN_PROGRESS -> SuccessMint
                SubjectStatus.COMPLETED -> AccentCyan
                SubjectStatus.WITHDRAWN -> MissedCoral
                SubjectStatus.ARCHIVED -> TextTertiary
            }

            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .testTag("subject_detail_list"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GlassIconTile(
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Volver",
                                onClick = onBack,
                                modifier = Modifier.testTag("subject_detail_back_button")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.period?.name ?: "Sin período asignado",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (!isReadOnly) {
                                GlassIconTile(
                                    icon = Icons.Outlined.Edit,
                                    contentDescription = "Editar materia",
                                    tint = AccentCyan,
                                    onClick = { onEditSubject(subject) },
                                    modifier = Modifier.testTag("subject_detail_edit_button")
                                )
                            }
                        }
                    }

                    // Read-only consultation banner (prevents accidental cross-subject edits)
                    if (isReadOnly) {
                        item {
                            GlassCard(
                                shape = RoundedCornerShape(20.dp),
                                borderBrush = Brush.linearGradient(listOf(AccentCyan.copy(alpha = 0.6f), GlassBorderMid)),
                                contentPadding = PaddingValues(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("subject_readonly_banner")
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Consulta en solo lectura",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = AccentCyan
                                        )
                                    }
                                    val originLabel = state.readOnlyFromSubjectName
                                    Text(
                                        text = if (originLabel == "Archivo académico") {
                                            "Estás consultando «${subject.name}» en modo protegido desde el Archivo académico. Ver estas tarjetas no registra repasos ni altera datos."
                                        } else {
                                            "Estás consultando «${subject.name}» como referencia vinculada desde «$originLabel». Ver estas tarjetas no registra repasos ni altera datos."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    GlassPillChip(
                                        text = "Abrir «${subject.name}» para editar",
                                        dotColor = AccentCyan,
                                        onClick = onUnlockEditing,
                                        modifier = Modifier.testTag("subject_unlock_edit_button")
                                    )
                                }
                            }
                        }
                    }

                    // Info & Stats Hero
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(26.dp),
                            brush = HighlightCardGradient,
                            contentPadding = PaddingValues(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    GlassPillChip(text = subject.subjectStatus().label, dotColor = statusColor)
                                    if (!subject.code.isNullOrBlank()) {
                                        GlassPillChip(text = subject.code, dotColor = AccentCyan)
                                    }
                                }
                                if (!subject.description.isNullOrBlank()) {
                                    Text(subject.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0x520E1320))
                                        .border(1.dp, GlassBorderMid, RoundedCornerShape(16.dp))
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    SubjectQuickStat(state.decks.size.toString(), "Mazos")
                                    SubjectQuickStat(state.cards.size.toString(), "Tarjetas")
                                    SubjectQuickStat(state.topics.size.toString(), "Temas")
                                    SubjectQuickStat(
                                        state.stats.accuracyPercent?.let { "$it%" } ?: "—",
                                        "Aciertos"
                                    )
                                }
                                GlassPillChip(
                                    text = "Ver estadísticas detalladas (${state.stats.totalReviews} rev.)",
                                    dotColor = SuccessMint,
                                    onClick = { onOpenStatsForSubject(subject.id) },
                                    modifier = Modifier.testTag("subject_open_stats_button")
                                )
                            }
                        }
                    }

                    // Mazos
                    item {
                        SectionTitle("Mazos (${state.decks.size})")
                    }
                    if (state.decks.isEmpty()) {
                        item {
                            EmptySectionNote("No hay mazos asignados a esta materia.")
                        }
                    } else {
                        items(state.decks, key = { "sdeck_${it.id}" }) { deck ->
                            val count = state.cards.count { it.deckId == deck.id }
                            GlassCard(
                                onClick = if (isReadOnly) null else {
                                    { onOpenDeck(deck.id) }
                                },
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(Icons.Outlined.Layers, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(deck.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            text = "$count tarjetas · Origen: ${subject.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    if (!isReadOnly) {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Abrir mazo", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Preview of Flashcards (read-only lookup safe)
                    if (state.cards.isNotEmpty()) {
                        item {
                            SectionTitle("Tarjetas de «${subject.name}» (${state.cards.size})")
                        }
                        items(state.cards.take(10), key = { "scard_${it.id}" }) { card ->
                            val deckName = state.decks.firstOrNull { it.id == card.deckId }?.name ?: "Mazo"
                            GlassCard(
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(card.front, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(card.back, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("Materia: ${subject.name} · Mazo: $deckName · Caja ${card.box}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                                }
                            }
                        }
                        if (state.cards.size > 10) {
                            item {
                                Text(
                                    "Mostrando 10 de ${state.cards.size} tarjetas. Abre un mazo para ver todas.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary
                                )
                            }
                        }
                    }

                    // Temas Feynman
                    item {
                        SectionTitle("Temas Feynman (${state.topics.size})")
                    }
                    if (state.topics.isEmpty()) {
                        item {
                            EmptySectionNote("No hay temas Feynman asignados a esta materia.")
                        }
                    } else {
                        items(state.topics, key = { "stopic_${it.id}" }) { topic ->
                            GlassCard(
                                onClick = if (isReadOnly) null else {
                                    { onOpenFeynmanTopic(topic.id) }
                                },
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(topic.title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                        Text("${topic.keyPointsList().size} puntos clave · Origen: ${subject.name}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }

                    // --- RELACIONES ACADÉMICAS (Prerrequisitos & Correquisitos) ---
                    item {
                        SectionTitle("Relaciones académicas", "Estructura curricular oficial del plan de estudios")
                    }

                    item {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            borderBrush = Brush.linearGradient(listOf(WarningAmber.copy(alpha = 0.38f), GlassBorderMid)),
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.AccountTree, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                                    Text("Prerrequisitos", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                }

                                if (state.prerequisitesNeeded.isEmpty() && state.unlocksSubjects.isEmpty()) {
                                    Text("Sin prerrequisitos registrados.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                                } else {
                                    state.prerequisitesNeeded.forEach { rel ->
                                        RelationRow(
                                            item = rel,
                                            roleLabel = "Requiere antes",
                                            accent = WarningAmber,
                                            canDelete = !isReadOnly,
                                            onOpen = { onOpenLinkedSubjectReadOnly(rel.relatedSubject.id, subject.name) },
                                            onDelete = { onDeleteRelation(rel.relation.id) }
                                        )
                                    }
                                    state.unlocksSubjects.forEach { rel ->
                                        RelationRow(
                                            item = rel,
                                            roleLabel = "Habilita a",
                                            accent = SuccessMint,
                                            canDelete = !isReadOnly,
                                            onOpen = { onOpenLinkedSubjectReadOnly(rel.relatedSubject.id, subject.name) },
                                            onDelete = { onDeleteRelation(rel.relation.id) }
                                        )
                                    }
                                }

                                if (!isReadOnly) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        GlassPillChip(
                                            text = "+ Requiere",
                                            dotColor = WarningAmber,
                                            onClick = { onRequestAddConnection(ConnectionModalMode.PREREQUISITE_NEEDED, subject) },
                                            modifier = Modifier.testTag("add_prereq_needed_button")
                                        )
                                        GlassPillChip(
                                            text = "+ Habilita a",
                                            dotColor = SuccessMint,
                                            onClick = { onRequestAddConnection(ConnectionModalMode.PREREQUISITE_UNLOCKS, subject) },
                                            modifier = Modifier.testTag("add_prereq_unlocks_button")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            borderBrush = Brush.linearGradient(listOf(AccentIndigo.copy(alpha = 0.45f), GlassBorderMid)),
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.Hub, contentDescription = null, tint = AccentIndigo, modifier = Modifier.size(18.dp))
                                    Text("Correquisitos", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                }
                                if (state.corequisites.isEmpty()) {
                                    Text("Sin correquisitos registrados.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                                } else {
                                    state.corequisites.forEach { rel ->
                                        RelationRow(
                                            item = rel,
                                            roleLabel = "Relación simétrica",
                                            accent = AccentIndigo,
                                            canDelete = !isReadOnly,
                                            onOpen = { onOpenLinkedSubjectReadOnly(rel.relatedSubject.id, subject.name) },
                                            onDelete = { onDeleteRelation(rel.relation.id) }
                                        )
                                    }
                                }
                                if (!isReadOnly) {
                                    GlassPillChip(
                                        text = "+ Correquisito",
                                        dotColor = AccentIndigo,
                                        onClick = { onRequestAddConnection(ConnectionModalMode.COREQUISITE, subject) },
                                        modifier = Modifier.testTag("add_coreq_button")
                                    )
                                }
                            }
                        }
                    }

                    // --- ENLACES PERSONALES DE ESTUDIO ---
                    item {
                        SectionTitle("Materias vinculadas para estudiar", "Enlaces personales sin duplicar contenidos")
                    }

                    item {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            borderBrush = Brush.linearGradient(listOf(AccentCyan.copy(alpha = 0.45f), GlassBorderMid)),
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.Link, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                                    Text("Conexiones personales", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                }
                                if (state.studyLinks.isEmpty()) {
                                    Text(
                                        "Vincula materias anteriores o complementarias para consultar sus apuntes, mazos y temas desde aquí.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextTertiary
                                    )
                                } else {
                                    state.studyLinks.forEach { linkItem ->
                                        StudyLinkRow(
                                            item = linkItem,
                                            canEdit = !isReadOnly,
                                            onOpenReadOnly = { onOpenLinkedSubjectReadOnly(linkItem.relatedSubject.id, subject.name) },
                                            onToggleActive = { onToggleStudyLinkActive(linkItem.link.id, !linkItem.link.isActive) },
                                            onDelete = { onDeleteStudyLink(linkItem.link.id) }
                                        )
                                    }
                                }
                                if (!isReadOnly) {
                                    GradientButton(
                                        text = "Vincular materia para estudiar",
                                        icon = Icons.Outlined.Link,
                                        height = 46.dp,
                                        onClick = { onRequestAddConnection(ConnectionModalMode.STUDY_LINK, subject) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("add_study_link_button")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        }
    }
}

@Composable
private fun EmptySectionNote(text: String) {
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@Composable
private fun SubjectQuickStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = AccentCyan)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun RelationRow(
    item: CurriculumRelationUi,
    roleLabel: String,
    accent: Color,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(roleLabel, style = MaterialTheme.typography.labelSmall, color = accent)
                Text(item.relatedSubject.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Text(
                    text = buildString {
                        append(item.relatedPeriodName ?: "Sin período")
                        if (!item.relation.note.isNullOrBlank()) append(" · ${item.relation.note}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
            }
            if (canDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_relation_${item.relation.id}")) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar relación", tint = MissedCoral.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun StudyLinkRow(
    item: StudyLinkUi,
    canEdit: Boolean,
    onOpenReadOnly: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        onClick = onOpenReadOnly,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("study_link_${item.link.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.School, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.relatedSubject.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text(
                        text = buildString {
                            append(item.relatedPeriodName ?: "Sin período")
                            if (!item.link.label.isNullOrBlank()) append(" · ${item.link.label}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                if (canEdit) {
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_study_link_${item.link.id}")) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar enlace", tint = MissedCoral.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassPillChip(
                    text = if (item.link.isActive) "Activo" else "Histórico",
                    dotColor = if (item.link.isActive) SuccessMint else TextTertiary,
                    onClick = if (canEdit) onToggleActive else null
                )
                Text(
                    "${item.deckCount} mazos · ${item.cardCount} tarjetas · ${item.topicCount} temas",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
            }
        }
    }
}
