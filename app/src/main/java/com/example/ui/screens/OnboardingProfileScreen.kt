package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.normalizeUsernameHandle
import com.example.data.validateDisplayName
import com.example.data.validateUsernameHandle
import com.example.ui.components.ZuppyAvatar
import com.example.ui.theme.ZuppyBlueGray
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCardBorder
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyDarkBg
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
import com.example.ui.theme.ZuppyStoryBrush
import com.example.ui.theme.ZuppyViolet
import kotlinx.coroutines.delay

private sealed interface HandleCheckState {
    data object Idle : HandleCheckState
    data object Checking : HandleCheckState
    data object Available : HandleCheckState
    data object Taken : HandleCheckState
    data object Error : HandleCheckState
}

@Composable
fun OnboardingProfileScreen(
    initialDisplayName: String,
    initialHandleSuggestion: String,
    onCheckHandleAvailable: suspend (String) -> Boolean?,
    onComplete: (displayName: String, handle: String, onDone: () -> Unit, onError: (String) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember {
        mutableStateOf(initialDisplayName.trim().take(60))
    }
    var handle by remember {
        mutableStateOf(normalizeUsernameHandle(initialHandleSuggestion))
    }
    var handleCheckState by remember { mutableStateOf<HandleCheckState>(HandleCheckState.Idle) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }

    val nameError = remember(displayName) { validateDisplayName(displayName) }
    val handleFormatError = remember(handle) { validateUsernameHandle(handle) }

    LaunchedEffect(handle, handleFormatError) {
        submitError = null
        if (handle.isBlank() || handleFormatError != null) {
            handleCheckState = HandleCheckState.Idle
            return@LaunchedEffect
        }
        handleCheckState = HandleCheckState.Checking
        delay(350L)
        val result = onCheckHandleAvailable(handle)
        handleCheckState = when (result) {
            true -> HandleCheckState.Available
            false -> HandleCheckState.Taken
            null -> HandleCheckState.Error
        }
    }

    val canSubmit = !isSubmitting &&
        nameError == null &&
        handleFormatError == null &&
        handleCheckState != HandleCheckState.Taken &&
        handleCheckState != HandleCheckState.Checking

    val previewName = displayName.trim().ifBlank { "Seu nome" }
    val previewHandle = handle.ifBlank { "seunome" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZuppyDarkBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ZuppyViolet.copy(alpha = 0.28f),
                            ZuppyNeonBlue.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        radius = 760f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with official Zuppy logo
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ZuppyStoryBrush)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = R.drawable.zuppy_app_icon_1797739265111,
                    contentDescription = "Logo oficial da Zuppy",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Complete seu perfil",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        brush = ZuppyStoryBrush
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Escolha seu nome e seu @usuário para aparecer na Zuppy. Você poderá alterar isso depois.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFC8D3F0),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }

            // Live Profile Preview
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF121836),
                border = BorderStroke(1.dp, ZuppyCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ZuppyAvatar(
                        avatarKey = "mascot",
                        displayName = previewName,
                        size = 50.dp,
                        showStoryRing = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = previewName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@$previewHandle",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyNeonBlue,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ZuppyViolet.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, ZuppyViolet.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Prévia",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Form Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF121836),
                border = BorderStroke(1.dp, ZuppyCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Display Name
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = {
                            if (it.length <= 60) {
                                displayName = it
                                submitError = null
                            }
                        },
                        label = { Text("Nome") },
                        placeholder = { Text("Ex.: Maria Silva", color = ZuppyBlueGray.copy(alpha = 0.7f)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = ZuppyNeonBlue
                            )
                        },
                        singleLine = true,
                        isError = displayName.isNotEmpty() && nameError != null,
                        supportingText = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (displayName.isNotEmpty() && nameError != null) nameError else "Como seu nome aparece no perfil",
                                    color = if (displayName.isNotEmpty() && nameError != null) ZuppyPink else ZuppyBlueGray
                                )
                                Text(
                                    text = "${displayName.length}/60",
                                    color = ZuppyBlueGray
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZuppyNeonBlue,
                            unfocusedBorderColor = ZuppyCardBorder,
                            focusedContainerColor = Color(0xFF141B3A),
                            unfocusedContainerColor = Color(0xFF141B3A),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = ZuppyNeonBlue,
                            unfocusedLabelColor = ZuppyBlueGray
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_display_name_input")
                    )

                    // Username (@handle)
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { input ->
                            handle = normalizeUsernameHandle(input)
                            submitError = null
                        },
                        label = { Text("Nome de usuário") },
                        placeholder = { Text("ex.: maria.silva", color = ZuppyBlueGray.copy(alpha = 0.7f)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AlternateEmail,
                                contentDescription = null,
                                tint = ZuppyPink
                            )
                        },
                        trailingIcon = {
                            when (handleCheckState) {
                                HandleCheckState.Checking -> CircularProgressIndicator(
                                    color = ZuppyNeonBlue,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                HandleCheckState.Available -> Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Nome de usuário disponível",
                                    tint = ZuppyNeonBlue
                                )
                                HandleCheckState.Taken -> Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "Nome de usuário indisponível",
                                    tint = ZuppyPink
                                )
                                else -> Unit
                            }
                        },
                        singleLine = true,
                        isError = (handle.isNotEmpty() && handleFormatError != null) || handleCheckState == HandleCheckState.Taken,
                        supportingText = {
                            val helperText = when {
                                handle.isNotEmpty() && handleFormatError != null -> handleFormatError
                                handleCheckState == HandleCheckState.Checking -> "Verificando disponibilidade..."
                                handleCheckState == HandleCheckState.Available -> "@$handle está disponível!"
                                handleCheckState == HandleCheckState.Taken -> "Este nome de usuário já está em uso. Escolha outro."
                                handleCheckState == HandleCheckState.Error -> "Não foi possível verificar agora. Você pode tentar salvar."
                                else -> "3 a 24 caracteres: letras minúsculas, números, ponto (.) ou underline (_)."
                            }
                            val helperColor = when {
                                (handle.isNotEmpty() && handleFormatError != null) || handleCheckState == HandleCheckState.Taken -> ZuppyPink
                                handleCheckState == HandleCheckState.Available -> ZuppyNeonBlue
                                else -> ZuppyBlueGray
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = helperText,
                                    color = helperColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${handle.length}/24",
                                    color = ZuppyBlueGray,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZuppyPink,
                            unfocusedBorderColor = ZuppyCardBorder,
                            focusedContainerColor = Color(0xFF141B3A),
                            unfocusedContainerColor = Color(0xFF141B3A),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = ZuppyPink,
                            unfocusedLabelColor = ZuppyBlueGray
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_handle_input")
                    )
                }
            }

            if (submitError != null) {
                Surface(
                    color = ZuppyCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZuppyCoral.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = submitError.orEmpty(),
                        color = Color(0xFFFFB4B4),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Primary Submit Button
            Button(
                onClick = {
                    val cleanName = displayName.trim()
                    val cleanHandle = normalizeUsernameHandle(handle)
                    submitError = null
                    isSubmitting = true
                    onComplete(
                        cleanName,
                        cleanHandle,
                        { isSubmitting = false },
                        { err ->
                            isSubmitting = false
                            submitError = err
                        }
                    )
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color(0xFF1E2548),
                    contentColor = Color.White,
                    disabledContentColor = ZuppyBlueGray
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (canSubmit) Modifier.background(ZuppyBrandBrush)
                        else Modifier
                    )
                    .testTag("onboarding_submit_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Salvando...", fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = "Entrar na Zuppy",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(
                onClick = onSignOut,
                enabled = !isSubmitting,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("onboarding_sign_out_button")
            ) {
                Text(
                    text = "Usar outra conta Google",
                    style = MaterialTheme.typography.labelLarge,
                    color = ZuppyBlueGray
                )
            }
        }
    }
}
