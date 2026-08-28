package com.verse.music.data.classification

import com.verse.music.domain.model.AudioCategory
import com.verse.music.domain.model.ClassificationConfidence
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioClassificationDecisionTreeTest {
    @Test fun `duration gate wins before every signal`() {
        val result = AudioClassificationDecisionTree.classify(
            7_999,
            AudioSignals(fingerprintMatch = true, overlappingSpeechAndMusic = true),
        )
        assertEquals(AudioCategory.SFX, result.category)
        assertEquals(ClassificationConfidence.HEURISTIC_FLAGGED, result.confidence)
    }

    @Test fun `fingerprint is final for eligible audio`() {
        val result = AudioClassificationDecisionTree.classify(
            8_000,
            AudioSignals(fingerprintMatch = true, loopBoundaryCorrelation = 1.0),
        )
        assertEquals(AudioCategory.SHOW_EDIT, result.category)
        assertEquals(ClassificationConfidence.FINGERPRINT_CONFIRMED, result.confidence)
    }

    @Test fun `show edit signal wins over loop signal`() {
        val result = AudioClassificationDecisionTree.classify(
            60_000,
            AudioSignals(overlappingSpeechAndMusic = true, loopBoundaryCorrelation = 0.99),
        )
        assertEquals(AudioCategory.SHOW_EDIT, result.category)
    }

    @Test fun `loop signal identifies sfx when edit signals are absent`() {
        val result = AudioClassificationDecisionTree.classify(
            60_000,
            AudioSignals(loopBoundaryCorrelation = 0.86),
        )
        assertEquals(AudioCategory.SFX, result.category)
    }

    @Test fun `music is the default`() {
        val result = AudioClassificationDecisionTree.classify(60_000, AudioSignals())
        assertEquals(AudioCategory.MUSIC, result.category)
    }
}
