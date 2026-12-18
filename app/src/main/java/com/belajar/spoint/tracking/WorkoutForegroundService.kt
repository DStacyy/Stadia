package com.belajar.spoint.tracking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.belajar.spoint.MainActivity
import com.belajar.spoint.R
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.data.SettingsStore
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.LiveWorkoutSnapshot
import com.belajar.spoint.model.WorkoutState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class WorkoutForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null
    private var reminderJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Spoint::WorkoutWakeLock")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val engine = WorkoutTrackerEngine.getInstance(applicationContext)
        when (intent?.action) {
            ACTION_STOP -> {
                stopTrackingService()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_RESUME -> {
                val snap = engine.snapshot.value
                if (!snap.lockModeEnabled) {
                    if (snap.state == WorkoutState.RUNNING) engine.pauseManual()
                    else if (snap.state == WorkoutState.PAUSED_MANUAL || snap.state == WorkoutState.PAUSED_AUTO) {
                        engine.resumeManual()
                    }
                }
                return START_STICKY
            }
            ACTION_FINISH_FROM_NOTIF -> {
                if (!engine.snapshot.value.lockModeEnabled) {
                    engine.finishWorkout()
                    stopTrackingService()
                }
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val notification = buildNotification(engine.snapshot.value)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                if (wakeLock?.isHeld == false) {
                    wakeLock?.acquire(6 * 60 * 60 * 1000L)
                }
                observeSnapshot()
                observeLongAutoPause()
            }
        }
        return START_STICKY
    }

    private fun observeSnapshot() {
        collectorJob?.cancel()
        val engine = WorkoutTrackerEngine.getInstance(applicationContext)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        collectorJob = serviceScope.launch {
            engine.snapshot.collectLatest { snap ->
                if (snap.state == WorkoutState.IDLE) {
                    stopTrackingService()
                    return@collectLatest
                }
                manager.notify(NOTIFICATION_ID, buildNotification(snap))
            }
        }
    }

    private fun observeLongAutoPause() {
        reminderJob?.cancel()
        val engine = WorkoutTrackerEngine.getInstance(applicationContext)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val settings = SettingsStore.getInstance(applicationContext)

        reminderJob = serviceScope.launch {
            engine.longAutoPauseTriggered.collectLatest { triggered ->
                if (triggered) {
                    val isEn = settings.language.value == AppLanguage.ENGLISH
                    val openIntent = Intent(this@WorkoutForegroundService, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    val pi = PendingIntent.getActivity(
                        this@WorkoutForegroundService,
                        10,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val reminder = NotificationCompat.Builder(this@WorkoutForegroundService, REMINDER_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle(if (isEn) "Workout Still Auto-Paused" else "Sesi Masih Terjeda Otomatis")
                        .setContentText(
                            if (isEn) "Paused for over 15 minutes. Tap to finish or resume."
                            else "Sudah jeda lebih dari 15 menit. Ketuk untuk akhiri atau lanjutkan."
                        )
                        .setContentIntent(pi)
                        .setAutoCancel(true)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .build()
                    manager.notify(REMINDER_NOTIFICATION_ID, reminder)
                } else {
                    manager.cancel(REMINDER_NOTIFICATION_ID)
                }
            }
        }
    }

    private fun stopTrackingService() {
        collectorJob?.cancel()
        reminderJob?.cancel()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(REMINDER_NOTIFICATION_ID)
        if (wakeLock?.isHeld == true) {
            runCatching { wakeLock?.release() }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (wakeLock?.isHeld == true) {
            runCatching { wakeLock?.release() }
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(snap: LiveWorkoutSnapshot): Notification {
        val lang = SettingsStore.getInstance(applicationContext).language.value
        val isEn = lang == AppLanguage.ENGLISH

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusLabel = when (snap.state) {
            WorkoutState.COUNTDOWN -> if (isEn) "Starting in ${snap.countdownRemainingSeconds}s" else "Mulai dalam ${snap.countdownRemainingSeconds}d"
            WorkoutState.RUNNING -> if (snap.lockModeEnabled) {
                if (isEn) "Active • Locked" else "Aktif • Terkunci"
            } else {
                if (isEn) "Active" else "Aktif"
            }
            WorkoutState.PAUSED_AUTO -> if (isEn) "Auto-Paused" else "Auto-Pause"
            WorkoutState.PAUSED_MANUAL -> if (isEn) "Paused" else "Dijeda"
            WorkoutState.IDLE -> ""
        }

        val title = "Stadia • ${snap.sportType.label(lang)} ($statusLabel)"
        val metric = Formatters.formatPrimaryMetric(snap.sportType, snap.currentSpeedKmh)
        val text = "${Formatters.formatDistanceKm(snap.distanceMeters)} km  •  ${Formatters.formatDuration(snap.movingSeconds)}  •  $metric"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (!snap.lockModeEnabled && snap.state != WorkoutState.COUNTDOWN && snap.state != WorkoutState.IDLE) {
            val isPaused = snap.state == WorkoutState.PAUSED_MANUAL || snap.state == WorkoutState.PAUSED_AUTO
            val pauseResumeIntent = Intent(this, WorkoutForegroundService::class.java).apply {
                action = ACTION_PAUSE_RESUME
            }
            val pauseResumePi = PendingIntent.getService(
                this,
                1,
                pauseResumeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                0,
                if (isPaused) (if (isEn) "Resume" else "Lanjut") else (if (isEn) "Pause" else "Jeda"),
                pauseResumePi
            )

            val finishIntent = Intent(this, WorkoutForegroundService::class.java).apply {
                action = ACTION_FINISH_FROM_NOTIF
            }
            val finishPi = PendingIntent.getService(
                this,
                2,
                finishIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, if (isEn) "Finish" else "Akhiri", finishPi)
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val trackingChannel = NotificationChannel(
                CHANNEL_ID,
                "Pelacakan Olahraga Stadia",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menampilkan progres olahraga dan kontrol di layar kunci"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val reminderChannel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Pengingat Sesi Stadia",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pengingat jika sesi terlalu lama dijeda otomatis"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(trackingChannel)
            manager.createNotificationChannel(reminderChannel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "spoint_workout_channel"
        private const val REMINDER_CHANNEL_ID = "spoint_reminder_channel"
        private const val NOTIFICATION_ID = 1001
        private const val REMINDER_NOTIFICATION_ID = 1002
        const val ACTION_START = "com.belajar.spoint.ACTION_START"
        const val ACTION_STOP = "com.belajar.spoint.ACTION_STOP"
        const val ACTION_PAUSE_RESUME = "com.belajar.spoint.ACTION_PAUSE_RESUME"
        const val ACTION_FINISH_FROM_NOTIF = "com.belajar.spoint.ACTION_FINISH_FROM_NOTIF"

        fun start(context: Context) {
            val intent = Intent(context, WorkoutForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WorkoutForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
