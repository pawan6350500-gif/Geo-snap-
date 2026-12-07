package com.example.camera

import android.graphics.Bitmap
import android.graphics.PointF
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.model.NormalizedFaceData
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * On-device ML Kit Face Contour Tracker providing real-time 133-point face landmarks
 * (eyes, nose, lips, cheeks, jawline, chin, forehead, head tilt) normalized to [0..1]
 * viewfinder coordinates for live GPU face sculpting, makeup, and AR Snap lenses.
 */
class FaceLandmarkTracker(
    private val isFrontCameraProvider: () -> Boolean,
    private val viewportSizeProvider: () -> Pair<Int, Int>,
    private val onFaceUpdated: (NormalizedFaceData) -> Unit,
    private val onThumbnailFrame: ((Bitmap) -> Unit)? = null,
) : ImageAnalysis.Analyzer {

    private val detector: FaceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setMinFaceSize(0.12f)
            .build()
    )

    private val closed = AtomicBoolean(false)
    private val isProcessingFrame = AtomicBoolean(false)
    private var smoothedFace: NormalizedFaceData? = null
    private var lastFaceSeenMs: Long = 0L
    private var lastThumbMs: Long = 0L
    private val thumbBuffer = IntArray(THUMB_SIZE * THUMB_SIZE)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (closed.get()) {
            imageProxy.close()
            return
        }
        if (!isProcessingFrame.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            isProcessingFrame.set(false)
            imageProxy.close()
            return
        }

        val rotation = imageProxy.imageInfo.rotationDegrees
        val rotatedW = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
        val rotatedH = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height
        val (viewW, viewH) = viewportSizeProvider()
        val isFront = isFrontCameraProvider()

        // Extract lightweight 64x64 live camera thumbnail (~2 fps) for filter carousel previews
        val thumbCb = onThumbnailFrame
        val nowMs = System.currentTimeMillis()
        if (thumbCb != null && nowMs - lastThumbMs >= THUMB_INTERVAL_MS) {
            lastThumbMs = nowMs
            extractLiveThumbnail(imageProxy, rotation, isFront)?.let { thumb ->
                thumbCb(thumb)
            }
        }

        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        detector.process(inputImage)
            .addOnSuccessListener { faces ->
                if (closed.get()) return@addOnSuccessListener
                val primary = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                val now = System.currentTimeMillis()
                if (primary != null) {
                    lastFaceSeenMs = now
                    val mapped = mapFaceToNormalized(
                        face = primary,
                        imgW = rotatedW.toFloat().coerceAtLeast(1f),
                        imgH = rotatedH.toFloat().coerceAtLeast(1f),
                        viewW = viewW.toFloat().coerceAtLeast(1f),
                        viewH = viewH.toFloat().coerceAtLeast(1f),
                        mirrorX = isFront,
                    )
                    val smooth = smoothWithPrevious(smoothedFace, mapped)
                    smoothedFace = smooth
                    onFaceUpdated(smooth)
                } else if (now - lastFaceSeenMs > 380L) {
                    if (smoothedFace?.hasFace == true) {
                        smoothedFace = null
                        onFaceUpdated(NormalizedFaceData(hasFace = false))
                    }
                }
            }
            .addOnCompleteListener {
                isProcessingFrame.set(false)
                imageProxy.close()
            }
    }

    /**
     * Sub-millisecond center-cropped 64x64 RGB thumbnail extracted directly from YUV_420_888 planes
     * into a reused IntArray buffer (zero full-frame conversion, zero GC spikes).
     */
    private fun extractLiveThumbnail(
        imageProxy: ImageProxy,
        rotationDegrees: Int,
        mirrorX: Boolean,
    ): Bitmap? {
        return runCatching {
            val planes = imageProxy.planes
            if (planes.size < 3) return null
            val srcW = imageProxy.width
            val srcH = imageProxy.height
            if (srcW < 8 || srcH < 8) return null

            val yBuf = planes[0].buffer
            val uBuf = planes[1].buffer
            val vBuf = planes[2].buffer
            val yRowStride = planes[0].rowStride
            val yPixStride = planes[0].pixelStride
            val uvRowStride = planes[1].rowStride
            val uvPixStride = planes[1].pixelStride

            val cropSize = minOf(srcW, srcH)
            val cropOffX = (srcW - cropSize) / 2
            val cropOffY = (srcH - cropSize) / 2
            val n = THUMB_SIZE

            for (dy in 0 until n) {
                val ny = dy.toFloat() / (n - 1)
                for (dx in 0 until n) {
                    val nx = if (mirrorX) 1f - dx.toFloat() / (n - 1) else dx.toFloat() / (n - 1)
                    // Map upright destination (nx, ny) back to sensor coordinates
                    val (sxNorm, syNorm) = when (rotationDegrees) {
                        90 -> ny to (1f - nx)
                        180 -> (1f - nx) to (1f - ny)
                        270 -> (1f - ny) to nx
                        else -> nx to ny
                    }
                    val sx = (cropOffX + (sxNorm * (cropSize - 1)).toInt()).coerceIn(0, srcW - 1)
                    val sy = (cropOffY + (syNorm * (cropSize - 1)).toInt()).coerceIn(0, srcH - 1)

                    val yIdx = sy * yRowStride + sx * yPixStride
                    val uvIdx = (sy / 2) * uvRowStride + (sx / 2) * uvPixStride
                    if (yIdx >= yBuf.limit() || uvIdx >= uBuf.limit() || uvIdx >= vBuf.limit()) continue

                    val yVal = (yBuf.get(yIdx).toInt() and 0xFF)
                    val uVal = (uBuf.get(uvIdx).toInt() and 0xFF) - 128
                    val vVal = (vBuf.get(uvIdx).toInt() and 0xFF) - 128

                    val r = (yVal + (1.370705f * vVal)).toInt().coerceIn(0, 255)
                    val g = (yVal - (0.337633f * uVal) - (0.698001f * vVal)).toInt().coerceIn(0, 255)
                    val b = (yVal + (1.732446f * uVal)).toInt().coerceIn(0, 255)

                    thumbBuffer[dy * n + dx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }

            Bitmap.createBitmap(thumbBuffer, n, n, Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }

    fun close() {
        if (closed.compareAndSet(false, true)) {
            runCatching { detector.close() }
        }
    }

    private fun smoothWithPrevious(
        prev: NormalizedFaceData?,
        curr: NormalizedFaceData,
    ): NormalizedFaceData {
        if (prev == null || !prev.hasFace) return curr
        // Snap faster if face moved rapidly (e.g. camera flip or quick head turn)
        val jump = abs(curr.faceCenterX - prev.faceCenterX) + abs(curr.faceCenterY - prev.faceCenterY)
        val alpha = if (jump > 0.14f) 0.85f else 0.46f
        fun lerp(a: Float, b: Float) = a + (b - a) * alpha
        return curr.copy(
            faceCenterX = lerp(prev.faceCenterX, curr.faceCenterX),
            faceCenterY = lerp(prev.faceCenterY, curr.faceCenterY),
            faceWidth = lerp(prev.faceWidth, curr.faceWidth),
            faceHeight = lerp(prev.faceHeight, curr.faceHeight),
            headRollDeg = lerp(prev.headRollDeg, curr.headRollDeg),
            leftEyeX = lerp(prev.leftEyeX, curr.leftEyeX),
            leftEyeY = lerp(prev.leftEyeY, curr.leftEyeY),
            rightEyeX = lerp(prev.rightEyeX, curr.rightEyeX),
            rightEyeY = lerp(prev.rightEyeY, curr.rightEyeY),
            noseTipX = lerp(prev.noseTipX, curr.noseTipX),
            noseTipY = lerp(prev.noseTipY, curr.noseTipY),
            mouthCenterX = lerp(prev.mouthCenterX, curr.mouthCenterX),
            mouthCenterY = lerp(prev.mouthCenterY, curr.mouthCenterY),
            mouthWidth = lerp(prev.mouthWidth, curr.mouthWidth),
            mouthHeight = lerp(prev.mouthHeight, curr.mouthHeight),
            leftCheekX = lerp(prev.leftCheekX, curr.leftCheekX),
            leftCheekY = lerp(prev.leftCheekY, curr.leftCheekY),
            rightCheekX = lerp(prev.rightCheekX, curr.rightCheekX),
            rightCheekY = lerp(prev.rightCheekY, curr.rightCheekY),
            leftJawX = lerp(prev.leftJawX, curr.leftJawX),
            leftJawY = lerp(prev.leftJawY, curr.leftJawY),
            rightJawX = lerp(prev.rightJawX, curr.rightJawX),
            rightJawY = lerp(prev.rightJawY, curr.rightJawY),
            chinX = lerp(prev.chinX, curr.chinX),
            chinY = lerp(prev.chinY, curr.chinY),
            foreheadX = lerp(prev.foreheadX, curr.foreheadX),
            foreheadY = lerp(prev.foreheadY, curr.foreheadY),
        )
    }

    companion object {
        private const val PHOTO_DETECT_MAX_EDGE = 480
        private const val THUMB_SIZE = 64
        private const val THUMB_INTERVAL_MS = 450L

        /**
         * Synchronously detects face contours on a captured, upright, already-mirrored photo bitmap
         * (runs on Dispatchers.Default in ~25ms; safely falls back to hasFace=false in headless tests).
         */
        fun detectFaceOnBitmap(bitmap: Bitmap): NormalizedFaceData {
            return runCatching {
                val maxDim = max(bitmap.width, bitmap.height)
                val scaled = if (maxDim > PHOTO_DETECT_MAX_EDGE) {
                    val ratio = PHOTO_DETECT_MAX_EDGE.toFloat() / maxDim.toFloat()
                    Bitmap.createScaledBitmap(
                        bitmap,
                        (bitmap.width * ratio).roundToInt().coerceAtLeast(1),
                        (bitmap.height * ratio).roundToInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    bitmap
                }

                val detector = FaceDetection.getClient(
                    FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                        .setMinFaceSize(0.10f)
                        .build()
                )
                try {
                    val faces = Tasks.await(
                        detector.process(InputImage.fromBitmap(scaled, 0)),
                        2_500L,
                        TimeUnit.MILLISECONDS,
                    )
                    val primary = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                        ?: return NormalizedFaceData(hasFace = false)

                    mapFaceToNormalized(
                        face = primary,
                        imgW = scaled.width.toFloat().coerceAtLeast(1f),
                        imgH = scaled.height.toFloat().coerceAtLeast(1f),
                        viewW = scaled.width.toFloat().coerceAtLeast(1f),
                        viewH = scaled.height.toFloat().coerceAtLeast(1f),
                        mirrorX = false,
                    )
                } finally {
                    runCatching { detector.close() }
                    if (scaled !== bitmap && !scaled.isRecycled) {
                        scaled.recycle()
                    }
                }
            }.getOrElse { NormalizedFaceData(hasFace = false) }
        }

        internal fun mapFaceToNormalized(
            face: Face,
            imgW: Float,
            imgH: Float,
            viewW: Float,
            viewH: Float,
            mirrorX: Boolean,
        ): NormalizedFaceData {
            val viewAspect = viewW / viewH
            val imgAspect = imgW / imgH
            val scaleX = if (imgAspect > viewAspect) imgAspect / viewAspect else 1f
            val scaleY = if (imgAspect < viewAspect) viewAspect / imgAspect else 1f

            fun mapPt(px: Float, py: Float): Pair<Float, Float> {
                var nx = (px / imgW - 0.5f) * scaleX + 0.5f
                val ny = (py / imgH - 0.5f) * scaleY + 0.5f
                if (mirrorX) {
                    nx = 1f - nx
                }
                return nx to ny
            }

            fun avgContour(type: Int): Pair<Float, Float>? {
                val pts = face.getContour(type)?.points
                if (pts.isNullOrEmpty()) return null
                var sx = 0f
                var sy = 0f
                for (p in pts) {
                    sx += p.x
                    sy += p.y
                }
                return mapPt(sx / pts.size, sy / pts.size)
            }

            val box = face.boundingBox
            val (centerX, centerY) = mapPt(box.exactCenterX(), box.exactCenterY())
            val faceW = (box.width() / imgW) * scaleX
            val faceH = (box.height() / imgH) * scaleY

            // Eyes (always ordered viewer-left to viewer-right)
            val rawLeftEye = avgContour(FaceContour.LEFT_EYE)
                ?: (centerX - faceW * 0.18f to centerY - faceH * 0.12f)
            val rawRightEye = avgContour(FaceContour.RIGHT_EYE)
                ?: (centerX + faceW * 0.18f to centerY - faceH * 0.12f)
            val (leftEye, rightEye) = if (rawLeftEye.first <= rawRightEye.first) {
                rawLeftEye to rawRightEye
            } else {
                rawRightEye to rawLeftEye
            }

            // Nose tip
            val noseTip = avgContour(FaceContour.NOSE_BOTTOM)
                ?: avgContour(FaceContour.NOSE_BRIDGE)
                ?: (centerX to centerY + faceH * 0.05f)

            // Lips (full upper + lower lip contours for crisp makeup tint)
            val upperTop = face.getContour(FaceContour.UPPER_LIP_TOP)?.points.orEmpty()
            val upperBottom = face.getContour(FaceContour.UPPER_LIP_BOTTOM)?.points.orEmpty()
            val lowerTop = face.getContour(FaceContour.LOWER_LIP_TOP)?.points.orEmpty()
            val lowerBottom = face.getContour(FaceContour.LOWER_LIP_BOTTOM)?.points.orEmpty()
            val allLipPts: List<PointF> = upperTop + upperBottom + lowerTop + lowerBottom

            val upperLipMapped = (upperTop + upperBottom.reversed()).map { mapPt(it.x, it.y) }
            val lowerLipMapped = (lowerTop + lowerBottom.reversed()).map { mapPt(it.x, it.y) }

            val mouthCenter: Pair<Float, Float>
            val mouthWidth: Float
            val mouthHeight: Float
            if (allLipPts.isNotEmpty()) {
                val mappedAll = allLipPts.map { mapPt(it.x, it.y) }
                val minX = mappedAll.minOf { it.first }
                val maxX = mappedAll.maxOf { it.first }
                val minY = mappedAll.minOf { it.second }
                val maxY = mappedAll.maxOf { it.second }
                mouthCenter = ((minX + maxX) * 0.5f) to ((minY + maxY) * 0.5f)
                mouthWidth = (maxX - minX).coerceAtLeast(faceW * 0.24f)
                mouthHeight = (maxY - minY).coerceAtLeast(faceH * 0.08f)
            } else {
                mouthCenter = centerX to (centerY + faceH * 0.24f)
                mouthWidth = faceW * 0.36f
                mouthHeight = faceH * 0.11f
            }

            // Face oval contour -> forehead, chin, left jaw, right jaw
            val ovalPts = face.getContour(FaceContour.FACE)?.points.orEmpty().map { mapPt(it.x, it.y) }
            val forehead = ovalPts.minByOrNull { it.second }
                ?: (centerX to (centerY - faceH * 0.46f))
            val chin = ovalPts.maxByOrNull { it.second }
                ?: (centerX to (centerY + faceH * 0.48f))

            val lowerHalfOval = ovalPts.filter { it.second > centerY + faceH * 0.04f && it.second < chin.second - faceH * 0.06f }
            val leftJaw = lowerHalfOval.minByOrNull { it.first }
                ?: (centerX - faceW * 0.42f to centerY + faceH * 0.24f)
            val rightJaw = lowerHalfOval.maxByOrNull { it.first }
                ?: (centerX + faceW * 0.42f to centerY + faceH * 0.24f)

            // Cheeks (for soft rosy blush & cheek heart stickers)
            val rawLeftCheek = avgContour(FaceContour.LEFT_CHEEK)
                ?: (leftEye.first - faceW * 0.04f to (leftEye.second + mouthCenter.second) * 0.52f)
            val rawRightCheek = avgContour(FaceContour.RIGHT_CHEEK)
                ?: (rightEye.first + faceW * 0.04f to (rightEye.second + mouthCenter.second) * 0.52f)
            val (leftCheek, rightCheek) = if (rawLeftCheek.first <= rawRightCheek.first) {
                rawLeftCheek to rawRightCheek
            } else {
                rawRightCheek to rawLeftCheek
            }

            // Head tilt angle in degrees (positive = clockwise on screen)
            val rollDeg = if (mirrorX) face.headEulerAngleZ else -face.headEulerAngleZ

            return NormalizedFaceData(
                hasFace = true,
                faceCenterX = centerX,
                faceCenterY = centerY,
                faceWidth = faceW,
                faceHeight = faceH,
                headRollDeg = rollDeg,
                leftEyeX = leftEye.first,
                leftEyeY = leftEye.second,
                rightEyeX = rightEye.first,
                rightEyeY = rightEye.second,
                noseTipX = noseTip.first,
                noseTipY = noseTip.second,
                mouthCenterX = mouthCenter.first,
                mouthCenterY = mouthCenter.second,
                mouthWidth = mouthWidth,
                mouthHeight = mouthHeight,
                leftCheekX = leftCheek.first,
                leftCheekY = leftCheek.second,
                rightCheekX = rightCheek.first,
                rightCheekY = rightCheek.second,
                leftJawX = leftJaw.first,
                leftJawY = leftJaw.second,
                rightJawX = rightJaw.first,
                rightJawY = rightJaw.second,
                chinX = chin.first,
                chinY = chin.second,
                foreheadX = forehead.first,
                foreheadY = forehead.second,
                upperLipPoints = upperLipMapped,
                lowerLipPoints = lowerLipMapped,
            )
        }
    }
}
