package id.gulamacro.plugins

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SystemVibrator(context: Context) {

    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }

    /** [usage] is one of the AudioAttributes.USAGE_ constants. */
    @Suppress("DEPRECATION") // The replacement, VibrationAttributes.createForUsage, needs Android 13.
    fun vibrate(millis: Long, usage: Int) = vibrator.vibrate(
        VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE),
        AudioAttributes.Builder().setUsage(usage).build(),
    )
}
