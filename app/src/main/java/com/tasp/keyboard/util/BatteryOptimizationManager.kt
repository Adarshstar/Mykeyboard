package com.tasp.keyboard.util

import android.content.Context
import android.os.PowerManager

/**
 * Battery Optimization Manager - minimize keyboard battery impact.
 *
 * Provides power-aware settings: reduce haptics, lower polling frequency,
 * disable animations when battery is low, and optimize background sync.
 */
class BatteryOptimizationManager(private val context: Context) {

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    private var powerSaveModeEnabled = false
    private var reduceHapticsOnLowBattery = true
    private var reduceAnimationsOnLowBattery = true
    private var lowBatteryThreshold = 15 // percent

    fun isPowerSaveModeEnabled(): Boolean = powerSaveModeEnabled
    fun setPowerSaveModeEnabled(enabled: Boolean) { powerSaveModeEnabled = enabled }

    fun isReduceHapticsOnLowBattery(): Boolean = reduceHapticsOnLowBattery
    fun setReduceHapticsOnLowBattery(enabled: Boolean) { reduceHapticsOnLowBattery = enabled }

    fun isReduceAnimationsOnLowBattery(): Boolean = reduceAnimationsOnLowBattery
    fun setReduceAnimationsOnLowBattery(enabled: Boolean) { reduceAnimationsOnLowBattery = enabled }

    fun getLowBatteryThreshold(): Int = lowBatteryThreshold
    fun setLowBatteryThreshold(percent: Int) { lowBatteryThreshold = percent.coerceIn(5, 50) }

    /**
     * Check if device is in battery saver mode.
     */
    fun isBatterySaverActive(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            powerManager.isPowerSaveMode
        } else {
            false
        }
    }

    /**
     * Get current battery level (0-100).
     * Note: This is a simplified version; real implementation would use BatteryManager.
     */
    fun getBatteryLevel(): Int {
        // Simplified - real implementation would register a BatteryManager receiver
        return 100
    }

    /**
     * Check if battery is low (below threshold).
     */
    fun isBatteryLow(): Boolean {
        return getBatteryLevel() <= lowBatteryThreshold || isBatterySaverActive()
    }

    /**
     * Get recommended haptic intensity based on battery state.
     */
    fun getRecommendedHapticIntensity(): Float {
        return if (isBatteryLow() && reduceHapticsOnLowBattery) 0.3f else 1.0f
    }

    /**
     * Get recommended animation scale based on battery state.
     */
    fun getRecommendedAnimationScale(): Float {
        return if (isBatteryLow() && reduceAnimationsOnLowBattery) 0.5f else 1.0f
    }

    companion object {
        @Volatile
        private var instance: BatteryOptimizationManager? = null

        fun getInstance(context: Context): BatteryOptimizationManager {
            return instance ?: synchronized(this) {
                instance ?: BatteryOptimizationManager(context).also { instance = it }
            }
        }
    }
}
