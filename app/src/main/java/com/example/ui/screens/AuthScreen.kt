package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.RecentAccountsStore
import com.example.auth.onGoogleSignInClicked
import com.example.data.DefaultLegalDocuments
import com.example.data.LegalDocId
import com.example.data.LegalDocument
import com.example.data.LegalPolicyRules
import com.example.data.LocalConsentDraftStore
import com.example.data.PendingConsentDraft
import com.example.ui.components.SavedAccountRowCard
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyDarkBg
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyStoryBrush
import com.example.ui.theme.ZuppyViolet

@Composable
fun AuthScreen(
    legalDocuments: Map<String, LegalDocument> = DefaultLegalDocuments.defaultMap(),
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { lazy { CredentialManager.create(context) } }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var recentAccounts by remember(context) { mutableStateOf(RecentAccountsStore.load(context)) }

    // All consent checkboxes MUST start unchecked.
    var termsAccepted by remember { mutableStateOf(false) }
    var privacyAcknowledged by remember { mutableStateOf(false) }
    // Separate optional consent — NEVER conflated with Privacy Policy acknowledgment.
    var optionalCommsConsent by remember { mutableStateOf(false) }
    var viewingDocument by remember { mutableStateOf<LegalDocument?>(null) }

    val termsDoc = legalDocuments[LegalDocId.TERMS_OF_USE.id] ?: DefaultLegalDocuments.termsOfUse
    val privacyDoc = legalDocuments[LegalDocId.PRIVACY_POLICY.id] ?: DefaultLegalDocuments.privacyPolicy
    val canContinue = LegalPolicyRules.canProceedWithSignup(termsAccepted, privacyAcknowledged)

    fun triggerGoogleSignIn() {
        if (!canContinue) {
            errorMessage = when {
                !termsAccepted -> "Aceite os Termos de Uso do Zuppy para continuar."
                else -> "Confirme a ciência da Política de Privacidade do Zuppy para continuar."
            }
            return
        }
        errorMessage = null
        isLoading = true
        LocalConsentDraftStore.save(
            context = context,
            draft = PendingConsentDraft(
                termsAccepted = true,
                termsVersion = termsDoc.version,
                termsVersionNumber = termsDoc.versionNumber,
                privacyAcknowledged = true,
                privacyVersion = privacyDoc.version,
                privacyVersionNumber = privacyDoc.versionNumber,
                optionalCommsConsent = optionalCommsConsent,
                consentedAtEpochMs = System.currentTimeMillis()
            )
        )
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager.value,
            scope = scope,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                LocalConsentDraftStore.clear(context)
                errorMessage = msg
            },
            onAuthCancelled = {
                isLoading = false
                LocalConsentDraftStore.clear(context)
            }
        )
    }

    viewingDocument?.let { doc ->
        LegalDocumentScreen(
            document = doc,
            onBack = { viewingDocument = null }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZuppyDarkBg)
    ) {
        AsyncImage(
            model = R.drawable.img_cover_banner_1797739278034,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ZuppyDarkBg.copy(alpha = 0.25f),
                            ZuppyDarkBg.copy(alpha = 0.88f),
                            ZuppyDarkBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .clip(CircleShape)
                        .background(ZuppyStoryBrush)
                        .padding(4.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_zuppy_mascot_1797739265829,
                        contentDescription = stringResource(R.string.cd_zuppy_mascot),
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Text(
                    text = "Zuppy",
                    style = MaterialTheme.typography.displayLarge.copy(
                        brush = ZuppyStoryBrush,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                Text(
                    text = "O Zuppy é uma rede social criada para conectar pessoas, compartilhar momentos, publicar fotos e vídeos, descobrir novos conteúdos e conversar com amigos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AuthFeatureRow(Icons.Rounded.AutoAwesome, ZuppyCoral, "Feed com carrosséis e Stories")
                        AuthFeatureRow(Icons.Rounded.PlayCircle, ZuppyViolet, "Zuppy Reels e Explorar conteúdos")
                        AuthFeatureRow(Icons.Rounded.Forum, ZuppyMint, "Mensagens privadas, curtidas e comentários")
                        AuthFeatureRow(Icons.Rounded.Shield, Color(0xFFFFB800), "Privacidade LGPD, denúncias e Painel Admin")
                    }
                }
            }

            // Mandatory Terms of Use & Privacy Policy consent card (starts unchecked)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Required Terms of Use
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = termsAccepted,
                            onCheckedChange = {
                                termsAccepted = it
                                if (it && errorMessage?.contains("Termos") == true) errorMessage = null
                            },
                            modifier = Modifier.testTag("terms_checkbox")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Li e aceito os Termos de Uso do Zuppy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Abrir Termos de Uso (v${termsDoc.version})",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZuppyCoral,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable { viewingDocument = termsDoc }
                                    .padding(vertical = 2.dp)
                                    .testTag("terms_link")
                            )
                        }
                    }

                    // Required Privacy Policy Acknowledgment (distinct from optional consents)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = privacyAcknowledged,
                            onCheckedChange = {
                                privacyAcknowledged = it
                                if (it && errorMessage?.contains("Política") == true) errorMessage = null
                            },
                            modifier = Modifier.testTag("privacy_checkbox")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Li e estou ciente da Política de Privacidade do Zuppy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Abrir Política de Privacidade (v${privacyDoc.version})",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZuppyMint,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable { viewingDocument = privacyDoc }
                                    .padding(vertical = 2.dp)
                                    .testTag("privacy_link")
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    // Separate OPTIONAL consent — never pre-selected
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = optionalCommsConsent,
                            onCheckedChange = { optionalCommsConsent = it },
                            modifier = Modifier.testTag("optional_consent_checkbox")
                        )
                        Text(
                            text = "(Opcional) Aceito receber novidades e comunicações sobre o Zuppy.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = { triggerGoogleSignIn() },
                enabled = !isLoading && canContinue,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(
                        brush = if (canContinue) ZuppyBrandBrush else Brush.horizontalGradient(
                            listOf(Color(0xFF423A5C), Color(0xFF423A5C))
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.sign_in_google),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (canContinue) Color.White else Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            if (recentAccounts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Contas já logadas neste dispositivo",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (canContinue) {
                                "Toque para entrar novamente com segurança pelo Google."
                            } else {
                                "Aceite os Termos e a Política acima para reentrar em uma conta salva."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        recentAccounts.forEach { account ->
                            SavedAccountRowCard(
                                account = account,
                                isActive = false,
                                enabled = !isLoading,
                                onClick = { triggerGoogleSignIn() },
                                onRemove = {
                                    recentAccounts = RecentAccountsStore.remove(context, account.uid, account.email)
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = "Autenticação segura via Google & Firebase Firestore · Versão ${termsDoc.version}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AuthFeatureRow(icon: ImageVector, tint: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
