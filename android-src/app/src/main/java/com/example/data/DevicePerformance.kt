package com.example.data

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

enum class GlassDisableReason {
    NONE,
    USER_OFF,
    BATTERY_SAVER,
    LOW_END_DEVICE,
    OLD_ANDROID
}

@Immutable
data class EffectiveGlassState(
    val enabled: Boolean,
    val reason: GlassDisableReason
)

// Minimum device RAM (bytes) required for live blur/lens shaders (~3.6 GB allows 4 GB phones)
private const val MIN_RAM_BYTES_FOR_GLASS = 3_600_000_000L

private fun isLowEndDevice(context: Context): Boolean {
    return try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return false
        if (am.isLowRamDevice) return true
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        memInfo.totalMem in 1L until MIN_RAM_BYTES_FOR_GLASS
    } catch (_: Exception) {
        false
    }
}

private fun isPowerSaveActive(context: Context): Boolean {
    return try {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        pm.isPowerSaveMode
    } catch (_: Exception) {
        false
    }
}

/**
 * Resolves whether live Liquid Glass effects should run based on:
 * user toggle, Android version (API 31+), device RAM tier, and live Battery Saver status.
 */
@Composable
fun rememberEffectiveGlassState(userGlassEnabled: Boolean): EffectiveGlassState {
    val context = LocalContext.current
    val supportsApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val lowEnd = remember(context) { isLowEndDevice(context) }
    var powerSave by remember(context) { mutableStateOf(isPowerSaveActive(context)) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                powerSave = isPowerSaveActive(context)
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    return remember(userGlassEnabled, supportsApi, lowEnd, powerSave) {
        when {
            !userGlassEnabled -> EffectiveGlassState(false, GlassDisableReason.USER_OFF)
            !supportsApi -> EffectiveGlassState(false, GlassDisableReason.OLD_ANDROID)
            lowEnd -> EffectiveGlassState(false, GlassDisableReason.LOW_END_DEVICE)
            powerSave -> EffectiveGlassState(false, GlassDisableReason.BATTERY_SAVER)
            else -> EffectiveGlassState(true, GlassDisableReason.NONE)
        }
    }
}
