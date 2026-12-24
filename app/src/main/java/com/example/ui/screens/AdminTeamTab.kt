package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminInvite
import com.example.data.AdminPermission
import com.example.data.AdminRole
import com.example.data.UserProfile
import com.example.data.formatRelativeTime
import com.example.data.isCurrentlyOnline
import com.example.data.roleDisplayName
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyPillBadge
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatAdminDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "—"
    return SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(date.time))
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminTeamTab(
    currentAdmin: AdminRole?,
    admins: List<AdminRole>,
    invites: List<AdminInvite>,
    users: List<UserProfile>,
    presenceNowMs: Long = System.currentTimeMillis(),
    onOpenInviteDialog: () -> Unit,
    onSendInviteEmail: (AdminInvite) -> Unit,
    onCancelInvite: (AdminInvite) -> Unit,
    onEditMember: (AdminRole) -> Unit,
    onRequestRemoveMember: (AdminRole) -> Unit,
    onPromoteUser: (UserProfile, String) -> Unit
) {
    val usersByUid = users.associateBy { it.uid.ifBlank { it.id } }
    val isPrincipal = currentAdmin?.isPrincipal == true
    val activeCount = admins.count { it.isActive }
    val pendingInvitesCount = invites.count { it.status == "PENDING" }

    item {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, null, tint = ZuppyAmber, modifier = Modifier.size(24.dp))
                        Text("Equipe Administrativa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    ZuppyPillBadge(
                        label = "$activeCount ativos",
                        containerColor = ZuppyMint.copy(alpha = 0.18f),
                        contentColor = ZuppyMint
                    )
                }
                Text(
                    text = "Gerencie administradores, moderadores, cargos, permissões granulares e convites com verificação real no backend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isPrincipal) {
                    Button(
                        onClick = onOpenInviteDialog,
                        modifier = Modifier.fillMaxWidth().testTag("admin_open_invite_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Convidar administrador por e-mail")
                    }
                } else {
                    ZuppyPillBadge(
                        label = "Somente o Administrador Principal pode alterar a equipe",
                        containerColor = ZuppyViolet.copy(alpha = 0.16f),
                        contentColor = ZuppyViolet
                    )
                }
            }
        }
    }

    items(admins, key = { "adm_${it.id.ifBlank { it.uid }}" }) { member ->
        val roleColor = when (member.role) {
            "SUPER_ADMIN" -> ZuppyAmber
            "ADMIN" -> ZuppyViolet
            else -> ZuppyMint
        }
        val statusColor = if (member.isActive) ZuppyMint else ZuppyCoral
        val perms = member.effectivePermissions()

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZuppyAvatar(
                        avatarKey = member.avatarKey,
                        displayName = member.displayName,
                        size = 46.dp,
                        online = usersByUid[member.uid]?.isCurrentlyOnline(presenceNowMs) == true
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(member.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (member.isPrincipal) {
                                Icon(Icons.Rounded.Lock, "Conta protegida", tint = ZuppyAmber, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = member.email.ifBlank { "UID: ${member.uid.take(12)}..." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ZuppyPillBadge(
                        label = if (member.isActive) "ATIVO" else "SUSPENSO",
                        containerColor = statusColor.copy(alpha = 0.18f),
                        contentColor = statusColor
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ZuppyPillBadge(
                        label = roleDisplayName(member.role),
                        containerColor = roleColor.copy(alpha = 0.18f),
                        contentColor = roleColor
                    )
                    if (member.isPrincipal) {
                        ZuppyPillBadge(
                            label = "Protegido",
                            containerColor = ZuppyAmber.copy(alpha = 0.14f),
                            contentColor = ZuppyAmber
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Entrada: ${formatAdminDate(member.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Último acesso: ${formatRelativeTime(member.lastAccessAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Permissões concedidas (${perms.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        perms.forEach { key ->
                            ZuppyPillBadge(
                                label = AdminPermission.labelForKey(key),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (isPrincipal && !member.isPrincipal) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onEditMember(member) },
                            modifier = Modifier.weight(1f).testTag("admin_edit_member_${member.uid}")
                        ) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Editar cargo / permissões")
                        }
                        TextButton(
                            onClick = { onRequestRemoveMember(member) },
                            modifier = Modifier.testTag("admin_remove_member_${member.uid}")
                        ) {
                            Icon(Icons.Rounded.Delete, "Remover", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remover", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (isPrincipal) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Convites Administrativos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (pendingInvitesCount > 0) {
                    ZuppyPillBadge(
                        label = "$pendingInvitesCount pendentes",
                        containerColor = ZuppyAmber.copy(alpha = 0.2f),
                        contentColor = ZuppyAmber
                    )
                }
            }
        }

        if (invites.isEmpty()) {
            item {
                Text(
                    text = "Nenhum convite enviado ainda. Use o botão acima para convidar um administrador ou moderador por e-mail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(invites, key = { "inv_${it.id}" }) { invite ->
                val (statusLabel, statusColor) = when (invite.status) {
                    "PENDING" -> "PENDENTE" to ZuppyAmber
                    "ACCEPTED" -> "ACEITO" to ZuppyMint
                    "DECLINED" -> "RECUSADO" to ZuppyCoral
                    else -> "CANCELADO" to MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = invite.inviteeName.ifBlank { invite.email },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = invite.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ZuppyPillBadge(statusLabel, statusColor.copy(alpha = 0.18f), statusColor)
                        }
                        Text(
                            text = "${roleDisplayName(invite.role)} · ${invite.permissions.size} permissões · ${formatRelativeTime(invite.updatedAt ?: invite.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (invite.status == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onSendInviteEmail(invite) }) {
                                    Icon(Icons.Rounded.Email, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Enviar e-mail")
                                }
                                TextButton(onClick = { onCancelInvite(invite) }) {
                                    Icon(Icons.Rounded.Cancel, null, tint = ZuppyCoral, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cancelar", color = ZuppyCoral)
                                }
                            }
                        }
                    }
                }
            }
        }

        val candidates = users.filter { u -> admins.none { it.uid == u.uid } }
        if (candidates.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("Adicionar usuário existente à equipe", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(candidates, key = { "promote_${it.id.ifBlank { it.uid }}" }) { user ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ZuppyAvatar(user.avatarKey, user.displayName, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("@${user.handle}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onPromoteUser(user, "MODERATOR") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Moderador")
                            }
                            Button(
                                onClick = { onPromoteUser(user, "ADMIN") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Admin Sec.")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SendAdminInviteDialog(
    onDismiss: () -> Unit,
    onSend: (email: String, name: String, role: String, permissions: List<String>, openEmailApp: Boolean) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("MODERATOR") }
    var selectedPerms by remember { mutableStateOf(AdminPermission.defaultModeratorKeys.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PersonAdd, null, tint = ZuppyMint)
                Text("Convidar para a Equipe")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("invite_name_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-mail Google da pessoa") },
                    placeholder = { Text("exemplo@gmail.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("invite_email_input")
                )
                Text("Cargo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == "MODERATOR",
                        onClick = {
                            role = "MODERATOR"
                            selectedPerms = AdminPermission.defaultModeratorKeys.toSet()
                        },
                        label = { Text("Moderador") }
                    )
                    FilterChip(
                        selected = role == "ADMIN",
                        onClick = {
                            role = "ADMIN"
                            selectedPerms = AdminPermission.defaultAdminKeys.toSet()
                        },
                        label = { Text("Admin Secundário") }
                    )
                }
                Text("Permissões", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                AdminPermission.entries
                    .filter { it != AdminPermission.MANAGE_TEAM }
                    .forEach { perm ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = perm.key in selectedPerms,
                                onCheckedChange = { checked ->
                                    selectedPerms = if (checked) selectedPerms + perm.key else selectedPerms - perm.key
                                }
                            )
                            Text(perm.label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(email, name, role, selectedPerms.toList(), true) },
                enabled = email.contains("@") && selectedPerms.isNotEmpty(),
                modifier = Modifier.testTag("invite_send_button")
            ) {
                Icon(Icons.Rounded.Email, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Convidar e abrir e-mail")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Fechar") }
                TextButton(
                    onClick = { onSend(email, name, role, selectedPerms.toList(), false) },
                    enabled = email.contains("@") && selectedPerms.isNotEmpty()
                ) {
                    Text("Só salvar")
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditAdminMemberDialog(
    member: AdminRole,
    onDismiss: () -> Unit,
    onSave: (newRole: String, newStatus: String, newPermissions: List<String>) -> Unit
) {
    var role by remember(member.uid) { mutableStateOf(if (member.role == "ADMIN") "ADMIN" else "MODERATOR") }
    var active by remember(member.uid) { mutableStateOf(member.isActive) }
    var selectedPerms by remember(member.uid) {
        mutableStateOf(member.permissions.ifEmpty { AdminPermission.defaultsForRole(member.role) }.toSet())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, null, tint = ZuppyViolet)
                Text("Editar ${member.displayName}")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Conta ativa", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (active) "Pode acessar o Painel Administrativo" else "Acesso administrativo suspenso",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Text("Cargo (promover ou rebaixar)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == "MODERATOR",
                        onClick = {
                            role = "MODERATOR"
                            selectedPerms = AdminPermission.defaultModeratorKeys.toSet()
                        },
                        label = { Text("Moderador") }
                    )
                    FilterChip(
                        selected = role == "ADMIN",
                        onClick = {
                            role = "ADMIN"
                            selectedPerms = AdminPermission.defaultAdminKeys.toSet()
                        },
                        label = { Text("Admin Secundário") }
                    )
                }
                Text("Permissões concedidas", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                AdminPermission.entries
                    .filter { it != AdminPermission.MANAGE_TEAM }
                    .forEach { perm ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = perm.key in selectedPerms,
                                onCheckedChange = { checked ->
                                    selectedPerms = if (checked) selectedPerms + perm.key else selectedPerms - perm.key
                                }
                            )
                            Text(perm.label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(role, if (active) "ACTIVE" else "SUSPENDED", selectedPerms.toList()) },
                enabled = selectedPerms.isNotEmpty()
            ) {
                Text("Salvar alterações")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

internal fun launchInviteMailIntent(context: android.content.Context, email: String, role: String, inviterName: String) {
    val subject = "Convite para a Equipe Administrativa do Zuppy"
    val body = buildString {
        appendLine("Olá!")
        appendLine()
        appendLine("$inviterName convidou você para entrar na Equipe Administrativa do aplicativo Zuppy como ${roleDisplayName(role)}.")
        appendLine()
        appendLine("Para aceitar:")
        appendLine("1. Abra o aplicativo Zuppy e entre com sua conta Google ($email).")
        appendLine("2. Abra o menu lateral e toque em Painel Administrativo.")
        appendLine("3. Toque em Aceitar Convite.")
    }
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$email")
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Enviar convite por e-mail")) }
}
