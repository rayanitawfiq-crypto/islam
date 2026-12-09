package com.example.ui.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.qibla.QiblaCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CompassAccuracy { HIGH, MEDIUM, LOW, UNAVAILABLE }

data class QiblaUiState(
    val cityName: String = "Makkah",
    val bearingDegrees: Double = 0.0,
    val distanceKm: Int = 0,
    val headingDegrees: Double = 0.0,
    val deltaDegrees: Double = 0.0,
    val isAligned: Boolean = false,
    val hasMagnetometer: Boolean = true,
    val accuracy: CompassAccuracy = CompassAccuracy.MEDIUM,
    val hapticEnabled: Boolean = true
)

class QiblaViewModel(
    private val appContext: Context,
    private val prefsRepo: UserPreferencesRepository
) : ViewModel(), SensorEventListener {

    private val sensorManager = appContext.getSystemService(SensorManager::class.java)
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val hasCompassHardware: Boolean =
        rotationSensor != null || (accelSensor != null && magSensor != null)

    private val _headingDegrees = MutableStateFlow(0.0)
    private val _accuracy = MutableStateFlow(
        if (hasCompassHardware) CompassAccuracy.MEDIUM else CompassAccuracy.UNAVAILABLE
    )

    private var smoothedAzimuth: Float? = null
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    @Volatile
    private var latestLocation: Pair<Float, Float> = 21.4225f to 39.8262f

    val uiState: StateFlow<QiblaUiState> = combine(
        prefsRepo.preferencesFlow,
        _headingDegrees,
        _accuracy
    ) { prefs, heading, acc ->
        val loc = prefs.selectedLocation
        latestLocation = loc.latitude.toFloat() to loc.longitude.toFloat()
        val bearing = QiblaCalculator.qiblaBearingDegrees(loc.latitude, loc.longitude)
        val distance = QiblaCalculator.distanceToKaabaKm(loc.latitude, loc.longitude)
        val delta = QiblaCalculator.signedDeltaDegrees(heading, bearing)
        QiblaUiState(
            cityName = loc.cityName,
            bearingDegrees = bearing,
            distanceKm = distance,
            headingDegrees = heading,
            deltaDegrees = delta,
            isAligned = kotlin.math.abs(delta) <= 3.0 && hasCompassHardware,
            hasMagnetometer = hasCompassHardware,
            accuracy = acc,
            hapticEnabled = prefs.qiblaHapticEnabled
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        QiblaUiState(hasMagnetometer = hasCompassHardware)
    )

    fun startListening() {
        if (!hasCompassHardware || sensorManager == null) return
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            magSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        }
    }

    fun stopListening() {
        sensorManager?.unregisterListener(this)
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setQiblaHapticEnabled(enabled) }
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                val rotMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotMatrix, orientation)
                val azimuthRad = orientation[0]
                publishAzimuth(Math.toDegrees(azimuthRad.toDouble()).toFloat())
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                hasGravity = true
                computeFallbackOrientation()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                hasGeomagnetic = true
                computeFallbackOrientation()
            }
        }
    }

    private fun computeFallbackOrientation() {
        if (!hasGravity || !hasGeomagnetic) return
        val r = FloatArray(9)
        val i = FloatArray(9)
        if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(r, orientation)
            publishAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
        }
    }

    private fun publishAzimuth(magneticAzimuthDeg: Float) {
        val state = uiState.value
        val loc = latestLocation
        val decl = runCatching {
            GeomagneticField(
                loc.first,
                loc.second,
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)
        val raw = ((magneticAzimuthDeg + decl) % 360f + 360f) % 360f
        val prev = smoothedAzimuth
        val filtered = if (prev == null) {
            raw
        } else {
            var diff = raw - prev
            if (diff > 180f) diff -= 360f
            if (diff < -180f) diff += 360f
            ((prev + 0.18f * diff) % 360f + 360f) % 360f
        }
        smoothedAzimuth = filtered
        _headingDegrees.value = filtered.toDouble()
        if (state.accuracy == CompassAccuracy.UNAVAILABLE) {
            _accuracy.value = CompassAccuracy.MEDIUM
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        _accuracy.value = when (accuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
            SensorManager.SENSOR_STATUS_ACCURACY_LOW,
            SensorManager.SENSOR_STATUS_UNRELIABLE -> CompassAccuracy.LOW
            else -> CompassAccuracy.UNAVAILABLE
        }
    }

    override fun onCleared() {
        stopListening()
        super.onCleared()
    }
}
