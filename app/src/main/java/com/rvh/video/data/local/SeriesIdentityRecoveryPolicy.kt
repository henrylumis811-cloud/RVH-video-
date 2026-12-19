package com.rvh.video.data.local

/** A stale saved correction that has one unique current-file candidate. */
data class SeriesIdentityRecoveryProposal(
    val currentUri: String,
    val title: String,
    val signature: String,
    val historicalUri: String = "",
)

/**
 * Resolve stale identity hints conservatively. Multiple historical records may point
 * at the same current file after copies, rescans, or metadata drift. Recover only when
 * every viable claim agrees on the exact user-confirmed title; otherwise leave the
 * current file untouched. Prefer the strongest available signature deterministically.
 */
internal fun selectUnambiguousSeriesIdentityRecoveries(
    proposals: Collection<SeriesIdentityRecoveryProposal>,
): List<SeriesIdentityRecoveryProposal> = proposals
    .filter { it.currentUri.isNotBlank() && it.title.isNotBlank() && it.signature.isNotBlank() }
    .groupBy { it.currentUri }
    .mapNotNull { (_, claims) ->
        if (claims.map { it.title }.distinct().size != 1) return@mapNotNull null
        claims.minWithOrNull(
            compareBy<SeriesIdentityRecoveryProposal> { signatureStrength(it.signature) }
                .thenBy { it.signature }
                .thenBy { it.title }
                // Stable final key: batch order must not select provenance.
                .thenBy { it.historicalUri }
        )
    }
    .sortedBy { it.currentUri }

private fun signatureStrength(signature: String): Int = when {
    signature.startsWith("v5:") -> 0
    signature.startsWith("v4:") -> 1
    signature.startsWith("v3:") -> 2
    signature.startsWith("v2:") -> 3
    else -> 4
}

/** True when a saved URI still depends on a signature as its primary or fallback hint. */
internal fun isSeriesIdentitySignatureReferenced(
    signature: String,
    primarySignatures: Map<String, String>,
    signatureLadders: Map<String, List<String>>,
): Boolean = primarySignatures.values.any { it == signature } ||
    signatureLadders.values.any { signature in it }

/** Prefer a title stored against the original URI; signature-level titles are legacy fallback. */
internal fun resolveSeriesIdentityProposalTitle(
    uriSpecificTitle: String?,
    legacySignatureTitle: String?,
): String? = uriSpecificTitle?.trim()?.takeIf(String::isNotBlank)
    ?: legacySignatureTitle?.trim()?.takeIf(String::isNotBlank)

/**
 * Pick a recovery target for one historical URI using its saved signature ladder.
 * Weak/ambiguous signatures are ignored; two distinct unique targets make the
 * historical record ambiguous and therefore unrecoverable without user input.
 */
internal fun selectSeriesIdentityRecoveryTarget(
    signatures: List<String>,
    candidates: Map<String, List<String>>,
): SeriesIdentityRecoveryTarget? {
    val uniqueTargets = signatures.mapNotNull { signature ->
        val matches = candidates[signature].orEmpty().distinct()
        matches.singleOrNull()?.let { SeriesIdentityRecoveryTarget(it, signature) }
    }
    if (uniqueTargets.map { it.currentUri }.distinct().size != 1) return null
    return uniqueTargets.minWithOrNull(
        compareBy<SeriesIdentityRecoveryTarget> { signatureStrength(it.signature) }
            .thenBy { it.signature }
    )
}

data class SeriesIdentityRecoveryTarget(val currentUri: String, val signature: String)
