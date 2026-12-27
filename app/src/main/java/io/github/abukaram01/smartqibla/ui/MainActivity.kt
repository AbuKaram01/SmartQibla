// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui

import android.Manifest
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import io.github.abukaram01.smartqibla.R
import io.github.abukaram01.smartqibla.calibration.MainThreadTimeoutScheduler
import io.github.abukaram01.smartqibla.calibration.WalkingCalibrator
import io.github.abukaram01.smartqibla.domain.AngleMath
import io.github.abukaram01.smartqibla.domain.GeoPoint
import io.github.abukaram01.smartqibla.domain.QiblaCalculator
import io.github.abukaram01.smartqibla.location.LocationProvider
import io.github.abukaram01.smartqibla.ui.compass.CompassView
import io.github.abukaram01.smartqibla.ui.dialogs.DialogHost
import io.github.abukaram01.smartqibla.ui.dialogs.LocationDialogs
import io.github.abukaram01.smartqibla.ui.sheets.AboutSheet
import io.github.abukaram01.smartqibla.ui.sheets.LanguageSheet
import io.github.abukaram01.smartqibla.ui.sheets.SettingsSheet
import com.google.android.material.button.MaterialButton
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The app's single screen: shows the Qibla bearing and distance for the
 * user's location, and lets the user calibrate the on-screen compass by
 * walking a few steps in a straight line.
 *
 * ## Why walking calibration?
 *
 * The app targets phones without a magnetometer, so it cannot sense which way
 * the device points. Instead, the GPS course-over-ground reported while the
 * user walks tells it the user's direction of travel; the on-screen needle is
 * then drawn relative to that heading.
 *
 * ## Who does what
 *
 * This class only wires the screen together and renders it:
 *
 * * [WalkingCalibrator] runs the calibration process and reports what happens;
 * * [ScreenState] holds every value the screen displays;
 * * the sheets and dialogs in `ui.sheets` and `ui.dialogs` own the secondary screens.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var tvLocationName: TextView
    private lateinit var tvBearingValue: TextView
    private lateinit var tvDistance: TextView
    private lateinit var tvCalibrationStatus: TextView
    private lateinit var compassView: CompassView
    private lateinit var calibrationButton: CalibrationButton
    private lateinit var dialogHost: DialogHost
    private lateinit var locationDialogs: LocationDialogs

    /** Everything on screen is rendered from this; it is what survives recreation. */
    private val state = ScreenState()

    /** Null on the rare devices that expose no location service at all. */
    private var locationProvider: LocationProvider? = null
    private var calibrator: WalkingCalibrator? = null
    private var pendingWalkAfterPermission = false

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            val resumeWalking = pendingWalkAfterPermission
            pendingWalkAfterPermission = false
            if (hasFineLocationPermission()) {
                if (resumeWalking) startWalkingCalibrationFlow()
            } else {
                locationDialogs.showPermissionDenied()
            }
        }

    /** Turns what the calibrator reports into what the screen shows. */
    private val calibrationListener = object : WalkingCalibrator.Listener {

        override fun onRunningChanged(running: Boolean) {
            calibrationButton.render(running)
            // A screen that times out mid-walk would pause the app and cut the GPS.
            compassView.keepScreenOn = running
        }

        override fun onPositionFound(position: GeoPoint) = applyPosition(position)

        override fun onPhaseChanged(phase: WalkingCalibrator.Phase) = setStatus(
            when (phase) {
                WalkingCalibrator.Phase.LOCATING -> CalibrationStatus.LOCATING
                WalkingCalibrator.Phase.WALKING -> CalibrationStatus.WALK_INSTRUCTIONS
            }
        )

        override fun onCalibrated(heading: Double) = showCalibrationResult(heading.toFloat())

        override fun onFailed(failure: WalkingCalibrator.Failure) = setStatus(
            when (failure) {
                WalkingCalibrator.Failure.GPS_UNAVAILABLE -> CalibrationStatus.GPS_UNAVAILABLE
                WalkingCalibrator.Failure.NO_POSITION -> CalibrationStatus.LOCATION_UNAVAILABLE
                WalkingCalibrator.Failure.NO_HEADING -> CalibrationStatus.WALK_FAILED
            }
        )

        override fun onGpsDisabled() {
            setStatus(CalibrationStatus.DEFAULT)
            locationDialogs.showGpsDisabled()
        }
    }

    // ---------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        tvLocationName = findViewById(R.id.tvLocationName)
        tvBearingValue = findViewById(R.id.tvBearingValue)
        tvDistance = findViewById(R.id.tvDistance)
        tvCalibrationStatus = findViewById(R.id.tvCalibrationStatus)
        compassView = findViewById(R.id.compassView)
        calibrationButton = CalibrationButton(findViewById<MaterialButton>(R.id.btnWalkCalibration))
        dialogHost = DialogHost(this)
        locationDialogs = LocationDialogs(this, dialogHost)

        findViewById<View>(R.id.root).extendPaddingBySystemBars()
        findViewById<ImageButton>(R.id.btnSettings).setOnClickListener { showSettingsSheet() }
        setUpCalibration()

        if (savedInstanceState != null) state.restoreFrom(savedInstanceState)
        renderAll()

        if (calibrator == null) {
            // Without a location service there is nothing the app can do.
            calibrationButton.setEnabled(false)
            setStatus(CalibrationStatus.GPS_UNAVAILABLE)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        state.saveTo(outState)
    }

    override fun onPause() {
        super.onPause()
        // Never keep the GPS running in the background.
        abandonCalibration()
    }

    override fun onDestroy() {
        super.onDestroy()
        calibrator?.stop()
        // Dismiss anything still showing so no window leaks when the activity
        // is recreated (language, theme, font-size change...).
        dialogHost.dismiss()
    }

    private fun setUpCalibration() {
        val provider = getSystemService(LocationManager::class.java)?.let { LocationProvider(it) }
        locationProvider = provider
        calibrator = provider?.let {
            WalkingCalibrator(
                source = it,
                timeouts = MainThreadTimeoutScheduler(),
                listener = calibrationListener
            )
        }
        // One button, two roles: it starts a calibration, and while one is
        // running it stops it.
        calibrationButton.setOnClickListener {
            if (calibrator?.isRunning == true) abandonCalibration() else startWalkingCalibrationFlow()
        }
    }

    // ---------------------------------------------------------------------
    // Rendering: turns the state into on-screen text and graphics
    // ---------------------------------------------------------------------

    private fun renderAll() {
        renderLocation()
        renderCompass()
        renderStatus()
        calibrationButton.render(calibrator?.isRunning == true)
    }

    private fun renderLocation() {
        val position = state.position
        if (position == null) {
            tvBearingValue.setText(R.string.bearing_placeholder)
            tvDistance.setText(R.string.distance_placeholder)
            tvLocationName.setText(R.string.location_default)
            return
        }
        val bearing = QiblaCalculator.qiblaBearing(position)
        val distanceKm = QiblaCalculator.kaabaDistanceKm(position)
        tvBearingValue.text = getString(R.string.bearing_format, AngleMath.roundToCompassDegrees(bearing))
        tvDistance.text = getString(R.string.distance_format, distanceKm.roundToInt())

        // Locale.US keeps Latin digits and a dot separator for coordinates in every language.
        val coordinates = String.format(Locale.US, "%.6f, %.6f", position.latitude, position.longitude)
        tvLocationName.text = getString(R.string.current_location_format, coordinates)
    }

    private fun renderCompass() {
        val bearing = state.compassBearing
        if (bearing == null) {
            compassView.clearBearing()
        } else {
            compassView.setBearing(bearing, state.compassRelative)
        }
    }

    private fun renderStatus() {
        val status = state.status
        val argument = state.statusArgument
        tvCalibrationStatus.text = if (status.takesArgument && argument != null) {
            getString(status.textRes, argument)
        } else {
            getString(status.textRes)
        }
        tvCalibrationStatus.setTextColor(ContextCompat.getColor(this, status.tone.colorRes))
    }

    private fun setStatus(status: CalibrationStatus, argument: Int? = null) {
        state.updateStatus(status, argument)
        renderStatus()
    }

    /**
     * @param relativeToUser true when [bearing] is measured from the user's
     * walking direction, false when it is measured from true north.
     */
    private fun setCompass(bearing: Float, relativeToUser: Boolean) {
        state.compassBearing = bearing
        state.compassRelative = relativeToUser
        renderCompass()
    }

    // ---------------------------------------------------------------------
    // Walking calibration
    // ---------------------------------------------------------------------

    private fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

    /**
     * Entry point of the calibration button. Verifies, in order, that the
     * device has a location service, that the permission is granted, that the
     * device has a GPS provider and that the user has it switched on - and
     * only then starts the calibration.
     */
    private fun startWalkingCalibrationFlow() {
        val provider = locationProvider
        val walkingCalibrator = calibrator
        if (provider == null || walkingCalibrator == null) {
            setStatus(CalibrationStatus.GPS_UNAVAILABLE)
            return
        }
        if (!hasFineLocationPermission()) {
            pendingWalkAfterPermission = true
            // Android 12+ requires the coarse permission to be requested
            // together with the fine one; asking for fine alone is ignored.
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }
        if (!provider.hasGpsProvider()) {
            setStatus(CalibrationStatus.GPS_UNAVAILABLE)
            return
        }
        if (!provider.isGpsEnabled()) {
            locationDialogs.showGpsDisabled()
            return
        }
        // Start blank: nothing from an earlier calibration may pass for the current position.
        clearPosition()
        walkingCalibrator.start()
    }

    /**
     * Stops a running calibration (the user pressed "Stop", or the screen
     * went to the background) and returns to the idle state. The interrupted
     * walk will not complete, so the instructions on screen would be stale.
     */
    private fun abandonCalibration() {
        val walkingCalibrator = calibrator ?: return
        val wasRunning = walkingCalibrator.isRunning
        walkingCalibrator.stop()
        if (wasRunning) setStatus(CalibrationStatus.DEFAULT)
    }

    /** Forgets the position and the needle. They come back only from a live GPS fix. */
    private fun clearPosition() {
        state.position = null
        state.compassBearing = null
        state.compassRelative = false
        renderLocation()
        renderCompass()
    }

    /**
     * Adopts [position], from a live GPS fix, as the user's position and shows
     * the Qibla bearing on the dial in the north-up (absolute) frame.
     */
    private fun applyPosition(position: GeoPoint) {
        state.position = position
        renderLocation()
        setCompass(QiblaCalculator.qiblaBearing(position).toFloat(), relativeToUser = false)
    }

    /** The walk succeeded: [deviceHeading] is the user's walking direction. */
    private fun showCalibrationResult(deviceHeading: Float) {
        val position = state.position
        if (position == null) {
            setStatus(CalibrationStatus.LOCATION_UNAVAILABLE)
            return
        }
        // The user's walking direction becomes "up" on the dial, so the needle
        // points at the Qibla bearing minus the heading.
        val qibla = QiblaCalculator.qiblaBearing(position)
        setCompass(AngleMath.normalizeDegrees((qibla - deviceHeading).toFloat()), relativeToUser = true)

        val previous = state.lastWalkHeading
        state.lastWalkHeading = deviceHeading
        if (previous != null) {
            val difference = AngleMath.angularDifference(deviceHeading.toDouble(), previous.toDouble())
            setStatus(CalibrationStatus.WALK_SUCCESS_WITH_DIFF, difference.roundToInt())
        } else {
            setStatus(CalibrationStatus.WALK_SUCCESS_FIRST)
        }
    }

    // ---------------------------------------------------------------------
    // Settings, language and About
    // ---------------------------------------------------------------------

    private fun showSettingsSheet() {
        SettingsSheet(
            activity = this,
            dialogHost = dialogHost,
            onLanguageSelected = { LanguageSheet(this, dialogHost).show() },
            onAboutSelected = { AboutSheet(this, dialogHost).show() }
        ).show()
    }
}
