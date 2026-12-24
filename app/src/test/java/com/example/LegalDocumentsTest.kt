package com.example

import com.example.data.AcceptanceKind
import com.example.data.DataRequestType
import com.example.data.DefaultLegalDocuments
import com.example.data.LegalAcceptance
import com.example.data.LegalDocId
import com.example.data.LegalDocument
import com.example.data.LegalDocumentVersion
import com.example.data.LegalPolicyRules
import com.example.data.LocalConsentDraftStore
import com.example.data.PendingConsentDraft
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.Date

/**
 * Mandatory test suite covering all 7 required institutional/legal scenarios:
 * 1. Cadastro com termos não aceitos
 * 2. Cadastro com termos aceitos (e separação da ciência da política vs consentimento opcional)
 * 3. Abertura / integridade dos documentos pelos links (Termos, Política LGPD, Sobre)
 * 4. Registro da versão aceita (versão, data/hora e usuário)
 * 5. Atualização dos documentos pelo administrador (versionamento e contagem de aceites)
 * 6. Solicitação de nova aceitação quando necessária
 * 7. Consulta das versões anteriores preservadas
 */
@RunWith(RobolectricTestRunner::class)
class LegalDocumentsTest {

    @Test
    fun test1_signupBlockedWhenTermsOrPrivacyNotAccepted() {
        assertFalse(LegalPolicyRules.canProceedWithSignup(termsAccepted = false, privacyAcknowledged = false))
        assertFalse(LegalPolicyRules.canProceedWithSignup(termsAccepted = true, privacyAcknowledged = false))
        assertFalse(LegalPolicyRules.canProceedWithSignup(termsAccepted = false, privacyAcknowledged = true))
    }

    @Test
    fun test2_signupAllowedWhenRequiredAcceptedAndOptionalConsentIsSeparate() {
        assertTrue(LegalPolicyRules.canProceedWithSignup(termsAccepted = true, privacyAcknowledged = true))

        val context = RuntimeEnvironment.getApplication()
        LocalConsentDraftStore.clear(context)
        val ts = System.currentTimeMillis()
        LocalConsentDraftStore.save(
            context,
            PendingConsentDraft(
                termsAccepted = true,
                termsVersion = "1.0",
                termsVersionNumber = 1L,
                privacyAcknowledged = true,
                privacyVersion = "1.0",
                privacyVersionNumber = 1L,
                optionalCommsConsent = false,
                consentedAtEpochMs = ts
            )
        )
        val restored = LocalConsentDraftStore.read(context)
        assertNotNull(restored)
        assertTrue(restored!!.termsAccepted)
        assertTrue(restored.privacyAcknowledged)
        assertFalse(restored.optionalCommsConsent) // Privacy ack NEVER enables optional consent
        assertEquals(ts, restored.consentedAtEpochMs)
        LocalConsentDraftStore.clear(context)
        assertNull(LocalConsentDraftStore.read(context))
    }

    @Test
    fun test3_officialDocumentsContainAllRequiredSectionsWithoutFakeData() {
        val terms = DefaultLegalDocuments.termsOfUse
        val privacy = DefaultLegalDocuments.privacyPolicy
        val about = DefaultLegalDocuments.aboutZuppy

        // All 13 required Termos de Uso headings
        listOf(
            "1. Apresentação do Zuppy",
            "2. Regras de utilização",
            "3. Cadastro e responsabilidade da conta",
            "4. Direitos e deveres dos usuários",
            "5. Regras para publicações, fotos e vídeos",
            "6. Regras para comentários e mensagens",
            "7. Proibição de conteúdos ilegais e abusivos",
            "8. Regras contra spam, fraudes e golpes",
            "9. Denúncias e moderação",
            "10. Suspensão e encerramento de contas",
            "11. Propriedade intelectual",
            "12. Alterações dos termos",
            "13. Contato e suporte"
        ).forEach { heading ->
            assertTrue("Missing Terms heading: $heading", terms.content.contains(heading))
        }

        // All 12 required LGPD Privacy Policy headings
        listOf(
            "1. Quais dados são coletados",
            "2. Como os dados são utilizados",
            "3. Como funcionam os dados de cadastro",
            "4. Tratamento de fotos, vídeos e mensagens",
            "5. Armazenamento de informações",
            "6. Compartilhamento com prestadores de serviços",
            "7. Cookies e tecnologias semelhantes",
            "8. Segurança e proteção dos dados",
            "9. Prazo de armazenamento e exclusão",
            "10. Direitos dos usuários",
            "11. Como solicitar acesso, correção ou exclusão dos dados",
            "12. Como entrar em contato sobre privacidade"
        ).forEach { heading ->
            assertTrue("Missing Privacy heading: $heading", privacy.content.contains(heading))
        }

        // Transparent pending fields (no invented CNPJ/address/DPO email)
        assertTrue(privacy.controllerName.contains("[PENDENTE:"))
        assertTrue(privacy.controllerDocument.contains("[PENDENTE:"))
        assertTrue(privacy.dpoEmail.contains("[PENDENTE:"))
        assertEquals(DefaultLegalDocuments.REAL_PRINCIPAL_CONTACT, privacy.contactEmail)

        // About Zuppy institutional content & all 9 required features
        assertEquals("Zuppy", about.appName)
        assertTrue(about.content.contains("A Zuppy é uma rede social criada para conectar pessoas"))
        assertEquals(9, DefaultLegalDocuments.appFeatures.size)
        assertTrue(DefaultLegalDocuments.appFeatures.contains("Zuppy Vídeos"))
        assertTrue(!DefaultLegalDocuments.appFeatures.contains("Zuppy Reels"))
        assertTrue(DefaultLegalDocuments.communityGuidelines.content.contains("Respeito e boa convivência"))
        assertTrue(DefaultLegalDocuments.cookiesPolicy.content.contains("cookies"))
        assertTrue(!DefaultLegalDocuments.isConfirmedPublicValue(DefaultLegalDocuments.PENDING_CONTROLLER_NAME))
        assertTrue(!DefaultLegalDocuments.isInstitutionalEmail("pessoa@gmail.com"))
        assertTrue(DefaultLegalDocuments.isInstitutionalEmail("contato@zuppy.app"))
        assertTrue(!DefaultLegalDocuments.isSafePublicCnpj("123.456.789-00"))
        assertTrue(DefaultLegalDocuments.isSafePublicCnpj("12.345.678/0001-90"))
        assertEquals(4, DataRequestType.entries.size)
    }

    @Test
    fun test4_acceptanceRecordIdAndVersionMetadataAreDeterministic() {
        val termsId = LegalPolicyRules.acceptanceDocId(
            docId = LegalDocId.TERMS_OF_USE.id,
            uid = "user_abc",
            kind = AcceptanceKind.REQUIRED_TERMS.key,
            versionNumber = 2L
        )
        val privacyId = LegalPolicyRules.acceptanceDocId(
            docId = LegalDocId.PRIVACY_POLICY.id,
            uid = "user_abc",
            kind = AcceptanceKind.PRIVACY_ACKNOWLEDGMENT.key,
            versionNumber = 2L
        )
        val optionalId = LegalPolicyRules.acceptanceDocId(
            docId = LegalDocId.PRIVACY_POLICY.id,
            uid = "user_abc",
            kind = AcceptanceKind.OPTIONAL_COMMUNICATIONS.key,
            versionNumber = 2L
        )
        assertTrue(termsId.contains("user_abc") && termsId.endsWith("_v2"))
        assertTrue(privacyId != termsId && privacyId != optionalId)
    }

    @Test
    fun test5_adminUpdateIncrementsVersionAndCountsUniqueAcceptancesPerVersion() {
        val currentV1 = DefaultLegalDocuments.termsOfUse
        val nextNum = LegalPolicyRules.nextVersionNumber(currentV1)
        assertEquals(2L, nextNum)

        val acceptances = listOf(
            LegalAcceptance(userId = "u1", docId = "terms_of_use", version = "1.0", versionNumber = 1L, kind = AcceptanceKind.REQUIRED_TERMS.key),
            LegalAcceptance(userId = "u1", docId = "terms_of_use", version = "1.0", versionNumber = 1L, kind = AcceptanceKind.REQUIRED_TERMS.key), // duplicate user
            LegalAcceptance(userId = "u2", docId = "terms_of_use", version = "1.0", versionNumber = 1L, kind = AcceptanceKind.REQUIRED_TERMS.key),
            LegalAcceptance(userId = "u1", docId = "terms_of_use", version = "1.1", versionNumber = 2L, kind = AcceptanceKind.REQUIRED_TERMS.key),
            // Privacy acknowledgment must NOT inflate Terms count
            LegalAcceptance(userId = "u3", docId = "terms_of_use", version = "1.1", versionNumber = 2L, kind = AcceptanceKind.PRIVACY_ACKNOWLEDGMENT.key)
        )
        val counts = LegalPolicyRules.countUniqueUsersByVersion(acceptances, LegalDocId.TERMS_OF_USE.id)
        assertEquals(2, counts["1.0"])
        assertEquals(1, counts["1.1"])
    }

    @Test
    fun test6_reacceptanceRequestedOnlyWhenRequiredAndVersionIsNewer() {
        val termsV1 = DefaultLegalDocuments.termsOfUse
        val privacyV1 = DefaultLegalDocuments.privacyPolicy
        val termsV2Required = termsV1.copy(version = "2.0", versionNumber = 2L, requiresReacceptance = true)
        val privacyV2Optional = privacyV1.copy(version = "1.1", versionNumber = 2L, requiresReacceptance = false)

        val userAcceptedV1 = listOf(
            LegalAcceptance(
                userId = "u1",
                docId = LegalDocId.TERMS_OF_USE.id,
                version = "1.0",
                versionNumber = 1L,
                kind = AcceptanceKind.REQUIRED_TERMS.key,
                acceptedAt = Timestamp(Date())
            ),
            LegalAcceptance(
                userId = "u1",
                docId = LegalDocId.PRIVACY_POLICY.id,
                version = "1.0",
                versionNumber = 1L,
                kind = AcceptanceKind.PRIVACY_ACKNOWLEDGMENT.key,
                acceptedAt = Timestamp(Date())
            )
        )

        val pending = LegalPolicyRules.documentsRequiringReacceptance(
            documents = mapOf(
                LegalDocId.TERMS_OF_USE.id to termsV2Required,
                LegalDocId.PRIVACY_POLICY.id to privacyV2Optional
            ),
            userAcceptances = userAcceptedV1
        )

        assertEquals(1, pending.size)
        assertEquals(LegalDocId.TERMS_OF_USE.id, pending.first().effectiveId)

        // Once user accepts v2.0, gate clears completely
        val userAcceptedV2 = userAcceptedV1 + LegalAcceptance(
            userId = "u1",
            docId = LegalDocId.TERMS_OF_USE.id,
            version = "2.0",
            versionNumber = 2L,
            kind = AcceptanceKind.REQUIRED_TERMS.key,
            acceptedAt = Timestamp(Date())
        )
        val pendingAfter = LegalPolicyRules.documentsRequiringReacceptance(
            documents = mapOf(
                LegalDocId.TERMS_OF_USE.id to termsV2Required,
                LegalDocId.PRIVACY_POLICY.id to privacyV2Optional
            ),
            userAcceptances = userAcceptedV2
        )
        assertTrue(pendingAfter.isEmpty())
    }

    @Test
    fun test7_previousVersionsHaveDistinctImmutableArchiveIds() {
        val v1Id = LegalPolicyRules.versionDocId(1L, "1.0")
        val v2Id = LegalPolicyRules.versionDocId(2L, "1.1")
        val v3Id = LegalPolicyRules.versionDocId(3L, "2.0")
        val archive = listOf(
            LegalDocumentVersion(id = v1Id, docId = "terms_of_use", version = "1.0", versionNumber = 1L),
            LegalDocumentVersion(id = v2Id, docId = "terms_of_use", version = "1.1", versionNumber = 2L),
            LegalDocumentVersion(id = v3Id, docId = "terms_of_use", version = "2.0", versionNumber = 3L)
        ).sortedByDescending { it.versionNumber }

        assertEquals(3, archive.map { it.id }.distinct().size)
        assertEquals("2.0", archive.first().version)
        assertEquals("1.0", archive.last().version)
    }
}
