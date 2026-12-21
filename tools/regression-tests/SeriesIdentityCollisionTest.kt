import com.rvh.video.data.local.SeriesIdentityRecoveryProposal
import com.rvh.video.data.local.selectUnambiguousSeriesIdentityRecoveries
import com.rvh.video.data.local.resolveSeriesIdentityProposalTitle
import com.rvh.video.data.local.selectSeriesIdentityRecoveryTarget
import com.rvh.video.data.local.isSeriesIdentitySignatureReferenced

fun main() {
    val conflicting = listOf(
        SeriesIdentityRecoveryProposal("content://new/1", "Show A", "v5:aaa"),
        SeriesIdentityRecoveryProposal("content://new/1", "Show B", "v4:bbb"),
    )
    check(selectUnambiguousSeriesIdentityRecoveries(conflicting).isEmpty())

    val agreeing = listOf(
        SeriesIdentityRecoveryProposal("content://new/2", "Show A", "legacy:ccc"),
        SeriesIdentityRecoveryProposal("content://new/2", "Show A", "v4:bbb"),
        SeriesIdentityRecoveryProposal("content://new/2", "Show A", "v5:aaa"),
    )
    val selected = selectUnambiguousSeriesIdentityRecoveries(agreeing).single()
    check(selected.signature == "v5:aaa")
    check(selectUnambiguousSeriesIdentityRecoveries(agreeing.reversed()) == listOf(selected))

    val multipleTargets = listOf(
        SeriesIdentityRecoveryProposal("content://new/3", "Show C", "v5:ccc"),
        SeriesIdentityRecoveryProposal("content://new/1", "Show A", "v5:aaa"),
    )
    check(selectUnambiguousSeriesIdentityRecoveries(multipleTargets).map { it.currentUri } ==
        listOf("content://new/1", "content://new/3"))

    check(selectUnambiguousSeriesIdentityRecoveries(listOf(
        SeriesIdentityRecoveryProposal("", "Show", "v5:x"),
        SeriesIdentityRecoveryProposal("content://new/4", " ", "v5:y"),
    )).isEmpty())
    // URI-specific historical titles preserve distinct corrections even when
    // duplicate copies share the same weaker signature-level legacy key.
    check(resolveSeriesIdentityProposalTitle("  Show A  ", "Show B") == "Show A")
    check(resolveSeriesIdentityProposalTitle(" ", " Show B ") == "Show B")
    check(resolveSeriesIdentityProposalTitle(null, " ") == null)

    // Duplicate files share the strongest content signature, but a path-bound
    // signature can still recover one exact physical copy without crossing copies.
    val duplicateCandidates = mapOf(
        "v5:shared" to listOf("content://new/copy-a", "content://new/copy-b"),
        "v2:path-a" to listOf("content://new/copy-a"),
        "v2:path-b" to listOf("content://new/copy-b"),
    )
    val recoveredA = selectSeriesIdentityRecoveryTarget(
        listOf("v5:shared", "v2:path-a"), duplicateCandidates
    )
    check(recoveredA?.currentUri == "content://new/copy-a")
    check(recoveredA?.signature == "v2:path-a")
    check(selectSeriesIdentityRecoveryTarget(listOf("v5:shared"), duplicateCandidates) == null)
    // If different saved signatures uniquely point at different files, refuse recovery.
    check(selectSeriesIdentityRecoveryTarget(
        listOf("v2:path-a", "v2:path-b"), duplicateCandidates
    ) == null)

    // Batch order cannot change provenance when all stronger keys tie.
    val tiedBatchClaims = listOf(
        SeriesIdentityRecoveryProposal("content://new/batch", "Show D", "v4:stable", "content://old/z"),
        SeriesIdentityRecoveryProposal("content://new/batch", "Show D", "v4:stable", "content://old/a"),
    )
    val tiedForward = selectUnambiguousSeriesIdentityRecoveries(tiedBatchClaims).single()
    val tiedReverse = selectUnambiguousSeriesIdentityRecoveries(tiedBatchClaims.reversed()).single()
    check(tiedForward == tiedReverse)
    check(tiedForward.historicalUri == "content://old/a")

    // A conflicting target is isolated; an independent unanimous target still recovers.
    val mixedBatch = tiedBatchClaims + listOf(
        SeriesIdentityRecoveryProposal("content://new/batch", "Different Show", "v5:other", "content://old/conflict"),
        SeriesIdentityRecoveryProposal("content://new/independent", "Show E", "v5:independent", "content://old/e"),
    )
    check(selectUnambiguousSeriesIdentityRecoveries(mixedBatch).map { it.currentUri } ==
        listOf("content://new/independent"))
    check(selectUnambiguousSeriesIdentityRecoveries(mixedBatch.reversed()).map { it.currentUri } ==
        listOf("content://new/independent"))

    // A legacy title signature remains live while any URI's fallback ladder
    // references it, even if it is no longer that URI's primary signature.
    val remainingPrimary = mapOf("content://old/keep" to "v5:primary")
    val remainingLadders = mapOf("content://old/keep" to listOf("v5:primary", "v4:legacy-fallback"))
    check(isSeriesIdentitySignatureReferenced("v4:legacy-fallback", remainingPrimary, remainingLadders))
    check(!isSeriesIdentitySignatureReferenced("v3:orphan", remainingPrimary, remainingLadders))
    check(!isSeriesIdentitySignatureReferenced("v4:legacy-fallback", emptyMap(), emptyMap()))

    println("series identity collision policy runtime checks passed")
}
