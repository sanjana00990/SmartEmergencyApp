package com.smartemergency.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.smartemergency.app.databinding.ActivityLiveTrackingBinding
import com.smartemergency.app.data.FirestoreManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LiveTrackingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLiveTrackingBinding
    private var isSharing = false
    
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var currentAlertId: String? = null
    
    private val locationRequest = LocationRequest.Builder(
        Priority.PRIORITY_HIGH_ACCURACY,
        60_000L // 60 seconds interval to not spam Firebase (as requested)
    ).setMinUpdateDistanceMeters(10f) // minimum 10 meters distance
     .build()

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult) {
            val location = locationResult.lastLocation ?: return
            
            // Update UI
            binding.tvLatitude.text = "%.4f".format(location.latitude)
            binding.tvLongitude.text = "%.4f".format(location.longitude)
            binding.tvAccuracy.text = "± %.0f m".format(location.accuracy)
            binding.tvLastUpdated.text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

            // Update Firebase Firstore sub-collection if alert exists
            currentAlertId?.let { alertId ->
                CoroutineScope(Dispatchers.IO).launch {
                    FirestoreManager.updateLiveTracking(alertId, location.latitude, location.longitude)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLiveTrackingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setupToolbar()
        setupSharingToggle()
    }

    private fun setupToolbar() {
        binding.toolbarTracking.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupSharingToggle() {
        binding.btnToggleSharing.setOnClickListener {
            if (!isSharing) {
                if (checkLocationPermission()) {
                    isSharing = true
                    updateSharingUI()
                    startLocationTracking()
                } else {
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                        1001
                    )
                }
            } else {
                isSharing = false
                updateSharingUI()
                stopLocationTracking()
            }
        }
    }

    private fun checkLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun startLocationTracking() {
        val prefs = getSharedPreferences("smart_emergency_prefs", Context.MODE_PRIVATE)
        val userId = prefs.getString("user_id", java.util.UUID.randomUUID().toString()) ?: "fallback_user"
        prefs.edit().putString("user_id", userId).apply()

        // 1. First create a tracking alert in Firebase
        CoroutineScope(Dispatchers.IO).launch {
            val result = FirestoreManager.createAlert(userId, "tracking", 0.0, 0.0)
            result.onSuccess { alert ->
                currentAlertId = alert.alertId
            }
        }
        
        // 2. Start requesting location updates
        if (checkLocationPermission()) {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        }
    }

    private fun stopLocationTracking() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        currentAlertId = null
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationTracking()
    }

    private fun updateSharingUI() {
        if (isSharing) {
            // Sharing active state
            binding.tvSharingStatus.text = getString(R.string.sharing_location)
            binding.tvSharingStatus.setTextColor(ContextCompat.getColor(this, R.color.safe_green))
            binding.viewSharingDot.setBackgroundResource(R.drawable.bg_dot_active)
            binding.btnToggleSharing.text = getString(R.string.btn_stop_sharing)
            binding.btnToggleSharing.setBackgroundColor(ContextCompat.getColor(this, R.color.sos_red))
            Toast.makeText(this, "Location sharing started", Toast.LENGTH_SHORT).show()
        } else {
            // Sharing inactive state
            binding.tvSharingStatus.text = getString(R.string.not_sharing)
            binding.tvSharingStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            binding.viewSharingDot.setBackgroundResource(R.drawable.bg_dot_inactive)
            binding.btnToggleSharing.text = getString(R.string.btn_start_sharing)
            binding.btnToggleSharing.setBackgroundColor(ContextCompat.getColor(this, R.color.accent))

            // Reset to placeholders
            binding.tvLatitude.text = getString(R.string.placeholder_coord)
            binding.tvLongitude.text = getString(R.string.placeholder_coord)
            binding.tvAccuracy.text = getString(R.string.placeholder_accuracy)
            binding.tvLastUpdated.text = getString(R.string.placeholder_time)

            Toast.makeText(this, "Location sharing stopped", Toast.LENGTH_SHORT).show()
        }
    }
}
