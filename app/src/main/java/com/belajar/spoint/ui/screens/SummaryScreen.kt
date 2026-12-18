package com.belajar.spoint.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.data.FunFactProvider
import com.belajar.spoint.data.SpointStrings
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import com.belajar.spoint.ui.components.RouteGridCanvas
import com.belajar.spoint.ui.components.SplitsBarChart

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    session: WorkoutSession,
    strings: SpointStrings,
    language: AppLanguage,
    onRenameTitle: (String) -> Unit,
    onShareCard: () -> Unit,
    onSaveCardToGallery: () -> Unit,
    onSharePhotoGallery: () -> Unit,
    onSharePhotoCamera: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var draftTitle by remember(session.title) { mutableStateOf(session.title) }

    val localizedFunFact = remember(session.distanceMeters, language) {
        FunFactProvider.generate(session.distanceMeters, language)
    }

    if (showShareSheet) {
        ModalBottomSheet(onDismissRequest = { showShareSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = strings.shareSheetTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                ListItem(
                    headlineContent = { Text(strings.shareClassicTitle, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(strings.shareClassicDesc) },
                    leadingContent = { Icon(Icons.Rounded.Style, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showShareSheet = false
                        onShareCard()
                    }
                )
                ListItem(
                    headlineContent = { Text(strings.saveGalleryTitle, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(strings.saveGalleryDesc) },
                    leadingContent = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showShareSheet = false
                        onSaveCardToGallery()
                    }
                )
                ListItem(
                    headlineContent = { Text(strings.shareOverlayGalleryTitle, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(strings.shareOverlayGalleryDesc) },
                    leadingContent = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showShareSheet = false
                        onSharePhotoGallery()
                    }
                )
                ListItem(
                    headlineContent = { Text(strings.shareOverlayCameraTitle, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(strings.shareOverlayCameraDesc) },
                    leadingContent = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showShareSheet = false
                        onSharePhotoCamera()
                    }
                )
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(strings.renameTitleDialog) },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    singleLine = true,
                    label = { Text(strings.renameFieldLabel) }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draftTitle.isNotBlank()) {
                            onRenameTitle(draftTitle.trim())
                        }
                        showRenameDialog = false
                    }
                ) { Text(strings.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.closeBtn)
            }
            Text(
                text = strings.summaryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { showShareSheet = true }) {
                Icon(Icons.Rounded.Share, contentDescription = strings.shareBtn)
            }
        }

        // Session Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                val sportIcon = when (session.sportType) {
                    SportType.CYCLING -> Icons.AutoMirrored.Rounded.DirectionsBike
                    SportType.RUNNING -> Icons.AutoMirrored.Rounded.DirectionsRun
                    SportType.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
                }
                Icon(
                    imageVector = sportIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { showRenameDialog = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = strings.renameTitleDialog,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = Formatters.formatDateTime(session.startTimeMillis, language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Hero Stats 2x2 Grid
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    SummaryStatItem(
                        label = strings.summaryDistance,
                        value = "${Formatters.formatDistanceKm(session.distanceMeters)} km",
                        icon = Icons.Outlined.LocationOn,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatItem(
                        label = strings.summaryMovingTime,
                        value = Formatters.formatDurationReadable(session.movingSeconds, language),
                        icon = Icons.Outlined.Timer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    SummaryStatItem(
                        label = if (session.sportType == SportType.CYCLING) strings.summaryAvgSpeed else strings.summaryAvgPace,
                        value = Formatters.formatPrimaryMetric(session.sportType, session.avgSpeedKmh, language),
                        icon = Icons.Outlined.Speed,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatItem(
                        label = strings.summaryMaxSpeed,
                        value = "${Formatters.formatSpeedKmh(session.maxSpeedKmh)} ${Formatters.speedUnit(language)}",
                        icon = Icons.Outlined.Bolt,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "${strings.summaryElapsedPrefix} ${Formatters.formatDurationReadable(session.elapsedSeconds, language)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (session.steps > 0) {
                    Text(
                        text = "${strings.stepsLabel}: ${session.steps}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (session.routePoints.size >= 2) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.routeCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    RouteGridCanvas(
                        points = session.routePoints,
                        isMini = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                }
            }
        }

        // Splits per 1 km
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.splitsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (session.sportType == SportType.CYCLING) Formatters.speedUnit(language) else "/km",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SplitsBarChart(
                    splits = session.splits,
                    sportType = session.sportType,
                    language = language
                )

                if (session.splits.any { it.isPartial }) {
                    Text(
                        text = strings.partialSplitNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Fun Fact Highlight Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    val factIcon = when (localizedFunFact.category) {
                        "mountain" -> Icons.Rounded.Landscape
                        "bridge" -> Icons.Rounded.Route
                        else -> Icons.Rounded.AutoAwesome
                    }
                    Icon(
                        imageVector = factIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.funFactTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = localizedFunFact.text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(strings.closeBtn)
            }
            Button(
                onClick = { showShareSheet = true },
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.shareBtn)
            }
        }
    }
}

@Composable
private fun SummaryStatItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
