package com.verse.music.data.classification

import com.verse.music.domain.model.AudioCategory
import com.verse.music.domain.model.ClassificationConfidence

data class AudioClassification(
    val category: AudioCategory,
    val confidence: ClassificationConfidence,
)

data class AudioSignals(
    val fingerprintMatch: Boolean = false,
    val loopBoundaryCorrelation: Double = 0.0,
    val downloadedEncodeProfile: Boolean = false,
    val musicScore: Double = 0.0,
    val speechScore: Double = 0.0,
    val overlappingSpeechAndMusic: Boolean = false,
    val normalizedDiscontinuities: Double = 0.0,
    val consumedLanguageMatch: Boolean = false,
)


object AudioClassificationDecisionTree {
    const val MIN_DURATION_MS = 8_000L
    const val LOOP_CORRELATION_THRESHOLD = 0.85
    const val DISCONTINUITY_THRESHOLD = 0.12

    fun classify(durationMs: Long, signals: AudioSignals): AudioClassification {
        if (durationMs < MIN_DURATION_MS) {
            return AudioClassification(
                AudioCategory.SFX,
                ClassificationConfidence.HEURISTIC_FLAGGED,
            )
        }
        if (signals.fingerprintMatch) {
            return AudioClassification(
                AudioCategory.SHOW_EDIT,
                ClassificationConfidence.FINGERPRINT_CONFIRMED,
            )
        }
        val edit = signals.normalizedDiscontinuities > DISCONTINUITY_THRESHOLD ||
            signals.overlappingSpeechAndMusic
        return AudioClassification(
            category = when {
                edit -> AudioCategory.SHOW_EDIT
                signals.loopBoundaryCorrelation > LOOP_CORRELATION_THRESHOLD -> AudioCategory.SFX
                else -> AudioCategory.MUSIC
            },
            confidence = ClassificationConfidence.HEURISTIC_FLAGGED,
        )
    }
}
