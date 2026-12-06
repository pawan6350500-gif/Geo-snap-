package com.example.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.camera.core.ImageProxy
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.AspectRatioMode
import com.example.model.CameraFilter
import com.example.model.LiveDateTime
import com.example.model.LocationData
import com.example.model.SnapFrameStyle
import com.example.model.StampConfig
import com.example.model.StampPosition
import com.example.model.StampTemplate
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

object PhotoStamper {

    fun processImageProxy(
        context: Context,
        imageProxy: ImageProxy,
        isFrontCamera: Boolean,
        aspectRatio: AspectRatioMode,
        filter: CameraFilter,
        stampConfig: StampConfig,
        location: LocationData,
        dateTime: LiveDateTime,
    ): Bitmap {
        val rawBitmap = imageProxyToBitmap(imageProxy)
        val oriented = orientBitmap(
            source = rawBitmap,
            rotationDegrees = imageProxy.imageInfo.rotationDegrees,
            mirrorHorizontal = isFrontCamera,
        )
        if (oriented !== rawBitmap) rawBitmap.recycle()

        return processBitmap(
            context = context,
            sourceBitmap = oriented,
            recycleSource = true,
            aspectRatio = aspectRatio,
            filter = filter,
            stampConfig = stampConfig,
            location = location,
            dateTime = dateTime,
        )
    }

    internal fun processBitmap(
        context: Context,
        sourceBitmap: Bitmap,
        recycleSource: Boolean = false,
        aspectRatio: AspectRatioMode,
        filter: CameraFilter,
        stampConfig: StampConfig,
        location: LocationData,
        dateTime: LiveDateTime,
    ): Bitmap {
        val bounded = scaleDownIfNeeded(sourceBitmap)
        if (recycleSource && bounded !== sourceBitmap && !sourceBitmap.isRecycled) {
            sourceBitmap.recycle()
        }

        val cropped = cropToAspectRatio(bounded, aspectRatio)
        if ((recycleSource || bounded !== sourceBitmap) && cropped !== bounded && !bounded.isRecycled) {
            bounded.recycle()
        }

        val result = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // 1. Apply ColorMatrix Filter
        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (filter != CameraFilter.NORMAL) {
            filterPaint.colorFilter = ColorMatrixColorFilter(ColorMatrix(filter.colorMatrix))
        }
        canvas.drawBitmap(cropped, 0f, 0f, filterPaint)
        if (cropped !== sourceBitmap || recycleSource) {
            if (!cropped.isRecycled) cropped.recycle()
        }

        val w = result.width.toFloat()
        val h = result.height.toFloat()

        // 2. Subtle atmospheric tint + cinematic radial vignette
        if (filter.previewOverlayArgb != 0L) {
            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = filter.previewOverlayArgb.toInt()
                alpha = ((color ushr 24) * 0.55f).roundToInt().coerceIn(0, 75)
            }
            canvas.drawRect(0f, 0f, w, h, tintPaint)
        }
        if (filter.vignetteStrength > 0.01f) {
            val vigRadius = min(w, h) * 0.85f
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f,
                    h / 2f,
                    vigRadius,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                        Color.argb((filter.vignetteStrength * 190).roundToInt().coerceIn(0, 210), 0, 0, 0),
                    ),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w, h, vignettePaint)
        }

        val displayTypeface = ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
        val bodyTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val monoTypeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        // 3. Draw Snap Creative Frame
        drawSnapFrame(
            canvas = canvas,
            w = w,
            h = h,
            frameStyle = stampConfig.frameStyle,
            monoTypeface = monoTypeface,
            dateTime = dateTime,
        )

        // 4. Draw Selected GPS Stamp Template
        if (stampConfig.template != StampTemplate.OFF) {
            when (stampConfig.template) {
                StampTemplate.GEO_CARD -> drawGeoCardStamp(
                    canvas, w, h, stampConfig, location, dateTime, displayTypeface, bodyTypeface, monoTypeface
                )
                StampTemplate.FIELD_PRO -> drawFieldProStamp(
                    canvas, w, h, stampConfig, location, dateTime, displayTypeface, bodyTypeface, monoTypeface
                )
                StampTemplate.SNAP_GEO -> drawSnapGeoStamp(
                    canvas, w, h, stampConfig, location, dateTime, displayTypeface, monoTypeface
                )
                StampTemplate.MINIMAL_CORNER -> drawMinimalCornerStamp(
                    canvas, w, h, stampConfig, location, dateTime, displayTypeface, bodyTypeface, monoTypeface
                )
                StampTemplate.POSTCARD -> drawPostcardStamp(
                    canvas, w, h, stampConfig, location, dateTime, displayTypeface, bodyTypeface, monoTypeface
                )
                StampTemplate.OFF -> Unit
            }
        }

        return result
    }

    private const val MAX_LONG_EDGE_PX = 2048

    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        if (imageProxy.format == android.graphics.ImageFormat.JPEG) {
            val buffer = imageProxy.planes[0].buffer
            buffer.rewind()
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            if (maxDim > MAX_LONG_EDGE_PX) {
                while (maxDim / (sampleSize * 2) >= MAX_LONG_EDGE_PX) {
                    sampleSize *= 2
                }
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
            if (decoded != null) {
                return scaleDownIfNeeded(decoded)
            }
        }

        // CameraX built-in converter safely handles YUV_420_888, RGBA_8888, and JPEG fallback
        return scaleDownIfNeeded(imageProxy.toBitmap())
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val maxDim = maxOf(bitmap.width, bitmap.height)
        if (maxDim <= MAX_LONG_EDGE_PX || maxDim <= 0) return bitmap
        val ratio = MAX_LONG_EDGE_PX.toFloat() / maxDim.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private fun orientBitmap(
        source: Bitmap,
        rotationDegrees: Int,
        mirrorHorizontal: Boolean,
    ): Bitmap {
        if (rotationDegrees == 0 && !mirrorHorizontal) return source
        val matrix = Matrix()
        if (rotationDegrees != 0) {
            matrix.postRotate(rotationDegrees.toFloat())
        }
        if (mirrorHorizontal) {
            matrix.postScale(-1f, 1f)
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun cropToAspectRatio(source: Bitmap, mode: AspectRatioMode): Bitmap {
        val targetRatio = mode.ratioWidth.toFloat() / mode.ratioHeight.toFloat()
        val srcW = source.width
        val srcH = source.height
        val currentRatio = srcW.toFloat() / srcH.toFloat()

        if (kotlin.math.abs(currentRatio - targetRatio) < 0.02f) return source

        return if (currentRatio > targetRatio) {
            val newW = (srcH * targetRatio).roundToInt().coerceAtMost(srcW)
            val left = (srcW - newW) / 2
            Bitmap.createBitmap(source, left, 0, newW, srcH)
        } else {
            val newH = (srcW / targetRatio).roundToInt().coerceAtMost(srcH)
            val top = (srcH - newH) / 2
            Bitmap.createBitmap(source, 0, top, srcW, newH)
        }
    }

    private fun drawSnapFrame(
        canvas: Canvas,
        w: Float,
        h: Float,
        frameStyle: SnapFrameStyle,
        monoTypeface: Typeface,
        dateTime: LiveDateTime,
    ) {
        val unit = min(w, h)
        when (frameStyle) {
            SnapFrameStyle.NONE -> Unit

            SnapFrameStyle.VHS_98 -> {
                val pad = unit * 0.045f
                val stroke = unit * 0.004f
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(175, 255, 255, 255)
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                }
                val cornerLen = unit * 0.07f
                // 4 viewfinder corner brackets
                drawCornerBrackets(canvas, pad, pad, w - pad, h - pad, cornerLen, borderPaint)

                // REC indicator top-left
                val dotRadius = unit * 0.011f
                val recPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF4B55") }
                canvas.drawCircle(pad + unit * 0.032f, pad + unit * 0.034f, dotRadius, recPaint)

                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    typeface = Typeface.create(monoTypeface, Typeface.BOLD)
                    textSize = unit * 0.028f
                    setShadowLayer(4f, 0f, 2f, Color.BLACK)
                }
                canvas.drawText("REC  SP  VHS '98", pad + unit * 0.055f, pad + unit * 0.043f, textPaint)

                // Subtle scanlines
                val scanPaint = Paint().apply {
                    color = Color.argb(18, 255, 255, 255)
                    strokeWidth = (unit * 0.0015f).coerceAtLeast(1f)
                }
                var y = 0f
                val step = (unit * 0.012f).coerceAtLeast(6f)
                while (y < h) {
                    canvas.drawLine(0f, y, w, y, scanPaint)
                    y += step
                }
            }

            SnapFrameStyle.CYBER_HUD -> {
                val pad = unit * 0.038f
                val cyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#38BDF8")
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.005f
                    setShadowLayer(8f, 0f, 0f, Color.parseColor("#38BDF8"))
                }
                drawCornerBrackets(canvas, pad, pad, w - pad, h - pad, unit * 0.085f, cyanPaint)

                // Center subtle reticle
                val cx = w / 2f
                val cy = h / 2f
                val reticlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(95, 56, 189, 248)
                    style = Paint.Style.STROKE
                    strokeWidth = unit * 0.0028f
                }
                canvas.drawCircle(cx, cy, unit * 0.035f, reticlePaint)
                canvas.drawLine(cx - unit * 0.055f, cy, cx - unit * 0.02f, cy, reticlePaint)
                canvas.drawLine(cx + unit * 0.02f, cy, cx + unit * 0.055f, cy, reticlePaint)
                canvas.drawLine(cx, cy - unit * 0.055f, cx, cy - unit * 0.02f, reticlePaint)
                canvas.drawLine(cx, cy + unit * 0.02f, cx, cy + unit * 0.055f, reticlePaint)

                val hudLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#38BDF8")
                    typeface = Typeface.create(monoTypeface, Typeface.BOLD)
                    textSize = unit * 0.022f
                }
                canvas.drawText("GEOSNAP // OPTICAL LINK", pad + unit * 0.025f, pad + unit * 0.035f, hudLabel)
            }

            SnapFrameStyle.FILM_35MM -> {
                val stripWidth = unit * 0.042f
                val stripPaint = Paint().apply { color = Color.argb(230, 12, 14, 18) }
                canvas.drawRect(0f, 0f, stripWidth, h, stripPaint)
                canvas.drawRect(w - stripWidth, 0f, w, h, stripPaint)

                val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 235, 240, 248) }
                val holeW = stripWidth * 0.46f
                val holeH = stripWidth * 0.72f
                val gap = holeH * 1.65f
                var y = gap * 0.5f
                while (y + holeH < h) {
                    val leftHole = RectF(
                        (stripWidth - holeW) / 2f,
                        y,
                        (stripWidth + holeW) / 2f,
                        y + holeH,
                    )
                    val rightHole = RectF(
                        w - stripWidth + (stripWidth - holeW) / 2f,
                        y,
                        w - stripWidth + (stripWidth + holeW) / 2f,
                        y + holeH,
                    )
                    canvas.drawRoundRect(leftHole, holeW * 0.25f, holeW * 0.25f, holePaint)
                    canvas.drawRoundRect(rightHole, holeW * 0.25f, holeW * 0.25f, holePaint)
                    y += gap
                }
            }

            SnapFrameStyle.SPARKLE_GLOW -> {
                val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w, h,
                        intArrayOf(
                            Color.argb(58, 255, 184, 0),
                            Color.TRANSPARENT,
                            Color.argb(62, 244, 114, 182),
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w, h, glowPaint)

                val starPositions = listOf(
                    Triple(0.11f, 0.14f, 0.026f),
                    Triple(0.87f, 0.17f, 0.032f),
                    Triple(0.16f, 0.28f, 0.016f),
                    Triple(0.83f, 0.30f, 0.018f),
                    Triple(0.90f, 0.62f, 0.024f),
                    Triple(0.09f, 0.68f, 0.020f),
                )
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(235, 255, 245, 210)
                    setShadowLayer(unit * 0.015f, 0f, 0f, Color.parseColor("#FFB800"))
                }
                for ((rx, ry, rSize) in starPositions) {
                    drawFourPointStar(canvas, w * rx, h * ry, unit * rSize, starPaint)
                }
            }
        }
    }

    private fun drawCornerBrackets(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        len: Float,
        paint: Paint,
    ) {
        // Top-Left
        canvas.drawLine(left, top, left + len, top, paint)
        canvas.drawLine(left, top, left, top + len, paint)
        // Top-Right
        canvas.drawLine(right - len, top, right, top, paint)
        canvas.drawLine(right, top, right, top + len, paint)
        // Bottom-Left
        canvas.drawLine(left, bottom - len, left, bottom, paint)
        canvas.drawLine(left, bottom, left + len, bottom, paint)
        // Bottom-Right
        canvas.drawLine(right, bottom - len, right, bottom, paint)
        canvas.drawLine(right - len, bottom, right, bottom, paint)
    }

    private fun drawFourPointStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, paint: Paint) {
        val inner = radius * 0.22f
        val path = Path().apply {
            moveTo(cx, cy - radius)
            lineTo(cx + inner, cy - inner)
            lineTo(cx + radius, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, cy + radius)
            lineTo(cx - inner, cy + inner)
            lineTo(cx - radius, cy)
            lineTo(cx - inner, cy - inner)
            close()
        }
        canvas.drawPath(path, paint)
    }

    private fun drawGeoCardStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: StampConfig,
        location: LocationData,
        dateTime: LiveDateTime,
        displayTypeface: Typeface,
        bodyTypeface: Typeface,
        monoTypeface: Typeface,
    ) {
        val unit = min(w, h)
        val margin = unit * 0.042f
        val pad = unit * 0.032f
        val radius = unit * 0.036f
        val cardW = w - margin * 2f

        val mapSize = if (config.showMapBadge) unit * 0.19f else 0f
        val gapAfterMap = if (config.showMapBadge) unit * 0.028f else 0f
        val textLeftOffset = pad + mapSize + gapAfterMap
        val textAvailW = (cardW - textLeftOffset - pad).coerceAtLeast(unit * 0.3f)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            textSize = unit * 0.036f
        }
        val addressPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE4EE")
            typeface = bodyTypeface
            textSize = unit * 0.024f
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            textSize = unit * 0.022f
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB800")
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            textSize = unit * 0.023f
        }
        val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD54F")
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            textSize = unit * 0.022f
        }

        val lines = mutableListOf<Pair<String, TextPaint>>()
        if (config.showAddress) {
            lines += ellipsize(location.primaryPlaceTitle, titlePaint, textAvailW) to titlePaint
            lines += ellipsize(location.detailedAddressLine, addressPaint, textAvailW) to addressPaint
        }
        if (config.showCoordinates) {
            val coordLine = "LAT ${location.formatLat()}  •  LON ${location.formatLon()}"
            lines += ellipsize(coordLine, monoPaint, textAvailW) to monoPaint
        }
        if (config.showTelemetry) {
            val teleLine = "ALT ${location.formatAltitude()}  •  HDG ${location.formatCompass()}  •  GPS ${location.formatAccuracy()}"
            lines += ellipsize(teleLine, monoPaint, textAvailW) to monoPaint
        }
        if (config.showDateTime) {
            val dtLine = "${dateTime.dayOfWeek}, ${dateTime.dateFormatted}  •  ${dateTime.timeFormatted}"
            lines += ellipsize(dtLine, datePaint, textAvailW) to datePaint
        }
        if (config.customTag.isNotBlank()) {
            lines += ellipsize("# ${config.customTag.trim()}", tagPaint, textAvailW) to tagPaint
        }

        val lineSpacing = unit * 0.011f
        val textBlockH = lines.sumOf { (_, p) -> (p.textSize + lineSpacing).toDouble() }.toFloat()
        val contentH = maxOf(mapSize, textBlockH)
        val cardH = contentH + pad * 2f

        val cardTop = if (config.position == StampPosition.TOP) margin else h - margin - cardH
        val cardRect = RectF(margin, cardTop, w - margin, cardTop + cardH)

        // Smoked obsidian card background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(198, 11, 15, 22)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(68, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = (unit * 0.0025f).coerceAtLeast(1.5f)
        }
        canvas.drawRoundRect(cardRect, radius, radius, bgPaint)
        canvas.drawRoundRect(cardRect, radius, radius, borderPaint)

        // Accent bar along left edge
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.left, cardRect.bottom,
                Color.parseColor("#FFB800"),
                Color.parseColor("#38BDF8"),
                Shader.TileMode.CLAMP,
            )
        }
        val barRect = RectF(
            cardRect.left + unit * 0.008f,
            cardRect.top + pad * 0.8f,
            cardRect.left + unit * 0.016f,
            cardRect.bottom - pad * 0.8f,
        )
        canvas.drawRoundRect(barRect, unit * 0.005f, unit * 0.005f, accentPaint)

        // Mini stylized radar map tile
        if (config.showMapBadge) {
            val mapTop = cardTop + (cardH - mapSize) / 2f
            val mapRect = RectF(margin + pad, mapTop, margin + pad + mapSize, mapTop + mapSize)
            drawMiniRadarMap(canvas, mapRect, location)
        }

        // Draw lines
        var curY = cardTop + (cardH - textBlockH) / 2f
        val textX = margin + textLeftOffset
        for ((text, paint) in lines) {
            curY += paint.textSize
            canvas.drawText(text, textX, curY, paint)
            curY += lineSpacing
        }
    }

    private fun drawMiniRadarMap(canvas: Canvas, rect: RectF, location: LocationData) {
        val corner = rect.width() * 0.16f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                Color.parseColor("#0D1E2E"),
                Color.parseColor("#132C42"),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(rect, corner, corner, bgPaint)

        canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        // Grid lines
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 56, 189, 248)
            strokeWidth = (rect.width() * 0.012f).coerceAtLeast(1f)
        }
        val step = rect.width() / 4f
        for (i in 1..3) {
            canvas.drawLine(rect.left + step * i, rect.top, rect.left + step * i, rect.bottom, gridPaint)
            canvas.drawLine(rect.left, rect.top + step * i, rect.right, rect.top + step * i, gridPaint)
        }

        // Concentric radar rings
        val cx = rect.centerX()
        val cy = rect.centerY()
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 56, 189, 248)
            style = Paint.Style.STROKE
            strokeWidth = (rect.width() * 0.015f).coerceAtLeast(1.5f)
        }
        canvas.drawCircle(cx, cy, rect.width() * 0.22f, ringPaint)
        canvas.drawCircle(cx, cy, rect.width() * 0.38f, ringPaint)

        // Glowing amber pin
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 255, 184, 0)
        }
        canvas.drawCircle(cx, cy, rect.width() * 0.14f, haloPaint)

        val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB800")
        }
        canvas.drawCircle(cx, cy, rect.width() * 0.075f, pinPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B0E11") }
        canvas.drawCircle(cx, cy, rect.width() * 0.028f, dotPaint)

        // Subtle border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 56, 189, 248)
            style = Paint.Style.STROKE
            strokeWidth = (rect.width() * 0.018f).coerceAtLeast(1.5f)
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)
        canvas.restore()
    }

    private fun drawFieldProStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: StampConfig,
        location: LocationData,
        dateTime: LiveDateTime,
        displayTypeface: Typeface,
        bodyTypeface: Typeface,
        monoTypeface: Typeface,
    ) {
        val unit = min(w, h)
        val pad = unit * 0.036f
        val barH = unit * 0.245f
        val top = if (config.position == StampPosition.TOP) 0f else h - barH

        val bgPaint = Paint().apply { color = Color.argb(215, 8, 12, 18) }
        canvas.drawRect(0f, top, w, top + barH, bgPaint)

        val linePaint = Paint().apply {
            color = Color.parseColor("#FFB800")
            strokeWidth = (unit * 0.004f).coerceAtLeast(2f)
        }
        val dividerY = if (config.position == StampPosition.TOP) top + barH else top
        canvas.drawLine(0f, dividerY, w, dividerY, linePaint)

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB800")
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            textSize = unit * 0.021f
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            textSize = unit * 0.027f
        }
        val addrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            typeface = bodyTypeface
            textSize = unit * 0.024f
        }
        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            textSize = unit * 0.029f
        }

        val availW = w - pad * 2f
        var y = top + pad + labelPaint.textSize

        val headerLeft = if (config.showDateTime) {
            "GEOSNAP FIELD LOG  |  ${dateTime.dateFormatted}  ${dateTime.timeFormatted}"
        } else {
            "GEOSNAP FIELD TELEMETRY"
        }
        canvas.drawText(ellipsize(headerLeft, labelPaint, availW), pad, y, labelPaint)
        y += unit * 0.038f

        if (config.showCoordinates) {
            val coords = "LAT ${location.formatLat()}   LON ${location.formatLon()}"
            canvas.drawText(ellipsize(coords, valuePaint, availW), pad, y, valuePaint)
            y += unit * 0.036f
        }
        if (config.showTelemetry) {
            val tele = "ALT ${location.formatAltitude()}   HDG ${location.formatCompass()}   ACC ${location.formatAccuracy()}"
            canvas.drawText(ellipsize(tele, headPaint, availW), pad, y, headPaint)
            y += unit * 0.034f
        }
        if (config.showAddress) {
            canvas.drawText(ellipsize(location.detailedAddressLine, addrPaint, availW), pad, y, addrPaint)
            y += unit * 0.032f
        }
        if (config.customTag.isNotBlank()) {
            canvas.drawText(ellipsize("NOTE: ${config.customTag.trim()}", labelPaint, availW), pad, y, labelPaint)
        }
    }

    private fun drawSnapGeoStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: StampConfig,
        location: LocationData,
        dateTime: LiveDateTime,
        displayTypeface: Typeface,
        monoTypeface: Typeface,
    ) {
        val unit = min(w, h)
        val margin = unit * 0.055f
        val cityText = (location.city.ifBlank { location.primaryPlaceTitle }).uppercase(Locale.getDefault())

        val cityPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            textSize = unit * 0.072f
            letterSpacing = 0.08f
            setShadowLayer(unit * 0.02f, 0f, unit * 0.008f, Color.argb(190, 0, 0, 0))
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB800")
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            textSize = unit * 0.026f
            setShadowLayer(unit * 0.012f, 0f, unit * 0.004f, Color.BLACK)
        }
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            textSize = unit * 0.024f
        }

        val anchorY = if (config.position == StampPosition.TOP) {
            margin + cityPaint.textSize + unit * 0.04f
        } else {
            h - margin - unit * 0.09f
        }

        // Glowing pill behind date & time
        if (config.showDateTime) {
            val pillText = "${dateTime.dayOfWeek.uppercase(Locale.US)}  •  ${dateTime.dateFormatted}  •  ${dateTime.timeFormatted}"
            val tw = pillTextPaint.measureText(pillText)
            val pillPadX = unit * 0.028f
            val pillPadY = unit * 0.014f
            val pillLeft = (w - tw) / 2f - pillPadX
            val pillTop = anchorY + unit * 0.022f
            val pillRect = RectF(
                pillLeft,
                pillTop,
                pillLeft + tw + pillPadX * 2f,
                pillTop + pillTextPaint.textSize + pillPadY * 2f,
            )
            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    pillRect.left, pillRect.top, pillRect.right, pillRect.bottom,
                    Color.argb(200, 15, 23, 42),
                    Color.argb(200, 30, 41, 59),
                    Shader.TileMode.CLAMP,
                )
            }
            val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFB800")
                style = Paint.Style.STROKE
                strokeWidth = (unit * 0.003f).coerceAtLeast(2f)
            }
            canvas.drawRoundRect(pillRect, pillRect.height() / 2f, pillRect.height() / 2f, pillBg)
            canvas.drawRoundRect(pillRect, pillRect.height() / 2f, pillRect.height() / 2f, pillStroke)
            canvas.drawText(
                pillText,
                (w - tw) / 2f,
                pillTop + pillPadY + pillTextPaint.textSize * 0.85f,
                pillTextPaint,
            )
        }

        if (config.showAddress) {
            val safeCity = ellipsize(cityText, cityPaint, w - margin * 2f)
            val cw = cityPaint.measureText(safeCity)
            canvas.drawText(safeCity, (w - cw) / 2f, anchorY, cityPaint)
        }

        val subLine = buildList {
            if (config.showCoordinates) add("${location.formatLat()}  ${location.formatLon()}")
            if (config.customTag.isNotBlank()) add(config.customTag.trim())
        }.joinToString("  •  ")
        if (subLine.isNotBlank()) {
            val safeSub = ellipsize(subLine, subPaint, w - margin * 2f)
            val sw = subPaint.measureText(safeSub)
            canvas.drawText(safeSub, (w - sw) / 2f, anchorY - cityPaint.textSize - unit * 0.012f, subPaint)
        }
    }

    private fun drawMinimalCornerStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: StampConfig,
        location: LocationData,
        dateTime: LiveDateTime,
        displayTypeface: Typeface,
        bodyTypeface: Typeface,
        monoTypeface: Typeface,
    ) {
        val unit = min(w, h)
        val margin = unit * 0.048f
        val availW = w - margin * 2f

        val bigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            textSize = unit * 0.038f
            setShadowLayer(unit * 0.014f, 0f, unit * 0.004f, Color.argb(210, 0, 0, 0))
        }
        val medPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            typeface = bodyTypeface
            textSize = unit * 0.025f
            setShadowLayer(unit * 0.012f, 0f, unit * 0.004f, Color.argb(210, 0, 0, 0))
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD54F")
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            textSize = unit * 0.023f
            setShadowLayer(unit * 0.012f, 0f, unit * 0.004f, Color.argb(210, 0, 0, 0))
        }

        val lines = mutableListOf<Pair<String, TextPaint>>()
        if (config.showDateTime) {
            lines += "${dateTime.dateFormatted}  •  ${dateTime.timeFormatted}" to monoPaint
        }
        if (config.showAddress) {
            lines += ellipsize(location.primaryPlaceTitle, bigPaint, availW) to bigPaint
            lines += ellipsize(location.detailedAddressLine, medPaint, availW) to medPaint
        }
        if (config.showCoordinates) {
            lines += "${location.formatLat()}, ${location.formatLon()}" to monoPaint
        }
        if (config.customTag.isNotBlank()) {
            lines += ellipsize(config.customTag.trim(), medPaint, availW) to medPaint
        }

        val spacing = unit * 0.012f
        val totalH = lines.sumOf { (_, p) -> (p.textSize + spacing).toDouble() }.toFloat()

        // Soft bottom/top gradient scrim for guaranteed readability
        val scrimH = totalH + margin * 2.4f
        val scrimPaint = Paint().apply {
            shader = if (config.position == StampPosition.TOP) {
                LinearGradient(0f, 0f, 0f, scrimH, Color.argb(145, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            } else {
                LinearGradient(0f, h - scrimH, 0f, h, Color.TRANSPARENT, Color.argb(165, 0, 0, 0), Shader.TileMode.CLAMP)
            }
        }
        if (config.position == StampPosition.TOP) {
            canvas.drawRect(0f, 0f, w, scrimH, scrimPaint)
        } else {
            canvas.drawRect(0f, h - scrimH, w, h, scrimPaint)
        }

        var y = if (config.position == StampPosition.TOP) margin else h - margin - totalH
        for ((text, paint) in lines) {
            y += paint.textSize
            canvas.drawText(text, margin, y, paint)
            y += spacing
        }
    }

    private fun drawPostcardStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: StampConfig,
        location: LocationData,
        dateTime: LiveDateTime,
        displayTypeface: Typeface,
        bodyTypeface: Typeface,
        monoTypeface: Typeface,
    ) {
        val unit = min(w, h)
        val borderSide = unit * 0.032f
        val footerH = unit * 0.21f
        val creamPaint = Paint().apply { color = Color.parseColor("#FAF6EE") }

        // Crisp Polaroid cream frame around photo
        canvas.drawRect(0f, 0f, w, borderSide, creamPaint)
        canvas.drawRect(0f, 0f, borderSide, h, creamPaint)
        canvas.drawRect(w - borderSide, 0f, w, h, creamPaint)
        canvas.drawRect(0f, h - footerH, w, h, creamPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            textSize = unit * 0.038f
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            typeface = bodyTypeface
            textSize = unit * 0.024f
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B45309")
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            textSize = unit * 0.022f
        }

        val padX = borderSide * 1.35f
        val availW = w - padX * 2f
        var y = h - footerH + unit * 0.056f

        val headline = buildString {
            if (config.customTag.isNotBlank()) {
                append(config.customTag.trim())
            } else if (config.showAddress) {
                append(location.primaryPlaceTitle)
            } else {
                append("GeoSnap Memory")
            }
        }
        canvas.drawText(ellipsize(headline, titlePaint, availW), padX, y, titlePaint)
        y += unit * 0.038f

        if (config.showAddress) {
            canvas.drawText(ellipsize(location.detailedAddressLine, subPaint, availW), padX, y, subPaint)
            y += unit * 0.036f
        }

        val bottomMeta = buildList {
            if (config.showDateTime) add("${dateTime.dateFormatted} • ${dateTime.timeFormatted}")
            if (config.showCoordinates) add(location.formatCoordinatesShort())
        }.joinToString("   |   ")
        if (bottomMeta.isNotBlank()) {
            canvas.drawText(ellipsize(bottomMeta, monoPaint, availW), padX, y, monoPaint)
        }
    }

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
        return TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
    }
}
