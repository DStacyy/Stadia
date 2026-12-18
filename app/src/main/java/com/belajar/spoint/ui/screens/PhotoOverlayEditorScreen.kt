package com.belajar.spoint.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.data.SpointStrings
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import com.belajar.spoint.tracking.RouteSmoother
import com.belajar.spoint.ui.share.OverlayBackdropStyle
import com.belajar.spoint.ui.share.OverlayGeometry
import com.belajar.spoint.ui.share.OverlayPalette
import com.belajar.spoint.ui.share.OverlayTextAlignment
import com.belajar.spoint.ui.share.PhotoOverlayRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun PhotoOverlayEditorScreen(
    session: WorkoutSession,
    photoUri: Uri,
    strings: SpointStrings,
    language: AppLanguage,
    onPickGallery: () -> Unit,
    onTakeCamera: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val bitmapState by produceState<Bitmap?>(initialValue = null, key1 = photoUri) {
        value = withContext(Dispatchers.IO) {
            PhotoOverlayRenderer.loadOrientedBitmap(context, photoUri)
        }
    }

    var selectedColor by remember { mutableStateOf(OverlayPalette.colors.first()) }
    var backdropStyle by remember { mutableStateOf(OverlayBackdropStyle.TRANSPARENT) }
    var textAlignment by remember { mutableStateOf(OverlayTextAlignment.LEFT) }
    var showRouteSilhouette by remember { mutableStateOf(false) }
    var overlayScale by remember { mutableFloatStateOf(1.0f) }
    var centerX by remember { mutableFloatStateOf(0.36f) }
    var centerY by remember { mutableFloatStateOf(0.74f) }
    var measuredBoxSize by remember { mutableStateOf(IntSize.Zero) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1310))
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.closeBtn,
                    tint = Color.White
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = strings.overlayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = strings.overlayHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
            Row {
                IconButton(onClick = onPickGallery) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Gallery", tint = Color.White)
                }
                IconButton(onClick = onTakeCamera) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = "Camera", tint = Color.White)
                }
            }
        }

        // Photo Canvas Area (full-canvas pinch/spread + drag + exact aspect ratio)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val loadedBitmap = bitmapState
            if (loadedBitmap == null) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            } else {
                val aspect = (loadedBitmap.width.toFloat() / loadedBitmap.height.toFloat())
                    .coerceIn(0.4f, 2.5f)

                BoxWithConstraints(
                    modifier = Modifier
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    val containerMaxWidth = maxWidth
                    val containerWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
                    val containerHeightPx = with(LocalDensity.current) { maxHeight.toPx() }
                    val fallbackWidthPx = with(LocalDensity.current) { (150.dp * overlayScale).toPx() }
                    val fallbackHeightPx = with(LocalDensity.current) { (150.dp * overlayScale).toPx() }

                    val actualBoxW = if (measuredBoxSize.width > 0) measuredBoxSize.width.toFloat() else fallbackWidthPx
                    val actualBoxH = if (measuredBoxSize.height > 0) measuredBoxSize.height.toFloat() else fallbackHeightPx
                    val currentBoxW by rememberUpdatedState(actualBoxW)
                    val currentBoxH by rememberUpdatedState(actualBoxH)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(containerWidthPx, containerHeightPx) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = OverlayGeometry.clampScale(overlayScale * zoom)
                                    overlayScale = newScale
                                    val nextX = centerX + pan.x / containerWidthPx
                                    val nextY = centerY + pan.y / containerHeightPx
                                    val (nx, ny) = OverlayGeometry.clampCenter(
                                        nextX,
                                        nextY,
                                        (currentBoxW / 2f) / containerWidthPx,
                                        (currentBoxH / 2f) / containerHeightPx
                                    )
                                    centerX = nx
                                    centerY = ny
                                }
                            }
                    ) {
                        Image(
                            bitmap = loadedBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        val (clampedX, clampedY) = OverlayGeometry.clampCenter(
                            centerX,
                            centerY,
                            (actualBoxW / 2f) / containerWidthPx,
                            (actualBoxH / 2f) / containerHeightPx
                        )
                        val offsetX = (clampedX * containerWidthPx - actualBoxW / 2f).roundToInt()
                        val offsetY = (clampedY * containerHeightPx - actualBoxH / 2f).roundToInt()

                        val textColor = Color(selectedColor.colorArgb)
                        val bgColor = when (backdropStyle) {
                            OverlayBackdropStyle.TRANSPARENT, OverlayBackdropStyle.OUTLINE -> Color.Transparent
                            OverlayBackdropStyle.DARK_FROSTED -> Color(0x99141A16)
                            OverlayBackdropStyle.LIGHT_FROSTED -> Color(0xB8FFFFFF)
                            OverlayBackdropStyle.GLASSMORPHISM -> Color(0x36FFFFFF)
                        }
                        val borderMod = when (backdropStyle) {
                            OverlayBackdropStyle.OUTLINE -> Modifier.border(
                                width = (1.5f * overlayScale).dp,
                                color = textColor.copy(alpha = 0.82f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OverlayBackdropStyle.GLASSMORPHISM -> Modifier.border(
                                width = (1.2f * overlayScale).dp,
                                color = Color.White.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            else -> Modifier
                        }

                        val useShadow = backdropStyle == OverlayBackdropStyle.TRANSPARENT ||
                            backdropStyle == OverlayBackdropStyle.OUTLINE ||
                            backdropStyle == OverlayBackdropStyle.GLASSMORPHISM
                        val shadow = if (useShadow) {
                            val sColor = if (selectedColor.id == "black") Color(0x66FFFFFF) else Color(0x88000000)
                            Shadow(color = sColor, offset = Offset(0f, 2f), blurRadius = 6f)
                        } else null

                        val columnAlignment = when (textAlignment) {
                            OverlayTextAlignment.LEFT -> Alignment.Start
                            OverlayTextAlignment.CENTER -> Alignment.CenterHorizontally
                            OverlayTextAlignment.RIGHT -> Alignment.End
                        }

                        Column(
                            modifier = Modifier
                                .offset { IntOffset(offsetX, offsetY) }
                                .widthIn(min = (110 * overlayScale).dp, max = containerMaxWidth * 0.88f)
                                .onSizeChanged { measuredBoxSize = it }
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgColor)
                                .then(borderMod)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { textAlignment = textAlignment.next() }
                                .padding(horizontal = (14 * overlayScale).dp, vertical = (10 * overlayScale).dp),
                            verticalArrangement = Arrangement.spacedBy((6 * overlayScale).dp),
                            horizontalAlignment = columnAlignment
                        ) {
                            if (showRouteSilhouette && session.routePoints.size >= 2) {
                                val normalizedPts = remember(session.routePoints) {
                                    RouteSmoother.normalizeToUnitBox(session.routePoints, padding = 0.08f)
                                }
                                Canvas(
                                    modifier = Modifier
                                        .size(width = (86 * overlayScale).dp, height = (44 * overlayScale).dp)
                                ) {
                                    val path = Path().apply {
                                        normalizedPts.forEachIndexed { idx, (nx, ny) ->
                                            val px = nx * size.width
                                            val py = ny * size.height
                                            if (idx == 0) moveTo(px, py) else lineTo(px, py)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = textColor,
                                        style = Stroke(
                                            width = (2.2f * overlayScale).dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val sportIcon = when (session.sportType) {
                                    SportType.CYCLING -> Icons.AutoMirrored.Rounded.DirectionsBike
                                    SportType.RUNNING -> Icons.AutoMirrored.Rounded.DirectionsRun
                                    SportType.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
                                }
                                Icon(
                                    imageVector = sportIcon,
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size((15 * overlayScale).dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "STADIA • ${session.sportType.label(language).uppercase()}",
                                    style = TextStyle(
                                        color = textColor,
                                        fontSize = (10.5f * overlayScale).sp,
                                        fontWeight = FontWeight.Bold,
                                        shadow = shadow
                                    )
                                )
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy((8 * overlayScale).dp),
                                horizontalAlignment = columnAlignment
                            ) {
                                OverlayStatCol(
                                    icon = Icons.Outlined.LocationOn,
                                    label = strings.overlayDistShort,
                                    value = "${Formatters.formatDistanceKm(session.distanceMeters)} km",
                                    color = textColor,
                                    scale = overlayScale,
                                    shadow = shadow,
                                    alignment = columnAlignment
                                )
                                OverlayStatCol(
                                    icon = Icons.Outlined.Timer,
                                    label = strings.overlayTimeShort,
                                    value = Formatters.formatDurationReadable(session.movingSeconds, language),
                                    color = textColor,
                                    scale = overlayScale,
                                    shadow = shadow,
                                    alignment = columnAlignment
                                )
                                OverlayStatCol(
                                    icon = Icons.Outlined.Speed,
                                    label = if (session.sportType == SportType.CYCLING) {
                                        strings.overlayAvgSpeedShort
                                    } else {
                                        strings.overlayAvgPaceShort
                                    },
                                    value = Formatters.formatPrimaryMetric(session.sportType, session.avgSpeedKmh, language),
                                    color = textColor,
                                    scale = overlayScale,
                                    shadow = shadow,
                                    alignment = columnAlignment
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls Bar
        Surface(
            color = Color(0xFF171E1A),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OverlayPalette.colors.forEach { option ->
                        val isSelected = option.id == selectedColor.id
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 34.dp else 28.dp)
                                .clip(CircleShape)
                                .background(Color(option.colorArgb))
                                .border(
                                    width = if (isSelected) 3.dp else 1.5.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = option }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { backdropStyle = backdropStyle.next() },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Icon(
                                Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (language == AppLanguage.INDONESIAN) backdropStyle.labelId else backdropStyle.labelEn,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        if (session.routePoints.size >= 2) {
                            OutlinedButton(
                                onClick = { showRouteSilhouette = !showRouteSilhouette },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (showRouteSilhouette) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.35f)
                                )
                            ) {
                                Icon(
                                    Icons.Rounded.Route,
                                    contentDescription = null,
                                    tint = if (showRouteSilhouette) MaterialTheme.colorScheme.primary else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.routeToggleBtn,
                                    color = if (showRouteSilhouette) MaterialTheme.colorScheme.primary else Color.White,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedIconButton(
                            enabled = bitmapState != null,
                            onClick = {
                                bitmapState?.let { bmp ->
                                    val saved = PhotoOverlayRenderer.saveToGallery(
                                        context, bmp, session, language, selectedColor.colorArgb,
                                        backdropStyle, textAlignment, showRouteSilhouette, overlayScale, centerX, centerY
                                    )
                                    Toast.makeText(
                                        context,
                                        if (saved) strings.savedToGalleryMsg else strings.saveFailedMsg,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = strings.saveGalleryBtn, tint = Color.White)
                        }

                        Button(
                            enabled = bitmapState != null,
                            onClick = {
                                bitmapState?.let { bmp ->
                                    PhotoOverlayRenderer.renderAndShare(
                                        context, bmp, session, language, selectedColor.colorArgb,
                                        backdropStyle, textAlignment, showRouteSilhouette, overlayScale, centerX, centerY
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.shareBtn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayStatCol(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    color: Color,
    scale: Float,
    shadow: Shadow?,
    alignment: Alignment.Horizontal = Alignment.Start,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color.copy(alpha = 0.85f),
                modifier = Modifier.size((11 * scale).dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                style = TextStyle(
                    color = color.copy(alpha = 0.85f),
                    fontSize = (9.5f * scale).sp,
                    shadow = shadow
                )
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TextStyle(
                color = color,
                fontSize = (14 * scale).sp,
                fontWeight = FontWeight.Bold,
                shadow = shadow
            ),
            maxLines = 1
        )
    }
}
