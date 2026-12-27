package app.lightsky.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest

private const val TiltRange = 0.42f
private const val TiltStep = 0.02f
private const val RestSpeed = 0.02f

class tiltFilter {
    private var rest: Offset? = null

    fun Next(x: Float, y: Float, rotation: Int): Offset {
        val up = when (rotation) {
            Surface.ROTATION_90 -> Offset(-y, x)
            Surface.ROTATION_180 -> Offset(-x, -y)
            Surface.ROTATION_270 -> Offset(y, -x)
            else -> Offset(x, y)
        } / SensorManager.GRAVITY_EARTH
        val from = rest ?: up
        rest = from + (up - from) * RestSpeed
        return Offset(Step(from.x - up.x), Step(from.y - up.y))
    }

    private fun Step(change: Float) = ((change / TiltRange).coerceIn(-1f, 1f) / TiltStep).roundToInt() * TiltStep
}

@Composable
fun rememberTilt(active: Boolean): () -> Offset {
    val context = LocalContext.current
    val target = remember { mutableStateOf(Offset.Zero) }
    val tilt = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    LaunchedEffect(tilt) { snapshotFlow { target.value }.collectLatest { tilt.animateTo(it, spring(1f, 200f)) } }
    LifecycleResumeEffect(active) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val sensor = if (active) sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
        val rotation = ContextCompat.getDisplayOrDefault(context).rotation
        val filter = tiltFilter()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                target.value = filter.Next(event.values[0], event.values[1], rotation)
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        if (sensor != null) sensors?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onPauseOrDispose {
            sensors?.unregisterListener(listener)
            target.value = Offset.Zero
        }
    }
    return remember(tilt) { { tilt.value } }
}
