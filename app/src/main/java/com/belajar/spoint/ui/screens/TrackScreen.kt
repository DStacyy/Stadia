package com.belajar.spoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.data.SpointStrings
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.LiveWorkoutSnapshot
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutState
import com.belajar.spoint.ui.components.HoldToUnlockButton
import com.belajar.spoint.ui.theme.SoftCoral
import com.belajar.spoint.ui.theme.WarmAmber

@Composable
fun TrackScreen(
    snapshot: LiveWorkoutSnapshot,
    strings: SpointStrings,
    tagline: String,
    language: AppLanguage,
    voiceCoachEnabled: Boolean,
    countdownSeconds: Int,
    hasLocationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onSelectSport: (SportType) -> Unit,
    onToggleAutoSwitch: (Boolean) -> Unit,
    onToggleVoiceCoach: (Boolean) -> Unit,
    onSelectCountdown: (Int) -> Unit,
    onToggleLockMode: (Boolean) -> Unit,
    onStartWorkout: () -> Unit,
    onSkipCountdown: () -> Unit,
    onCancelCountdown: () -> Unit,
    onPauseManual: () -> Unit,
    onResumeManual: () -> Unit,
    onFinishWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (snapshot.state) {
        WorkoutState.IDLE -> PreWorkoutContent(
            snapshot = snapshot,
            strings = strings,
            tagline = tagline,
            language = language,
            voiceCoachEnabled = voiceCoachEnabled,
            countdownSeconds = countdownSeconds,
            hasLocationPermission = hasLocationPermission,
            onRequestPermission = onRequestPermission,
            onSelectSport = onSelectSport,
            onToggleAutoSwitch = onToggleAutoSwitch,
            onToggleVoiceCoach = onToggleVoiceCoach,
            onSelectCountdown = onSelectCountdown,
            onStartWorkout = onStartWorkout,
            modifier = modifier
        )
        WorkoutState.COUNTDOWN -> CountdownContent(
            snapshot = snapshot,
            strings = strings,
            language = language,
            onSkip = onSkipCountdown,
            onCancel = onCancelCountdown,
            modifier = modifier
        )
        else -> ActiveWorkoutContent(
            snapshot = snapshot,
            strings = strings,
            language = language,
            onToggleAutoSwitch = onToggleAutoSwitch,
            onToggleLockMode = onToggleLockMode,
            onPauseManual = onPauseManual,
            onResumeManual = onResumeManual,
            onFinishWorkout = onFinishWorkout,
            modifier = modifier
        )
    }
}

@Composable
private fun PreWorkoutContent(
    snapshot: LiveWorkoutSnapshot,
    strings: SpointStrings,
    tagline: String,
    language: AppLanguage,
    voiceCoachEnabled: Boolean,
    countdownSeconds: Int,
    hasLocationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onSelectSport: (SportType) -> Unit,
    onToggleAutoSwitch: (Boolean) -> Unit,
    onToggleVoiceCoach: (Boolean) -> Unit,
    onSelectCountdown: (Int) -> Unit,
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Stadia",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GpsStatusPill(
                hasPermission = hasLocationPermission,
                gpsReady = snapshot.gpsReady,
                accuracy = snapshot.gpsAccuracyMeters
            )
        }

        if (!hasLocationPermission) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (language == AppLanguage.INDONESIAN) "Izin Lokasi Diperlukan" else "Location Permission Required",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (language == AppLanguage.INDONESIAN)
                            "Spoint memakai GPS perangkat secara offline untuk menghitung jarak dan kecepatan."
                        else "Spoint uses offline device GPS to measure distance and speed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = onRequestPermission) {
                        Text(if (language == AppLanguage.INDONESIAN) "Berikan Izin Lokasi" else "Grant Location")
                    }
                }
            }
        }

        Text(
            text = strings.chooseSportMode,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        // 3 Symmetric Side-by-Side Sport Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SportModeCard(
                title = SportType.CYCLING.label(language),
                subtitle = strings.metricSpeed,
                icon = Icons.AutoMirrored.Rounded.DirectionsBike,
                selected = snapshot.sportType == SportType.CYCLING,
                onClick = { onSelectSport(SportType.CYCLING) },
                modifier = Modifier.weight(1f)
            )
            SportModeCard(
                title = SportType.RUNNING.label(language),
                subtitle = strings.metricPace,
                icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                selected = snapshot.sportType == SportType.RUNNING,
                onClick = { onSelectSport(SportType.RUNNING) },
                modifier = Modifier.weight(1f)
            )
            SportModeCard(
                title = SportType.WALKING.label(language),
                subtitle = strings.metricPace,
                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                selected = snapshot.sportType == SportType.WALKING,
                onClick = { onSelectSport(SportType.WALKING) },
                modifier = Modifier.weight(1f)
            )
        }

        // Auto Switch & Voice Guide Quick Toggles
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.autoSwitch,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = strings.autoSwitchDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = snapshot.autoSwitchEnabled,
                        onCheckedChange = onToggleAutoSwitch
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.voiceCoach,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = strings.voiceCoachDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = voiceCoachEnabled,
                        onCheckedChange = onToggleVoiceCoach
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.countdownLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 3, 5, 10).forEach { sec ->
                            FilterChip(
                                selected = countdownSeconds == sec,
                                onClick = { onSelectCountdown(sec) },
                                label = {
                                    Text(if (sec == 0) "Off" else "${sec}s", style = MaterialTheme.typography.labelMedium)
                                }
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                if (hasLocationPermission) onStartWorkout() else onRequestPermission()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${strings.startButtonPrefix} ${snapshot.sportType.label(language)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CountdownContent(
    snapshot: LiveWorkoutSnapshot,
    strings: SpointStrings,
    language: AppLanguage,
    onSkip: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = snapshot.sportType.label(language),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = strings.countdownTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${snapshot.countdownRemainingSeconds}",
                    fontSize = 68.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = strings.countdownHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(strings.cancel)
            }
            Button(
                onClick = onSkip,
                modifier = Modifier
                    .weight(1.4f)
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(strings.skipCountdown)
            }
        }
    }
}

@Composable
private fun ActiveWorkoutContent(
    snapshot: LiveWorkoutSnapshot,
    strings: SpointStrings,
    language: AppLanguage,
    onToggleAutoSwitch: (Boolean) -> Unit,
    onToggleLockMode: (Boolean) -> Unit,
    onPauseManual: () -> Unit,
    onResumeManual: () -> Unit,
    onFinishWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showStopDialog by remember { mutableStateOf(false) }

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text(if (language == AppLanguage.INDONESIAN) "Akhiri Sesi Olahraga?" else "Finish Workout?") },
            text = {
                Text(
                    if (language == AppLanguage.INDONESIAN)
                        "Sesi akan disimpan dan ringkasan beserta fun fact akan ditampilkan."
                    else "Your session will be saved and the summary will be shown."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStopDialog = false
                        onFinishWorkout()
                    }
                ) {
                    Text(if (language == AppLanguage.INDONESIAN) "Ya, Akhiri" else "Yes, Finish")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopDialog = false }) {
                    Text(strings.resumeBtn)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sportIcon(snapshot.sportType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = snapshot.sportType.label(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val stateText = when (snapshot.state) {
                        WorkoutState.RUNNING -> strings.stateRunning
                        WorkoutState.PAUSED_AUTO -> strings.stateAutoPaused
                        WorkoutState.PAUSED_MANUAL -> strings.stateManualPaused
                        else -> ""
                    }
                    val stateColor = when (snapshot.state) {
                        WorkoutState.RUNNING -> MaterialTheme.colorScheme.primary
                        WorkoutState.PAUSED_AUTO -> WarmAmber
                        WorkoutState.PAUSED_MANUAL -> SoftCoral
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(
                        text = stateText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = stateColor
                    )
                }
            }

            if (snapshot.lockModeEnabled) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.lockedBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = Formatters.formatDuration(snapshot.movingSeconds),
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${strings.movingTimeLabel}  •  ${strings.totalLabel} ${Formatters.formatDuration(snapshot.elapsedSeconds)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiveStatBox(
                    label = strings.distanceLabel,
                    value = Formatters.formatDistanceKm(snapshot.distanceMeters),
                    unit = "km",
                    modifier = Modifier.weight(1f)
                )
                LiveStatBox(
                    label = if (snapshot.sportType == SportType.CYCLING) strings.speedNowLabel else strings.paceNowLabel,
                    value = if (snapshot.sportType == SportType.CYCLING)
                        Formatters.formatSpeedKmh(snapshot.currentSpeedKmh)
                    else
                        Formatters.formatPace(Formatters.speedToPaceSeconds(snapshot.currentSpeedKmh)),
                    unit = if (snapshot.sportType == SportType.CYCLING) Formatters.speedUnit(language) else "/km",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiveStatBox(
                    label = strings.avgLabel,
                    value = if (snapshot.sportType == SportType.CYCLING)
                        Formatters.formatSpeedKmh(snapshot.avgSpeedKmh)
                    else
                        Formatters.formatPace(Formatters.speedToPaceSeconds(snapshot.avgSpeedKmh)),
                    unit = if (snapshot.sportType == SportType.CYCLING) Formatters.speedUnit(language) else "/km",
                    modifier = Modifier.weight(1f)
                )
                LiveStatBox(
                    label = strings.maxLabel,
                    value = Formatters.formatSpeedKmh(snapshot.maxSpeedKmh),
                    unit = Formatters.speedUnit(language),
                    modifier = Modifier.weight(1f)
                )
            }

            if (snapshot.sportType == SportType.WALKING || snapshot.sportType == SportType.RUNNING) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.stepsLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${snapshot.steps}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.autoSwitch,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (snapshot.lockModeEnabled) {
                                if (language == AppLanguage.INDONESIAN) "Dipaksa aktif oleh Lock Mode" else "Forced active by Lock Mode"
                            } else if (snapshot.autoSwitchEnabled) {
                                strings.autoSwitchDesc
                            } else {
                                if (language == AppLanguage.INDONESIAN) "Nonaktif (kontrol manual)" else "Off (manual control)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = snapshot.autoSwitchEnabled,
                        onCheckedChange = onToggleAutoSwitch,
                        enabled = !snapshot.lockModeEnabled
                    )
                }
            }

            if (snapshot.lockModeEnabled) {
                HoldToUnlockButton(
                    onUnlocked = { onToggleLockMode(false) }
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleLockMode(true) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.lockBtn, maxLines = 1, softWrap = false)
                    }

                    val isPaused = snapshot.state == WorkoutState.PAUSED_MANUAL ||
                        snapshot.state == WorkoutState.PAUSED_AUTO
                    Button(
                        onClick = { if (isPaused) onResumeManual() else onPauseManual() },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPaused) strings.resumeBtn else strings.pauseBtn, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = { showStopDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SoftCoral),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.finishBtn, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

private fun sportIcon(sportType: SportType) = when (sportType) {
    SportType.CYCLING -> Icons.AutoMirrored.Rounded.DirectionsBike
    SportType.RUNNING -> Icons.AutoMirrored.Rounded.DirectionsRun
    SportType.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
}

@Composable
private fun SportModeCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveStatBox(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun GpsStatusPill(
    hasPermission: Boolean,
    gpsReady: Boolean,
    accuracy: Float?
) {
    val bgColor = when {
        !hasPermission -> MaterialTheme.colorScheme.surfaceVariant
        gpsReady -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val text = when {
        !hasPermission -> "GPS Off"
        gpsReady -> "GPS (${accuracy?.toInt() ?: 0}m)"
        else -> "GPS..."
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (gpsReady) Icons.Rounded.GpsFixed else Icons.Rounded.GpsNotFixed,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = if (gpsReady) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
