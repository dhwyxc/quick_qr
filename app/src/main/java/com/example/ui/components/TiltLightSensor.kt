package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.sqrt

/**
 * Normalized 2D light direction driven by the device's gravity/accelerometer sensor.
 * Shifts specular Fresnel highlights smoothly around curved Liquid Glass rims as the user tilts.
 */
@Immutable
data class TiltLightVector(
    val x: Float = -0.58f,
    val y: Float = -0.81f
)

val LocalTiltLightVector = staticCompositionLocalOf { TiltLightVector() }

/**
 * Lifecycle-aware zero-permission gravity/accelerometer observer with low-pass smoothing.
 * Automatically unregisters in ON_PAUSE to preserve battery.
 */
@Composable
fun rememberTiltLightVector(): State<TiltLightVector> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lightState = remember { mutableStateOf(TiltLightVector()) }

    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            onDispose { }
        } else {
            var smoothX = -0.58f
            var smoothY = -0.81f
            val alpha = 0.14f

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val gx = event.values.getOrNull(0) ?: return
                    val gy = event.values.getOrNull(1) ?: return

                    // Combine gentle default top-left ambient key light with device tilt
                    val rawX = (-0.42f - (gx / 9.81f) * 0.85f).coerceIn(-1f, 1f)
                    val rawY = (-0.62f + ((gy - 4.5f) / 9.81f) * 0.85f).coerceIn(-1f, 1f)

                    smoothX += (rawX - smoothX) * alpha
                    smoothY += (rawY - smoothY) * alpha

                    val len = sqrt(smoothX * smoothX + smoothY * smoothY).coerceAtLeast(0.001f)
                    val nx = smoothX / len
                    val ny = smoothY / len

                    val prev = lightState.value
                    if (kotlin.math.abs(nx - prev.x) > 0.006f || kotlin.math.abs(ny - prev.y) > 0.006f) {
                        lightState.value = TiltLightVector(nx, ny)
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            fun register() {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }

            fun unregister() {
                sensorManager.unregisterListener(listener)
            }

            val lifecycleObserver = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> register()
                    Lifecycle.Event.ON_PAUSE -> unregister()
                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                register()
            }

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                unregister()
            }
        }
    }

    return lightState
}

@Composable
fun ProvideTiltLightSensor(content: @Composable () -> Unit) {
    val tiltLight = rememberTiltLightVector()
    CompositionLocalProvider(LocalTiltLightVector provides tiltLight.value) {
        content()
    }
}
