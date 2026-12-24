package com.example.ui.screens.menu

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOutUser
import com.example.data.BrandIconStore
import com.example.data.UiState
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.ui.ZuppyViewModel
import com.example.ui.components.ZuppyAvatar
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet

@Composable
fun SettingsHubScreen(
    profile: UserProfile,
    settings: UserSettings,
    onBack: () -> Unit,
    onNavigate: (ZuppyMenuRoute) -> Unit
) {
    MenuTopBar(title = "Configurações e privacidade", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
    ) {
        item { MenuSectionLabel("Sua conta") }
        item {
            MenuGroupCard {
                MenuNavRow(Icons.Rounded.Edit, "Editar perfil e usuário", "@${profile.handle}", ZuppyCoral) {
                    onNavigate(ZuppyMenuRoute.ACCOUNT_EDIT)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(Icons.Rounded.Person, "Informações pessoais", "E-mail isolado e dados da conta", ZuppyMint) {
                    onNavigate(ZuppyMenuRoute.PERSONAL_INFO)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(Icons.Rounded.AccountCircle, "Central de contas", "Segurança Google e gerenciamento", ZuppyViolet) {
                    onNavigate(ZuppyMenuRoute.ACCOUNTS_CENTER)
                }
            }
        }

        item { MenuSectionLabel("Privacidade") }
        item {
            MenuGroupCard {
                MenuNavRow(
                    icon = Icons.Rounded.Lock,
                    title = "Controles de privacidade",
                    subtitle = if (profile.privateAccount) "Conta privada ativa" else "Conta pública · Toque para configurar",
                    accent = ZuppyViolet,
                    onClick = { onNavigate(ZuppyMenuRoute.PRIVACY) }
                )
            }
        }

        item { MenuSectionLabel("Como você usa o Zuppy") }
        item {
            MenuGroupCard {
                MenuNavRow(Icons.Rounded.Notifications, "Notificações", if (settings.notificationsEnabled) "Ativas" else "Pausadas", ZuppyCoral) {
                    onNavigate(ZuppyMenuRoute.NOTIFICATIONS_PREFS)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(Icons.Rounded.Schedule, "Tempo de uso", if (settings.dailyTimeLimitMinutes > 0) "${settings.dailyTimeLimitMinutes} min/dia" else "Sem limite", ZuppyAmber) {
                    onNavigate(ZuppyMenuRoute.TIME_SPENT)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(Icons.Rounded.AutoAwesome, "Preferências de conteúdo", "${settings.contentPreferences.size} interesses selecionados", ZuppyMint) {
                    onNavigate(ZuppyMenuRoute.CONTENT_PREFS)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(Icons.Rounded.Language, "Idioma", settings.language, ZuppyViolet) {
                    onNavigate(ZuppyMenuRoute.LANGUAGE)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = if (settings.themeMode == "LIGHT") Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    title = "Tema claro ou escuro",
                    subtitle = if (settings.themeMode == "LIGHT") "Tema claro ativo" else "Tema escuro Zuppy ativo",
                    accent = ZuppyAmber,
                    tag = "settings_theme_row",
                    onClick = { onNavigate(ZuppyMenuRoute.THEME) }
                )
            }
        }

        item { MenuSectionLabel("Segurança") }
        item {
            MenuGroupCard {
                MenuNavRow(Icons.Rounded.Security, "Segurança e logins", "2FA, dispositivos e alertas", ZuppyMint) {
                    onNavigate(ZuppyMenuRoute.SECURITY)
                }
            }
        }

        item { MenuSectionLabel("Documentos, Privacidade e LGPD") }
        item {
            MenuGroupCard {
                MenuNavRow(
                    icon = Icons.Rounded.Description,
                    title = "Termos de Uso",
                    subtitle = "Regras oficiais de uso do Zuppy",
                    accent = ZuppyCoral,
                    tag = "settings_terms_row",
                    onClick = { onNavigate(ZuppyMenuRoute.TERMS_OF_USE) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Política de Privacidade",
                    subtitle = "Tratamento de dados conforme a LGPD",
                    accent = ZuppyMint,
                    tag = "settings_privacy_policy_row",
                    onClick = { onNavigate(ZuppyMenuRoute.PRIVACY_POLICY) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.Info,
                    title = "Sobre o Zuppy",
                    subtitle = "Versão, recursos, contato e direitos autorais",
                    accent = ZuppyViolet,
                    tag = "settings_about_row",
                    onClick = { onNavigate(ZuppyMenuRoute.ABOUT) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.Shield,
                    title = "Solicitar meus dados",
                    subtitle = "Acesso aos dados da sua conta (LGPD)",
                    accent = ZuppyMint,
                    tag = "settings_request_data_row",
                    onClick = { onNavigate(ZuppyMenuRoute.DATA_REQUEST_ACCESS) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.Edit,
                    title = "Corrigir meus dados",
                    subtitle = "Solicitar atualização ou retificação",
                    accent = ZuppyAmber,
                    tag = "settings_correct_data_row",
                    onClick = { onNavigate(ZuppyMenuRoute.DATA_REQUEST_CORRECT) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.DeleteForever,
                    title = "Solicitar exclusão da conta",
                    subtitle = "Remoção dos dados pessoais e encerramento",
                    destructive = true,
                    tag = "settings_delete_account_row",
                    onClick = { onNavigate(ZuppyMenuRoute.DATA_REQUEST_DELETE) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.MailOutline,
                    title = "Contato sobre privacidade",
                    subtitle = "Falar com o responsável / DPO",
                    accent = ZuppyViolet,
                    tag = "settings_privacy_contact_row",
                    onClick = { onNavigate(ZuppyMenuRoute.PRIVACY_CONTACT) }
                )
            }
        }
    }
}

@Composable
fun AccountEditScreen(
    viewModel: ZuppyViewModel,
    profile: UserProfile,
    settings: UserSettings,
    onBack: () -> Unit,
    onNavigate: (ZuppyMenuRoute) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { lazy { CredentialManager.create(context) } }

    var name by remember(profile.uid, profile.displayName) { mutableStateOf(profile.displayName) }
    var handle by remember(profile.uid, profile.handle) { mutableStateOf(profile.handle) }
    var bio by remember(profile.uid, profile.bio) { mutableStateOf(profile.bio) }
    var confirmDeactivate by remember { mutableStateOf(false) }
    var showPasswordInfo by remember { mutableStateOf(false) }

    MenuTopBar(title = "Sua conta", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Editar perfil e nome de usuário", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome completo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Nome de usuário (@)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Biografia") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.updateProfile(name, handle, bio, profile.avatarKey, profile.coverKey, profile.privateAccount)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Salvar alterações") }
                }
            }
        }
        item {
            MenuGroupCard {
                MenuNavRow(Icons.Rounded.Person, "Informações pessoais", viewModel.currentUser.email.orEmpty(), ZuppyMint) {
                    onNavigate(ZuppyMenuRoute.PERSONAL_INFO)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.Key,
                    title = "Alterar senha",
                    subtitle = "Gerenciada pela sua Conta Google (não há senha no Zuppy)",
                    accent = ZuppyViolet,
                    tag = "settings_change_password_row",
                    onClick = { showPasswordInfo = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(Icons.Rounded.AccountCircle, "Central de contas", "Gerenciar conta vinculada", ZuppyAmber) {
                    onNavigate(ZuppyMenuRoute.ACCOUNTS_CENTER)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.DeleteForever,
                    title = if (settings.deactivated) "Reativar conta" else "Desativar ou excluir conta",
                    subtitle = "Suspenda temporariamente seu perfil",
                    destructive = true,
                    onClick = { confirmDeactivate = true }
                )
            }
        }
    }

    if (showPasswordInfo) {
        AlertDialog(
            onDismissRequest = { showPasswordInfo = false },
            title = { Text("Senha gerenciada pelo Google") },
            text = {
                Text(
                    "O Zuppy usa apenas login com sua Conta Google e não cria nem armazena uma senha própria. Para trocar sua senha ou ajustar a segurança da conta, você pode abrir a página oficial do Google no navegador."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPasswordInfo = false
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/security")))
                        }
                        viewModel.addVisitedLink("https://myaccount.google.com/security")
                    }
                ) { Text("Abrir segurança Google") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordInfo = false }) { Text("Fechar") }
            }
        )
    }

    if (confirmDeactivate) {
        AlertDialog(
            onDismissRequest = { confirmDeactivate = false },
            title = { Text(if (settings.deactivated) "Reativar conta?" else "Desativar conta?") },
            text = {
                Text(
                    if (settings.deactivated)
                        "Seu perfil voltará a aparecer normalmente para seus seguidores."
                    else
                        "Sua conta será marcada como desativada nas configurações de segurança e você será desconectado. Você poderá reativá-la ao entrar novamente."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val next = !settings.deactivated
                        viewModel.updateSettings(if (next) "Conta marcada como desativada." else "Conta reativada!") {
                            it.copy(deactivated = next)
                        }
                        confirmDeactivate = false
                        if (next) {
                            signOutUser(
                                credentialManager = credentialManager.value,
                                scope = scope,
                                onBeforeSignOut = { viewModel.markOfflineNow() }
                            )
                        }
                    }
                ) { Text(if (settings.deactivated) "Reativar" else "Confirmar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDeactivate = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun PersonalInfoScreen(
    viewModel: ZuppyViewModel,
    privateInfo: UserPrivateInfo?,
    onBack: () -> Unit
) {
    MenuTopBar(title = "Informações pessoais", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dados protegidos (PII isolado)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "E-mail: ${privateInfo?.email.orEmpty().ifBlank { viewModel.currentUser.email.orEmpty() }}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ZuppyMint
                    )
                    Text(
                        text = "ID seguro: ${viewModel.currentUserId.take(16)}...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Provedor: Login Google Verificado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyControlsScreen(
    viewModel: ZuppyViewModel,
    profile: UserProfile,
    settings: UserSettings,
    privateInfo: UserPrivateInfo?,
    onBack: () -> Unit
) {
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val otherUsers = (usersState as? UiState.Success)?.data.orEmpty().filter { it.uid != viewModel.currentUserId }
    var showStoryHidePicker by remember { mutableStateOf(false) }

    MenuTopBar(title = "Privacidade", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item { MenuSectionLabel("Visibilidade da conta") }
        item {
            MenuGroupCard {
                MenuSwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = "Conta privada",
                    subtitle = "Somente seguidores aprovados veem suas publicações",
                    checked = profile.privateAccount,
                    accent = ZuppyViolet,
                    onCheckedChange = {
                        viewModel.updateProfile(profile.displayName, profile.handle, profile.bio, profile.avatarKey, profile.coverKey, it)
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuSwitchRow(
                    icon = Icons.Rounded.CheckCircle,
                    title = "Controle de seguidores",
                    subtitle = "Exigir aprovação manual para novos seguidores",
                    checked = settings.followerApprovalRequired,
                    accent = ZuppyMint,
                    onCheckedChange = { v ->
                        viewModel.updateSettings("Controle de seguidores atualizado.") { it.copy(followerApprovalRequired = v) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuSwitchRow(
                    icon = if (settings.showOnlineStatus) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    title = "Mostrar quando estou online",
                    subtitle = "Outras pessoas veem o indicador verde quando você está ativo",
                    checked = settings.showOnlineStatus,
                    accent = ZuppyMint,
                    tag = "privacy_show_online_switch",
                    onCheckedChange = { v -> viewModel.updateShowOnlineStatus(v) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuSwitchRow(
                    icon = Icons.Rounded.Person,
                    title = "Ver status online de outras pessoas",
                    subtitle = "Exibe quando usuários estão online em perfis, Explorar e conversas",
                    checked = settings.viewOthersOnlineStatus,
                    accent = ZuppyViolet,
                    tag = "privacy_view_others_online_switch",
                    onCheckedChange = { v ->
                        viewModel.updateSettings(
                            if (v) "Status online de outras pessoas ativado."
                            else "Status online de outras pessoas ocultado."
                        ) { it.copy(viewOthersOnlineStatus = v) }
                    }
                )
            }
        }

        item { MenuSectionLabel("Interações") }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChoiceSelector(
                        icon = Icons.Rounded.Chat,
                        title = "Quem pode comentar",
                        options = listOf("TODOS" to "Todos", "SEGUIDORES" to "Seguidores", "NINGUEM" to "Ninguém"),
                        selected = settings.commentsControl
                    ) { choice ->
                        viewModel.updateSettings("Controle de comentários salvo.") { it.copy(commentsControl = choice) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ChoiceSelector(
                        icon = Icons.Rounded.AlternateEmail,
                        title = "Marcações e menções",
                        options = listOf("TODOS" to "Todos", "SEGUIDORES" to "Seguidores", "NINGUEM" to "Ninguém"),
                        selected = settings.tagsControl
                    ) { choice ->
                        viewModel.updateSettings("Controle de marcações salvo.") { it.copy(tagsControl = choice) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ChoiceSelector(
                        icon = Icons.Rounded.Chat,
                        title = "Quem pode enviar mensagens",
                        options = listOf("TODOS" to "Todos", "SEGUIDORES" to "Seguidores", "SOLICITACOES" to "Solicitações"),
                        selected = settings.messagesControl
                    ) { choice ->
                        viewModel.updateSettings("Controle de mensagens salvo.") { it.copy(messagesControl = choice) }
                    }
                }
            }
        }

        item { MenuSectionLabel("Stories e conexões") }
        item {
            MenuGroupCard {
                MenuNavRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Ocultar stories",
                    subtitle = "${settings.hideStoryFromUserIds.size} pessoa(s) ocultada(s)",
                    accent = ZuppyAmber,
                    onClick = { showStoryHidePicker = !showStoryHidePicker }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.Block,
                    title = "Contas bloqueadas",
                    subtitle = "${privateInfo?.blockedUserIds?.size ?: 0} bloqueada(s)",
                    accent = ZuppyCoral,
                    onClick = { showStoryHidePicker = false }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.Shield,
                    title = "Contas restritas",
                    subtitle = "${privateInfo?.restrictedUserIds?.size ?: 0} restrita(s)",
                    accent = ZuppyViolet,
                    onClick = { showStoryHidePicker = false }
                )
            }
        }

        if (showStoryHidePicker && otherUsers.isNotEmpty()) {
            item { MenuSectionLabel("Selecionar para ocultar seus stories") }
            items(otherUsers, key = { "hide_${it.uid}" }) { user ->
                val hidden = user.uid in settings.hideStoryFromUserIds
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ZuppyAvatar(user.avatarKey, user.displayName, size = 38.dp)
                            Column {
                                Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("@${user.handle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        FilterChip(
                            selected = hidden,
                            onClick = { viewModel.toggleHideStoryFrom(user.uid) },
                            label = { Text(if (hidden) "Ocultado" else "Ocultar") }
                        )
                    }
                }
            }
        }

        val blockedUsers = otherUsers.filter { it.uid in privateInfo?.blockedUserIds.orEmpty() }
        if (blockedUsers.isNotEmpty()) {
            item { MenuSectionLabel("Gerenciar contas bloqueadas") }
            items(blockedUsers, key = { "blk_${it.uid}" }) { user ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("@${user.handle}", style = MaterialTheme.typography.titleSmall)
                        OutlinedButton(onClick = { viewModel.toggleBlockUser(user.uid, true) }) {
                            Text("Desbloquear")
                        }
                    }
                }
            }
        }

        val restrictedUsers = otherUsers.filter { it.uid in privateInfo?.restrictedUserIds.orEmpty() }
        if (restrictedUsers.isNotEmpty()) {
            item { MenuSectionLabel("Gerenciar contas restritas") }
            items(restrictedUsers, key = { "res_${it.uid}" }) { user ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("@${user.handle}", style = MaterialTheme.typography.titleSmall)
                        OutlinedButton(onClick = { viewModel.toggleRestrictUser(user.uid, true) }) {
                            Text("Remover")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceSelector(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = ZuppyMint, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (code, label) ->
                FilterChip(
                    selected = selected == code,
                    onClick = { onSelect(code) },
                    label = { Text(label) }
                )
            }
        }
    }
}

@Composable
fun NotificationsPrefsScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    MenuTopBar(title = "Preferências de notificação", onBack = onBack)
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)) {
        item {
            MenuGroupCard {
                MenuSwitchRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Pausar todas as notificações",
                    checked = !settings.notificationsEnabled,
                    accent = ZuppyCoral,
                    onCheckedChange = { paused ->
                        viewModel.updateSettings(if (paused) "Notificações pausadas." else "Notificações reativadas!") {
                            it.copy(notificationsEnabled = !paused)
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuSwitchRow(Icons.Rounded.Notifications, "Curtidas", checked = settings.notifyLikes, accent = ZuppyCoral) { v ->
                    viewModel.updateSettings { it.copy(notifyLikes = v) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuSwitchRow(Icons.Rounded.Chat, "Comentários e respostas", checked = settings.notifyComments, accent = ZuppyMint) { v ->
                    viewModel.updateSettings { it.copy(notifyComments = v) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuSwitchRow(Icons.Rounded.Person, "Novos seguidores", checked = settings.notifyFollows, accent = ZuppyViolet) { v ->
                    viewModel.updateSettings { it.copy(notifyFollows = v) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuSwitchRow(Icons.Rounded.Chat, "Mensagens diretas", checked = settings.notifyMessages, accent = ZuppyAmber) { v ->
                    viewModel.updateSettings { it.copy(notifyMessages = v) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeSpentScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    val sessionMin = ((System.currentTimeMillis() - viewModel.sessionStartMs) / 60_000L).coerceAtLeast(1L)
    val options = listOf(0 to "Sem limite", 15 to "15 min", 30 to "30 min", 60 to "1 hora", 120 to "2 horas")

    MenuTopBar(title = "Tempo de uso", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Sessão atual", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$sessionMin min", style = MaterialTheme.typography.displaySmall, color = ZuppyMint, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = if (settings.dailyTimeLimitMinutes > 0) "Lembrete diário definido em ${settings.dailyTimeLimitMinutes} min." else "Defina um lembrete diário saudável abaixo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Limite diário", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        options.forEach { (mins, label) ->
                            FilterChip(
                                selected = settings.dailyTimeLimitMinutes == mins,
                                onClick = {
                                    viewModel.updateSettings("Limite diário atualizado: $label") {
                                        it.copy(dailyTimeLimitMinutes = mins)
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContentPrefsScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    val allTopics = listOf("Arte", "Música", "Estilo de vida", "Viagens", "Tecnologia", "Moda", "Esportes", "Fotografia", "Humor", "Gastronomia", "Games", "Design")
    MenuTopBar(title = "Preferências de conteúdo", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Escolha seus interesses para personalizar o Explorar e o Feed", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        allTopics.forEach { topic ->
                            val selected = topic in settings.contentPreferences
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val next = if (selected) settings.contentPreferences - topic else (settings.contentPreferences + topic).take(30)
                                    viewModel.updateSettings { it.copy(contentPreferences = next) }
                                },
                                label = { Text(topic) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    val langs = listOf(
        "pt-BR" to "Português (Brasil)",
        "en" to "English",
        "es" to "Español"
    )
    MenuTopBar(title = "Idioma", onBack = onBack)
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp)) {
        item {
            MenuGroupCard {
                langs.forEachIndexed { idx, (code, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.updateSettings("Idioma salvo: $label") { it.copy(language = code) }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RadioButton(
                            selected = settings.language == code,
                            onClick = { viewModel.updateSettings("Idioma salvo: $label") { it.copy(language = code) } }
                        )
                    }
                    if (idx < langs.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
fun ThemeScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentDark by BrandIconStore.isDarkTheme.collectAsStateWithLifecycle()

    MenuTopBar(title = "Tema claro ou escuro", onBack = onBack)
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp)) {
        item {
            MenuGroupCard {
                listOf(
                    Triple("DARK", "Tema escuro Zuppy", "Obsidian Night vibrante (padrão)"),
                    Triple("LIGHT", "Tema claro", "Warm Pearl suave e luminoso")
                ).forEachIndexed { idx, (mode, label, desc) ->
                    val isDark = mode == "DARK"
                    val selected = if (mode == "DARK") currentDark else !currentDark
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_option_$mode")
                            .clickable {
                                BrandIconStore.setDarkTheme(context, isDark)
                                viewModel.updateSettings("Tema alterado para $label!") { it.copy(themeMode = mode) }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = if (isDark) ZuppyViolet else ZuppyAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RadioButton(
                            selected = selected,
                            onClick = {
                                BrandIconStore.setDarkTheme(context, isDark)
                                viewModel.updateSettings("Tema alterado para $label!") { it.copy(themeMode = mode) }
                            }
                        )
                    }
                    if (idx == 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
fun SecurityScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    MenuTopBar(title = "Segurança", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            MenuGroupCard {
                MenuSwitchRow(
                    icon = Icons.Rounded.Security,
                    title = "Autenticação em duas etapas",
                    subtitle = "Sinalize e reforce a proteção 2FA da sua conta Google",
                    checked = settings.twoFactorEnabled,
                    accent = ZuppyMint,
                    onCheckedChange = { v ->
                        viewModel.updateSettings("Preferência 2FA atualizada.") { it.copy(twoFactorEnabled = v) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuSwitchRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Alertas de segurança",
                    subtitle = "Aviso ao detectar novo login ou dispositivo",
                    checked = settings.securityAlertsEnabled,
                    accent = ZuppyAmber,
                    onCheckedChange = { v ->
                        viewModel.updateSettings("Alertas de segurança atualizados.") { it.copy(securityAlertsEnabled = v) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.OpenInNew,
                    title = "Segurança da Conta Google",
                    subtitle = "Gerenciar senha, passkeys e verificação em 2 etapas",
                    accent = ZuppyViolet,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/security")))
                        }
                        viewModel.addVisitedLink("https://myaccount.google.com/security")
                    }
                )
            }
        }
        item { MenuSectionLabel("Dispositivo conectado atual") }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Devices, null, tint = ZuppyMint, modifier = Modifier.size(28.dp))
                    Column {
                        Text("${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Android ${android.os.Build.VERSION.RELEASE} · Sessão ativa agora", style = MaterialTheme.typography.bodySmall, color = ZuppyMint)
                    }
                }
            }
        }
        item { MenuSectionLabel("Histórico de login") }
        if (settings.loginHistory.isEmpty()) {
            item {
                Text("Nenhum login adicional registrado.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(settings.loginHistory) { entry ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.History, null, tint = ZuppyViolet, modifier = Modifier.size(20.dp))
                        Text(entry, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
