package app.lume.launcher

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * The phone's own animation speed (Developer options / accessibility
 * "remove animations"). Every Lume animation is scaled by it, so the launcher
 * moves in step with the rest of the system.
 */
@Composable
fun rememberMotionScale(): Float {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            if (scale <= 0f) 0.01f else scale.coerceIn(0.01f, 10f)
        } catch (_: Exception) {
            1f
        }
    }
}

fun scaled(durationMs: Int, motion: Float): Int =
    (durationMs * motion).toInt().coerceAtLeast(1)
