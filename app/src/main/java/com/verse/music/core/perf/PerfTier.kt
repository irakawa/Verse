package com.verse.music.core.perf

import androidx.compose.runtime.Immutable











enum class PerfTier { HIGH, MID, LOW }

@Immutable
data class PerfProfile(
    val tier: PerfTier,

    val memoryCachePercent: Double,
) {
    companion object {
        fun forTier(tier: PerfTier): PerfProfile = when (tier) {
            PerfTier.HIGH -> PerfProfile(tier, memoryCachePercent = 0.25)
            PerfTier.MID -> PerfProfile(tier, memoryCachePercent = 0.15)
            PerfTier.LOW -> PerfProfile(tier, memoryCachePercent = 0.10)
        }
    }
}
