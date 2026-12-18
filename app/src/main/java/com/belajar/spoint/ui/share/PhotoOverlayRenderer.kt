package com.belajar.spoint.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.DrawableCompat
import com.belajar.spoint.R
import com.belajar.spoint.data.AppStringsProvider
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import com.belajar.spoint.tracking.RouteSmoother
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object PhotoOverlayRenderer {

    fun loadOrientedBitmap(context: Context, uri: Uri, maxDimension: Int = 1920): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        while (longest / sampleSize > maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotation = readExifRotation(context, uri)
        if (rotation == 0f) return raw

        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated != raw) raw.recycle()
        return rotated
    }

    private fun readExifRotation(context: Context, uri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    fun renderToBitmap(
        context: Context,
        sourceBitmap: Bitmap,
        session: WorkoutSession,
        language: AppLanguage,
        textColorArgb: Int,
        backdropStyle: OverlayBackdropStyle,
        textAlignment: OverlayTextAlignment,
        showRouteSilhouette: Boolean,
        overlayScale: Float,
        normalizedCenterX: Float,
        normalizedCenterY: Float
    ): Bitmap {
        val strings = AppStringsProvider.get(language)
        val outBitmap = sourceBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(outBitmap)

        val w = outBitmap.width.toFloat()
        val h = outBitmap.height.toFloat()
        val safeScale = OverlayGeometry.clampScale(overlayScale)

        // Match Compose preview proportions relative to photo width (~328dp reference width)
        val dp = (w / 328f) * safeScale

        val useShadow = backdropStyle == OverlayBackdropStyle.TRANSPARENT ||
            backdropStyle == OverlayBackdropStyle.OUTLINE ||
            backdropStyle == OverlayBackdropStyle.GLASSMORPHISM
        val shadowColor = if (textColorArgb == 0xFF141816.toInt()) 0x66FFFFFF.toInt() else 0x88000000.toInt()

        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorArgb
            textSize = 10.5f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            if (useShadow) setShadowLayer(3f * dp, 0f, 1f * dp, shadowColor)
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorArgb
            alpha = 215
            textSize = 9.5f * dp
            if (useShadow) setShadowLayer(2.5f * dp, 0f, 1f * dp, shadowColor)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorArgb
            textSize = 14f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            if (useShadow) setShadowLayer(3.5f * dp, 0f, 1f * dp, shadowColor)
        }

        val padX = 14f * dp
        val padY = 10f * dp
        val headerIconSize = 15f * dp
        val headerGap = 6f * dp
        val headerText = "STADIA • ${session.sportType.label(language).uppercase()}"
        val headerTotalW = headerIconSize + headerGap + headerPaint.measureText(headerText)

        val labelIconSize = 11f * dp
        val labelGap = 3f * dp
        val labelValueGap = 2f * dp
        val headerToStatsGap = 6f * dp
        val rowGap = 8f * dp

        val distVal = "${Formatters.formatDistanceKm(session.distanceMeters)} km"
        val timeVal = Formatters.formatDurationReadable(session.movingSeconds, language)
        val avgLabel = if (session.sportType == SportType.CYCLING) strings.overlayAvgSpeedShort else strings.overlayAvgPaceShort
        val avgVal = Formatters.formatPrimaryMetric(session.sportType, session.avgSpeedKmh, language)

        val maxContentW = maxOf(
            headerTotalW,
            labelIconSize + labelGap + labelPaint.measureText(strings.overlayDistShort),
            labelIconSize + labelGap + labelPaint.measureText(strings.overlayTimeShort),
            labelIconSize + labelGap + labelPaint.measureText(avgLabel),
            valuePaint.measureText(distVal),
            valuePaint.measureText(timeVal),
            valuePaint.measureText(avgVal)
        )

        val headerFm = headerPaint.fontMetrics
        val labelFm = labelPaint.fontMetrics
        val valueFm = valuePaint.fontMetrics

        val hasRoute = showRouteSilhouette && session.routePoints.size >= 2
        val routeW = 86f * dp
        val routeH = 44f * dp
        val routeGap = if (hasRoute) 6f * dp else 0f

        val headerLineH = maxOf(headerIconSize, headerFm.descent - headerFm.ascent)
        val labelLineH = maxOf(labelIconSize, labelFm.descent - labelFm.ascent)
        val valueLineH = valueFm.descent - valueFm.ascent
        val statBlockH = labelLineH + labelValueGap + valueLineH

        val effectiveMaxW = if (hasRoute) maxOf(maxContentW, routeW) else maxContentW
        val boxWidth = (effectiveMaxW + padX * 2f).coerceIn(110f * dp, w * 0.88f)
        val boxHeight = padY * 2f + (if (hasRoute) routeH + routeGap else 0f) +
            headerLineH + headerToStatsGap + statBlockH * 3f + rowGap * 2f

        val (cxNorm, cyNorm) = OverlayGeometry.clampCenter(
            normalizedCenterX,
            normalizedCenterY,
            (boxWidth / 2f) / w,
            (boxHeight / 2f) / h
        )

        val centerX = cxNorm * w
        val centerY = cyNorm * h
        val left = centerX - boxWidth / 2f
        val top = centerY - boxHeight / 2f
        val right = centerX + boxWidth / 2f
        val bottom = centerY + boxHeight / 2f
        val rect = RectF(left, top, right, bottom)
        val corner = 14f * dp

        when (backdropStyle) {
            OverlayBackdropStyle.TRANSPARENT -> Unit
            OverlayBackdropStyle.DARK_FROSTED -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99141A16.toInt() }
                canvas.drawRoundRect(rect, corner, corner, bgPaint)
            }
            OverlayBackdropStyle.LIGHT_FROSTED -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB8FFFFFF.toInt() }
                canvas.drawRoundRect(rect, corner, corner, bgPaint)
            }
            OverlayBackdropStyle.OUTLINE -> {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f * dp
                    alpha = 210
                }
                canvas.drawRoundRect(rect, corner, corner, strokePaint)
            }
            OverlayBackdropStyle.GLASSMORPHISM -> {
                drawGlassmorphismBackdrop(canvas, sourceBitmap, rect, corner, dp)
            }
        }

        fun alignedX(contentWidth: Float): Float = when (textAlignment) {
            OverlayTextAlignment.LEFT -> left + padX
            OverlayTextAlignment.CENTER -> centerX - contentWidth / 2f
            OverlayTextAlignment.RIGHT -> right - padX - contentWidth
        }

        // Draw Header with exact vertical-center alignment between icon and text
        var cursorY = top + padY
        if (hasRoute) {
            val normalizedPts = RouteSmoother.normalizeToUnitBox(session.routePoints, padding = 0.08f)
            if (normalizedPts.size >= 2) {
                val rx = alignedX(routeW)
                val ry = cursorY
                val routePath = Path().apply {
                    normalizedPts.forEachIndexed { idx, (nx, ny) ->
                        val px = rx + nx * routeW
                        val py = ry + ny * routeH
                        if (idx == 0) moveTo(px, py) else lineTo(px, py)
                    }
                }
                val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = 2.2f * dp
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    if (useShadow) setShadowLayer(2.5f * dp, 0f, 1f * dp, shadowColor)
                }
                canvas.drawPath(routePath, routePaint)
            }
            cursorY += routeH + routeGap
        }

        val headerCenterY = cursorY + headerLineH / 2f
        val headerBaselineY = headerCenterY - (headerFm.ascent + headerFm.descent) / 2f
        val headerX = alignedX(headerTotalW)
        val sportIconRes = when (session.sportType) {
            SportType.CYCLING -> R.drawable.ic_sport_bike
            SportType.RUNNING -> R.drawable.ic_sport_run
            SportType.WALKING -> R.drawable.ic_sport_walk
        }
        drawTintedIcon(
            context, canvas, sportIconRes,
            left = headerX.roundToInt(),
            top = (headerCenterY - headerIconSize / 2f).roundToInt(),
            sizePx = headerIconSize.roundToInt(),
            tintColor = textColorArgb
        )
        canvas.drawText(headerText, headerX + headerIconSize + headerGap, headerBaselineY, headerPaint)

        cursorY += headerLineH + headerToStatsGap

        // Draw 3 vertical stats with exact vertical-center alignment between label icons and text
        val items = listOf(
            Triple(R.drawable.ic_stat_location, strings.overlayDistShort, distVal),
            Triple(R.drawable.ic_stat_timer, strings.overlayTimeShort, timeVal),
            Triple(R.drawable.ic_stat_speed, avgLabel, avgVal)
        )

        items.forEachIndexed { index, (iconRes, label, value) ->
            val labelCenterY = cursorY + labelLineH / 2f
            val labelBaselineY = labelCenterY - (labelFm.ascent + labelFm.descent) / 2f
            val labelTotalW = labelIconSize + labelGap + labelPaint.measureText(label)
            val lx = alignedX(labelTotalW)

            drawTintedIcon(
                context, canvas, iconRes,
                left = lx.roundToInt(),
                top = (labelCenterY - labelIconSize / 2f).roundToInt(),
                sizePx = labelIconSize.roundToInt(),
                tintColor = textColorArgb
            )
            canvas.drawText(label, lx + labelIconSize + labelGap, labelBaselineY, labelPaint)

            val valueTopY = cursorY + labelLineH + labelValueGap
            val valueCenterY = valueTopY + valueLineH / 2f
            val valueBaselineY = valueCenterY - (valueFm.ascent + valueFm.descent) / 2f
            val vx = alignedX(valuePaint.measureText(value))
            canvas.drawText(value, vx, valueBaselineY, valuePaint)

            cursorY += statBlockH
            if (index < items.lastIndex) {
                cursorY += rowGap
            }
        }

        return outBitmap
    }

    private fun drawGlassmorphismBackdrop(
        canvas: Canvas,
        sourceBitmap: Bitmap,
        rect: RectF,
        corner: Float,
        dp: Float
    ) {
        val srcRect = Rect(
            rect.left.toInt().coerceIn(0, sourceBitmap.width - 1),
            rect.top.toInt().coerceIn(0, sourceBitmap.height - 1),
            rect.right.toInt().coerceIn(1, sourceBitmap.width),
            rect.bottom.toInt().coerceIn(1, sourceBitmap.height)
        )
        if (srcRect.width() > 8 && srcRect.height() > 8) {
            val crop = Bitmap.createBitmap(
                sourceBitmap,
                srcRect.left,
                srcRect.top,
                srcRect.width(),
                srcRect.height()
            )
            val tinyW = (srcRect.width() / 14).coerceAtLeast(4)
            val tinyH = (srcRect.height() / 14).coerceAtLeast(4)
            val tiny = Bitmap.createScaledBitmap(crop, tinyW, tinyH, true)
            val blurred = Bitmap.createScaledBitmap(tiny, srcRect.width(), srcRect.height(), true)
            crop.recycle()
            tiny.recycle()

            val clipPath = Path().apply {
                addRoundRect(rect, corner, corner, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(blurred, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            blurred.recycle()
        }

        val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x36FFFFFF }
        canvas.drawRoundRect(rect, corner, corner, frostPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x72FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * dp
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)
    }

    fun renderAndShare(
        context: Context,
        sourceBitmap: Bitmap,
        session: WorkoutSession,
        language: AppLanguage,
        textColorArgb: Int,
        backdropStyle: OverlayBackdropStyle,
        textAlignment: OverlayTextAlignment,
        showRouteSilhouette: Boolean,
        overlayScale: Float,
        normalizedCenterX: Float,
        normalizedCenterY: Float
    ) {
        val outBitmap = renderToBitmap(
            context, sourceBitmap, session, language, textColorArgb,
            backdropStyle, textAlignment, showRouteSilhouette, overlayScale, normalizedCenterX, normalizedCenterY
        )

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "stadia_overlay_${session.id}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            outBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        outBitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${session.title} — Stadia")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, AppStringsProvider.get(language).shareBtn))
    }

    fun saveToGallery(
        context: Context,
        sourceBitmap: Bitmap,
        session: WorkoutSession,
        language: AppLanguage,
        textColorArgb: Int,
        backdropStyle: OverlayBackdropStyle,
        textAlignment: OverlayTextAlignment,
        showRouteSilhouette: Boolean,
        overlayScale: Float,
        normalizedCenterX: Float,
        normalizedCenterY: Float
    ): Boolean {
        val outBitmap = renderToBitmap(
            context, sourceBitmap, session, language, textColorArgb,
            backdropStyle, textAlignment, showRouteSilhouette, overlayScale, normalizedCenterX, normalizedCenterY
        )
        val ok = GallerySaver.savePngToGallery(
            context,
            outBitmap,
            "Stadia_Overlay_${session.id}_${System.currentTimeMillis()}"
        )
        outBitmap.recycle()
        return ok
    }

    private fun drawTintedIcon(
        context: Context,
        canvas: Canvas,
        drawableRes: Int,
        left: Int,
        top: Int,
        sizePx: Int,
        tintColor: Int
    ) {
        val drawable = ContextCompat.getDrawable(context, drawableRes)?.mutate() ?: return
        DrawableCompat.setTint(drawable, tintColor)
        drawable.setBounds(left, top, left + sizePx, top + sizePx)
        drawable.draw(canvas)
    }
}
