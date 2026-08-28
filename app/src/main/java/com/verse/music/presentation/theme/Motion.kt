package com.verse.music.presentation.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring







object VerseMotion {






    fun <T> springBouncy(): SpringSpec<T> =
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)


    fun <T> springSoft(): SpringSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = 150f)


    fun <T> springSnappy(): SpringSpec<T> =
        spring(dampingRatio = 0.82f, stiffness = 280f)


    val SpringEase = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)


    val EmphasizedEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)


    val InOutEase = CubicBezierEasing(0.87f, 0f, 0.13f, 1f)


    val StandardEase = EmphasizedEase

    const val FastDurationMs = 150
    const val StandardDurationMs = 300
    const val EmphasizedDurationMs = 500
    const val RevealDurationMs = 650


    const val RevealFadeMs = 480


    const val StaggerMs = 80


    const val LyricsAutoScrollResumeMs = 3_000L
}
