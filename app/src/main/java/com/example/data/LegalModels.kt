package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.BuildConfig
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LegalDocId(val id: String, val defaultTitle: String) {
    TERMS_OF_USE("terms_of_use", "Termos de Uso"),
    PRIVACY_POLICY("privacy_policy", "Política de Privacidade"),
    COMMUNITY_GUIDELINES("community_guidelines", "Diretrizes da Comunidade"),
    COOKIES_POLICY("cookies_policy", "Política de Cookies"),
    ABOUT_ZUPPY("about_zuppy", "Sobre o Zuppy");

    companion object {
        fun fromId(id: String): LegalDocId? = entries.firstOrNull { it.id == id }
    }
}

enum class AcceptanceKind(val key: String, val label: String) {
    REQUIRED_TERMS("REQUIRED_TERMS", "Aceite dos Termos de Uso"),
    PRIVACY_ACKNOWLEDGMENT("PRIVACY_ACKNOWLEDGMENT", "Ciência da Política de Privacidade"),
    OPTIONAL_COMMUNICATIONS("OPTIONAL_COMMUNICATIONS", "Consentimento opcional de comunicações")
}

enum class DataRequestType(val key: String, val title: String, val description: String) {
    ACCESS_DATA(
        "ACCESS_DATA",
        "Solicitar meus dados",
        "Receba um resumo dos dados pessoais vinculados à sua conta no Zuppy (LGPD art. 18, II)."
    ),
    CORRECT_DATA(
        "CORRECT_DATA",
        "Corrigir meus dados",
        "Solicite correção de informações incompletas, inexatas ou desatualizadas (LGPD art. 18, III)."
    ),
    DELETE_ACCOUNT(
        "DELETE_ACCOUNT",
        "Solicitar exclusão da conta",
        "Solicite a eliminação dos seus dados pessoais e encerramento da sua conta (LGPD art. 18, VI)."
    ),
    PRIVACY_CONTACT(
        "PRIVACY_CONTACT",
        "Contato sobre privacidade",
        "Envie dúvidas, solicitações ou reclamações relacionadas ao tratamento de dados pessoais."
    );

    companion object {
        fun fromKey(key: String): DataRequestType =
            entries.firstOrNull { it.key == key } ?: PRIVACY_CONTACT
    }
}

@Keep
@IgnoreExtraProperties
data class LegalDocument(
    @DocumentId val id: String = "",
    val docId: String = "",
    val title: String = "",
    val version: String = "1.0",
    val versionNumber: Long = 1L,
    val summary: String = "",
    val content: String = "",
    val changelog: String = "",
    val requiresReacceptance: Boolean = true,
    val appName: String = "Zuppy",
    val launchDate: String = "",
    val contactEmail: String = "",
    val dpoEmail: String = "",
    val controllerName: String = "",
    val controllerDocument: String = "",
    val controllerAddress: String = "",
    val copyrightText: String = "",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    val updatedByEmail: String = "",
    @ServerTimestamp val publishedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveId: String get() = docId.ifBlank { id }
}

@Keep
@IgnoreExtraProperties
data class LegalDocumentVersion(
    @DocumentId val id: String = "",
    val docId: String = "",
    val title: String = "",
    val version: String = "1.0",
    val versionNumber: Long = 1L,
    val summary: String = "",
    val content: String = "",
    val changelog: String = "",
    val requiresReacceptance: Boolean = true,
    val appName: String = "Zuppy",
    val launchDate: String = "",
    val contactEmail: String = "",
    val dpoEmail: String = "",
    val controllerName: String = "",
    val controllerDocument: String = "",
    val controllerAddress: String = "",
    val copyrightText: String = "",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    val updatedByEmail: String = "",
    @ServerTimestamp val publishedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LegalAcceptance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val docId: String = "",
    val version: String = "",
    val versionNumber: Long = 1L,
    val kind: String = AcceptanceKind.REQUIRED_TERMS.key,
    val optionalConsentGranted: Boolean = false,
    @ServerTimestamp val acceptedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DataRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val requestType: String = DataRequestType.PRIVACY_CONTACT.key,
    val details: String = "",
    val status: String = "OPEN",
    val responseNote: String = "",
    val resolvedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PendingConsentDraft(
    val termsAccepted: Boolean,
    val termsVersion: String,
    val termsVersionNumber: Long,
    val privacyAcknowledged: Boolean,
    val privacyVersion: String,
    val privacyVersionNumber: Long,
    val optionalCommsConsent: Boolean,
    val consentedAtEpochMs: Long
)

object LocalConsentDraftStore {
    private const val PREFS_NAME = "zuppy_legal_consent_draft"
    private const val KEY_HAS_DRAFT = "has_draft"
    private const val KEY_TERMS_ACCEPTED = "terms_accepted"
    private const val KEY_TERMS_VERSION = "terms_version"
    private const val KEY_TERMS_VERSION_NUM = "terms_version_num"
    private const val KEY_PRIVACY_ACK = "privacy_ack"
    private const val KEY_PRIVACY_VERSION = "privacy_version"
    private const val KEY_PRIVACY_VERSION_NUM = "privacy_version_num"
    private const val KEY_OPTIONAL_COMMS = "optional_comms"
    private const val KEY_CONSENT_AT_MS = "consented_at_ms"

    fun save(context: Context, draft: PendingConsentDraft) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAS_DRAFT, true)
            .putBoolean(KEY_TERMS_ACCEPTED, draft.termsAccepted)
            .putString(KEY_TERMS_VERSION, draft.termsVersion)
            .putLong(KEY_TERMS_VERSION_NUM, draft.termsVersionNumber)
            .putBoolean(KEY_PRIVACY_ACK, draft.privacyAcknowledged)
            .putString(KEY_PRIVACY_VERSION, draft.privacyVersion)
            .putLong(KEY_PRIVACY_VERSION_NUM, draft.privacyVersionNumber)
            .putBoolean(KEY_OPTIONAL_COMMS, draft.optionalCommsConsent)
            .putLong(KEY_CONSENT_AT_MS, draft.consentedAtEpochMs)
            .apply()
    }

    fun read(context: Context): PendingConsentDraft? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_HAS_DRAFT, false)) return null
        return PendingConsentDraft(
            termsAccepted = prefs.getBoolean(KEY_TERMS_ACCEPTED, false),
            termsVersion = prefs.getString(KEY_TERMS_VERSION, "1.0").orEmpty().ifBlank { "1.0" },
            termsVersionNumber = prefs.getLong(KEY_TERMS_VERSION_NUM, 1L),
            privacyAcknowledged = prefs.getBoolean(KEY_PRIVACY_ACK, false),
            privacyVersion = prefs.getString(KEY_PRIVACY_VERSION, "1.0").orEmpty().ifBlank { "1.0" },
            privacyVersionNumber = prefs.getLong(KEY_PRIVACY_VERSION_NUM, 1L),
            optionalCommsConsent = prefs.getBoolean(KEY_OPTIONAL_COMMS, false),
            consentedAtEpochMs = prefs.getLong(KEY_CONSENT_AT_MS, System.currentTimeMillis())
        )
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}

/**
 * Pure business logic helpers for consent gating, version comparison, and LGPD compliance.
 * Separated for deterministic unit/Robolectric testing.
 */
object LegalPolicyRules {
    fun canProceedWithSignup(termsAccepted: Boolean, privacyAcknowledged: Boolean): Boolean =
        termsAccepted && privacyAcknowledged

    fun documentsRequiringReacceptance(
        documents: Map<String, LegalDocument>,
        userAcceptances: List<LegalAcceptance>
    ): List<LegalDocument> {
        val requiredIds = listOf(LegalDocId.TERMS_OF_USE.id, LegalDocId.PRIVACY_POLICY.id)
        return requiredIds.mapNotNull { docId ->
            val doc = documents[docId] ?: return@mapNotNull null
            if (!doc.requiresReacceptance) return@mapNotNull null
            val expectedKind = if (docId == LegalDocId.TERMS_OF_USE.id) {
                AcceptanceKind.REQUIRED_TERMS.key
            } else {
                AcceptanceKind.PRIVACY_ACKNOWLEDGMENT.key
            }
            val alreadyAcceptedCurrent = userAcceptances.any { acc ->
                acc.docId == docId &&
                    acc.kind == expectedKind &&
                    acc.versionNumber >= doc.versionNumber &&
                    acc.version == doc.version
            }
            if (alreadyAcceptedCurrent) null else doc
        }
    }

    fun countUniqueUsersByVersion(acceptances: List<LegalAcceptance>, docId: String): Map<String, Int> {
        val expectedKind = when (docId) {
            LegalDocId.TERMS_OF_USE.id -> AcceptanceKind.REQUIRED_TERMS.key
            LegalDocId.PRIVACY_POLICY.id -> AcceptanceKind.PRIVACY_ACKNOWLEDGMENT.key
            else -> return emptyMap()
        }
        return acceptances
            .filter { it.docId == docId && it.kind == expectedKind }
            .groupBy { it.version }
            .mapValues { (_, list) -> list.map { it.userId }.distinct().size }
    }

    fun nextVersionNumber(current: LegalDocument): Long =
        (current.versionNumber.coerceAtLeast(1L)) + 1L

    fun formatTimestampBr(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Não publicado"
        return SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale("pt", "BR")).format(Date(date.time))
    }

    fun acceptanceDocId(docId: String, uid: String, kind: String, versionNumber: Long): String {
        val cleanUid = uid.replace(Regex("[^a-zA-Z0-9_]"), "_").take(64)
        val cleanDoc = docId.replace(Regex("[^a-zA-Z0-9_]"), "_").take(24)
        val cleanKind = when (kind) {
            AcceptanceKind.REQUIRED_TERMS.key -> "terms"
            AcceptanceKind.PRIVACY_ACKNOWLEDGMENT.key -> "privacy"
            else -> "opt"
        }
        return "${cleanDoc}_${cleanKind}_${cleanUid}_v${versionNumber}"
    }

    fun versionDocId(versionNumber: Long, versionLabel: String): String {
        val cleanLabel = versionLabel.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]"), "_")
            .take(24)
            .ifBlank { "v" }
        return "v${versionNumber}_${cleanLabel}"
    }
}

/**
 * Default official Zuppy institutional and legal texts grounded strictly in the actual codebase.
 * No fictitious companies, addresses, CNPJ/CPF, or non-existent e-mails are invented.
 * Pending administrative fields are explicitly tagged with [PENDENTE: ...].
 */
object DefaultLegalDocuments {
    const val REAL_PRINCIPAL_CONTACT = "eumariaemanuelly221@gmail.com"
    const val PENDING_CONTROLLER_NAME = "[PENDENTE: Razão social ou nome completo do responsável legal]"
    const val PENDING_CONTROLLER_DOCUMENT = "[PENDENTE: CNPJ ou CPF do responsável]"
    const val PENDING_CONTROLLER_ADDRESS = "[PENDENTE: Endereço completo no Brasil]"
    const val PENDING_DPO_EMAIL = "[PENDENTE: E-mail dedicado do Encarregado (DPO)]"
    const val PENDING_LAUNCH_DATE = "[PENDENTE: Data oficial de lançamento]"

    val appFeatures: List<String> = listOf(
        "Feed de publicações",
        "Stories",
        "Zuppy Vídeos",
        "Enquetes",
        "Mensagens privadas",
        "Curtidas e comentários",
        "Seguidores",
        "Explorar conteúdos",
        "Perfis personalizados"
    )

    private val personalEmailDomains = setOf(
        "gmail.com", "googlemail.com", "hotmail.com", "outlook.com",
        "live.com", "yahoo.com", "yahoo.com.br", "icloud.com",
        "uol.com.br", "bol.com.br", "terra.com.br"
    )

    fun isConfirmedPublicValue(raw: String): Boolean {
        val clean = raw.trim()
        return clean.isNotBlank() && !clean.contains("[PENDENTE", ignoreCase = true)
    }

    /** Only returns true for officially confirmed non-personal institutional emails. */
    fun isInstitutionalEmail(raw: String): Boolean {
        if (!isConfirmedPublicValue(raw)) return false
        val email = raw.trim().lowercase(Locale.ROOT)
        val atIdx = email.indexOf('@')
        if (atIdx <= 0 || atIdx >= email.lastIndex) return false
        val domain = email.substring(atIdx + 1)
        return domain.contains('.') && domain !in personalEmailDomains
    }

    /** Only exposes CNPJ publicly — never displays natural-person CPFs. */
    fun isSafePublicCnpj(raw: String): Boolean {
        if (!isConfirmedPublicValue(raw)) return false
        val digits = raw.filter { it.isDigit() }
        return digits.length == 14
    }

    val termsOfUse: LegalDocument = LegalDocument(
        id = LegalDocId.TERMS_OF_USE.id,
        docId = LegalDocId.TERMS_OF_USE.id,
        title = "Termos de Uso do Zuppy",
        version = "1.0",
        versionNumber = 1L,
        summary = "Regras oficiais de uso, responsabilidade da conta, conteúdo, moderação, suspensão e suporte do Zuppy.",
        changelog = "Versão inicial dos Termos de Uso baseada na arquitetura real do aplicativo Zuppy.",
        requiresReacceptance = true,
        contactEmail = REAL_PRINCIPAL_CONTACT,
        dpoEmail = PENDING_DPO_EMAIL,
        controllerName = PENDING_CONTROLLER_NAME,
        controllerDocument = PENDING_CONTROLLER_DOCUMENT,
        controllerAddress = PENDING_CONTROLLER_ADDRESS,
        copyrightText = "© Zuppy — [PENDENTE: Informar titular definitivo dos direitos autorais]",
        content = """
1. Apresentação do Zuppy
O Zuppy é uma rede social criada para conectar pessoas, compartilhar momentos, publicar fotos e vídeos, descobrir novos conteúdos e conversar com amigos por meio de aplicativo Android autenticado com Conta Google e banco de dados Firebase Firestore.
Responsável / Controlador: [PENDENTE: Razão social ou nome completo do responsável legal]
Documento (CNPJ/CPF): [PENDENTE: CNPJ ou CPF do responsável]
Endereço: [PENDENTE: Endereço completo no Brasil]

2. Regras de utilização
Ao acessar ou utilizar o Zuppy, você concorda em cumprir estes Termos de Uso, as Diretrizes da Comunidade e a legislação brasileira vigente, incluindo a Lei nº 12.965/2014 (Marco Civil da Internet) e a Lei nº 13.709/2018 (LGPD).
O uso do aplicativo é condicionado à aceitação expressa desta versão dos Termos de Uso e à ciência da Política de Privacidade.

3. Cadastro e responsabilidade da conta
O acesso ao Zuppy é realizado exclusivamente por autenticação segura com Conta Google (Firebase Authentication e Credential Manager). O Zuppy não armazena a senha da sua Conta Google.
Você é responsável por manter a segurança do seu dispositivo e da sua Conta Google, fornecer informações verdadeiras no perfil (nome de exibição, @usuário e biografia) e comunicar imediatamente qualquer uso não autorizado.

4. Direitos e deveres dos usuários
Você tem direito a:
- Personalizar seu perfil, alternar entre conta pública ou privada e gerenciar bloqueios, restrições e ocultação de Stories.
- Solicitar acesso, correção ou exclusão dos seus dados pessoais pelas configurações do aplicativo.
- Denunciar conteúdos, comentários ou contas que violem estes Termos.

Você tem o dever de:
- Respeitar os demais usuários e sua privacidade.
- Não criar perfis falsos, se passar por terceiros ou tentar burlar permissões técnicas do servidor.
- Não utilizar automações abusivas, scraping ou tentativas de acesso indevido ao painel administrativo.

5. Regras para publicações, fotos e vídeos
Ao publicar fotos, carrosséis, Stories ou Zuppy Vídeos, você declara ser titular dos direitos autorais ou possuir autorização legal para compartilhar aquele conteúdo.
Você continua titular dos seus conteúdos, concedendo ao Zuppy licença não exclusiva e limitada apenas ao necessário para exibir, armazenar e distribuir o conteúdo dentro da plataforma conforme suas configurações de privacidade.

6. Regras para comentários e mensagens
Comentários em publicações e Reels e mensagens diretas (texto, referências de fotos, registros de áudio e figurinhas) devem manter respeito mútuo.
As mensagens privadas são visíveis exclusivamente aos dois participantes da conversa. O usuário pode configurar controles de comentários, marcações e mensagens nas configurações de privacidade.

7. Proibição de conteúdos ilegais e abusivos
É estritamente proibido publicar, comentar ou enviar:
- Conteúdo que viole leis brasileiras, incluindo exploração infantil, violência extrema, apologia a crimes ou discurso de ódio.
- Assédio, intimidação, ameaças, exposição não consensual de dados pessoais (doxxing) ou conteúdo íntimo sem consentimento.
- Violação de direitos autorais, marcas ou imagem de terceiros.

8. Regras contra spam, fraudes e golpes
São proibidos:
- Envio repetitivo de mensagens, comentários ou publicações não solicitadas (spam).
- Golpes financeiros, phishing, links maliciosos ou coleta fraudulenta de dados.
- Solicitação enganosa de selos de autenticidade ou tentativa de manipulação de métricas.

9. Denúncias e moderação
Qualquer usuário pode denunciar publicações, Reels, Stories, comentários ou perfis.
As denúncias são analisadas pela equipe administrativa autorizada do Zuppy (Administrador Principal, Administradores Secundários e Moderadores com permissões específicas verificadas no servidor). Todas as ações administrativas são registradas em log de auditoria imutável.

10. Suspensão e encerramento de contas
O Zuppy poderá ocultar conteúdos, remover publicações ou suspender contas que violem estes Termos, mediante registro na auditoria administrativa.
O usuário pode desativar sua conta nas configurações ou solicitar a exclusão definitiva dos seus dados pela opção "Solicitar exclusão da conta".

11. Propriedade intelectual
A marca Zuppy, sua identidade visual, logotipo, mascote oficial e o código-fonte do aplicativo pertencem ao respectivo titular [PENDENTE: Confirmar titularidade jurídica definitiva]. Não é permitida a cópia, redistribuição ou exploração comercial sem autorização.

12. Alterações dos termos
Estes Termos podem ser atualizados pela administração principal no painel "Documentos e Políticas", sempre gerando nova versão numerada e preservando o histórico integral das versões anteriores.
Quando uma alteração exigir nova aceitação, o aplicativo exibirá a nova versão para leitura e aceite expresso antes da continuidade do uso das funcionalidades dependentes dessa aceitação.

13. Contato e suporte
Canal administrativo principal identificado no aplicativo: $REAL_PRINCIPAL_CONTACT
Canal jurídico / suporte oficial dedicado: [PENDENTE: Informar e-mail institucional de suporte, se diferente]
Denúncias e erros também podem ser enviados diretamente pelo menu "Ajuda e suporte" dentro do Zuppy.
        """.trimIndent()
    )

    val privacyPolicy: LegalDocument = LegalDocument(
        id = LegalDocId.PRIVACY_POLICY.id,
        docId = LegalDocId.PRIVACY_POLICY.id,
        title = "Política de Privacidade do Zuppy (LGPD)",
        version = "1.0",
        versionNumber = 1L,
        summary = "Documento transparente e adequado à LGPD descrevendo exclusivamente os dados e serviços realmente utilizados pelo Zuppy.",
        changelog = "Versão inicial auditada diretamente contra o código-fonte, manifesto Android e regras do Firestore do Zuppy.",
        requiresReacceptance = true,
        contactEmail = REAL_PRINCIPAL_CONTACT,
        dpoEmail = PENDING_DPO_EMAIL,
        controllerName = PENDING_CONTROLLER_NAME,
        controllerDocument = PENDING_CONTROLLER_DOCUMENT,
        controllerAddress = PENDING_CONTROLLER_ADDRESS,
        copyrightText = "© Zuppy — [PENDENTE: Informar titular definitivo dos direitos autorais]",
        content = """
Aviso de transparência: Esta política foi redigida com base exclusiva no código-fonte e nos serviços técnicos realmente integrados ao aplicativo Zuppy (versão ${BuildConfig.VERSION_NAME}).
Controlador dos dados: [PENDENTE: Razão social ou nome completo do responsável legal]
Documento (CNPJ/CPF): [PENDENTE: CNPJ ou CPF do responsável]
Endereço: [PENDENTE: Endereço completo no Brasil]
Encarregado de Dados (DPO): [PENDENTE: E-mail dedicado do Encarregado (DPO)]

1. Quais dados são coletados
O Zuppy coleta e trata apenas os dados necessários para o funcionamento real da rede social:
- Dados de autenticação Google (via Firebase Authentication / Credential Manager): identificador único (UID), e-mail verificado e nome de exibição. O Zuppy não recebe nem armazena sua senha Google.
- Dados de perfil público (/users): nome de exibição, @usuário, biografia, chaves/referências de avatar e capa, configuração de conta pública ou privada, status de verificação, status online, status de suspensão e contadores sociais.
- Dados privados da conta (/users/{uid}/private): e-mail, lista de contas bloqueadas, contas restritas e publicações salvas.
- Preferências e atividade (/users/{uid}/settings e /collections): controles de privacidade, preferências de notificação, limite diário de uso, interesses de conteúdo, idioma, tema claro/escuro, sinalizador de 2FA, histórico local de acessos registrado pelo app, favoritos, Reels salvos, itens arquivados, histórico de buscas internas, links visitados registrados no app e coleções personalizadas.
- Conteúdos sociais: publicações, legendas, hashtags, marcações, localização informada manualmente pelo usuário, Stories, visualizações/reações de Stories, Reels, curtidas, comentários e seguidores.
- Mensagens diretas: participantes, texto, referência de mídia, figurinhas, duração declarada de áudio e status de visualização.
- Notificações, denúncias, solicitações de selo de autenticidade e solicitações LGPD.
- Registros jurídicos: versão, data/hora e UID do usuário que aceitou os Termos de Uso, declarou ciência da Política de Privacidade ou concedeu consentimento opcional separado.
- Equipe administrativa: dados de administradores, convites por e-mail e logs imutáveis de auditoria.

2. Como os dados são utilizados
- Permitir autenticação, criação de perfil e operação de Feed, Stories, Reels, Explorar, Seguidores, Mensagens e Notificações.
- Aplicar configurações de privacidade, bloqueios, restrições, tema e idioma escolhidos pelo usuário.
- Analisar denúncias, pedidos de selo de autenticidade e solicitações LGPD.
- Comprovar a aceitação de versões dos documentos legais e manter segurança e trilha de auditoria administrativa.
Finalidades opcionais (como comunicações sobre novidades) dependem de consentimento separado e não pré-selecionado. A simples ciência desta Política não equivale a consentimento para finalidades opcionais.

3. Como funcionam os dados de cadastro
O cadastro utiliza exclusivamente o login com Conta Google. O manifesto do aplicativo (AndroidManifest.xml) declara apenas as permissões INTERNET e ACCESS_NETWORK_STATE. O Zuppy não solicita GPS em segundo plano, leitura ampla da galeria (READ_MEDIA_IMAGES/READ_EXTERNAL_STORAGE), gravação de áudio em segundo plano nem permissão de câmera no manifesto atual.

4. Tratamento de fotos, vídeos e mensagens
Quando o usuário seleciona uma mídia pelo seletor nativo do Android (Photo Picker) ou escolhe artes do catálogo interno, o aplicativo armazena apenas a referência/chave correspondente nos documentos de post, Story, Reel ou mensagem no Firestore.
As mensagens privadas ficam restritas pelas regras de segurança do servidor exclusivamente aos dois participantes da conversa (/chats/{chatId}).

5. Armazenamento de informações
Os dados da rede social são armazenados no Google Cloud Firestore (instância configurada no aplicativo: Firebase Authentication + Firestore).
No dispositivo do usuário, o aplicativo utiliza SharedPreferences privado exclusivamente para: (a) preferência de tema claro/escuro, (b) ícone exibido ao lado da palavra Zuppy (e cópia local opcional da imagem escolhida em pasta privada do app) e (c) rascunho temporário do aceite durante o fluxo de cadastro com Google até a gravação no servidor.

6. Compartilhamento com prestadores de serviços
Atualmente, o Zuppy utiliza exclusivamente os serviços da infraestrutura Google / Firebase (Firebase Authentication, Google Sign-In / Credential Manager e Cloud Firestore) para operar o login e o banco de dados.
O aplicativo NÃO utiliza redes de anúncios, NÃO vende dados pessoais e NÃO integra SDKs de rastreamento publicitário ou análise de terceiros.

7. Cookies e tecnologias semelhantes
Como aplicativo Android nativo, o Zuppy não utiliza cookies de navegação nem SDKs de rastreamento para publicidade comportamental. Apenas armazenamento local estritamente necessário (SharedPreferences privado) é usado para preferências visuais e estado do fluxo de aceite.

8. Segurança e proteção dos dados
- Autenticação validada via Google e Firebase Auth.
- Regras de segurança do lado do servidor no Cloud Firestore (default-deny global), isolando dados privados, preferências, coleções, mensagens privadas, registros de aceite e solicitações LGPD.
- Proteção administrativa baseada em permissões no servidor (RBAC) e logs imutáveis de auditoria.
- Registros de versões anteriores dos documentos e de aceites não podem ser editados ou apagados pelo aplicativo.
- [PENDENTE: Informar política interna formal de resposta a incidentes de segurança.]

9. Prazo de armazenamento e exclusão
Os dados permanecem armazenados enquanto a conta estiver ativa e pelo tempo necessário ao cumprimento de obrigações legais, segurança e auditoria (como registros de versões e aceites jurídicos e logs de auditoria administrativa, que são preservados para integridade).
Ao solicitar exclusão da conta, a solicitação é registrada no servidor para análise e eliminação dos dados pessoais elegíveis, respeitando eventuais deveres legais de guarda.
[PENDENTE: Definir prazos numéricos formais de retenção após exclusão e prazo de atendimento definitivo em dias.]

10. Direitos dos usuários (LGPD — art. 18)
Você tem direito a:
- Confirmação da existência de tratamento e acesso aos seus dados.
- Correção de dados incompletos, inexatos ou desatualizados.
- Anonimização, bloqueio ou eliminação de dados desnecessários ou excessivos.
- Portabilidade, informação sobre compartilhamento e revogação de consentimentos opcionais.
- Eliminação dos dados pessoais tratados com base em consentimento, observadas as exceções legais.

11. Como solicitar acesso, correção ou exclusão dos dados
Você pode exercer esses direitos diretamente dentro do aplicativo, em Configurações e privacidade:
- "Solicitar meus dados"
- "Corrigir meus dados"
- "Solicitar exclusão da conta"
- "Contato sobre privacidade"
Cada solicitação é gravada em banco de dados (/dataRequests) com protocolo e status acompanhável pelo próprio usuário.

12. Como entrar em contato sobre privacidade
E-mail do administrador principal identificado no sistema: $REAL_PRINCIPAL_CONTACT
Encarregado (DPO) / canal formal de privacidade: [PENDENTE: E-mail dedicado do Encarregado (DPO)]
        """.trimIndent()
    )

    val communityGuidelines: LegalDocument = LegalDocument(
        id = LegalDocId.COMMUNITY_GUIDELINES.id,
        docId = LegalDocId.COMMUNITY_GUIDELINES.id,
        title = "Diretrizes da Comunidade",
        version = "1.0",
        versionNumber = 1L,
        summary = "Princípios de respeito, segurança e boa convivência para manter o Zuppy acolhedor para todas as pessoas.",
        changelog = "Versão oficial das Diretrizes da Comunidade do Zuppy.",
        requiresReacceptance = false,
        appName = "Zuppy",
        copyrightText = "© Zuppy. Todos os direitos reservados.",
        content = """
1. Nosso compromisso
O Zuppy foi criado para conectar pessoas com respeito, autenticidade e segurança. Estas diretrizes valem para publicações, Stories, Zuppy Vídeos, enquetes, comentários, perfis e mensagens privadas.

2. Respeito e boa convivência
Trate todas as pessoas com cordialidade. Não são permitidos discursos de ódio, ameaças, perseguição, intimidação, assédio ou ataques baseados em características pessoais.

3. Conteúdo autêntico e seguro
Publique apenas conteúdos seus ou que você tenha autorização para compartilhar. É proibido publicar conteúdo ilegal, violência extrema, exploração infantil ou exposição de dados pessoais de terceiros sem consentimento.

4. Combate a spam, golpes e fraudes
Não são tolerados perfis falsos, tentativas de golpe, phishing, links maliciosos, envio repetitivo de mensagens não solicitadas ou manipulação enganosa de métricas e enquetes.

5. Proteção de contas jovens e supervisão
O Zuppy adota medidas de cuidado para contas jovens e oferece controles de privacidade e supervisão familiar quando aplicável, ajudando a construir um ambiente mais seguro.

6. Privacidade e controle do usuário
Você pode definir se sua conta é pública ou privada, controlar quem envia mensagens ou comenta em suas publicações, ocultar Stories, restringir e bloquear contas a qualquer momento.

7. Denúncias e moderação responsável
Encontrou algo que viola estas regras? Use a opção de denúncia diretamente no aplicativo. Nossa equipe analisa cada caso com seriedade e registra todas as medidas em auditoria interna, podendo ocultar conteúdos, emitir advertências, suspender ou banir contas em caso de violação.

8. Recursos e apelações
Se você acreditar que uma medida administrativa foi aplicada por engano em sua conta, poderá enviar uma apelação diretamente pela tela de aviso da conta para nova revisão da equipe.
        """.trimIndent()
    )

    val cookiesPolicy: LegalDocument = LegalDocument(
        id = LegalDocId.COOKIES_POLICY.id,
        docId = LegalDocId.COOKIES_POLICY.id,
        title = "Política de Cookies",
        version = "1.0",
        versionNumber = 1L,
        summary = "Explicação clara sobre armazenamento local no aplicativo Zuppy e ausência de rastreamento publicitário.",
        changelog = "Versão oficial da Política de Cookies e Armazenamento Local do Zuppy.",
        requiresReacceptance = false,
        appName = "Zuppy",
        copyrightText = "© Zuppy. Todos os direitos reservados.",
        content = """
1. O Zuppy usa cookies no aplicativo Android?
Como aplicativo Android nativo, o Zuppy não utiliza cookies de navegador nem redes de rastreamento para publicidade comportamental.

2. Armazenamento local estritamente necessário
O aplicativo utiliza apenas o armazenamento privado do próprio aparelho para manter preferências essenciais de funcionamento, como tema claro ou escuro, ícone de preferência visual e continuidade temporária do login seguro com sua Conta Google.

3. Sem venda de dados nem anúncios invasivos
O Zuppy não vende seus dados pessoais, não exibe rastreadores de anúncios de terceiros e não compartilha seu histórico interno para segmentação publicitária externa.

4. Seus controles e preferências
Você pode alterar suas preferências de privacidade e aparência diretamente nas configurações do aplicativo ou limpar os dados locais do Zuppy nas configurações do sistema Android.

5. Atualizações desta política
Sempre que novas tecnologias ou versões web passarem a usar cookies essenciais, esta política será atualizada de forma clara e transparente dentro do aplicativo.
        """.trimIndent()
    )

    val aboutZuppy: LegalDocument = LegalDocument(
        id = LegalDocId.ABOUT_ZUPPY.id,
        docId = LegalDocId.ABOUT_ZUPPY.id,
        title = "Sobre o Zuppy",
        version = "1.0",
        versionNumber = 1L,
        appName = "Zuppy",
        summary = "A rede social feita para você compartilhar momentos, descobrir conteúdos e conversar com quem importa.",
        content = "A Zuppy é uma rede social criada para conectar pessoas, publicar fotos e vídeos, acompanhar stories, participar de enquetes, descobrir novos conteúdos e conversar com amigos em um só lugar.",
        changelog = "Página institucional oficial do aplicativo Zuppy.",
        requiresReacceptance = false,
        launchDate = PENDING_LAUNCH_DATE,
        contactEmail = REAL_PRINCIPAL_CONTACT,
        dpoEmail = PENDING_DPO_EMAIL,
        controllerName = PENDING_CONTROLLER_NAME,
        controllerDocument = PENDING_CONTROLLER_DOCUMENT,
        controllerAddress = PENDING_CONTROLLER_ADDRESS,
        copyrightText = "© Zuppy. Todos os direitos reservados."
    )

    fun defaultMap(): Map<String, LegalDocument> = mapOf(
        LegalDocId.TERMS_OF_USE.id to termsOfUse,
        LegalDocId.PRIVACY_POLICY.id to privacyPolicy,
        LegalDocId.COMMUNITY_GUIDELINES.id to communityGuidelines,
        LegalDocId.COOKIES_POLICY.id to cookiesPolicy,
        LegalDocId.ABOUT_ZUPPY.id to aboutZuppy
    )

    fun defaultFor(docId: String): LegalDocument = when (docId) {
        LegalDocId.TERMS_OF_USE.id -> termsOfUse
        LegalDocId.PRIVACY_POLICY.id -> privacyPolicy
        LegalDocId.COMMUNITY_GUIDELINES.id -> communityGuidelines
        LegalDocId.COOKIES_POLICY.id -> cookiesPolicy
        else -> aboutZuppy
    }
}
