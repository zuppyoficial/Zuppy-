package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MonetizationFormatting
import com.example.data.RewardsEligibilityStatus

internal enum class WalletPeriod(val key: String, val label: String, val days: Int?) {
    DAYS_7("7D", "7 dias", 7),
    DAYS_30("30D", "30 dias", 30),
    ALL("ALL", "Tudo", null)
}

internal enum class WalletFilter(val key: String, val label: String) {
    ALL("ALL", "Tudo"),
    BRL("BRL", "Reais"),
    LIKE("LIKE", "Curtidas"),
    COMMENT("COMMENT", "Comentários"),
    WATCH("WATCH", "Visualizações"),
    COINS("COINS", "Moedas"),
    BLOCKED("BLOCKED", "Bloqueadas")
}

internal enum class EntryKind {
    LIKE,
    COMMENT,
    WATCH,
    POST_COINS,
    RECEIPT,
    BLOCKED
}

internal data class WalletStatementEntry(
    val id: String,
    val referenceId: String,
    val kind: EntryKind,
    val title: String,
    val subtitle: String,
    val statusLabel: String,
    val detailNote: String,
    val dateFormatted: String,
    val amountLabel: String,
    val accent: Color,
    val icon: ImageVector,
    val timestampMs: Long,
    val dayKey: String,
    val isPositive: Boolean
)

internal data class DailyEarningsPoint(
    val dayKey: String,
    val shortLabel: String,
    val fullDateLabel: String,
    val amountCents: Long,
    val actionsCount: Int,
    val isToday: Boolean
)

@Composable
internal fun WalletEarningsChartCard(
    points: List<DailyEarningsPoint>,
    hideBalance: Boolean
) {
    var selectedIdx by remember(points) {
        mutableIntStateOf((points.indexOfLast { it.isToday }).coerceAtLeast(0))
    }
    val safeIdx = selectedIdx.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val selected = points.getOrNull(safeIdx)
    val maxCents = remember(points) { (points.maxOfOrNull { it.amountCents } ?: 0L).coerceAtLeast(10L) }
    val weekTotal = remember(points) { points.sumOf { it.amountCents } }
    val activeDays = remember(points) { points.count { it.amountCents > 0L } }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MzNeonBlue.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoGraph, null, tint = MzNeonBlue, modifier = Modifier.size(16.dp))
                    }
                    Column {
                        Text(
                            "Desempenho dos últimos 7 dias",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = if (activeDays > 0) "$activeDays dia${if (activeDays == 1) "" else "s"} com ganhos em reais"
                            else "Seus ganhos diários aparecerão aqui",
                            style = MaterialTheme.typography.labelSmall,
                            color = MzMuted
                        )
                    }
                }
                Text(
                    text = if (hideBalance) "R$ ••••" else MonetizationFormatting.formatCentsBrl(weekTotal),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = MzEmerald
                )
            }

            // Native Canvas spark bar chart with animated heights
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                points.forEachIndexed { idx, point ->
                    val ratioTarget = if (point.amountCents <= 0L) 0.06f
                    else (point.amountCents.toFloat() / maxCents.toFloat()).coerceIn(0.14f, 1f)
                    val animRatio by animateFloatAsState(
                        targetValue = ratioTarget,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
                        label = "bar_$idx"
                    )
                    val isSelected = idx == safeIdx
                    val isPeak = point.amountCents > 0L && point.amountCents == points.maxOfOrNull { it.amountCents }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedIdx = idx }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp)
                                .padding(horizontal = 4.dp)
                        ) {
                            val baselineY = size.height - 2.dp.toPx()
                            drawLine(
                                color = Color.White.copy(alpha = 0.08f),
                                start = Offset(0f, baselineY),
                                end = Offset(size.width, baselineY),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                            )
                            val barWidth = (size.width * 0.68f).coerceAtLeast(8.dp.toPx())
                            val barHeight = (size.height - 6.dp.toPx()) * animRatio
                            val left = (size.width - barWidth) / 2f
                            val top = baselineY - barHeight
                            val brush = when {
                                point.amountCents <= 0L -> Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = if (isSelected) 0.25f else 0.12f), Color.White.copy(alpha = 0.05f))
                                )
                                isPeak || isSelected -> Brush.verticalGradient(
                                    listOf(MzPink, MzViolet, MzNeonBlue)
                                )
                                else -> Brush.verticalGradient(
                                    listOf(MzNeonBlue.copy(alpha = 0.9f), MzViolet.copy(alpha = 0.55f))
                                )
                            }
                            drawRoundRect(
                                brush = brush,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = point.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected || point.isToday) FontWeight.ExtraBold else FontWeight.Medium
                            ),
                            color = when {
                                isSelected -> MzNeonBlue
                                point.isToday -> Color.White
                                else -> MzMuted
                            },
                            maxLines = 1
                        )
                    }
                }
            }

            if (selected != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MzNavyElevated,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (selected.isToday) "Hoje · ${selected.fullDateLabel}" else selected.fullDateLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "${selected.actionsCount} aç${if (selected.actionsCount == 1) "ão creditada" else "ões creditadas"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MzMuted
                            )
                        }
                        Text(
                            text = if (hideBalance) "R$ ••••" else MonetizationFormatting.formatCentsBrl(selected.amountCents),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = if (selected.amountCents > 0L) MzEmerald else MzMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WalletDistributionBar(
    likeCents: Long,
    commentCents: Long,
    watchCents: Long
) {
    val total = (likeCents + commentCents + watchCents).coerceAtLeast(0L)
    if (total <= 0L) return

    val likePct = (likeCents.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val commentPct = (commentCents.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val watchPct = (watchCents.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Origem dos ganhos no período",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (likePct > 0f) {
                    Box(modifier = Modifier.weight(likePct).height(8.dp).background(MzPink))
                }
                if (commentPct > 0f) {
                    Box(modifier = Modifier.weight(commentPct).height(8.dp).background(MzViolet))
                }
                if (watchPct > 0f) {
                    Box(modifier = Modifier.weight(watchPct).height(8.dp).background(MzNeonBlue))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DistributionLegendDot("Curtidas ${(likePct * 100).toInt()}%", MzPink)
                DistributionLegendDot("Comentários ${(commentPct * 100).toInt()}%", MzViolet)
                DistributionLegendDot("Views ${(watchPct * 100).toInt()}%", MzNeonBlue)
            }
        }
    }
}

@Composable
private fun DistributionLegendDot(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MzMuted, maxLines = 1)
    }
}

@Composable
internal fun WalletBreakdownTile(
    icon: ImageVector,
    label: String,
    amount: String,
    meta: String,
    accent: Color,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MzNavyElevated else MzNavyCard,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, accent.copy(alpha = if (selected) 0.9f else 0.36f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (selected) 0.28f else 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, label, tint = accent, modifier = Modifier.size(16.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color.White else MzMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun WalletStatementRow(
    entry: WalletStatementEntry,
    hideBalance: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(entry.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(entry.icon, entry.title, tint = entry.accent, modifier = Modifier.size(20.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.kind == EntryKind.BLOCKED) MzAmber else MzMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (hideBalance && entry.kind != EntryKind.POST_COINS) "R$ ••••" else entry.amountLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = when {
                        entry.kind == EntryKind.BLOCKED -> MzMuted
                        entry.kind == EntryKind.RECEIPT && !entry.isPositive -> MzNeonBlue
                        entry.kind == EntryKind.POST_COINS -> MzPink
                        else -> MzEmerald
                    }
                )
                Text(
                    text = "Ver detalhe",
                    style = MaterialTheme.typography.labelSmall,
                    color = MzMuted.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WalletEntryDetailSheet(
    entry: WalletStatementEntry,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MzNavyCard,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(entry.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(entry.icon, null, tint = entry.accent, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = entry.dateFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = MzMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = entry.accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, entry.accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = entry.statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = entry.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MzNavyElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Valor da movimentação", style = MaterialTheme.typography.labelSmall, color = MzMuted)
                    Text(
                        text = entry.amountLabel,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                        color = when {
                            entry.kind == EntryKind.BLOCKED -> MzAmber
                            entry.kind == EntryKind.POST_COINS -> MzPink
                            entry.kind == EntryKind.RECEIPT && !entry.isPositive -> MzNeonBlue
                            else -> MzEmerald
                        }
                    )
                }
            }

            Text(
                text = entry.detailNote,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f)
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Código de referência", style = MaterialTheme.typography.labelSmall, color = MzMuted)
                    Text(
                        text = entry.referenceId,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(entry.referenceId))
                        copied = true
                    },
                    border = BorderStroke(1.dp, if (copied) MzEmerald else MzNeonBlue),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (copied) MzEmerald else MzNeonBlue),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wallet_copy_ref_button")
                ) {
                    Icon(
                        if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (copied) "Copiado" else "Copiar")
                }
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Fechar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun WalletAgeConfirmDialog(
    initialAge: Int,
    initialBirthDate: String,
    eligibility: RewardsEligibilityStatus,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    var ageText by remember { mutableStateOf(initialAge.takeIf { it > 0 }?.toString().orEmpty()) }
    var birthText by remember { mutableStateOf(initialBirthDate) }
    val parsedAge = ageText.filter(Char::isDigit).toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MzNavyCard,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text("Confirmar idade", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Para começar a ganhar dinheiro dentro da Zuppy é necessário ter pelo menos ${eligibility.minAgeRequired} anos e conta engajada nos últimos ${eligibility.windowDays} dias.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MzMuted
                )
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Sua idade (anos)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_age_input")
                )
                OutlinedTextField(
                    value = birthText,
                    onValueChange = { birthText = it.take(10) },
                    label = { Text("Data de nascimento (DD/MM/AAAA, opcional)") },
                    singleLine = true,
                    colors = mzFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(parsedAge, birthText) },
                enabled = parsedAge in 13..120,
                colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                modifier = Modifier.testTag("wallet_save_age_button")
            ) {
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = MzMuted)
            }
        }
    )
}
