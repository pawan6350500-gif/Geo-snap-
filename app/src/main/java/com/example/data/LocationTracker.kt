package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.LocationData
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

class LocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _locationData = MutableStateFlow(LocationData())
    val locationData: StateFlow<LocationData> = _locationData.asStateFlow()

    private var isLocationStarted = false
    private var isCompassStarted = false
    private var lastGeocodedLocation: Location? = null
    private var lastGeocodedTimeMs: Long = 0L

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false
    private var smoothedHeading: Float? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            handleNewLocation(location)
        }
    }

    private val compassListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val rawDegrees: Float? = when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    val rotMatrix = FloatArray(9)
                    val orientation = FloatArray(3)
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    SensorManager.getOrientation(rotMatrix, orientation)
                    val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    (deg + 360f) % 360f
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    System.arraycopy(event.values, 0, gravity, 0, 3)
                    hasGravity = true
                    computeFallbackAzimuth()
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                    hasGeomagnetic = true
                    computeFallbackAzimuth()
                }
                else -> null
            }

            if (rawDegrees != null && !rawDegrees.isNaN()) {
                val prev = smoothedHeading
                val next = if (prev == null) {
                    rawDegrees
                } else {
                    var delta = rawDegrees - prev
                    if (delta > 180f) delta -= 360f
                    if (delta < -180f) delta += 360f
                    (prev + delta * 0.18f + 360f) % 360f
                }
                smoothedHeading = next
                val cardinal = toCardinal(next)
                _locationData.update { current ->
                    if (current.compassDegrees != null &&
                        kotlin.math.abs(current.compassDegrees - next) < 1.5f
                    ) {
                        current
                    } else {
                        current.copy(
                            compassDegrees = next,
                            compassCardinal = cardinal,
                        )
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private fun computeFallbackAzimuth(): Float? {
        if (!hasGravity || !hasGeomagnetic) return null
        val r = FloatArray(9)
        val i = FloatArray(9)
        if (!SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) return null
        val orientation = FloatArray(3)
        SensorManager.getOrientation(r, orientation)
        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
        return (deg + 360f) % 360f
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun start() {
        startCompass()
        val permitted = hasLocationPermission()
        _locationData.update { it.copy(hasPermission = permitted, isSearching = permitted && !it.isLocated) }
        if (!permitted) return
        if (isLocationStarted) return
        isLocationStarted = true

        fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
            if (lastLoc != null) {
                handleNewLocation(lastLoc)
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4_000L)
            .setMinUpdateIntervalMillis(2_000L)
            .setMaxUpdateDelayMillis(6_000L)
            .build()

        fusedClient.requestLocationUpdates(
            request,
            locationCallback,
            Looper.getMainLooper(),
        )
    }

    @SuppressLint("MissingPermission")
    fun refreshNow() {
        val permitted = hasLocationPermission()
        _locationData.update { it.copy(hasPermission = permitted, isSearching = permitted) }
        if (!permitted) return

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    lastGeocodedLocation = null
                    handleNewLocation(loc)
                } else {
                    _locationData.update { it.copy(isSearching = false) }
                }
            }
            .addOnFailureListener {
                _locationData.update { it.copy(isSearching = false) }
            }
    }

    private fun startCompass() {
        if (isCompassStarted) return
        val sm = sensorManager ?: return
        val rotationVector = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotationVector != null) {
            sm.registerListener(compassListener, rotationVector, SensorManager.SENSOR_DELAY_UI)
            isCompassStarted = true
        } else {
            val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            if (accel != null && magnet != null) {
                sm.registerListener(compassListener, accel, SensorManager.SENSOR_DELAY_UI)
                sm.registerListener(compassListener, magnet, SensorManager.SENSOR_DELAY_UI)
                isCompassStarted = true
            }
        }
    }

    fun stop() {
        if (isLocationStarted) {
            fusedClient.removeLocationUpdates(locationCallback)
            isLocationStarted = false
        }
        if (isCompassStarted) {
            sensorManager?.unregisterListener(compassListener)
            isCompassStarted = false
        }
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun handleNewLocation(location: Location) {
        _locationData.update { current ->
            current.copy(
                latitude = location.latitude,
                longitude = location.longitude,
                altitudeMeters = if (location.hasAltitude()) location.altitude else current.altitudeMeters,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else current.accuracyMeters,
                isLocated = true,
                isSearching = false,
                hasPermission = true,
            )
        }

        val now = System.currentTimeMillis()
        val prev = lastGeocodedLocation
        val movedMeters = prev?.distanceTo(location) ?: Float.MAX_VALUE
        val shouldGeocode = prev == null ||
            movedMeters > 18f ||
            (_locationData.value.fullAddress.isBlank() && now - lastGeocodedTimeMs > 12_000L)

        if (shouldGeocode && Geocoder.isPresent()) {
            lastGeocodedLocation = location
            lastGeocodedTimeMs = now
            reverseGeocode(location.latitude, location.longitude)
        }
    }

    private fun reverseGeocode(latitude: Double, longitude: Double) {
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                    val first = addresses.firstOrNull() ?: return@getFromLocation
                    applyAddress(first)
                }
            } catch (_: Exception) {
                // Keep coordinates even if Geocoder service is unavailable offline
            }
        } else {
            scope.launch {
                val address = withContext(Dispatchers.IO) {
                    try {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                    } catch (_: Exception) {
                        null
                    }
                }
                if (address != null) {
                    applyAddress(address)
                }
            }
        }
    }

    private fun applyAddress(address: Address) {
        val streetParts = listOfNotNull(
            address.featureName?.takeIf { it != address.locality && it != address.subLocality },
            address.thoroughfare,
            address.subLocality,
        ).distinct().filter { it.isNotBlank() }

        val streetLine = streetParts.joinToString(", ")
        val city = address.locality ?: address.subAdminArea ?: address.subLocality ?: ""
        val state = address.adminArea ?: ""
        val country = address.countryName ?: ""
        val postal = address.postalCode ?: ""
        val fullLine = address.getAddressLine(0)
            ?: listOf(streetLine, city, state, postal, country)
                .filter { it.isNotBlank() }
                .joinToString(", ")

        _locationData.update { current ->
            current.copy(
                streetLine = streetLine,
                city = city,
                state = state,
                country = country,
                postalCode = postal,
                fullAddress = fullLine,
            )
        }
    }

    private fun toCardinal(degrees: Float): String {
        val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = (((degrees % 360f) + 360f) % 360f / 45f).roundToInt() % 8
        return directions[index]
    }
}
