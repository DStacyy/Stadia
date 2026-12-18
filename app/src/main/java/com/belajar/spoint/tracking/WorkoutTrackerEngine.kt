package com.belajar.spoint.tracking

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.data.FunFactProvider
import com.belajar.spoint.data.SettingsStore
import com.belajar.spoint.data.WorkoutDatabaseHelper
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.KmSplit
import com.belajar.spoint.model.LiveWorkoutSnapshot
import com.belajar.spoint.model.RoutePoint
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import com.belajar.spoint.model.WorkoutState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class WorkoutTrackerEngine private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val dbHelper = WorkoutDatabaseHelper(appContext)
    private val settingsStore = SettingsStore.getInstance(appContext)
    private val voiceCoach = VoiceCoach(appContext)

    private val _snapshot = MutableStateFlow(LiveWorkoutSnapshot())
    val snapshot: StateFlow<LiveWorkoutSnapshot> = _snapshot.asStateFlow()

    private val _longAutoPauseTriggered = MutableStateFlow(false)
    val longAutoPauseTriggered: StateFlow<Boolean> = _longAutoPauseTriggered.asStateFlow()

    private var timerJob: Job? = null
    private var countdownJob: Job? = null
    private var isLocationListening = false
    private var isSensorListening = false
    private var isStepListening = false

    private val gpsProcessor = GpsDistanceProcessor()
    private val stepCalculator = StepDeltaCalculator()
    private var lastGpsUpdateMillis: Long = 0L
    private var lastMotionMillis: Long = 0L
    private var lowActivitySeconds: Int = 0
    private var consecutiveMotionSamples: Int = 0
    private var continuousAutoPauseSeconds: Long = 0L

    private val completedSplits = mutableListOf<KmSplit>()
    private val recordedRoutePoints = mutableListOf<RoutePoint>()

    private val gravity = FloatArray(3)
    private var usingRawAccel = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleNewLocation(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {
            _snapshot.update { it.copy(gpsReady = false, gpsAccuracyMeters = null) }
        }
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val sensitivity = settingsStore.sensitivity.value
            val magnitude = if (usingRawAccel) {
                val alpha = 0.8f
                gravity[0] = alpha * gravity[0] + (1 - alpha) * event.values[0]
                gravity[1] = alpha * gravity[1] + (1 - alpha) * event.values[1]
                gravity[2] = alpha * gravity[2] + (1 - alpha) * event.values[2]
                val lx = event.values[0] - gravity[0]
                val ly = event.values[1] - gravity[1]
                val lz = event.values[2] - gravity[2]
                sqrt(lx * lx + ly * ly + lz * lz)
            } else {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                sqrt(x * x + y * y + z * z)
            }

            if (magnitude > sensitivity.accelThreshold) {
                lastMotionMillis = System.currentTimeMillis()
                consecutiveMotionSamples++
            } else {
                consecutiveMotionSamples = 0
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    private val stepListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val isRunning = _snapshot.value.state == WorkoutState.RUNNING
            val added = when (event.sensor.type) {
                Sensor.TYPE_STEP_COUNTER -> stepCalculator.onHardwareCounterValue(
                    event.values[0].toInt(),
                    isRunning
                )
                Sensor.TYPE_STEP_DETECTOR -> stepCalculator.onStepDetected(isRunning)
                else -> 0
            }
            if (added > 0) {
                lastMotionMillis = System.currentTimeMillis()
                consecutiveMotionSamples = (consecutiveMotionSamples + added).coerceAtMost(10)
                _snapshot.update { it.copy(steps = stepCalculator.sessionSteps) }
            } else if (_snapshot.value.state == WorkoutState.PAUSED_AUTO) {
                // Step detector firing while auto-paused helps prompt resume
                if (event.sensor.type == Sensor.TYPE_STEP_DETECTOR) {
                    lastMotionMillis = System.currentTimeMillis()
                    consecutiveMotionSamples = (consecutiveMotionSamples + 1).coerceAtMost(10)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    fun prewarmVoiceLanguage(lang: AppLanguage) {
        voiceCoach.prewarmLanguage(lang)
    }

    fun selectSportType(sportType: SportType) {
        if (_snapshot.value.state == WorkoutState.IDLE) {
            _snapshot.update { it.copy(sportType = sportType) }
        }
    }

    fun setAutoSwitchEnabled(enabled: Boolean) {
        _snapshot.update { current ->
            if (current.lockModeEnabled) current else current.copy(autoSwitchEnabled = enabled)
        }
    }

    fun setLockModeEnabled(enabled: Boolean) {
        _snapshot.update { current ->
            if (enabled) {
                current.copy(lockModeEnabled = true, autoSwitchEnabled = true)
            } else {
                current.copy(lockModeEnabled = false)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startGpsWarmup() {
        if (isLocationListening) return
        runCatching {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1500L,
                    1f,
                    locationListener,
                    Looper.getMainLooper()
                )
                isLocationListening = true
            }
        }
    }

    fun stopGpsWarmupIfIdle() {
        if (_snapshot.value.state == WorkoutState.IDLE && isLocationListening) {
            runCatching { locationManager.removeUpdates(locationListener) }
            isLocationListening = false
        }
    }

    fun startWorkout(sportType: SportType, autoSwitch: Boolean, countdownSeconds: Int = settingsStore.countdownSeconds.value) {
        countdownJob?.cancel()
        voiceCoach.prewarmLanguage(settingsStore.language.value)

        if (countdownSeconds <= 0) {
            beginActiveTracking(sportType, autoSwitch)
            return
        }

        _snapshot.value = LiveWorkoutSnapshot(
            sportType = sportType,
            state = WorkoutState.COUNTDOWN,
            countdownRemainingSeconds = countdownSeconds,
            autoSwitchEnabled = autoSwitch,
            gpsAccuracyMeters = _snapshot.value.gpsAccuracyMeters,
            gpsReady = _snapshot.value.gpsReady
        )
        ensureLocationUpdatesActive()

        countdownJob = scope.launch {
            var remaining = countdownSeconds
            while (remaining > 0) {
                _snapshot.update { it.copy(countdownRemainingSeconds = remaining) }
                if (remaining <= 5) {
                    voiceCoach.speakCountdownNumber(
                        remaining,
                        settingsStore.language.value,
                        settingsStore.voiceCoachEnabled.value
                    )
                }
                delay(1000L)
                remaining--
            }
            beginActiveTracking(sportType, autoSwitch)
        }
    }

    fun skipCountdown() {
        val current = _snapshot.value
        if (current.state != WorkoutState.COUNTDOWN) return
        countdownJob?.cancel()
        countdownJob = null
        beginActiveTracking(current.sportType, current.autoSwitchEnabled)
    }

    fun cancelCountdown() {
        val current = _snapshot.value
        if (current.state != WorkoutState.COUNTDOWN) return
        countdownJob?.cancel()
        countdownJob = null
        _snapshot.value = LiveWorkoutSnapshot(
            sportType = current.sportType,
            autoSwitchEnabled = current.autoSwitchEnabled,
            gpsAccuracyMeters = current.gpsAccuracyMeters,
            gpsReady = current.gpsReady
        )
    }

    @SuppressLint("MissingPermission")
    private fun beginActiveTracking(sportType: SportType, autoSwitch: Boolean) {
        val now = System.currentTimeMillis()
        gpsProcessor.reset()
        stepCalculator.reset()
        lastGpsUpdateMillis = 0L
        lastMotionMillis = now
        lowActivitySeconds = 0
        consecutiveMotionSamples = 0
        continuousAutoPauseSeconds = 0L
        _longAutoPauseTriggered.value = false
        completedSplits.clear()
        recordedRoutePoints.clear()

        _snapshot.value = LiveWorkoutSnapshot(
            sportType = sportType,
            state = WorkoutState.RUNNING,
            countdownRemainingSeconds = 0,
            autoSwitchEnabled = autoSwitch,
            lockModeEnabled = false,
            startTimeMillis = now,
            gpsAccuracyMeters = _snapshot.value.gpsAccuracyMeters,
            gpsReady = _snapshot.value.gpsReady
        )

        ensureLocationUpdatesActive()
        startSensors(sportType)
        startTimer()
        voiceCoach.speakStart(
            sportType,
            settingsStore.language.value,
            settingsStore.voiceCoachEnabled.value
        )
    }

    fun pauseManual() {
        val current = _snapshot.value
        if (current.lockModeEnabled) return
        if (current.state == WorkoutState.RUNNING || current.state == WorkoutState.PAUSED_AUTO) {
            _snapshot.update { it.copy(state = WorkoutState.PAUSED_MANUAL, currentSpeedKmh = 0.0) }
        }
    }

    fun resumeManual() {
        val current = _snapshot.value
        if (current.lockModeEnabled && current.state != WorkoutState.PAUSED_MANUAL) return
        if (current.state == WorkoutState.PAUSED_MANUAL || current.state == WorkoutState.PAUSED_AUTO) {
            gpsProcessor.clearAnchor()
            lastMotionMillis = System.currentTimeMillis()
            lowActivitySeconds = 0
            continuousAutoPauseSeconds = 0L
            _longAutoPauseTriggered.value = false
            _snapshot.update { it.copy(state = WorkoutState.RUNNING) }
        }
    }

    fun finishWorkout(): WorkoutSession? {
        countdownJob?.cancel()
        countdownJob = null
        val current = _snapshot.value
        if (current.state == WorkoutState.IDLE || current.state == WorkoutState.COUNTDOWN) {
            _snapshot.value = LiveWorkoutSnapshot(
                sportType = current.sportType,
                gpsAccuracyMeters = current.gpsAccuracyMeters,
                gpsReady = current.gpsReady
            )
            return null
        }

        timerJob?.cancel()
        timerJob = null
        stopSensors()

        val endMillis = System.currentTimeMillis()
        val finalSplits = completedSplits.toMutableList()
        val completedDistance = (completedSplits.size) * 1000.0
        val remainingMeters = (current.distanceMeters - completedDistance).coerceAtLeast(0.0)
        val remainingSeconds = (current.movingSeconds - gpsProcessor.getLastSplitMovingSeconds()).coerceAtLeast(1L)

        if (remainingMeters >= 150.0) {
            val speedKmh = (remainingMeters / 1000.0) / (remainingSeconds / 3600.0)
            finalSplits.add(
                KmSplit(
                    kmIndex = completedSplits.size + 1,
                    durationSeconds = remainingSeconds,
                    avgSpeedKmh = speedKmh,
                    paceSecondsPerKm = Formatters.speedToPaceSeconds(speedKmh),
                    isPartial = true
                )
            )
        }

        val avgSpeed = if (current.movingSeconds > 0) {
            (current.distanceMeters / 1000.0) / (current.movingSeconds / 3600.0)
        } else 0.0

        val simplifiedRoute = if (recordedRoutePoints.size >= 2) {
            RouteSmoother.simplifyDouglasPeucker(recordedRoutePoints, epsilonMeters = 5.0)
        } else emptyList()

        val funFact = FunFactProvider.generate(current.distanceMeters, settingsStore.language.value)
        val session = WorkoutSession(
            title = Formatters.defaultSessionTitle(
                current.sportType,
                current.startTimeMillis,
                settingsStore.language.value
            ),
            sportType = current.sportType,
            startTimeMillis = current.startTimeMillis,
            endTimeMillis = endMillis,
            movingSeconds = current.movingSeconds,
            elapsedSeconds = current.elapsedSeconds,
            distanceMeters = current.distanceMeters,
            avgSpeedKmh = avgSpeed,
            maxSpeedKmh = current.maxSpeedKmh.coerceAtLeast(avgSpeed),
            splits = finalSplits,
            funFactText = funFact.text,
            funFactCategory = funFact.category,
            steps = stepCalculator.sessionSteps,
            routePoints = simplifiedRoute
        )

        val insertedId = dbHelper.insertSession(session)
        _longAutoPauseTriggered.value = false
        _snapshot.value = LiveWorkoutSnapshot(
            sportType = current.sportType,
            gpsAccuracyMeters = current.gpsAccuracyMeters,
            gpsReady = current.gpsReady
        )
        return session.copy(id = insertedId)
    }

    @SuppressLint("MissingPermission")
    private fun ensureLocationUpdatesActive() {
        if (isLocationListening) {
            runCatching { locationManager.removeUpdates(locationListener) }
            isLocationListening = false
        }
        runCatching {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    1f,
                    locationListener,
                    Looper.getMainLooper()
                )
                isLocationListening = true
            }
        }
    }

    private fun startSensors(sportType: SportType) {
        if (!isSensorListening) {
            val linear = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
            val sensor = if (linear != null) {
                usingRawAccel = false
                linear
            } else {
                usingRawAccel = true
                sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            }
            if (sensor != null) {
                sensorManager.registerListener(sensorListener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                isSensorListening = true
            }
        }

        if (!isStepListening && (sportType == SportType.WALKING || sportType == SportType.RUNNING)) {
            val hasActivityPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
            } else true

            if (hasActivityPerm) {
                val counter = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
                    ?: sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
                if (counter != null) {
                    sensorManager.registerListener(stepListener, counter, SensorManager.SENSOR_DELAY_NORMAL)
                    isStepListening = true
                }
            }
        }
    }

    private fun stopSensors() {
        if (isSensorListening) {
            sensorManager.unregisterListener(sensorListener)
            isSensorListening = false
        }
        if (isStepListening) {
            sensorManager.unregisterListener(stepListener)
            isStepListening = false
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                delay(1000L)
                onTimerTick()
            }
        }
    }

    private fun onTimerTick() {
        val current = _snapshot.value
        if (current.state == WorkoutState.IDLE || current.state == WorkoutState.COUNTDOWN) return

        val now = System.currentTimeMillis()
        val elapsed = ((now - current.startTimeMillis) / 1000L).coerceAtLeast(0L)
        val decision = AutoSwitchEvaluator.evaluate(
            currentState = current.state,
            sportType = current.sportType,
            autoSwitchEnabled = current.autoSwitchEnabled,
            lockModeEnabled = current.lockModeEnabled,
            sensitivity = settingsStore.sensitivity.value,
            elapsedSeconds = elapsed,
            currentSpeedKmh = current.currentSpeedKmh,
            millisSinceGps = if (lastGpsUpdateMillis > 0L) now - lastGpsUpdateMillis else Long.MAX_VALUE,
            millisSinceMotion = now - lastMotionMillis,
            consecutiveMotionSamples = consecutiveMotionSamples,
            lowActivitySeconds = lowActivitySeconds
        )
        lowActivitySeconds = decision.nextLowActivitySeconds

        val lang = settingsStore.language.value
        val voiceEnabled = settingsStore.voiceCoachEnabled.value

        if (decision.triggeredAutoPause) {
            voiceCoach.speakAutoPause(lang, voiceEnabled)
        } else if (decision.triggeredAutoResume) {
            voiceCoach.speakAutoResume(lang, voiceEnabled)
            continuousAutoPauseSeconds = 0L
            _longAutoPauseTriggered.value = false
        }

        if (decision.nextState == WorkoutState.PAUSED_AUTO) {
            continuousAutoPauseSeconds++
            if (continuousAutoPauseSeconds >= 900L && !_longAutoPauseTriggered.value) {
                _longAutoPauseTriggered.value = true
            }
        } else if (decision.nextState == WorkoutState.RUNNING) {
            continuousAutoPauseSeconds = 0L
        }

        val nextSpeed = if (decision.nextState == WorkoutState.PAUSED_AUTO) 0.0 else current.currentSpeedKmh
        val nextMoving = if (decision.nextState == WorkoutState.RUNNING) current.movingSeconds + 1L else current.movingSeconds
        val nextAvg = if (nextMoving > 0) {
            (current.distanceMeters / 1000.0) / (nextMoving / 3600.0)
        } else 0.0

        _snapshot.update {
            it.copy(
                state = decision.nextState,
                movingSeconds = nextMoving,
                elapsedSeconds = elapsed,
                currentSpeedKmh = nextSpeed,
                avgSpeedKmh = nextAvg
            )
        }
    }

    private fun handleNewLocation(location: Location) {
        val accuracy = if (location.hasAccuracy()) location.accuracy else 99f
        val isReady = accuracy <= 35f
        _snapshot.update { it.copy(gpsAccuracyMeters = accuracy, gpsReady = isReady) }

        val current = _snapshot.value
        val sample = GpsSample(
            latitude = location.latitude,
            longitude = location.longitude,
            timeMillis = location.time,
            accuracyMeters = accuracy,
            speedMetersPerSec = if (location.hasSpeed()) location.speed else null
        )

        val update = gpsProcessor.process(
            sample = sample,
            sportType = current.sportType,
            isRunning = current.state == WorkoutState.RUNNING,
            currentMovingSeconds = current.movingSeconds,
            existingSplitsCount = completedSplits.size
        )

        if (update.gpsFreshUpdated) {
            lastGpsUpdateMillis = System.currentTimeMillis()
        }

        if (current.state != WorkoutState.RUNNING) {
            if (current.state == WorkoutState.PAUSED_AUTO && location.hasSpeed() && accuracy <= 40f) {
                val kmh = (location.speed * 3.6).toDouble()
                _snapshot.update { it.copy(currentSpeedKmh = kmh) }
            }
            return
        }

        if (settingsStore.recordRoutePolyline.value) {
            val candidatePoint = RoutePoint(location.latitude, location.longitude)
            if (RouteSmoother.shouldAcceptRoutePoint(recordedRoutePoints.lastOrNull(), candidatePoint, accuracy)) {
                recordedRoutePoints.add(candidatePoint)
            }
        }

        if (update.addedDistanceMeters > 0.0) {
            if (update.newSplits.isNotEmpty()) {
                completedSplits.addAll(update.newSplits)
                val latestSplit = update.newSplits.last()
                voiceCoach.speakKmSplit(
                    split = latestSplit,
                    maxSpeedKmh = update.maxSpeedKmh,
                    sportType = current.sportType,
                    lang = settingsStore.language.value,
                    enabled = settingsStore.voiceCoachEnabled.value
                )
            }
            _snapshot.update {
                it.copy(
                    distanceMeters = update.totalDistanceMeters,
                    currentSpeedKmh = update.currentSpeedKmh,
                    maxSpeedKmh = update.maxSpeedKmh,
                    splits = completedSplits.toList(),
                    routePoints = recordedRoutePoints.toList()
                )
            }
        } else if (update.currentSpeedKmh > 0.0) {
            _snapshot.update { it.copy(currentSpeedKmh = update.currentSpeedKmh) }
        }
    }

    companion object {
        @Volatile
        private var instance: WorkoutTrackerEngine? = null

        fun getInstance(context: Context): WorkoutTrackerEngine {
            return instance ?: synchronized(this) {
                instance ?: WorkoutTrackerEngine(context.applicationContext).also { instance = it }
            }
        }
    }
}
