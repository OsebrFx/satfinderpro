package com.example.satfinderpro.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.satfinderpro.R
import com.example.satfinderpro.databinding.ActivityMainBinding
import com.example.satfinderpro.data.entity.AlignmentHistory
import com.example.satfinderpro.data.model.Satellite
import com.example.satfinderpro.data.repository.AlignmentHistoryRepository
import com.example.satfinderpro.ui.auth.LoginActivity
import com.example.satfinderpro.ui.history.HistoryActivity
import com.example.satfinderpro.ui.view.Compass3DView
import com.example.satfinderpro.ui.view.DirectionalGuidanceView
import com.example.satfinderpro.utils.FeedbackManager
import com.example.satfinderpro.utils.SatelliteCalculator
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * MainActivity - SatFinder Pro
 * Professional satellite alignment tool with premium UX.
 * Production-ready for Google Play Store.
 */
class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var sensorManager: SensorManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var feedbackManager: FeedbackManager
    private lateinit var historyRepository: AlignmentHistoryRepository
    private lateinit var vibrator: Vibrator

    private var accelerometer: Sensor? = null
    private var magnetometer: Sensor? = null

    private var currentLocation: Location? = null
    private var selectedSatellite: Satellite? = null
    private var currentAlignment: SatelliteCalculator.AlignmentData? = null

    private var lastAccelerometer = FloatArray(3)
    private var lastMagnetometer = FloatArray(3)
    private var lastAccelerometerSet = false
    private var lastMagnetometerSet = false
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    // Stabilization variables
    private var currentAzimuth = 0f
    private var currentPitch = 0f
    private var targetAzimuth = 0f
    private var targetPitch = 0f
    private var lastAzimuthUpdate = 0L
    private val AZIMUTH_UPDATE_INTERVAL = 50L // 50ms between updates

    private var previousAlignmentQuality = 0f
    private var lastFeedbackTime = 0L
    private var wasAligned = false

    private val handler = Handler(Looper.getMainLooper())
    private var stabilizationRunnable: Runnable? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { location ->
                currentLocation = location
                updateLocationUI(location)
                calculateAlignment()
            }
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        when {
            permissions[Manifest.permission.CAMERA] == true &&
                    permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true -> {
                startCamera()
                startLocationUpdates()
            }
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true -> {
                startLocationUpdates()
            }
            permissions[Manifest.permission.CAMERA] == true -> {
                startCamera()
            }
            else -> {
                showToast(getString(R.string.permission_required))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

        initComponents()
        setupUI()
        startStabilizationLoop()
        checkGPSStatus()
        checkPermissions()
    }

    private fun initComponents() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        cameraExecutor = Executors.newSingleThreadExecutor()
        feedbackManager = FeedbackManager(this)
        historyRepository = AlignmentHistoryRepository(this)
    }

    private fun startStabilizationLoop() {
        stabilizationRunnable = object : Runnable {
            override fun run() {
                val smoothFactor = 0.12f // Optimized for stability and responsiveness
                currentAzimuth = smoothAngle(currentAzimuth, targetAzimuth, smoothFactor)
                currentPitch = smoothValue(currentPitch, targetPitch, smoothFactor)

                // Update compass
                binding.compassView.setCurrentDirection(currentAzimuth, currentPitch)
                
                // Update guidance system
                updateGuidanceSystem()
                
                // Update UI elements
                updateSaveButton()
                checkAlignmentFeedback()

                handler.postDelayed(this, 16) // 60 FPS
            }
        }
        handler.post(stabilizationRunnable!!)
    }

    private fun setupUI() {
        setupSatelliteSpinner()
        setupButtons()
        setupGuidanceText()
    }

    private fun setupSatelliteSpinner() {
        val satellites = Satellite.getPredefinedSatellites()
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            satellites.map { "${it.name} (${it.longitude}°${if (it.isEast) "E" else "W"})" }
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerSatellite.adapter = adapter

        binding.spinnerSatellite.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    selectedSatellite = satellites[position]
                    showLoadingState(true)
                    calculateAlignment()
                    showLoadingState(false)
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            }
    }

    private fun setupButtons() {
        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.logout)
                .setMessage("Voulez-vous vraiment vous déconnecter ?")
                .setPositiveButton(R.string.yes) { _, _ ->
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton(R.string.no, null)
                .show()
        }

        binding.btnSaveAlignment.setOnClickListener {
            saveCurrentAlignment()
        }
    }

    private fun setupGuidanceText() {
        binding.tvGuidanceText.text = getString(R.string.guidance_searching)
    }

    /**
     * Update the directional guidance system with arrow indicators
     */
    private fun updateGuidanceSystem() {
        val guidance = binding.compassView.getDirectionalGuidance()
        
        val horizontalDir = when (guidance.horizontalDirection) {
            Compass3DView.HorizontalDirection.LEFT -> DirectionalGuidanceView.Direction.LEFT
            Compass3DView.HorizontalDirection.RIGHT -> DirectionalGuidanceView.Direction.RIGHT
            else -> DirectionalGuidanceView.Direction.NONE
        }
        
        val verticalDir = when (guidance.verticalDirection) {
            Compass3DView.VerticalDirection.UP -> DirectionalGuidanceView.Direction.UP
            Compass3DView.VerticalDirection.DOWN -> DirectionalGuidanceView.Direction.DOWN
            else -> DirectionalGuidanceView.Direction.NONE
        }
        
        val guidanceData = DirectionalGuidanceView.GuidanceData(
            horizontal = horizontalDir,
            vertical = verticalDir,
            horizontalIntensity = guidance.horizontalIntensity,
            verticalIntensity = guidance.verticalIntensity,
            isAligned = binding.compassView.isSatelliteAligned()
        )

        binding.guidanceView.updateGuidance(guidanceData)
        updateGuidanceText(guidanceData)
    }

    /**
     * Update the guidance text below the compass
     */
    private fun updateGuidanceText(guidance: DirectionalGuidanceView.GuidanceData) {
        val text = when {
            guidance.isAligned -> getString(R.string.guidance_aligned)
            guidance.horizontal == DirectionalGuidanceView.Direction.LEFT && 
                guidance.vertical == DirectionalGuidanceView.Direction.UP -> getString(R.string.guidance_move_left_up)
            guidance.horizontal == DirectionalGuidanceView.Direction.RIGHT && 
                guidance.vertical == DirectionalGuidanceView.Direction.UP -> getString(R.string.guidance_move_right_up)
            guidance.horizontal == DirectionalGuidanceView.Direction.LEFT && 
                guidance.vertical == DirectionalGuidanceView.Direction.DOWN -> getString(R.string.guidance_move_left_down)
            guidance.horizontal == DirectionalGuidanceView.Direction.RIGHT && 
                guidance.vertical == DirectionalGuidanceView.Direction.DOWN -> getString(R.string.guidance_move_right_down)
            guidance.horizontal == DirectionalGuidanceView.Direction.LEFT -> getString(R.string.guidance_move_left)
            guidance.horizontal == DirectionalGuidanceView.Direction.RIGHT -> getString(R.string.guidance_move_right)
            guidance.vertical == DirectionalGuidanceView.Direction.UP -> getString(R.string.guidance_move_up)
            guidance.vertical == DirectionalGuidanceView.Direction.DOWN -> getString(R.string.guidance_move_down)
            else -> {
                // Check if getting close
                if (guidance.horizontalIntensity < 0.3f && guidance.verticalIntensity < 0.3f) {
                    getString(R.string.guidance_almost)
                } else {
                    getString(R.string.guidance_searching)
                }
            }
        }

        binding.tvGuidanceText.text = text
        
        // Update text color based on state
        val colorRes = when {
            guidance.isAligned -> R.color.signal_excellent
            guidance.horizontal != DirectionalGuidanceView.Direction.NONE || 
                guidance.vertical != DirectionalGuidanceView.Direction.NONE -> R.color.signal_medium
            else -> R.color.text_secondary
        }
        binding.tvGuidanceText.setTextColor(ContextCompat.getColor(this, colorRes))
    }

    private fun checkGPSStatus() {
        val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        
        if (!isGpsEnabled) {
            binding.gpsDisabledOverlay.visibility = View.VISIBLE
            binding.gpsDisabledOverlay.setOnClickListener {
                startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
        } else {
            binding.gpsDisabledOverlay.visibility = View.GONE
        }
    }

    private fun checkPermissions() {
        val permissions = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.CAMERA)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        if (permissions.isNotEmpty()) {
            requestPermissionLauncher.launch(permissions.toTypedArray())
        } else {
            startCamera()
            startLocationUpdates()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun startLocationUpdates() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            binding.gpsLoading.visibility = View.VISIBLE
            binding.gpsIndicator.visibility = View.GONE

            val locationRequest = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                5000L
            ).build()

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )

            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    currentLocation = it
                    updateLocationUI(it)
                    calculateAlignment()
                }
            }
        }
    }

    private fun updateLocationUI(location: Location) {
        binding.gpsLoading.visibility = View.GONE
        binding.gpsIndicator.visibility = View.VISIBLE
        binding.gpsIndicator.background = ContextCompat.getDrawable(this, R.drawable.circle_green)
        binding.tvGpsStatus.text = getString(R.string.gps_active)
        binding.tvCoordinates.text = String.format("%.4f°, %.4f°", location.latitude, location.longitude)
    }

    private fun calculateAlignment() {
        val location = currentLocation ?: return
        val satellite = selectedSatellite ?: return

        val alignment = SatelliteCalculator.calculateAlignment(
            userLat = location.latitude,
            userLon = location.longitude,
            userAlt = location.altitude,
            satelliteLon = satellite.fullLongitude
        )

        currentAlignment = alignment

        runOnUiThread {
            binding.tvAzimuth.text = String.format("%.1f°", alignment.azimuth)
            binding.tvElevation.text = String.format("%.1f°", alignment.elevation)
            binding.tvPolarization.text = String.format("%.1f°", alignment.polarization)

            // Update direction text
            updateDirectionTexts(alignment)

            // Update compass target
            binding.compassView.setTargetDirection(alignment.azimuth.toFloat(), alignment.elevation.toFloat())
        }
    }

    private fun updateDirectionTexts(alignment: SatelliteCalculator.AlignmentData) {
        // Azimuth direction
        val azimuthDir = when {
            alignment.azimuth < 45 || alignment.azimuth >= 315 -> getString(R.string.north)
            alignment.azimuth < 135 -> getString(R.string.east)
            alignment.azimuth < 225 -> getString(R.string.south)
            else -> getString(R.string.west)
        }
        binding.tvAzimuthDirection.text = azimuthDir

        // Elevation direction
        binding.tvElevationDirection.text = when {
            alignment.elevation > 45 -> "Haut"
            alignment.elevation < 15 -> "Bas"
            else -> "Moyenne"
        }

        // Polarization skew
        binding.tvPolarizationSkew.text = if (alignment.polarization > 0) 
            getString(R.string.skew_clockwise) 
        else 
            getString(R.string.skew_counterclockwise)
    }

    private fun updateSaveButton() {
        val isAligned = binding.compassView.isSatelliteAligned()
        val quality = binding.compassView.getAlignmentQuality()
        
        binding.btnSaveAlignment.isEnabled = isAligned
        
        // Animate button state change
        binding.btnSaveAlignment.animate()
            .alpha(if (isAligned) 1.0f else 0.6f)
            .setDuration(300)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        if (isAligned) {
            binding.btnSaveAlignment.text = getString(R.string.button_save_aligned)
            
            // Play success animation if newly aligned
            if (!wasAligned) {
                binding.compassView.playSuccessAnimation()
                playSuccessHaptic()
            }
        } else {
            binding.btnSaveAlignment.text = getString(R.string.button_align_to_save)
        }
        
        wasAligned = isAligned
    }

    private fun playSuccessHaptic() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(
                longArrayOf(0, 50, 100, 50, 100, 50), 
                -1
            ))
        }
        binding.btnSaveAlignment.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    private fun checkAlignmentFeedback() {
        val quality = binding.compassView.getAlignmentQuality()
        val currentTime = System.currentTimeMillis()

        if (currentTime - lastFeedbackTime < 200) return

        feedbackManager.updateAlignmentFeedback(quality)

        if (quality > 0.95f && previousAlignmentQuality <= 0.95f) {
            feedbackManager.playAlignmentSuccess()
        }

        lastFeedbackTime = currentTime
        previousAlignmentQuality = quality
    }

    private fun showLoadingState(show: Boolean) {
        binding.loadingOverlay.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun saveCurrentAlignment() {
        val alignment = currentAlignment ?: return
        val satellite = selectedSatellite ?: return

        val history = AlignmentHistory(
            satelliteName = satellite.name,
            longitude = alignment.longitude,
            latitude = alignment.latitude,
            altitude = alignment.altitude,
            azimuth = alignment.azimuth,
            elevation = alignment.elevation,
            polarization = alignment.polarization
        )

        lifecycleScope.launch {
            historyRepository.saveAlignment(history)
            showToast(getString(R.string.save_success))
            binding.btnSaveAlignment.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, lastAccelerometer, 0, event.values.size)
                lastAccelerometerSet = true
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, lastMagnetometer, 0, event.values.size)
                lastMagnetometerSet = true
            }
        }

        if (lastAccelerometerSet && lastMagnetometerSet) {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastAzimuthUpdate < AZIMUTH_UPDATE_INTERVAL) return
            lastAzimuthUpdate = currentTime

            SensorManager.getRotationMatrix(rotationMatrix, null, lastAccelerometer, lastMagnetometer)
            SensorManager.getOrientation(rotationMatrix, orientation)

            val newAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            val newPitch = Math.toDegrees(orientation[1].toDouble()).toFloat()

            // Normalize azimuth to 0-360
            var normalizedAzimuth = newAzimuth
            if (normalizedAzimuth < 0) normalizedAzimuth += 360f

            // Reject sudden large changes (outliers)
            val azimuthDiff = abs(normalizedAzimuth - targetAzimuth)
            val actualDiff = if (azimuthDiff > 180) 360 - azimuthDiff else azimuthDiff

            if (actualDiff < 45f || targetAzimuth == 0f) {
                targetAzimuth = normalizedAzimuth
                targetPitch = newPitch.coerceIn(-90f, 90f)
            }
        }
    }

    // Smooth angle interpolation handling circularity (0° = 360°)
    private fun smoothAngle(current: Float, target: Float, factor: Float): Float {
        var diff = target - current
        if (diff > 180) diff -= 360
        if (diff < -180) diff += 360
        return current + diff * factor
    }

    private fun smoothValue(current: Float, target: Float, factor: Float): Float {
        return current + (target - current) * factor
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        // Handle sensor accuracy changes
        if (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
            showToast(getString(R.string.sensor_calibration))
        }
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        magnetometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        checkGPSStatus()
        startLocationUpdates()
        stabilizationRunnable?.let { handler.post(it) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
        fusedLocationClient.removeLocationUpdates(locationCallback)
        stabilizationRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        feedbackManager.release()
        stabilizationRunnable?.let { handler.removeCallbacks(it) }
    }
}
