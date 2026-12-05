package com.alnoor.bookapp.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Reliable hardware linear-motor haptic utility.
 *
 * On devices such as Nothing OS / OxygenOS / One UI where Compose's `HapticFeedbackType.TextHandleMove`
 * or `View.performHapticFeedback(CLOCK_TICK)` can be muted or filtered by system settings, invoking
 * `Vibrator` with predefined crisp `VibrationEffect` waveforms (`EFFECT_CLICK`, `EFFECT_TICK`,
 * `EFFECT_HEAVY_CLICK`) guarantees clean, instantaneous physical tactile feedback on every tap and tab switch.
 */
object QafHaptics {

    @Suppress("DEPRECATION")
    private fun getVibrator(context: Context): Vibrator? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    private fun vibrateEffect(
        context: Context,
        view: View?,
        predefinedEffectId: Int,
        fallbackDurationMs: Long,
        fallbackAmplitude: Int,
        viewFallbackConstant: Int,
    ) {
        val vibrated = runCatching {
            val vibrator = getVibrator(context)
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vibrator.vibrate(VibrationEffect.createPredefined(predefinedEffectId))
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(fallbackDurationMs, fallbackAmplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(fallbackDurationMs)
                }
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!vibrated) {
            runCatching { view?.performHapticFeedback(viewFallbackConstant) }
        }
    }

    /** Crisp mechanical click for navbar tab taps & tab crossings during scrub. */
    fun navClick(context: Context, view: View? = null) {
        vibrateEffect(
            context = context,
            view = view,
            predefinedEffectId = VibrationEffect.EFFECT_CLICK,
            fallbackDurationMs = 16L,
            fallbackAmplitude = 185,
            viewFallbackConstant = HapticFeedbackConstants.KEYBOARD_TAP,
        )
    }

    /** Slightly firmer click when engaging hold-to-scrub on the floating dock. */
    fun navHold(context: Context, view: View? = null) {
        vibrateEffect(
            context = context,
            view = view,
            predefinedEffectId = VibrationEffect.EFFECT_HEAVY_CLICK,
            fallbackDurationMs = 24L,
            fallbackAmplitude = 230,
            viewFallbackConstant = HapticFeedbackConstants.LONG_PRESS,
        )
    }

    /** Subtle precision tick for toggles, chips, sliders, and sidebar rows. */
    fun tick(context: Context, view: View? = null) {
        vibrateEffect(
            context = context,
            view = view,
            predefinedEffectId = VibrationEffect.EFFECT_TICK,
            fallbackDurationMs = 10L,
            fallbackAmplitude = 135,
            viewFallbackConstant = HapticFeedbackConstants.CLOCK_TICK,
        )
    }
}
