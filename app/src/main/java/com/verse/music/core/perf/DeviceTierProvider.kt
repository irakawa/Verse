package com.verse.music.core.perf

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceTierProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val profile: PerfProfile by lazy { PerfProfile.forTier(computeTier()) }

    private fun computeTier(): PerfTier {
        val am = context.getSystemService<ActivityManager>() ?: return PerfTier.LOW
        if (am.isLowRamDevice) return PerfTier.LOW

        val memInfo = ActivityManager.MemoryInfo().also(am::getMemoryInfo)
        val totalGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)

        return when {

            Build.VERSION.SDK_INT >= 31 && totalGb >= 5.5 -> PerfTier.HIGH

            Build.VERSION.SDK_INT >= 29 && totalGb >= 3.5 -> PerfTier.MID
            else -> PerfTier.LOW
        }
    }
}
