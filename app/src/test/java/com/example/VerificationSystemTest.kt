package com.example

import com.example.data.SafetyReport
import com.example.data.UserProfile
import com.example.data.VerificationBadgeType
import com.example.data.VerificationCatalog
import com.example.data.VerificationValidation
import com.example.data.buildVerifiedBadgeMap
import com.example.data.resolveUserBadgeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerificationSystemTest {

    @Test
    fun resolveUserBadgeType_handlesAllTypesLegacyAndRevoked() {
        // Revoked / unverified users never get a badge even if stale badgeType is present
        assertNull(resolveUserBadgeType(verified = false, badgeType = "OFFICIAL"))
        assertNull(resolveUserBadgeType(verified = false, badgeType = "VERIFIED"))
        assertNull(resolveUserBadgeType(verified = false, badgeType = "NONE"))

        // Legacy verified accounts without badgeType default safely to VERIFIED
        assertEquals(VerificationBadgeType.VERIFIED, resolveUserBadgeType(verified = true, badgeType = ""))
        assertEquals(VerificationBadgeType.VERIFIED, resolveUserBadgeType(verified = true, badgeType = "NONE"))
        assertEquals(VerificationBadgeType.VERIFIED, resolveUserBadgeType(verified = true, badgeType = null))

        // Explicit categories resolve to distinct enum values
        assertEquals(VerificationBadgeType.VERIFIED, resolveUserBadgeType(verified = true, badgeType = "VERIFIED"))
        assertEquals(VerificationBadgeType.CREATOR, resolveUserBadgeType(verified = true, badgeType = "CREATOR"))
        assertEquals(VerificationBadgeType.OFFICIAL, resolveUserBadgeType(verified = true, badgeType = "OFFICIAL"))
    }

    @Test
    fun buildVerifiedBadgeMap_excludesRevokedAndMapsDistinctTypes() {
        val users = listOf(
            UserProfile(uid = "u1", verified = true, badgeType = "VERIFIED"),
            UserProfile(uid = "u2", verified = true, badgeType = "CREATOR"),
            UserProfile(uid = "u3", verified = true, badgeType = "OFFICIAL"),
            UserProfile(uid = "u4", verified = false, badgeType = "OFFICIAL"),
            UserProfile(uid = "u5", verified = true, badgeType = "")
        )
        val map = buildVerifiedBadgeMap(users)
        assertEquals(4, map.size)
        assertEquals(VerificationBadgeType.VERIFIED, map["u1"])
        assertEquals(VerificationBadgeType.CREATOR, map["u2"])
        assertEquals(VerificationBadgeType.OFFICIAL, map["u3"])
        assertNull(map["u4"])
        assertEquals(VerificationBadgeType.VERIFIED, map["u5"])
    }

    @Test
    fun officialLinksValidation_acceptsValidHttpUrlsAndRejectsInvalidOnes() {
        val ok = VerificationValidation.parseAndValidateOfficialLinks(
            "https://zuppy.app\nhttp://minhapagina.com.br, https://zuppy.app"
        )
        assertTrue(ok.isSuccess)
        assertEquals(listOf("https://zuppy.app", "http://minhapagina.com.br"), ok.getOrThrow())

        val badScheme = VerificationValidation.parseAndValidateOfficialLinks("javascript:alert(1)")
        assertTrue(badScheme.isFailure)

        val tooMany = VerificationValidation.parseAndValidateOfficialLinks(
            "https://a.com\nhttps://b.com\nhttps://c.com\nhttps://d.com\nhttps://e.com\nhttps://f.com"
        )
        assertTrue(tooMany.isFailure)
    }

    @Test
    fun evidenceValidation_enforcesAllowedFormatsAndLgpdSizeLimit() {
        assertTrue(VerificationValidation.validateEvidenceMetadata("doc.jpg", "image/jpeg", 50_000L).isSuccess)
        assertTrue(VerificationValidation.validateEvidenceMetadata("doc.png", "image/png", 100_000L).isSuccess)
        assertTrue(VerificationValidation.validateEvidenceMetadata("doc.webp", "image/webp", 120_000L).isSuccess)
        assertTrue(VerificationValidation.validateEvidenceMetadata("doc.pdf", "application/pdf", 200_000L).isSuccess)

        // Unsupported format
        assertTrue(VerificationValidation.validateEvidenceMetadata("script.exe", "application/octet-stream", 5_000L).isFailure)
        // Oversized (> 200 KB)
        assertTrue(
            VerificationValidation.validateEvidenceMetadata(
                "huge.png",
                "image/png",
                VerificationCatalog.MAX_EVIDENCE_SIZE_BYTES + 1L
            ).isFailure
        )
        // Empty file
        assertTrue(VerificationValidation.validateEvidenceMetadata("empty.pdf", "application/pdf", 0L).isFailure)
    }

    @Test
    fun submissionAndDecisionValidation_enforceMandatoryFields() {
        assertTrue(
            VerificationValidation.validateSubmission(
                fullName = "Maria Emanuelly",
                handle = "maria_z",
                badgeType = "CREATOR",
                category = "CRIADOR",
                justification = "Produzo conteúdo autoral de arte digital e tutoriais.",
                contactPhone = "+55 11 99999-9999",
                rawLinks = "https://exemplo.com.br"
            ).isSuccess
        )

        // Missing/short name
        assertTrue(
            VerificationValidation.validateSubmission(
                fullName = "Ma",
                handle = "maria_z",
                badgeType = "VERIFIED",
                category = "CRIADOR",
                justification = "Justificativa suficientemente longa.",
                contactPhone = "",
                rawLinks = ""
            ).isFailure
        )

        // Short justification
        assertTrue(
            VerificationValidation.validateSubmission(
                fullName = "Maria Emanuelly",
                handle = "maria_z",
                badgeType = "VERIFIED",
                category = "CRIADOR",
                justification = "curto",
                contactPhone = "",
                rawLinks = ""
            ).isFailure
        )

        // Invalid badge type
        assertTrue(
            VerificationValidation.validateSubmission(
                fullName = "Maria Emanuelly",
                handle = "maria_z",
                badgeType = "SUPER_VIP",
                category = "CRIADOR",
                justification = "Justificativa suficientemente longa.",
                contactPhone = "",
                rawLinks = ""
            ).isFailure
        )

        // Decision justifications
        assertTrue(VerificationValidation.validateDecision("APPROVED", "Identidade e links confirmados.").isSuccess)
        assertTrue(VerificationValidation.validateDecision("APPROVED", "").isFailure)
        assertTrue(VerificationValidation.validateDecision("REJECTED", "ok").isFailure)
        assertTrue(VerificationValidation.validateDecision("NEEDS_INFO", "Envie link oficial.").isSuccess)
        assertTrue(VerificationValidation.validateDecision("REVOKED", "").isFailure)
    }

    @Test
    fun workflowHelpers_criteriaCountRetentionAndReportCounting() {
        assertEquals(7, VerificationCatalog.analysisCriteria.size)
        assertTrue(VerificationValidation.canUserRespondToRequest("NEEDS_INFO"))
        assertFalse(VerificationValidation.canUserRespondToRequest("PENDING"))
        assertFalse(VerificationValidation.canUserRespondToRequest("APPROVED"))

        val now = 1_700_000_000_000L
        assertEquals(now + 30L * 86_400_000L, VerificationValidation.computeRetentionExpiryMillis(now, 30))
        assertEquals(now + 90L * 86_400_000L, VerificationValidation.computeRetentionExpiryMillis(now, 365))

        val reports = listOf(
            SafetyReport(targetType = "USER", targetId = "alice"),
            SafetyReport(targetType = "POST", targetId = "p1"),
            SafetyReport(targetType = "REEL", targetId = "r1"),
            SafetyReport(targetType = "STORY", targetId = "s2"),
            SafetyReport(targetType = "POST", targetId = "other")
        )
        val count = VerificationValidation.countRelevantReportsForUser(
            userId = "alice",
            userPostIds = setOf("p1"),
            userReelIds = setOf("r1"),
            userStoryIds = setOf("s1"),
            reports = reports
        )
        assertEquals(3, count)
    }
}
