package com.example.finmaze.ui.arnav

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finmaze.data.location.PlayerLocationProvider
import com.example.finmaze.data.sensor.OrientationProvider
import com.example.finmaze.domain.model.MissionPart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArNavUiState(
    val arrowRotationDeg: Float = 0f,
    val distanceMeters: Float? = null,
    val hasArrived: Boolean = false,
)

class ArNavViewModel(
    private val part: MissionPart,
    private val locationProvider: PlayerLocationProvider,
    private val orientationProvider: OrientationProvider,
    private val arrivalDetector: ArrivalDetector = ArrivalDetector(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArNavUiState())
    val uiState: StateFlow<ArNavUiState> = _uiState.asStateFlow()

    private var latestAzimuthDeg = 0f
    private var latestBearingDeg = 0f

    init {
        viewModelScope.launch {
            orientationProvider.azimuthDegrees().collect { azimuth ->
                latestAzimuthDeg = azimuth
                recomputeRotation()
            }
        }
        viewModelScope.launch {
            locationProvider.observeLocationUpdates().collect { location -> onLocationUpdate(location) }
        }
    }

    private fun onLocationUpdate(location: Location) {
        val target = Location("target").apply {
            latitude = part.latitude
            longitude = part.longitude
        }
        latestBearingDeg = location.bearingTo(target)
        val distance = location.distanceTo(target)
        recomputeRotation()
        val arrived = arrivalDetector.onDistanceReading(distance)
        _uiState.update { it.copy(distanceMeters = distance, hasArrived = arrived) }
    }

    private fun recomputeRotation() {
        val targetRotation = BearingCalculator.rotationForArrow(latestAzimuthDeg, latestBearingDeg)
        _uiState.update { it.copy(arrowRotationDeg = BearingCalculator.smooth(it.arrowRotationDeg, targetRotation)) }
    }

    fun simulateArrival() {
        arrivalDetector.forceArrive()
        _uiState.update { it.copy(hasArrived = true) }
    }
}
