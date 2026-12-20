package com.example.ui.screens.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SavedCollection
import com.example.data.UiState
import com.example.data.UserPrivateInfo
import com.example.data.UserSettings
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet

@Composable
fun ActivityScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    onBack: () -> Unit,
    onNavigate: (ZuppyMenuRoute) -> Unit
) {
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val notifsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val likedPosts = allPosts.filter { it.id in settings.likedPostIds }
    val replies = (notifsState as? UiState.Success)?.data.orEmpty().filter { it.type in setOf("COMMENT", "REPLY") }
    val sessionMin = ((System.currentTimeMillis() - viewModel.sessionStartMs) / 60_000L).coerceAtLeast(1L)

    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Curtidas", "Comentários", "Pesquisas", "Links", "Interações")
    var newSearch by remember { mutableStateOf("") }
    var newLink by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        MenuTopBar(title = "Sua atividade", onBack = onBack)
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label) })
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> {
                    if (likedPosts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Favorite,
                                title = "Nenhuma curtida registrada",
                                subtitle = "Publicações que você curtir aparecerão aqui automaticamente.",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        items(likedPosts, key = { it.id }) { post ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ZuppyMediaImage(post.mediaKeys.firstOrNull().orEmpty(), post.caption, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("@${post.authorHandle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(post.caption.ifBlank { "Publicação" }, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Icon(Icons.Rounded.Favorite, null, tint = ZuppyCoral)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (settings.commentedHistory.isEmpty() && replies.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.ChatBubble,
                                title = "Sem comentários ainda",
                                subtitle = "Seus comentários realizados e respostas aparecerão neste espaço.",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        items(settings.commentedHistory) { entry ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                                Text(entry, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(14.dp))
                            }
                        }
                        if (replies.isNotEmpty()) {
                            item { MenuSectionLabel("Respostas recebidas") }
                            items(replies, key = { it.id }) { notif ->
                                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text(notif.message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(14.dp))
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newSearch,
                                onValueChange = { newSearch = it },
                                label = { Text("Registrar pesquisa") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { viewModel.addSearchHistory(newSearch); newSearch = "" }) { Text("Salvar") }
                        }
                    }
                    if (settings.searchHistory.isNotEmpty()) {
                        item {
                            OutlinedButton(onClick = { viewModel.clearSearchHistory() }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Limpar histórico de pesquisas")
                            }
                        }
                        items(settings.searchHistory) { q ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Search, null, tint = ZuppyMint)
                                    Text(q, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    } else {
                        item { Text("Nenhuma pesquisa recente.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                3 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newLink,
                                onValueChange = { newLink = it },
                                label = { Text("Registrar link acessado") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { viewModel.addVisitedLink(newLink); newLink = "" }) { Text("Salvar") }
                        }
                    }
                    if (settings.visitedLinks.isEmpty()) {
                        item { Text("Nenhum link acessado registrado ainda.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(settings.visitedLinks) { url ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Link, null, tint = ZuppyViolet)
                                    Text(url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        MenuGroupCard {
                            MenuNavRow(Icons.Rounded.Favorite, "Publicações curtidas", "${likedPosts.size} curtidas", ZuppyCoral) { tab = 0 }
                            MenuNavRow(Icons.Rounded.ChatBubble, "Comentários e respostas", "${settings.commentedHistory.size + replies.size} registros", ZuppyMint) { tab = 1 }
                            MenuNavRow(Icons.Rounded.Archive, "Publicações arquivadas", "${settings.archivedPostIds.size} arquivadas", ZuppyAmber) {
                                onNavigate(ZuppyMenuRoute.ARCHIVE)
                            }
                            MenuNavRow(Icons.Rounded.Schedule, "Tempo de utilização", "Sessão atual: $sessionMin min", ZuppyViolet) {
                                onNavigate(ZuppyMenuRoute.TIME_SPENT)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavedItemsScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    privateInfo: UserPrivateInfo?,
    collections: List<SavedCollection>,
    onBack: () -> Unit
) {
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val savedPosts = (postsState as? UiState.Success)?.data.orEmpty()
        .filter { it.id in privateInfo?.savedPostIds.orEmpty() }
    val allReels = (reelsState as? UiState.Success)?.data.orEmpty()
    val savedReels = allReels.filter { it.id in settings.savedReelIds }

    var tab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        MenuTopBar(
            title = "Itens salvos",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_collection_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nova coleção", tint = ZuppyMint)
                }
            }
        )
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
            listOf("Posts (${savedPosts.size})", "Vídeos (${savedReels.size})", "Coleções (${collections.size})")
                .forEachIndexed { idx, label ->
                    Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label) })
                }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> {
                    if (savedPosts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Bookmark,
                                title = "Nenhuma publicação salva",
                                subtitle = "Toque no ícone de salvar em qualquer post do feed para encontrá-lo aqui.",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        items(savedPosts, key = { it.id }) { post ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ZuppyMediaImage(post.mediaKeys.firstOrNull().orEmpty(), post.caption, Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("@${post.authorHandle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(post.caption.ifBlank { "Sem legenda" }, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { viewModel.toggleSavePost(post.id, true) }) {
                                        Icon(Icons.Rounded.Delete, "Remover dos salvos", tint = ZuppyCoral)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (allReels.isEmpty()) {
                        item { Text("Nenhum vídeo disponível no momento.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(allReels, key = { it.id }) { reel ->
                            val isSaved = reel.id in settings.savedReelIds
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ZuppyMediaImage(reel.mediaKey, reel.caption, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(reel.musicTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("@${reel.authorHandle}", style = MaterialTheme.typography.labelSmall, color = ZuppyMint)
                                    }
                                    OutlinedButton(onClick = { viewModel.toggleSavedReel(reel.id) }) {
                                        Icon(Icons.Rounded.PlayCircle, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isSaved) "Salvo" else "Salvar")
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Button(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Criar nova coleção")
                        }
                    }
                    if (collections.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Folder,
                                title = "Crie sua primeira coleção",
                                subtitle = "Organize suas publicações e Reels favoritos por tema.",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        items(collections, key = { it.id }) { col ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(Icons.Rounded.Folder, null, tint = ZuppyViolet, modifier = Modifier.size(28.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(col.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${col.postIds.size} posts · ${col.reelIds.size} vídeos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { viewModel.deleteSavedCollection(col.id) }) {
                                        Icon(Icons.Rounded.Delete, "Excluir coleção", tint = ZuppyCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Nova coleção") },
            text = {
                OutlinedTextField(
                    value = newCollectionName,
                    onValueChange = { if (it.length <= 40) newCollectionName = it },
                    label = { Text("Nome da coleção") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createSavedCollection(newCollectionName) {
                            newCollectionName = ""
                            showCreateDialog = false
                        }
                    }
                ) { Text("Criar") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun ArchiveScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val myPosts = (postsState as? UiState.Success)?.data.orEmpty().filter { it.authorId == viewModel.currentUserId }
    val myStories = (storiesState as? UiState.Success)?.data.orEmpty().filter { it.authorId == viewModel.currentUserId }

    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        MenuTopBar(title = "Arquivo", onBack = onBack)
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
            listOf("Stories", "Publicações", "Vídeos").forEachIndexed { idx, label ->
                Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label) })
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> {
                    if (myStories.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.History, "Nenhum story seu ainda", "Seus stories criados ficam disponíveis aqui para arquivar ou restaurar.", Modifier.fillMaxWidth()) }
                    } else {
                        items(myStories, key = { it.id }) { story ->
                            val archived = story.id in settings.archivedStoryIds
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ZuppyMediaImage(story.mediaKey, story.caption, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(story.caption.ifBlank { "Story Zuppy" }, maxLines = 1, style = MaterialTheme.typography.titleSmall)
                                        Text(if (archived) "Arquivado" else "Ativo", style = MaterialTheme.typography.labelSmall, color = if (archived) ZuppyAmber else ZuppyMint)
                                    }
                                    OutlinedButton(onClick = { viewModel.toggleArchiveStory(story.id) }) {
                                        Icon(if (archived) Icons.Rounded.Restore else Icons.Rounded.Archive, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (archived) "Restaurar" else "Arquivar")
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (myPosts.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.Archive, "Nenhuma publicação para arquivar", "Publique fotos ou carrosséis para gerenciá-los no Arquivo.", Modifier.fillMaxWidth()) }
                    } else {
                        items(myPosts, key = { it.id }) { post ->
                            val archived = post.id in settings.archivedPostIds
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ZuppyMediaImage(post.mediaKeys.firstOrNull().orEmpty(), post.caption, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(post.caption.ifBlank { "Publicação" }, maxLines = 1, style = MaterialTheme.typography.titleSmall)
                                        Text(if (archived) "Arquivada" else "Visível no perfil", style = MaterialTheme.typography.labelSmall, color = if (archived) ZuppyAmber else ZuppyMint)
                                    }
                                    OutlinedButton(onClick = { viewModel.toggleArchivePost(post.id) }) {
                                        Icon(if (archived) Icons.Rounded.Restore else Icons.Rounded.Archive, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (archived) "Restaurar" else "Arquivar")
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    val myVideos = myPosts.filter { it.mediaType == "VIDEO" }
                    if (myVideos.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.PlayCircle,
                                title = "Arquivo de vídeos vazio",
                                subtitle = "Publicações em vídeo arquivadas aparecerão nesta guia.",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        items(myVideos, key = { it.id }) { video ->
                            ZuppyMediaImage(video.mediaKeys.firstOrNull().orEmpty(), video.caption, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)))
                        }
                    }
                }
            }
        }
    }
}
