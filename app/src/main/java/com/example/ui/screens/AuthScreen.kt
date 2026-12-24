package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.auth.RecentAccountsStore
import com.example.auth.SavedAccountEntry
import com.example.auth.onGoogleSignInClicked
import com.example.data.DefaultLegalDocuments
import com.example.data.LegalDocId
import com.example.data.LegalDocument
import com.example.data.LegalPolicyRules
import com.example.data.LocalConsentDraftStore
import com.example.data.PendingConsentDraft
import com.example.ui.components.SavedAccountRowCard
import com.example.ui.theme.ZuppyBlueGray
import com.example.ui.theme.ZuppyCardBorder
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyDarkBg
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
import com.example.ui.theme.ZuppyStoryBrush
import com.example.ui.theme.ZuppyViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    var recentAccounts by remember(context) { mutableStateOf<List<SavedAccountEntry>>(emptyList()) }

    LaunchedEffect(context) {
        recentAccounts = withContext(Dispatchers.IO) { RecentAccountsStore.load(context) }
    }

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
                !termsAccepted -> "Aceite os Termos de Uso da Zuppy para continuar."
                else -> "Confirme a ciência da Política de Privacidade da Zuppy para continuar."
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
        // Subtle ambient brand glow backdrop
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ZuppyViolet.copy(alpha = 0.28f),
                            ZuppyNeonBlue.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        radius = 780f
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ZuppyDarkBg.copy(alpha = 0.15f),
                            ZuppyDarkBg.copy(alpha = 0.85f),
                            ZuppyDarkBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Brand Header — Official Zuppy logo (separate from mascot)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(ZuppyStoryBrush)
                        .padding(2.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = R.drawable.zuppy_app_icon_1797739265111,
                        contentDescription = "Logo oficial da Zuppy",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(23.5.dp))
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Zuppy",
                    style = MaterialTheme.typography.displayMedium.copy(
                        brush = ZuppyStoryBrush,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                )

                Text(
                    text = "Conecte-se. Compartilhe. Viva o momento.",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = ZuppyNeonBlue
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "A Zuppy é uma rede social criada para conectar pessoas, compartilhar momentos, publicar fotos e vídeos, descobrir novos conteúdos, participar de enquetes e conversar com amigos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFC8D3F0),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Real User Benefits Card (no internal Admin tools listed!)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF121836).copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ZuppyCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AuthFeatureRow(Icons.Rounded.AutoAwesome, ZuppyPink, "Feed com carrosséis e Stories")
                    AuthFeatureRow(Icons.Rounded.PlayCircle, ZuppyViolet, "Zuppy Vídeos e Explorar conteúdos")
                    AuthFeatureRow(Icons.Rounded.Poll, ZuppyNeonBlue, "Enquetes para votar e opinar")
                    AuthFeatureRow(Icons.Rounded.Forum, ZuppyPink, "Mensagens privadas, curtidas e comentários")
                    AuthFeatureRow(Icons.Rounded.Shield, ZuppyNeonBlue, "Privacidade, segurança e denúncias")
                }
            }

            // Mandatory Terms of Use & Privacy Policy consent card (starts unchecked)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF121836).copy(alpha = 0.96f),
                border = BorderStroke(1.dp, ZuppyCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Required Terms of Use
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = termsAccepted,
                            onCheckedChange = {
                                termsAccepted = it
                                if (it && errorMessage?.contains("Termos") == true) errorMessage = null
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ZuppyPink,
                                uncheckedColor = ZuppyBlueGray,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier.testTag("terms_checkbox")
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 10.dp, end = 4.dp)
                        ) {
                            Text(
                                text = "Li e aceito os Termos de Uso da Zuppy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Abrir Termos de Uso",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline
                                ),
                                color = ZuppyPink,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { viewingDocument = termsDoc }
                                    .padding(vertical = 4.dp)
                                    .testTag("terms_link")
                            )
                        }
                    }

                    // Required Privacy Policy Acknowledgment
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = privacyAcknowledged,
                            onCheckedChange = {
                                privacyAcknowledged = it
                                if (it && errorMessage?.contains("Política") == true) errorMessage = null
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ZuppyNeonBlue,
                                uncheckedColor = ZuppyBlueGray,
                                checkmarkColor = Color(0xFF0A0E24)
                            ),
                            modifier = Modifier.testTag("privacy_checkbox")
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 10.dp, end = 4.dp)
                        ) {
                            Text(
                                text = "Li e estou ciente da Política de Privacidade da Zuppy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Abrir Política de Privacidade",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline
                                ),
                                color = ZuppyNeonBlue,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { viewingDocument = privacyDoc }
                                    .padding(vertical = 4.dp)
                                    .testTag("privacy_link")
                            )
                        }
                    }

                    HorizontalDivider(
                        color = ZuppyCardBorder,
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
                    )

                    // Separate OPTIONAL consent — never pre-selected
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = optionalCommsConsent,
                            onCheckedChange = { optionalCommsConsent = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ZuppyViolet,
                                uncheckedColor = ZuppyBlueGray,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier.testTag("optional_consent_checkbox")
                        )
                        Text(
                            text = "(Opcional) Aceito receber novidades e comunicações sobre a Zuppy.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZuppyBlueGray,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 4.dp)
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = ZuppyCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZuppyCoral.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = Color(0xFFFFB4B4),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Official Google Sign-In button (white w/ dark text & official G symbol when active)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { triggerGoogleSignIn() },
                    enabled = !isLoading && canContinue,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF1F1F1F),
                        disabledContainerColor = Color(0xFF1E2548),
                        disabledContentColor = ZuppyBlueGray
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (canContinue) 4.dp else 0.dp
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = if (canContinue) Color(0xFF1F1F1F) else ZuppyNeonBlue,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        GoogleBrandLogo(
                            enabled = canContinue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.sign_in_google),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                if (!canContinue) {
                    Text(
                        text = "Aceite os Termos de Uso e a Política de Privacidade para ativar a entrada.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZuppyBlueGray,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (recentAccounts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF121836).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ZuppyCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Contas usadas neste dispositivo",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = if (canContinue) {
                                "Toque para entrar novamente com sua conta Google."
                            } else {
                                "Aceite os Termos e a Política acima para reentrar."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ZuppyBlueGray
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

            Spacer(modifier = Modifier.height(4.dp))

            // Clean, non-technical footer
            Text(
                text = "Entrada segura · Versão ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = ZuppyBlueGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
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
                .size(34.dp)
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
            color = Color(0xFFE9EEFF)
        )
    }
}

@Composable
private fun GoogleBrandLogo(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val alpha = if (enabled) 1f else 0.45f
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.22f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        // Blue (right segment)
        drawArc(
            color = Color(0xFF4285F4).copy(alpha = alpha),
            startAngle = -10f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Green (bottom)
        drawArc(
            color = Color(0xFF34A853).copy(alpha = alpha),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Yellow (left)
        drawArc(
            color = Color(0xFFFBBC05).copy(alpha = alpha),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Red (top)
        drawArc(
            color = Color(0xFFEA4335).copy(alpha = alpha),
            startAngle = 215f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Horizontal bar of the G
        val centerY = size.height / 2f
        drawLine(
            color = Color(0xFF4285F4).copy(alpha = alpha),
            start = Offset(size.width * 0.50f, centerY),
            end = Offset(size.width - inset * 0.25f, centerY),
            strokeWidth = strokeWidth * 0.92f,
            cap = StrokeCap.Butt
        )
    }
}
