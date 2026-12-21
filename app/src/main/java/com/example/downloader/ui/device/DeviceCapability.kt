package com.example.downloader.ui.device

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings

enum class DeviceTier { LOW, BALANCED, HIGH }

object DeviceCapability {

    fun detect(context: Context): DeviceTier {
        val sdk = Build.VERSION.SDK_INT
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val lowRam = am?.isLowRamDevice == true
        val memoryClass = am?.memoryClass ?: 0
        val cores = Runtime.getRuntime().availableProcessors()

        val low = sdk < 31 || lowRam || memoryClass < 192 || cores < 4
        if (low) return DeviceTier.LOW

        val high = sdk >= 31 && memoryClass >= 384 && cores >= 8
        if (high) return DeviceTier.HIGH

        return DeviceTier.BALANCED
    }

    fun shouldUseHaze(context: Context): Boolean = detect(context) != DeviceTier.LOW

    fun shouldAnimate(context: Context): Boolean = animatorScale(context) > 0f

    fun blurRadiusDp(context: Context): Float = when (detect(context)) {
        DeviceTier.HIGH -> 25f
        DeviceTier.BALANCED -> 15f
        DeviceTier.LOW -> 0f
    }

    fun motionScale(context: Context): Float {
        if (!shouldAnimate(context)) return 0f
        return when (detect(context)) {
            DeviceTier.LOW -> 0.6f
            DeviceTier.BALANCED, DeviceTier.HIGH -> 1.0f
        }
    }

    private fun animatorScale(context: Context): Float = try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    } catch (t: Throwable) {
        1f
    }
}
