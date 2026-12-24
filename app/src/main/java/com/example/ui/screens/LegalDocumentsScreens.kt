package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.AcceptanceKind
import com.example.data.DataRequest
import com.example.data.DataRequestType
import com.example.data.DefaultLegalDocuments
import com.example.data.LegalAcceptance
import com.example.data.LegalDocId
import com.example.data.LegalDocument
import com.example.data.LegalPolicyRules
import com.example.data.UserProfile
import com.example.data.VerificationBadgeType
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
import com.example.ui.theme.ZuppyStoryBrush
import com.example.ui.theme.ZuppyViolet
import com.example.ui.theme.ZuppyVioletSoft

/**
 * Full-screen official reader for Termos de Uso, Política de Privacidade (LGPD),
 * Diretrizes da Comunidade, and Política de Cookies.
 */
@Composable
fun LegalDocumentScreen(
    document: LegalDocument,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showPendingNotice: Boolean = false
) {
    val docId = document.effectiveId
    val accent = when (docId) {
        LegalDocId.PRIVACY_POLICY.id -> ZuppyNeonBlue
        LegalDocId.COMMUNITY_GUIDELINES.id -> ZuppyVioletSoft
        LegalDocId.COOKIES_POLICY.id -> ZuppyPink
        else -> ZuppyNeonBlue
    }
    val headerIcon = when (docId) {
        LegalDocId.PRIVACY_POLICY.id -> Icons.Rounded.PrivacyTip
        LegalDocId.COMMUNITY_GUIDELINES.id -> Icons.Rounded.Gavel
        LegalDocId.COOKIES_POLICY.id -> Icons.Rounded.Cookie
        else -> Icons.Rounded.Description
    }
    val displayContent = remember(document.content, showPendingNotice) {
        if (showPendingNotice) {
            document.content
        } else {
            document.content.lines()
                .filterNot { it.contains("[PENDENTE", ignoreCase = true) }
                .joinToString("\n")
                .replace(Regex("\n{3,}"), "\n\n")
                .trim()
        }
    }
    val sections = remember(displayContent) { splitDocumentIntoSections(displayContent) }
    val pendingNoticeCount = remember(document.content) {
        Regex("\\[PENDENTE:[^\\]]+\\]").findAll(document.content).count()
    }
    val confirmedControllerName = document.controllerName.takeIf { DefaultLegalDocuments.isConfirmedPublicValue(it) }
    val confirmedCnpj = document.controllerDocument.takeIf { DefaultLegalDocuments.isSafePublicCnpj(it) }
    val confirmedAddress = document.controllerAddress.takeIf { DefaultLegalDocuments.isConfirmedPublicValue(it) }
    val confirmedEmail = document.contactEmail.takeIf { DefaultLegalDocuments.isInstitutionalEmail(it) }
    val confirmedDpo = document.dpoEmail.takeIf { DefaultLegalDocuments.isInstitutionalEmail(it) }
    val hasConfirmedFooter = showPendingNotice || listOfNotNull(
        confirmedControllerName, confirmedCnpj, confirmedAddress, confirmedEmail, confirmedDpo
    ).isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("legal_doc_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
                Icon(
                    imageVector = headerIcon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = document.title.ifBlank { LegalDocId.fromId(docId)?.defaultTitle ?: "Documento oficial" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("legal_doc_content_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "doc_meta") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Versão ${document.version}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (document.requiresReacceptance) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ZuppyViolet.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "Exige aceite",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZuppyVioletSoft,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (document.summary.isNotBlank()) {
                            Text(
                                text = document.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val publishedText = when {
                            document.publishedAt != null ->
                                "Atualizado em ${LegalPolicyRules.formatTimestampBr(document.publishedAt)}"
                            document.updatedAt != null ->
                                "Atualizado em ${LegalPolicyRules.formatTimestampBr(document.updatedAt)}"
                            else -> "Documento oficial do aplicativo Zuppy"
                        }
                        Text(
                            text = publishedText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (showPendingNotice && pendingNoticeCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ZuppyAmber.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = ZuppyAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (pendingNoticeCount == 1) {
                                            "Há 1 campo pendente de preenchimento oficial no painel administrativo."
                                        } else {
                                            "Há $pendingNoticeCount campos pendentes de preenchimento oficial no painel administrativo."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(sections.withIndex().toList(), key = { "sec_${it.index}" }) { (_, section) ->
                val (heading, body) = section
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (heading.isNotBlank()) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                        if (body.isNotBlank()) {
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (hasConfirmedFooter) {
                item(key = "doc_footer_controller") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Identificação do Responsável",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            (confirmedControllerName ?: if (showPendingNotice) document.controllerName else null)?.let {
                                Text("Controlador: $it", style = MaterialTheme.typography.bodySmall)
                            }
                            (confirmedCnpj ?: if (showPendingNotice) document.controllerDocument else null)?.let {
                                Text("CNPJ: $it", style = MaterialTheme.typography.bodySmall)
                            }
                            (confirmedAddress ?: if (showPendingNotice) document.controllerAddress else null)?.let {
                                Text("Endereço: $it", style = MaterialTheme.typography.bodySmall)
                            }
                            (confirmedEmail ?: if (showPendingNotice) document.contactEmail else null)?.let {
                                Text("Contato administrativo: $it", style = MaterialTheme.typography.bodySmall, color = ZuppyNeonBlue)
                            }
                            (confirmedDpo ?: if (showPendingNotice) document.dpoEmail else null)?.let {
                                Text("Encarregado (DPO): $it", style = MaterialTheme.typography.bodySmall, color = ZuppyVioletSoft)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun splitDocumentIntoSections(content: String): List<Pair<String, String>> {
    val lines = content.lines()
    val sections = mutableListOf<Pair<String, String>>()
    var currentHeading = ""
    val buffer = StringBuilder()
    val headingRegex = Regex("^\\d{1,2}\\.\\s+.+")

    fun flush() {
        val text = buffer.toString().trim()
        if (currentHeading.isNotBlank() || text.isNotBlank()) {
            sections.add(currentHeading to text)
        }
        buffer.clear()
    }

    lines.forEach { rawLine ->
        val line = rawLine.trimEnd()
        if (headingRegex.matches(line.trim())) {
            flush()
            currentHeading = line.trim()
        } else {
            if (buffer.isNotEmpty()) buffer.append('\n')
            buffer.append(line)
        }
    }
    flush()
    return sections
}

private data class AboutFeatureSpec(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val accent: Color
)

private val officialAboutFeatures = listOf(
    AboutFeatureSpec(
        icon = Icons.Rounded.DynamicFeed,
        title = "Feed de publicações",
        description = "Fotos, vídeos e momentos de quem você segue.",
        accent = ZuppyNeonBlue
    ),
    AboutFeatureSpec(
        icon = Icons.Rounded.AutoAwesome,
        title = "Stories",
        description = "Momentos rápidos do seu dia.",
        accent = ZuppyPink
    ),
    AboutFeatureSpec(
        icon = Icons.Rounded.PlayCircle,
        title = "Zuppy Vídeos",
        description = "Vídeos curtos para assistir, criar e compartilhar.",
        accent = ZuppyVioletSoft
    ),
    AboutFeatureSpec(
        icon = Icons.Rounded.Poll,
        title = "Enquetes",
        description = "Vote, opine e descubra o que a comunidade pensa.",
        accent = ZuppyNeonBlue
    ),
    AboutFeatureSpec(
        icon = Icons.AutoMirrored.Rounded.Chat,
        title = "Mensagens privadas",
        description = "Converse com amigos com praticidade.",
        accent = ZuppyPink
    ),
    AboutFeatureSpec(
        icon = Icons.Rounded.Favorite,
        title = "Curtidas e comentários",
        description = "Interaja com publicações e criadores.",
        accent = ZuppyPink
    ),
    AboutFeatureSpec(
        icon = Icons.Rounded.Group,
        title = "Seguidores",
        description = "Acompanhe pessoas e criadores favoritos.",
        accent = ZuppyVioletSoft
    ),
    AboutFeatureSpec(
        icon = Icons.Rounded.Explore,
        title = "Explorar conteúdos",
        description = "Descubra hashtags, criadores e publicações em alta.",
        accent = ZuppyNeonBlue
    ),
    AboutFeatureSpec(
        icon = Icons.Rounded.Person,
        title = "Perfis personalizados",
        description = "Foto, capa, destaques, QR Code e selo de autenticidade.",
        accent = ZuppyVioletSoft
    )
)

/**
 * Launch-ready institutional "Sobre o Zuppy" screen ordered strictly into the 10 official sections.
 * Never displays draft markers, [PENDENTE], personal emails, CPFs, or connected-account email.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutZuppyOfficialScreen(
    document: LegalDocument,
    officialAccount: UserProfile? = null,
    onBack: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenGuidelines: () -> Unit = {},
    onOpenCookies: () -> Unit = {},
    onOpenPrivacySettings: () -> Unit = onOpenPrivacy,
    onOpenSecurity: () -> Unit = {},
    onOpenOfficialProfile: (String) -> Unit = {},
    onOpenHelpCenter: () -> Unit = {},
    onContactSupport: () -> Unit = {}
) {
    val brandTitleGradient = remember {
        Brush.linearGradient(colors = listOf(ZuppyNeonBlue, ZuppyViolet, ZuppyPink))
    }
    val ctaGradient = remember {
        Brush.linearGradient(colors = listOf(ZuppyNeonBlue, ZuppyViolet))
    }
    val whatIsText = remember(document.content) {
        if (DefaultLegalDocuments.isConfirmedPublicValue(document.content)) {
            document.content.trim()
        } else {
            DefaultLegalDocuments.aboutZuppy.content
        }
    }
    val launchDate = document.launchDate.takeIf { DefaultLegalDocuments.isConfirmedPublicValue(it) }
    val lastUpdatedTimestamp = document.updatedAt ?: document.publishedAt
    val controllerName = document.controllerName.takeIf { DefaultLegalDocuments.isConfirmedPublicValue(it) }
    val companyCnpj = document.controllerDocument.takeIf { DefaultLegalDocuments.isSafePublicCnpj(it) }
    val institutionalEmail = document.contactEmail.takeIf { DefaultLegalDocuments.isInstitutionalEmail(it) }
    val dpoEmail = document.dpoEmail.takeIf { DefaultLegalDocuments.isInstitutionalEmail(it) }
    val hasInstitutionalDetails = listOfNotNull(controllerName, companyCnpj, institutionalEmail, dpoEmail).isNotEmpty()
    val copyrightLine = document.copyrightText
        .takeIf { DefaultLegalDocuments.isConfirmedPublicValue(it) }
        ?: "© Zuppy. Todos os direitos reservados."

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Section 1 Top Bar: Back + Title "Sobre o Zuppy"
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("about_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Sobre o Zuppy",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("about_zuppy_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Cabeçalho da marca
            item(key = "about_brand_header") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ZuppyViolet.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ZuppyNeonBlue.copy(alpha = 0.14f),
                                        ZuppyViolet.copy(alpha = 0.12f),
                                        ZuppyPink.copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(horizontal = 22.dp, vertical = 26.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(brandTitleGradient)
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.zuppy_app_icon_1797739265111),
                                    contentDescription = "Logo oficial da Zuppy",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(23.dp))
                                )
                            }
                            Text(
                                text = document.appName.ifBlank { "Zuppy" },
                                style = MaterialTheme.typography.displaySmall.copy(
                                    brush = brandTitleGradient,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp
                                ),
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ZuppyViolet.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, ZuppyVioletSoft.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "Conecte-se. Compartilhe. Viva o momento.",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = "A rede social feita para você compartilhar momentos, descobrir conteúdos e conversar com quem importa.",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 2. O que é a Zuppy
            item(key = "about_what_is") {
                AboutSectionCard(
                    title = "O que é a Zuppy",
                    icon = Icons.Rounded.Info,
                    accent = ZuppyNeonBlue
                ) {
                    Text(
                        text = whatIsText,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 3. Funcionalidades oficiais (9 itens com ícone, nome e descrição curta)
            item(key = "about_features") {
                AboutSectionCard(
                    title = "Funcionalidades oficiais",
                    subtitle = "Tudo o que você precisa para se conectar e criar no Zuppy",
                    icon = Icons.Rounded.AutoAwesome,
                    accent = ZuppyVioletSoft
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        officialAboutFeatures.forEach { feature ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(feature.accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = feature.icon,
                                            contentDescription = null,
                                            tint = feature.accent,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = feature.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = feature.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Segurança, privacidade e comunidade
            item(key = "about_safety") {
                AboutSectionCard(
                    title = "Segurança, privacidade e comunidade",
                    icon = Icons.Rounded.Shield,
                    accent = ZuppyPink
                ) {
                    Text(
                        text = "A Zuppy valoriza segurança, privacidade, respeito e boa convivência. Nossa plataforma oferece recursos para proteger sua experiência todos os dias.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AboutSafetyPoint(Icons.Rounded.PrivacyTip, "Controle de privacidade para conta, publicações e mensagens.")
                        AboutSafetyPoint(Icons.Rounded.Flag, "Denúncias e moderação ativa para analisar comportamentos inadequados.")
                        AboutSafetyPoint(Icons.Rounded.VerifiedUser, "Proteção de contas jovens e ambiente voltado ao respeito.")
                        AboutSafetyPoint(Icons.Rounded.FamilyRestroom, "Supervisão familiar quando aplicável.")
                        AboutSafetyPoint(Icons.Rounded.Security, "Compromisso firme contra abuso, spam e conteúdo prejudicial.")
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AboutQuickLinkChip(
                            label = "Diretrizes da Comunidade",
                            accent = ZuppyVioletSoft,
                            onClick = onOpenGuidelines,
                            testTag = "about_safety_guidelines_button"
                        )
                        AboutQuickLinkChip(
                            label = "Privacidade",
                            accent = ZuppyNeonBlue,
                            onClick = onOpenPrivacySettings,
                            testTag = "about_safety_privacy_button"
                        )
                        AboutQuickLinkChip(
                            label = "Segurança",
                            accent = ZuppyPink,
                            onClick = onOpenSecurity,
                            testTag = "about_safety_security_button"
                        )
                    }
                }
            }

            // 5. Conta oficial e canais
            item(key = "about_official_account") {
                AboutSectionCard(
                    title = "Conta oficial e canais",
                    subtitle = "Perfil verificado oficial dentro do aplicativo",
                    icon = Icons.Rounded.VerifiedUser,
                    accent = ZuppyNeonBlue
                ) {
                    val officialUid = officialAccount?.let { it.uid.ifBlank { it.id } }.orEmpty()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, ZuppyNeonBlue.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (officialAccount != null && officialAccount.avatarKey.isNotBlank()) {
                                ZuppyAvatar(
                                    avatarKey = officialAccount.avatarKey,
                                    displayName = "Zuppy Oficial",
                                    size = 52.dp,
                                    showStoryRing = true
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(brandTitleGradient)
                                        .padding(2.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.img_zuppy_mascot_1797739265829),
                                        contentDescription = "Avatar da conta Zuppy Oficial",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Zuppy Oficial",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    VerifiedBadge(badgeType = VerificationBadgeType.OFFICIAL, size = 16.dp)
                                }
                                Text(
                                    text = "@zuppy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZuppyNeonBlue
                                )
                            }
                            if (officialUid.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenOfficialProfile(officialUid) }
                                        .testTag("about_view_official_profile_button")
                                ) {
                                    Text(
                                        text = "Ver perfil",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .background(ctaGradient)
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (officialUid.isBlank()) {
                        Text(
                            text = "Novidades e comunicados oficiais também são publicados diretamente no Feed do aplicativo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 6. Informações do aplicativo
            item(key = "about_app_info") {
                AboutSectionCard(
                    title = "Informações do aplicativo",
                    icon = Icons.Rounded.Info,
                    accent = ZuppyVioletSoft
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AboutInfoRow("Nome", document.appName.ifBlank { "Zuppy" })
                        AboutInfoRow("Versão do aplicativo", "${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
                        AboutInfoRow("Plataforma", "Android")
                        launchDate?.let {
                            AboutInfoRow("Data de lançamento", it)
                        }
                        lastUpdatedTimestamp?.let { ts ->
                            AboutInfoRow("Última atualização", LegalPolicyRules.formatTimestampBr(ts))
                        }
                    }
                }
            }

            // 7. Informações institucionais e legais (somente dados oficiais confirmados)
            item(key = "about_institutional") {
                AboutSectionCard(
                    title = "Informações institucionais e legais",
                    icon = Icons.Rounded.Description,
                    accent = ZuppyNeonBlue
                ) {
                    if (hasInstitutionalDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            controllerName?.let { AboutInfoRow("Responsável legal", it) }
                            companyCnpj?.let { AboutInfoRow("CNPJ", it) }
                            institutionalEmail?.let { AboutInfoRow("Contato administrativo oficial", it) }
                            dpoEmail?.let { AboutInfoRow("Encarregado de proteção de dados (DPO)", it) }
                        }
                    } else {
                        Text(
                            text = "Os dados institucionais e canais oficiais de contato serão exibidos nesta seção assim que forem confirmados e publicados pela equipe Zuppy.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 8. Documentos oficiais
            item(key = "about_official_docs") {
                AboutSectionCard(
                    title = "Documentos oficiais",
                    subtitle = "Toque para ler o documento completo dentro do aplicativo",
                    icon = Icons.Rounded.Description,
                    accent = ZuppyPink
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AboutDocumentButton(
                            icon = Icons.Rounded.Description,
                            title = "Termos de Uso",
                            subtitle = "Regras de utilização e responsabilidades na plataforma",
                            accent = ZuppyNeonBlue,
                            testTag = "about_doc_terms_button",
                            onClick = onOpenTerms
                        )
                        AboutDocumentButton(
                            icon = Icons.Rounded.PrivacyTip,
                            title = "Política de Privacidade",
                            subtitle = "Como seus dados são tratados conforme a LGPD",
                            accent = ZuppyVioletSoft,
                            testTag = "about_doc_privacy_button",
                            onClick = onOpenPrivacy
                        )
                        AboutDocumentButton(
                            icon = Icons.Rounded.Gavel,
                            title = "Diretrizes da Comunidade",
                            subtitle = "Princípios de respeito, segurança e boa convivência",
                            accent = ZuppyPink,
                            testTag = "about_doc_guidelines_button",
                            onClick = onOpenGuidelines
                        )
                        AboutDocumentButton(
                            icon = Icons.Rounded.Cookie,
                            title = "Política de Cookies",
                            subtitle = "Armazenamento local e transparência no aplicativo",
                            accent = ZuppyNeonBlue,
                            testTag = "about_doc_cookies_button",
                            onClick = onOpenCookies
                        )
                    }
                }
            }

            // 9. Ajuda e suporte
            item(key = "about_help_support") {
                AboutSectionCard(
                    title = "Ajuda e suporte",
                    icon = Icons.Rounded.SupportAgent,
                    accent = ZuppyNeonBlue
                ) {
                    Text(
                        text = "Precisa de orientação com sua conta, segurança, denúncias ou uso do aplicativo? Nossa equipe está disponível para ajudar você.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onContactSupport)
                                .testTag("about_contact_support_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(ZuppyPink, ZuppyViolet)))
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.SupportAgent, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Falar com o suporte",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenHelpCenter,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ZuppyNeonBlue.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("about_help_center_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = null,
                                tint = ZuppyNeonBlue,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Central de Ajuda",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = ZuppyNeonBlue
                            )
                        }
                    }
                }
            }

            // 10. Rodapé
            item(key = "about_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = copyrightLine,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Feito para conectar pessoas.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSectionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun AboutSafetyPoint(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ZuppyNeonBlue,
            modifier = Modifier.padding(top = 2.dp).size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AboutQuickLinkChip(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun AboutDocumentButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * LGPD user rights & privacy request screen + audit of user's own accepted document versions.
 */
@Composable
fun LgpdDataRequestScreen(
    requestType: DataRequestType,
    acceptances: List<LegalAcceptance>,
    userRequests: List<DataRequest>,
    privacyDoc: LegalDocument,
    onBack: () -> Unit,
    onSubmitRequest: (DataRequestType, String, () -> Unit) -> Unit
) {
    var details by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    val myRequestsOfType = userRequests.filter { it.requestType == requestType.key }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back))
                }
                Icon(
                    imageVector = if (requestType == DataRequestType.PRIVACY_CONTACT) Icons.Rounded.MailOutline else Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = if (requestType == DataRequestType.DELETE_ACCOUNT) MaterialTheme.colorScheme.error else ZuppyMint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(requestType.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "lgpd_form") {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(requestType.description, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Canal administrativo: ${privacyDoc.contactEmail.ifBlank { DefaultLegalDocuments.REAL_PRINCIPAL_CONTACT }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyMint
                        )
                        Text(
                            text = "Encarregado (DPO): ${privacyDoc.dpoEmail.ifBlank { DefaultLegalDocuments.PENDING_DPO_EMAIL }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyAmber
                        )
                        OutlinedTextField(
                            value = details,
                            onValueChange = { if (it.length <= 1000) details = it },
                            label = {
                                Text(
                                    when (requestType) {
                                        DataRequestType.ACCESS_DATA -> "Descreva quais dados deseja consultar"
                                        DataRequestType.CORRECT_DATA -> "Informe quais dados precisam ser corrigidos"
                                        DataRequestType.DELETE_ACCOUNT -> "Confirme o motivo ou observações da exclusão"
                                        DataRequestType.PRIVACY_CONTACT -> "Escreva sua dúvida ou solicitação"
                                    }
                                )
                            },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("lgpd_request_input")
                        )
                        Button(
                            onClick = {
                                submitting = true
                                onSubmitRequest(requestType, details) {
                                    submitting = false
                                    details = ""
                                }
                            },
                            enabled = !submitting && details.trim().length >= 10,
                            shape = RoundedCornerShape(14.dp),
                            colors = if (requestType == DataRequestType.DELETE_ACCOUNT) {
                                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lgpd_request_submit")
                        ) {
                            Text(if (submitting) "Registrando..." else "Enviar solicitação")
                        }
                    }
                }
            }

            if (acceptances.isNotEmpty()) {
                item(key = "lgpd_acceptances") {
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Seus registros de aceite", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            acceptances.take(8).forEach { acc ->
                                val kindLabel = AcceptanceKind.entries.firstOrNull { it.key == acc.kind }?.label ?: acc.kind
                                Text(
                                    text = "• $kindLabel (v${acc.version}) — ${LegalPolicyRules.formatTimestampBr(acc.acceptedAt)}" +
                                        if (acc.kind == AcceptanceKind.OPTIONAL_COMMUNICATIONS.key) {
                                            if (acc.optionalConsentGranted) " [Ativado]" else " [Não ativado]"
                                        } else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (myRequestsOfType.isNotEmpty()) {
                item(key = "lgpd_history_title") {
                    Text("Suas solicitações anteriores", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(myRequestsOfType, key = { it.id }) { req ->
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (req.status) {
                                        "OPEN" -> "ABERTA"
                                        "IN_REVIEW" -> "EM ANÁLISE"
                                        "COMPLETED" -> "CONCLUÍDA"
                                        "REJECTED" -> "RECUSADA"
                                        else -> req.status
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when (req.status) {
                                        "COMPLETED" -> ZuppyMint
                                        "REJECTED" -> MaterialTheme.colorScheme.error
                                        else -> ZuppyAmber
                                    }
                                )
                                Text(
                                    text = LegalPolicyRules.formatTimestampBr(req.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(req.details, style = MaterialTheme.typography.bodySmall)
                            if (req.responseNote.isNotBlank()) {
                                Text(
                                    text = "Resposta: ${req.responseNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZuppyMint
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mandatory re-acceptance modal displayed when the Principal Admin publishes a new document version
 * with requiresReacceptance = true.
 */
@Composable
fun LegalReacceptanceDialog(
    pendingDocuments: List<LegalDocument>,
    onOpenDocument: (LegalDocument) -> Unit,
    onAccept: (
        termsAccepted: Boolean,
        privacyAck: Boolean,
        optionalConsent: Boolean,
        onComplete: (Result<Unit>) -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val needsTerms = pendingDocuments.any { it.effectiveId == LegalDocId.TERMS_OF_USE.id }
    val needsPrivacy = pendingDocuments.any { it.effectiveId == LegalDocId.PRIVACY_POLICY.id }

    // Checkboxes ALWAYS start unchecked!
    var termsChecked by remember(pendingDocuments) { mutableStateOf(false) }
    var privacyChecked by remember(pendingDocuments) { mutableStateOf(false) }
    var optionalCommsChecked by remember(pendingDocuments) { mutableStateOf(false) }
    var isSubmitting by remember(pendingDocuments) { mutableStateOf(false) }
    var errorMessage by remember(pendingDocuments) { mutableStateOf<String?>(null) }

    val canContinue = !isSubmitting && (!needsTerms || termsChecked) && (!needsPrivacy || privacyChecked)

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("legal_reacceptance_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Lock, null, tint = ZuppyCoral, modifier = Modifier.size(26.dp))
                    Text(
                        text = "Atualização dos Documentos",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Os documentos oficiais do Zuppy foram atualizados e exigem sua leitura e nova aceitação para continuar usando o aplicativo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                pendingDocuments.forEach { doc ->
                    val isTerms = doc.effectiveId == LegalDocId.TERMS_OF_USE.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = if (isTerms) termsChecked else privacyChecked,
                                    enabled = !isSubmitting,
                                    onCheckedChange = {
                                        errorMessage = null
                                        if (isTerms) termsChecked = it else privacyChecked = it
                                    },
                                    modifier = Modifier.testTag(if (isTerms) "reaccept_terms_checkbox" else "reaccept_privacy_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isTerms) {
                                            "Li e aceito os Termos de Uso (v${doc.version})"
                                        } else {
                                            "Li e estou ciente da Política de Privacidade (v${doc.version})"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Ler documento completo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZuppyMint,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier
                                            .clickable(enabled = !isSubmitting) { onOpenDocument(doc) }
                                            .padding(vertical = 2.dp)
                                            .testTag(if (isTerms) "reaccept_terms_link" else "reaccept_privacy_link")
                                    )
                                }
                            }
                            if (doc.changelog.isNotBlank()) {
                                Text(
                                    text = "Resumo: ${doc.changelog}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Separate optional consent (never pre-selected, independent of Privacy Policy acknowledgment)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = optionalCommsChecked,
                        enabled = !isSubmitting,
                        onCheckedChange = { optionalCommsChecked = it },
                        modifier = Modifier.testTag("reaccept_optional_checkbox")
                    )
                    Text(
                        text = "(Opcional) Aceito receber novidades e comunicações sobre o Zuppy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                errorMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        isSubmitting = true
                        errorMessage = null
                        onAccept(termsChecked, privacyChecked, optionalCommsChecked) { result ->
                            isSubmitting = false
                            result.onFailure { err ->
                                errorMessage = err.message ?: "Não foi possível registrar seu aceite. Tente novamente."
                            }
                        }
                    },
                    enabled = canContinue,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reaccept_confirm_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Salvando...")
                    } else {
                        Text("Confirmar e continuar")
                    }
                }

                TextButton(
                    onClick = onSignOut,
                    enabled = !isSubmitting,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sair da conta")
                }
            }
        }
    }
}
