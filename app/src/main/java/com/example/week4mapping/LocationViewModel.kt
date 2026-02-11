package com.example.week4mapping

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import org.maplibre.android.geometry.LatLng

class LocationViewModel : ViewModel() {
    private val _gpsLatLng = MutableLiveData<LatLng?>(null)
    val gpsLatLng: LiveData<LatLng?> = _gpsLatLng

    private val _status = MutableLiveData("Waiting for GPS…")
    val status: LiveData<String> = _status

    fun setStatus(s: String) { _status.value = s }
    fun update(lat: Double, lon: Double) { _gpsLatLng.value = LatLng(lat, lon) }
}


