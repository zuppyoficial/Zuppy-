package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Post
import com.example.data.VerificationBadgeType
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyMint

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromotePostDialog(
    post: Post,
    badgeType: VerificationBadgeType,
    onPromote: (label: String, durationHours: Int) -> Unit,
    onStopPromotion: () -> Unit,
    onDismiss: () -> Unit
) {
    val defaultLabel = if (badgeType == VerificationBadgeType.OFFICIAL) "Empresa" else "Criador"
    val labels = remember { listOf("Destaque", "Criador", "Empresa", "Novidade") }
    val durations = remember {
        listOf(
            24 to "24 horas",
            72 to "3 dias",
            168 to "7 dias"
        )
    }

    var selectedLabel by remember(post.id) {
        mutableStateOf(post.promotedLabel.takeIf { it in labels } ?: defaultLabel)
    }
    var selectedHours by remember(post.id) { mutableIntStateOf(72) }
    val accent = if (badgeType == VerificationBadgeType.OFFICIAL) ZuppyAmber else ZuppyMint
    val isCurrentlyPromoted = post.isActivelyPromoted()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = null,
                tint = accent
            )
        },
        title = {
            Text(if (isCurrentlyPromoted) "Gerenciar promoção" else "Promover publicação")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VerifiedBadge(badgeType = badgeType, size = 18.dp)
                        Text(
                            text = "Exclusivo para contas com selo azul ou amarelo. Destaca este post no topo do Feed Para você.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Rótulo de destaque",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        labels.forEach { lbl ->
                            FilterChip(
                                selected = selectedLabel == lbl,
                                onClick = { selectedLabel = lbl },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("promote_label_$lbl")
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Duração da promoção",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        durations.forEach { (hours, title) ->
                            FilterChip(
                                selected = selectedHours == hours,
                                onClick = { selectedHours = hours },
                                label = { Text(title) },
                                modifier = Modifier.testTag("promote_duration_$hours")
                            )
                        }
                    }
                }

                if (isCurrentlyPromoted) {
                    OutlinedButton(
                        onClick = {
                            onStopPromotion()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stop_promotion_button")
                    ) {
                        Text("Encerrar promoção")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPromote(selectedLabel, selectedHours)
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_promote_button")
            ) {
                Text(if (isCurrentlyPromoted) "Atualizar" else "Promover agora")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
