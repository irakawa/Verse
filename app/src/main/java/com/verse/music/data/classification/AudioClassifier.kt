package com.verse.music.data.classification

import com.verse.music.data.local.ScannedTrack
import javax.inject.Inject
import javax.inject.Singleton





@Singleton
class AudioClassifier @Inject constructor(
    private val fingerprintMatcher: OstFingerprintMatcher,
    private val signalAnalyzer: AudioSignalAnalyzer,
) {
    fun classify(track: ScannedTrack): AudioClassification {
        if (track.durationMs < AudioClassificationDecisionTree.MIN_DURATION_MS) {
            return AudioClassificationDecisionTree.classify(track.durationMs, AudioSignals())
        }

        val metadataHint = MetadataEditDetector.matches(track.title, track.artist, track.album)
        val fingerprint = fingerprintMatcher.matches(track.filePath, prioritize = metadataHint)
        if (fingerprint) {
            return AudioClassificationDecisionTree.classify(
                track.durationMs,
                AudioSignals(fingerprintMatch = true),
            )
        }

        return AudioClassificationDecisionTree.classify(
            track.durationMs,
            signalAnalyzer.analyze(track.filePath),
        )
    }
}
fun interface OstFingerprintMatcher {
    fun matches(filePath: String, prioritize: Boolean): Boolean
}

fun interface AudioSignalAnalyzer {
    fun analyze(filePath: String): AudioSignals
}

object MetadataEditDetector {
    private val keywords = Regex(
        "(?:\\bamv\\b|\\bedit\\b|capcut|anime|soundtrack|ost|movie|film|dizi)",
        RegexOption.IGNORE_CASE,
    )

    fun matches(vararg values: String): Boolean = values.any(keywords::containsMatchIn)
}
