package com.example.week4mapping

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.Style
import org.ramani.compose.CameraPosition
import org.ramani.compose.Circle
import org.ramani.compose.MapLibre
import org.ramani.compose.Polygon
import org.ramani.compose.Polyline

class MainActivity : ComponentActivity() {

    private val styleBuilder: Style.Builder =
        Style.Builder().fromUri("https://tiles.openfreemap.org/styles/bright")

    private val gpsVm: LocationViewModel by viewModels()
    private lateinit var locationManager: LocationManager

    private val listener = LocationListener { loc: Location ->
        gpsVm.update(loc.latitude, loc.longitude)
    }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startLocationUpdates()
            else gpsVm.setStatus("Location permission denied.")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Week4App(
                        gpsVm = gpsVm,
                        onRequestGps = { ensurePermissionAndStartGps() },
                        styleBuilder = styleBuilder
                    )
                }
            }
        }
    }

    private fun ensurePermissionAndStartGps() {
        val perm = Manifest.permission.ACCESS_FINE_LOCATION
        when {
            ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED -> startLocationUpdates()
            else -> permissionLauncher.launch(perm)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        gpsVm.setStatus("Listening for location updates…")

        val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val netEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        when {
            gpsEnabled -> {
                gpsVm.setStatus("Using GPS provider")
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    0f,
                    listener
                )
            }

            netEnabled -> {
                gpsVm.setStatus("Using Network provider")
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    1000L,
                    0f,
                    listener
                )
            }

            else -> gpsVm.setStatus("No provider enabled (turn Location on).")
        }
    }

    override fun onStop() {
        super.onStop()
        if (::locationManager.isInitialized) locationManager.removeUpdates(listener)
    }
}

@Composable
fun Week4App(
    gpsVm: LocationViewModel,
    onRequestGps: () -> Unit,
    styleBuilder: Style.Builder
) {
    var screen by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { screen = 0 }, modifier = Modifier.weight(1f)) { Text("Top") }
            Button(onClick = { screen = 1 }, modifier = Modifier.weight(1f)) { Text("Bottom") }
            Button(
                onClick = { screen = 2; onRequestGps() },
                modifier = Modifier.weight(1f)
            ) { Text("GPS") }
        }

        when (screen) {
            0 -> ManualMapTopControlsIntended(styleBuilder)
            1 -> ManualMapBottomControls(styleBuilder)
            else -> GpsMapWithShapes(gpsVm, styleBuilder)
        }
    }
}

@Composable
fun ManualMapTopControlsIntended(styleBuilder: Style.Builder) {
    var latText by rememberSaveable { mutableStateOf("50.902614") }
    var lonText by rememberSaveable { mutableStateOf("-1.404464") }

    var currentPosition by rememberSaveable { mutableStateOf(LatLng(50.902614, -1.404464)) }
    var cameraPosition by rememberSaveable {
        mutableStateOf(CameraPosition(target = currentPosition, zoom = 14.0))
    }

    LaunchedEffect(currentPosition) {
        cameraPosition = CameraPosition(target = currentPosition, zoom = cameraPosition.zoom)
    }

    Box(Modifier.fillMaxSize()) {

        MapLibre(
            modifier = Modifier.fillMaxSize(),
            styleBuilder = styleBuilder,
            cameraPosition = cameraPosition
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .zIndex(2f)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = latText,
                onValueChange = { latText = it },
                label = { Text("Latitude") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = lonText,
                onValueChange = { lonText = it },
                label = { Text("Longitude") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    if (lat != null && lon != null) currentPosition = LatLng(lat, lon)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Go!") }
        }
    }
}

@Composable
fun ManualMapBottomControls(styleBuilder: Style.Builder) {
    val southampton = LatLng(50.902614, -1.404464)
    val newYork = LatLng(40.75, -74.0)
    val homeTown = LatLng(0.0, 0.0) // TODO: set to your hometown

    var latText by rememberSaveable { mutableStateOf(southampton.latitude.toString()) }
    var lonText by rememberSaveable { mutableStateOf(southampton.longitude.toString()) }

    var currentPosition by rememberSaveable { mutableStateOf(southampton) }
    var cameraPosition by rememberSaveable {
        mutableStateOf(CameraPosition(target = currentPosition, zoom = 14.0))
    }

    LaunchedEffect(currentPosition) {
        cameraPosition = CameraPosition(target = currentPosition, zoom = cameraPosition.zoom)
    }

    Box(Modifier.fillMaxSize()) {

        MapLibre(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 104.dp),
            styleBuilder = styleBuilder,
            cameraPosition = cameraPosition
        )

        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(8.dp)
                .zIndex(2f),
            tonalElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        latText = southampton.latitude.toString()
                        lonText = southampton.longitude.toString()
                        currentPosition = southampton
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("City") }

                Button(
                    onClick = {
                        latText = newYork.latitude.toString()
                        lonText = newYork.longitude.toString()
                        currentPosition = newYork
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("NY") }

                Button(
                    onClick = {
                        latText = homeTown.latitude.toString()
                        lonText = homeTown.longitude.toString()
                        currentPosition = homeTown
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Home") }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(8.dp)
                .zIndex(2f),
            tonalElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text("Lat") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = lonText,
                    onValueChange = { lonText = it },
                    label = { Text("Lon") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = {
                        val lat = latText.toDoubleOrNull()
                        val lon = lonText.toDoubleOrNull()
                        if (lat != null && lon != null) currentPosition = LatLng(lat, lon)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Go") }
            }
        }
    }
}

@Composable
fun GpsMapWithShapes(gpsVm: LocationViewModel, styleBuilder: Style.Builder) {
    val gpsLatLng by gpsVm.gpsLatLng.observeAsState(null)
    val status by gpsVm.status.observeAsState("")

    val uni = LatLng(50.9079, -1.4015)
    var circleCenter by rememberSaveable { mutableStateOf(uni) }

    val target = gpsLatLng ?: uni
    var cam by rememberSaveable { mutableStateOf(CameraPosition(target = target, zoom = 15.0)) }

    LaunchedEffect(target) {
        cam = CameraPosition(target = target, zoom = cam.zoom)
    }

    val saintsPoly = listOf(
        LatLng(50.9063, -1.3914),
        LatLng(50.9063, -1.3905),
        LatLng(50.9053, -1.3905),
        LatLng(50.9053, -1.3914),
    )

    val routeToStation = listOf(
        LatLng(50.9079, -1.4015),
        LatLng(50.9071, -1.4015),
        LatLng(50.9069, -1.4047),
        LatLng(50.9073, -1.4077),
        LatLng(50.9081, -1.4134),
    )

    Box(Modifier.fillMaxSize()) {
        MapLibre(
            modifier = Modifier.fillMaxSize(),
            styleBuilder = styleBuilder,
            cameraPosition = cam
        ) {
            Circle(
                center = circleCenter,
                radius = 100f,
                color = "Red",
                isDraggable = true,
                onCenterDragged = { newCenter -> circleCenter = newCenter }
            )

            Polygon(
                vertices = saintsPoly,
                fillColor = "Green",
                opacity = 0.5f,
                borderWidth = 2f
            )

            Polyline(
                points = routeToStation,
                color = "Blue",
                lineWidth = 3f
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(8.dp),
            tonalElevation = 2.dp
        ) {
            Text(
                text = if (gpsLatLng == null) status
                else "GPS: ${gpsLatLng!!.latitude}, ${gpsLatLng!!.longitude}",
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}


