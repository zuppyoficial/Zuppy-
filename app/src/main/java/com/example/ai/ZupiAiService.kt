package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ZupiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class ZupiAiService {

    private val creativeSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Título curto em português"),
            "content" to Schema.string(description = "Texto principal pronto para editar antes de publicar"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "Lista de hashtags sem espaços, começando com #"
            ),
            "pollQuestion" to Schema.string(description = "Pergunta de enquete quando aplicável", nullable = true),
            "pollOptions" to Schema.array(
                items = Schema.string(),
                description = "Opções curtas de enquete quando aplicável",
                nullable = true
            )
        ),
        optionalProperties = listOf("pollQuestion", "pollOptions")
    )

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "flagged" to Schema.boolean(description = "True se houver risco que exija revisão humana"),
            "category" to Schema.enumeration(
                values = listOf("NONE", "SPAM", "SCAM", "HARASSMENT", "FAKE_ACCOUNT", "PROHIBITED"),
                description = "Categoria principal detectada"
            ),
            "severity" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH", "CRITICAL"),
                description = "Gravidade estimada"
            ),
            "confidencePercent" to Schema.integer(description = "Confiança de 0 a 100"),
            "explanation" to Schema.string(description = "Explicação objetiva em português para o revisor humano"),
            "recommendedAction" to Schema.enumeration(
                values = listOf("APPROVE", "WARN", "HUMAN_REVIEW"),
                description = "Nunca recomendar banimento automático; casos sérios sempre HUMAN_REVIEW"
            )
        )
    )

    private val supportSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Resposta clara, acolhedora e curta em português do Brasil"),
            "needsHuman" to Schema.boolean(description = "True quando o caso envolver conta banida, dinheiro real, denúncia séria ou dúvida fora do escopo simples")
        )
    )

    private fun baseTextModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private fun jsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        systemPrompt: String,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private val zupiSystemPrompt =
        "Você é a Zupi, a assistente oficial (uma raposinha criativa, educada e prestativa) do app social brasileiro Zuppy. " +
            "Responda sempre em português do Brasil, de forma leve, respeitosa e direta. " +
            "Nunca prometa ganhos financeiros fixos (a monetização da Zuppy usa fundo mensal variável). " +
            "Sempre lembre que o conteúdo sugerido pode ser editado antes de publicar."

    private val primaryCreativeModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, creativeSchema, zupiSystemPrompt, maxTokens = 4096)
    }
    private val fallbackCreativeModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, creativeSchema, zupiSystemPrompt, maxTokens = 4096)
    }

    private val moderationSystemPrompt =
        "Você é o módulo de triagem de segurança da rede social Zuppy. Analise o texto para sinalizar spam, golpes, assédio, contas falsas ou conteúdo proibido. " +
            "IMPORTANTE: você NÃO bane usuários automaticamente. Para qualquer caso médio, alto ou crítico, sempre marque flagged=true e recommendedAction=HUMAN_REVIEW para revisão humana. " +
            "Responda apenas no JSON exigido, com explicação objetiva em português do Brasil."

    private val primaryModerationModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, moderationSchema, moderationSystemPrompt, maxTokens = 4096)
    }
    private val fallbackModerationModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, moderationSchema, moderationSystemPrompt, maxTokens = 4096)
    }

    private val supportSystemPrompt =
        "Você é a Zupi no Suporte Inteligente do app Zuppy. Ajude com dúvidas simples sobre: " +
            "1) Login e conta (Google Sign-In, troca de conta, privacidade). " +
            "2) Zuppy Premium & Loja (assinatura mensal, temas, moedas, presentes virtuais, Clube do Criador, recibos e controle parental com PIN). " +
            "3) Monetização de criadores (fundo mensal alimentado por parte da receita da Zuppy, sem valor fixo de R$ 0,05 por visualização). " +
            "4) Segurança e denúncias (moderação revisada por humanos, nunca banimento automático por IA em casos sérios). " +
            "5) Privacidade de IA (mensagens privadas nunca são usadas para treinamento sem consentimento explícito). " +
            "Se a dúvida envolver reembolso específico, disputa de pagamento, conta suspensa/banida, assédio grave ou algo complexo, marque needsHuman=true e oriente encaminhar para um humano."

    private val primarySupportModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, supportSchema, supportSystemPrompt, maxTokens = 4096)
    }
    private val fallbackSupportModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, supportSchema, supportSystemPrompt, maxTokens = 4096)
    }

    private val primaryGeneralModel by lazy {
        baseTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, zupiSystemPrompt)
    }
    private val fallbackGeneralModel by lazy {
        baseTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, zupiSystemPrompt)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    private suspend fun streamText(model: GenerativeModel, prompt: Content, onChunk: ((String) -> Unit)? = null): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onChunk?.invoke(buffer.toString())
            }
        }
        return buffer.toString().trim()
    }

    suspend fun generateCreativeContent(
        kind: ZupiCreativeKind,
        topic: String,
        tone: String = "Descontraído"
    ): ZupiCreativeDraft {
        val instruction = when (kind) {
            ZupiCreativeKind.CAPTION -> "Crie uma legenda envolvente em português para um post no Zuppy sobre: \"$topic\". Tom: $tone. Inclua de 3 a 6 hashtags."
            ZupiCreativeKind.HASHTAGS -> "Sugira uma legenda curtinha e de 8 a 12 hashtags relevantes em português para: \"$topic\". Tom: $tone."
            ZupiCreativeKind.POST_IDEA -> "Sugira uma ideia completa de publicação (conceito + legenda sugerida) em português sobre: \"$topic\". Tom: $tone."
            ZupiCreativeKind.STORY -> "Crie um roteiro curto de Story (até 3 quadros rápidos) em português sobre: \"$topic\". Tom: $tone."
            ZupiCreativeKind.POLL -> "Crie uma enquete divertida e interativa para o Zuppy sobre: \"$topic\". Tom: $tone. Preencha pollQuestion e 2 a 4 pollOptions curtas."
            ZupiCreativeKind.VIDEO_SCRIPT -> "Crie um roteiro curto de Zuppy Vídeo (gancho nos 3s iniciais, desenvolvimento e chamada final) em português sobre: \"$topic\". Tom: $tone."
        }
        val (jsonText, modelUsed) = runWithFallback(primaryCreativeModel, fallbackCreativeModel) { model, used ->
            val raw = streamText(model, content { text(instruction) })
            raw to used
        }
        if (jsonText.isBlank()) throw IllegalStateException("A Zupi retornou uma resposta vazia. Tente novamente.")
        val obj = JSONObject(jsonText)
        val tagsArr = obj.optJSONArray("hashtags")
        val tags = buildList {
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    val t = tagsArr.optString(i).trim()
                    if (t.isNotBlank()) add(if (t.startsWith("#")) t else "#$t")
                }
            }
        }.take(12)
        val optsArr = obj.optJSONArray("pollOptions")
        val opts = buildList {
            if (optsArr != null) {
                for (i in 0 until optsArr.length()) {
                    val o = optsArr.optString(i).trim()
                    if (o.isNotBlank()) add(o.take(60))
                }
            }
        }.take(4)
        return ZupiCreativeDraft(
            kind = kind,
            title = obj.optString("title").ifBlank { kind.label },
            content = obj.optString("content").ifBlank { jsonText },
            hashtags = tags,
            pollQuestion = obj.optString("pollQuestion").take(160),
            pollOptions = opts,
            modelUsed = modelUsed
        )
    }

    suspend fun moderateContent(
        contentType: String,
        textToAnalyze: String
    ): AiModerationResult {
        val promptText = "Tipo de conteúdo: $contentType.\nTexto para triagem de segurança (não banir automaticamente):\n\"\"\"\n${textToAnalyze.take(2500)}\n\"\"\""
        val (jsonText, modelUsed) = runWithFallback(primaryModerationModel, fallbackModerationModel) { model, used ->
            streamText(model, content { text(promptText) }) to used
        }
        if (jsonText.isBlank()) throw IllegalStateException("Resposta vazia na moderação IA.")
        val obj = JSONObject(jsonText)
        val severity = obj.optString("severity", "LOW").uppercase()
        val flagged = obj.optBoolean("flagged", false) || severity in setOf("HIGH", "CRITICAL")
        val rawAction = obj.optString("recommendedAction", "HUMAN_REVIEW").uppercase()
        // Safeguard: serious cases always go to human review, never auto-ban.
        val safeAction = if (flagged && severity in setOf("MEDIUM", "HIGH", "CRITICAL")) "HUMAN_REVIEW" else rawAction
        return AiModerationResult(
            flagged = flagged,
            category = obj.optString("category", "NONE").uppercase(),
            severity = severity,
            confidencePercent = obj.optInt("confidencePercent", 50).coerceIn(0, 100),
            explanation = obj.optString("explanation").ifBlank { "Análise concluída sem detalhes adicionais." },
            recommendedAction = safeAction,
            requiresHumanReview = flagged,
            modelUsed = modelUsed
        )
    }

    suspend fun answerSupportQuestion(
        question: String,
        history: List<Pair<String, String>> = emptyList()
    ): AiSupportReply {
        val contextLines = history.takeLast(6).joinToString("\n") { (role, msg) ->
            val label = if (role == "user") "Usuário" else "Zupi"
            "$label: ${msg.take(400)}"
        }
        val fullPrompt = buildString {
            if (contextLines.isNotBlank()) {
                append("Histórico recente:\n").append(contextLines).append("\n\n")
            }
            append("Pergunta atual do usuário: ").append(question.take(1000))
        }
        val (jsonText, modelUsed) = runWithFallback(primarySupportModel, fallbackSupportModel) { model, used ->
            streamText(model, content { text(fullPrompt) }) to used
        }
        if (jsonText.isBlank()) throw IllegalStateException("Resposta vazia do suporte inteligente.")
        val obj = JSONObject(jsonText)
        return AiSupportReply(
            reply = obj.optString("reply").ifBlank { "Não consegui formular uma resposta agora. Você pode encaminhar para a equipe humana." },
            needsHuman = obj.optBoolean("needsHuman", false),
            modelUsed = modelUsed
        )
    }

    suspend fun translateText(
        originalText: String,
        targetLanguage: String,
        onPartial: ((String) -> Unit)? = null
    ): AiTextResult {
        val promptText = "Traduza o texto abaixo fielmente para $targetLanguage, mantendo emojis, hashtags e @menções intactos. Retorne apenas o texto traduzido:\n\n${originalText.take(2000)}"
        val (translated, modelUsed) = runWithFallback(primaryGeneralModel, fallbackGeneralModel) { model, used ->
            streamText(model, content { text(promptText) }, onPartial) to used
        }
        if (translated.isBlank()) throw IllegalStateException("Não foi possível traduzir o texto agora.")
        return AiTextResult(text = translated, modelUsed = modelUsed)
    }

    suspend fun describeImageForAccessibility(
        bitmap: Bitmap,
        extraContext: String = ""
    ): AiTextResult {
        val prompt = content {
            image(bitmap)
            text(
                "Crie uma descrição clara e objetiva desta imagem para acessibilidade (texto alternativo / alt-text) em português do Brasil, em até 2 frases. " +
                    "Descreva apenas o que está visível. " +
                    if (extraContext.isNotBlank()) "Contexto do autor: ${extraContext.take(200)}" else ""
            )
        }
        val (desc, modelUsed) = runWithFallback(primaryGeneralModel, fallbackGeneralModel) { model, used ->
            streamText(model, prompt) to used
        }
        if (desc.isBlank()) throw IllegalStateException("Não foi possível gerar a descrição da foto.")
        return AiTextResult(text = desc, modelUsed = modelUsed)
    }

    suspend fun generateVideoCaptions(
        titleOrContext: String,
        musicOrAudioInfo: String = "",
        coverBitmap: Bitmap? = null,
        durationSeconds: Int = 30
    ): AiTextResult {
        val prompt = content {
            if (coverBitmap != null) image(coverBitmap)
            text(
                "Crie uma legenda automática (formato SRT simplificado com marcações de tempo [00:00]) em português do Brasil " +
                    "para um Zuppy Vídeo curto (~${durationSeconds.coerceIn(10, 90)}s). " +
                    "Contexto/legenda informada pelo criador: \"${titleOrContext.take(500)}\". " +
                    (if (musicOrAudioInfo.isNotBlank()) "Áudio/música: \"$musicOrAudioInfo\". " else "") +
                    "Use frases curtas e fáceis de ler sobre o vídeo. Não invente falas pessoais específicas; sinalize claramente como sugestão editável."
            )
        }
        val (captions, modelUsed) = runWithFallback(primaryGeneralModel, fallbackGeneralModel) { model, used ->
            streamText(model, prompt) to used
        }
        if (captions.isBlank()) throw IllegalStateException("Não foi possível gerar legendas para este vídeo.")
        return AiTextResult(text = captions, modelUsed = modelUsed)
    }
}
