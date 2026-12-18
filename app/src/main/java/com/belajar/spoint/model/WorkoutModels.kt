package com.belajar.spoint.model

enum class SportType(val labelId: String, val labelEn: String) {
    CYCLING("Bersepeda", "Cycling"),
    RUNNING("Berlari", "Running"),
    WALKING("Jalan Kaki", "Walking");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.INDONESIAN -> labelId
        AppLanguage.ENGLISH -> labelEn
    }

    val label: String get() = labelId
}

enum class AppLanguage(val displayName: String, val code: String) {
    INDONESIAN("Indonesia", "id"),
    ENGLISH("English", "en")
}

enum class WorkoutState {
    IDLE,
    COUNTDOWN,
    RUNNING,
    PAUSED_MANUAL,
    PAUSED_AUTO
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AutoSwitchSensitivity(
    val pauseDelaySeconds: Int,
    val accelThreshold: Float
) {
    SENSITIVE(3, 0.7f),
    NORMAL(4, 1.0f),
    RELAXED(7, 1.3f)
}

data class RoutePoint(
    val latitude: Double,
    val longitude: Double
)

data class KmSplit(
    val kmIndex: Int,
    val durationSeconds: Long,
    val avgSpeedKmh: Double,
    val paceSecondsPerKm: Long,
    val isPartial: Boolean = false
)

data class WorkoutSession(
    val id: Long = 0L,
    val title: String,
    val sportType: SportType,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val movingSeconds: Long,
    val elapsedSeconds: Long,
    val distanceMeters: Double,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Double,
    val splits: List<KmSplit>,
    val funFactText: String,
    val funFactCategory: String,
    val steps: Int = 0,
    val routePoints: List<RoutePoint> = emptyList()
)

data class PersonalBests(
    val totalSessions: Int = 0,
    val totalDistanceMeters: Double = 0.0,
    val maxDistanceMeters: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val fastestKmSeconds: Long? = null
)

data class LiveWorkoutSnapshot(
    val sportType: SportType = SportType.CYCLING,
    val state: WorkoutState = WorkoutState.IDLE,
    val countdownRemainingSeconds: Int = 0,
    val autoSwitchEnabled: Boolean = true,
    val lockModeEnabled: Boolean = false,
    val startTimeMillis: Long = 0L,
    val movingSeconds: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val steps: Int = 0,
    val gpsAccuracyMeters: Float? = null,
    val gpsReady: Boolean = false,
    val splits: List<KmSplit> = emptyList(),
    val routePoints: List<RoutePoint> = emptyList()
)
