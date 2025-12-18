package com.example.configuracion

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

data class LocationData(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val altitude: Double = 0.0
)

@Composable
fun LocationMapView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var locationData by remember { mutableStateOf<LocationData?>(null) }
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var hasLocationPermission by remember { mutableStateOf(false) }
    
    // Verificar permisos
    LaunchedEffect(Unit) {
        hasLocationPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        
        // Si no hay permisos, usar ubicación por defecto (para el simulador)
        if (!hasLocationPermission) {
            locationData = LocationData(
                latitude = 40.7128, // Nueva York
                longitude = -74.0060,
                altitude = 10.0
            )
        }
    }
    
    // Obtener ubicación cuando se tengan permisos
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            getLocation(context) { location ->
                locationData = location
                // Actualizar el mapa cuando cambie la ubicación
                mapView?.getMapAsync { map ->
                    val latLng = LatLng(location.latitude, location.longitude)
                    map.clear()
                    map.addMarker(
                        MarkerOptions()
                            .position(latLng)
                            .title("Mi Ubicación")
                    )
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
                }
            }
        }
    }
    
    // Actualizar el mapa cuando cambie locationData
    LaunchedEffect(locationData) {
        locationData?.let { loc ->
            mapView?.getMapAsync { map ->
                val latLng = LatLng(loc.latitude, loc.longitude)
                map.clear()
                map.addMarker(
                    MarkerOptions()
                        .position(latLng)
                        .title("Mi Ubicación")
                )
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
            }
        }
    }
    
    val currentLocation = locationData ?: LocationData(
        latitude = 40.7128,
        longitude = -74.0060,
        altitude = 10.0
    )
    
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Ubicación del Dispositivo",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            // Información de ubicación
            Column(
                modifier = Modifier.padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Latitud: ${String.format("%.6f", currentLocation.latitude)}",
                    fontSize = 14.sp
                )
                Text(
                    text = "Longitud: ${String.format("%.6f", currentLocation.longitude)}",
                    fontSize = 14.sp
                )
                Text(
                    text = "Altitud: ${String.format("%.2f", currentLocation.altitude)} m",
                    fontSize = 14.sp
                )
            }
            
            // Mapa
            var mapViewRemember by remember { mutableStateOf<MapView?>(null) }
            
            AndroidView(
                factory = { ctx ->
                    MapView(ctx).apply {
                        onCreate(null)
                        onStart()
                        onResume()
                        mapViewRemember = this
                        mapView = this
                        getMapAsync { map ->
                            map.uiSettings.isZoomControlsEnabled = true
                            map.uiSettings.isMyLocationButtonEnabled = false
                            
                            val location = LatLng(currentLocation.latitude, currentLocation.longitude)
                            map.addMarker(
                                MarkerOptions()
                                    .position(location)
                                    .title("Mi Ubicación")
                            )
                            map.moveCamera(CameraUpdateFactory.newLatLngZoom(location, 15f))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )
            
            DisposableEffect(mapViewRemember) {
                onDispose {
                    mapViewRemember?.onPause()
                    mapViewRemember?.onDestroy()
                }
            }
        }
    }
}

fun getLocation(context: Context, onLocationUpdate: (LocationData) -> Unit) {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    
    val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            onLocationUpdate(
                LocationData(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    altitude = location.altitude
                )
            )
        }
        
        override fun onStatusChanged(provider: String, status: Int, extras: android.os.Bundle) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }
    
    val hasPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    
    if (hasPermission) {
        // Intentar obtener última ubicación conocida
        try {
            val lastKnownLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            
            if (lastKnownLocation != null) {
                onLocationUpdate(
                    LocationData(
                        latitude = lastKnownLocation.latitude,
                        longitude = lastKnownLocation.longitude,
                        altitude = lastKnownLocation.altitude
                    )
                )
            }
            
            // Solicitar actualizaciones de ubicación
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000L,
                1f,
                locationListener
            )
        } catch (e: SecurityException) {
            // Sin permisos
        }
    }
}

