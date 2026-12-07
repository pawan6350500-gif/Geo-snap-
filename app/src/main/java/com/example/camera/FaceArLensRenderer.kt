package com.example.camera

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import com.example.model.ArFaceLens
import com.example.model.NormalizedFaceData
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Renders tracked Snapchat-style AR Face Lenses (Puppy Dog, Fire Eyes, Mustache, Boss Hat,
 * Cool Shades, Pixel Sunglasses, Cute Cheek Hearts, Butterfly Crown, Sparkle Blush, B&W Heart)
 * onto both the live Compose viewfinder and saved high-res photos using identical Canvas geometry
 * anchored to ML Kit face landmarks.
 */
object FaceArLensRenderer {

    fun drawArLens(
        canvas: Canvas,
        width: Float,
        height: Float,
        face: NormalizedFaceData,
        lens: ArFaceLens,
        animPhase: Float = 0f,
    ) {
        if (!face.hasFace || lens == ArFaceLens.NONE) return

        val lx = face.leftEyeX * width
        val ly = face.leftEyeY * height
        val rx = face.rightEyeX * width
        val ry = face.rightEyeY * height
        val eyeMidX = (lx + rx) * 0.5f
        val eyeMidY = (ly + ry) * 0.5f
        val eyeDist = hypot((rx - lx).toDouble(), (ry - ly).toDouble()).toFloat()
            .coerceAtLeast(face.faceWidth * width * 0.25f)
        val fw = (face.faceWidth * width).coerceAtLeast(eyeDist * 2.2f)
        val roll = face.headRollDeg

        when (lens) {
            ArFaceLens.NONE -> Unit

            ArFaceLens.DOG_FILTER -> {
                val fx = face.foreheadX * width
                val fy = face.foreheadY * height
                val nx = face.noseTipX * width
                val ny = face.noseTipY * height
                val mx = face.mouthCenterX * width
                val my = face.mouthCenterY * height
                val mw = (face.mouthWidth * width).coerceAtLeast(fw * 0.26f)

                drawDogFilter(
                    canvas = canvas,
                    foreheadX = fx,
                    foreheadY = fy,
                    noseX = nx,
                    noseY = ny,
                    mouthX = mx,
                    mouthY = my,
                    mouthW = mw,
                    fw = fw,
                    roll = roll,
                )
            }

            ArFaceLens.FIRE_EYES -> {
                drawFireEye(canvas, lx, ly, eyeDist, roll, animPhase, seedOffset = 0f)
                drawFireEye(canvas, rx, ry, eyeDist, roll, animPhase, seedOffset = 1.9f)
            }

            ArFaceLens.MUSTACHE -> {
                val nx = face.noseTipX * width
                val ny = face.noseTipY * height
                val mx = face.mouthCenterX * width
                val my = face.mouthCenterY * height
                val stacheX = nx * 0.50f + mx * 0.50f
                val stacheY = ny * 0.44f + my * 0.56f
                val stacheW = (fw * 0.56f).coerceAtLeast(eyeDist * 1.18f)

                canvas.save()
                canvas.rotate(roll, stacheX, stacheY)
                drawHandlebarMustache(canvas, stacheX, stacheY, stacheW)
                canvas.restore()
            }

            ArFaceLens.BOSS_HAT -> {
                val fx = face.foreheadX * width
                val fy = face.foreheadY * height
                canvas.save()
                canvas.rotate(roll, fx, fy)
                drawBossHat(canvas, fx, fy, fw)
                canvas.restore()
            }

            ArFaceLens.COOL_SHADES -> {
                canvas.save()
                canvas.rotate(roll, eyeMidX, eyeMidY)
                drawCoolShades(canvas, eyeMidX, eyeMidY, eyeDist)
                canvas.restore()
            }

            ArFaceLens.PIXEL_THUG -> {
                canvas.save()
                canvas.rotate(roll, eyeMidX, eyeMidY)
                drawPixelGlasses(canvas, eyeMidX, eyeMidY, eyeDist)
                canvas.restore()
            }

            ArFaceLens.CUTE_HEARTS -> {
                val lcx = face.leftCheekX * width
                val lcy = face.leftCheekY * height
                val rcx = face.rightCheekX * width
                val rcy = face.rightCheekY * height
                val fx = face.foreheadX * width
                val fy = (face.foreheadY * height).coerceAtLeast(fw * 0.14f)

                drawGlossyHeart(canvas, lcx - fw * 0.04f, lcy - fw * 0.02f, fw * 0.075f, Color.parseColor("#FF3B6F"), -12f + roll)
                drawGlossyHeart(canvas, lcx + fw * 0.06f, lcy + fw * 0.04f, fw * 0.045f, Color.parseColor("#FF7597"), 8f + roll)
                drawGlossyHeart(canvas, rcx + fw * 0.04f, rcy - fw * 0.02f, fw * 0.075f, Color.parseColor("#FF3B6F"), 12f + roll)
                drawGlossyHeart(canvas, rcx - fw * 0.06f, rcy + fw * 0.04f, fw * 0.045f, Color.parseColor("#FF7597"), -8f + roll)
                // Floating crown hearts above forehead
                drawGlossyHeart(canvas, fx - fw * 0.22f, fy - fw * 0.04f, fw * 0.055f, Color.parseColor("#FF5C8A"), -18f + roll)
                drawGlossyHeart(canvas, fx, fy - fw * 0.09f, fw * 0.072f, Color.parseColor("#FF2E63"), roll)
                drawGlossyHeart(canvas, fx + fw * 0.22f, fy - fw * 0.04f, fw * 0.055f, Color.parseColor("#FF5C8A"), 18f + roll)
            }

            ArFaceLens.BUTTERFLY_CROWN -> {
                val fx = face.foreheadX * width
                val fy = (face.foreheadY * height).coerceAtLeast(fw * 0.16f)
                val lcx = face.leftCheekX * width
                val lcy = face.leftCheekY * height
                val rcx = face.rightCheekX * width
                val rcy = face.rightCheekY * height

                drawGlowingButterfly(canvas, fx - fw * 0.28f, fy - fw * 0.02f, fw * 0.14f, Color.parseColor("#F472B6"), Color.parseColor("#FDE047"), -20f + roll)
                drawGlowingButterfly(canvas, fx, fy - fw * 0.12f, fw * 0.17f, Color.parseColor("#C084FC"), Color.parseColor("#F9A8D4"), roll)
                drawGlowingButterfly(canvas, fx + fw * 0.28f, fy - fw * 0.02f, fw * 0.14f, Color.parseColor("#60A5FA"), Color.parseColor("#F472B6"), 20f + roll)
                drawGlowingButterfly(canvas, rcx + fw * 0.08f, rcy - fw * 0.06f, fw * 0.095f, Color.parseColor("#FBBF24"), Color.parseColor("#F472B6"), 16f + roll)

                drawSparkleStar(canvas, lcx - fw * 0.06f, lcy - fw * 0.04f, fw * 0.045f, Color.parseColor("#FFF7CC"))
                drawSparkleStar(canvas, fx - fw * 0.15f, fy - fw * 0.11f, fw * 0.04f, Color.WHITE)
                drawSparkleStar(canvas, fx + fw * 0.16f, fy - fw * 0.10f, fw * 0.038f, Color.parseColor("#FDE68A"))
            }

            ArFaceLens.SPARKLE_BLUSH -> {
                val lcx = face.leftCheekX * width
                val lcy = face.leftCheekY * height
                val rcx = face.rightCheekX * width
                val rcy = face.rightCheekY * height
                val nx = face.noseTipX * width
                val ny = face.noseTipY * height

                val sparklePoints = listOf(
                    Triple(lcx - fw * 0.06f, lcy - fw * 0.03f, fw * 0.038f),
                    Triple(lcx + fw * 0.04f, lcy + fw * 0.02f, fw * 0.024f),
                    Triple(lcx - fw * 0.01f, lcy - fw * 0.07f, fw * 0.020f),
                    Triple(rcx + fw * 0.06f, rcy - fw * 0.03f, fw * 0.038f),
                    Triple(rcx - fw * 0.04f, rcy + fw * 0.02f, fw * 0.024f),
                    Triple(rcx + fw * 0.01f, rcy - fw * 0.07f, fw * 0.020f),
                    Triple(nx - fw * 0.04f, ny - fw * 0.04f, fw * 0.022f),
                    Triple(nx + fw * 0.04f, ny - fw * 0.03f, fw * 0.026f),
                )
                for ((sx, sy, sr) in sparklePoints) {
                    drawSparkleStar(canvas, sx, sy, sr, Color.parseColor("#FFFDF0"))
                }
            }

            ArFaceLens.TINY_HEART_BW -> {
                val lcx = face.leftCheekX * width
                val lcy = face.leftCheekY * height
                val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(235, 255, 255, 255)
                    style = Paint.Style.STROKE
                    strokeWidth = (fw * 0.011f).coerceAtLeast(2f)
                    setShadowLayer(fw * 0.02f, 0f, 0f, Color.argb(180, 0, 0, 0))
                }
                canvas.save()
                canvas.translate(lcx - fw * 0.02f, lcy - fw * 0.05f)
                canvas.rotate(-14f + roll)
                val path = buildHeartPath(fw * 0.062f)
                canvas.drawPath(path, heartPaint)
                canvas.restore()
            }
        }
    }

    private fun drawCoolShades(canvas: Canvas, cx: Float, cy: Float, eyeDist: Float) {
        val totalW = eyeDist * 2.38f
        val lensW = totalW * 0.43f
        val lensH = lensW * 0.72f
        val bridgeW = totalW * 0.14f
        val topY = cy - lensH * 0.48f

        val leftRect = RectF(cx - bridgeW * 0.5f - lensW, topY, cx - bridgeW * 0.5f, topY + lensH)
        val rightRect = RectF(cx + bridgeW * 0.5f, topY, cx + bridgeW * 0.5f + lensW, topY + lensH)

        // Subtle drop shadow under frames
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 0, 0, 0)
        }
        val shadowOffset = lensH * 0.10f
        canvas.drawRoundRect(
            RectF(leftRect.left, leftRect.top + shadowOffset, leftRect.right, leftRect.bottom + shadowOffset),
            lensW * 0.26f, lensH * 0.34f, shadowPaint,
        )
        canvas.drawRoundRect(
            RectF(rightRect.left, rightRect.top + shadowOffset, rightRect.right, rightRect.bottom + shadowOffset),
            lensW * 0.26f, lensH * 0.34f, shadowPaint,
        )

        // Glossy tinted gradient lenses
        val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - totalW * 0.5f, topY, cx + totalW * 0.5f, topY + lensH,
                intArrayOf(
                    Color.argb(238, 12, 18, 30),
                    Color.argb(226, 28, 42, 64),
                    Color.argb(242, 8, 12, 20),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0F17")
            style = Paint.Style.STROKE
            strokeWidth = (eyeDist * 0.085f).coerceAtLeast(3f)
        }

        val rx = lensW * 0.24f
        val ry = lensH * 0.34f
        canvas.drawRoundRect(leftRect, rx, ry, lensPaint)
        canvas.drawRoundRect(rightRect, rx, ry, lensPaint)
        canvas.drawRoundRect(leftRect, rx, ry, framePaint)
        canvas.drawRoundRect(rightRect, rx, ry, framePaint)

        // Sleek reflective lens sheen streaks
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(82, 224, 242, 254)
            strokeWidth = (lensW * 0.10f).coerceAtLeast(2.5f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            leftRect.left + lensW * 0.22f, leftRect.bottom - lensH * 0.24f,
            leftRect.left + lensW * 0.56f, leftRect.top + lensH * 0.22f,
            sheenPaint,
        )
        canvas.drawLine(
            rightRect.left + lensW * 0.22f, rightRect.bottom - lensH * 0.24f,
            rightRect.left + lensW * 0.56f, rightRect.top + lensH * 0.22f,
            sheenPaint,
        )

        // Top brow bar + metallic bridge
        val bridgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            strokeWidth = (eyeDist * 0.10f).coerceAtLeast(3.5f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(leftRect.right - 2f, topY + lensH * 0.26f, rightRect.left + 2f, topY + lensH * 0.26f, bridgePaint)

        // Subtle gold rim accent on bridge
        val goldAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5C451")
            strokeWidth = (eyeDist * 0.032f).coerceAtLeast(1.5f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(leftRect.right, topY + lensH * 0.18f, rightRect.left, topY + lensH * 0.18f, goldAccent)
    }

    private fun drawPixelGlasses(canvas: Canvas, cx: Float, cy: Float, eyeDist: Float) {
        // 15x5 classic 8-bit pixel sunglasses grid
        val cols = 15
        val rows = 5
        val cell = (eyeDist * 2.42f) / cols.toFloat()
        val startX = cx - (cols * cell) * 0.5f
        val startY = cy - (rows * cell) * 0.46f

        val blackPaint = Paint().apply { color = Color.parseColor("#0A0A0D") }
        val whitePaint = Paint().apply { color = Color.WHITE }

        // Row patterns: 'B' = black, 'W' = white pixel glint, '.' = transparent
        val grid = arrayOf(
            "BBBBBBBBBBBBBBB",
            "BWWBBBBBWWBBBBB",
            "BBWWBBBBBBWWBBB",
            ".BBBBB...BBBBB.",
            "..BBB.....BBB..",
        )
        for (r in 0 until rows) {
            val rowStr = grid[r]
            for (c in 0 until cols) {
                val ch = rowStr[c]
                if (ch == '.') continue
                val paint = if (ch == 'W') whitePaint else blackPaint
                val left = startX + c * cell
                val top = startY + r * cell
                canvas.drawRect(left, top, left + cell + 0.6f, top + cell + 0.6f, paint)
            }
        }
    }

    private fun drawGlossyHeart(canvas: Canvas, cx: Float, cy: Float, size: Float, color: Int, rotDeg: Float) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rotDeg)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = 225
            setShadowLayer(size * 0.30f, 0f, size * 0.10f, Color.argb(120, 255, 50, 110))
        }
        val path = buildHeartPath(size)
        canvas.drawPath(path, fillPaint)

        // Glossy white highlight dot
        val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(185, 255, 255, 255)
        }
        canvas.drawCircle(-size * 0.30f, -size * 0.18f, size * 0.14f, shinePaint)
        canvas.restore()
    }

    private fun buildHeartPath(size: Float): Path {
        return Path().apply {
            moveTo(0f, size * 0.62f)
            cubicTo(-size * 0.95f, size * 0.05f, -size * 0.92f, -size * 0.78f, 0f, -size * 0.25f)
            cubicTo(size * 0.92f, -size * 0.78f, size * 0.95f, size * 0.05f, 0f, size * 0.62f)
            close()
        }
    }

    private fun drawGlowingButterfly(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        primaryColor: Int,
        secondaryColor: Int,
        rotDeg: Float,
    ) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rotDeg)

        val wingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                -size, -size, size, size,
                primaryColor,
                secondaryColor,
                Shader.TileMode.CLAMP,
            )
            alpha = 225
            setShadowLayer(size * 0.25f, 0f, 0f, primaryColor)
        }
        val upperLeft = Path().apply {
            moveTo(0f, 0f)
            cubicTo(-size * 0.95f, -size * 0.85f, -size * 1.15f, size * 0.05f, -size * 0.12f, size * 0.10f)
            close()
        }
        val upperRight = Path().apply {
            moveTo(0f, 0f)
            cubicTo(size * 0.95f, -size * 0.85f, size * 1.15f, size * 0.05f, size * 0.12f, size * 0.10f)
            close()
        }
        val lowerLeft = Path().apply {
            moveTo(0f, size * 0.04f)
            cubicTo(-size * 0.78f, size * 0.12f, -size * 0.62f, size * 0.82f, -size * 0.04f, size * 0.34f)
            close()
        }
        val lowerRight = Path().apply {
            moveTo(0f, size * 0.04f)
            cubicTo(size * 0.78f, size * 0.12f, size * 0.62f, size * 0.82f, size * 0.04f, size * 0.34f)
            close()
        }
        canvas.drawPath(upperLeft, wingPaint)
        canvas.drawPath(upperRight, wingPaint)
        canvas.drawPath(lowerLeft, wingPaint)
        canvas.drawPath(lowerRight, wingPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 255, 250, 240)
            strokeWidth = (size * 0.08f).coerceAtLeast(2f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(0f, -size * 0.26f, 0f, size * 0.36f, bodyPaint)
        canvas.restore()
    }

    private fun drawSparkleStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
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
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = 235
            setShadowLayer(radius * 0.45f, 0f, 0f, Color.parseColor("#FFD700"))
        }
        canvas.drawPath(path, paint)
    }

    /**
     * Classic Snapchat Puppy Dog AR Filter:
     * Floppy caramel ears with Dalmatian spots + glossy wet puppy nose + cute pink puppy tongue.
     */
    private fun drawDogFilter(
        canvas: Canvas,
        foreheadX: Float,
        foreheadY: Float,
        noseX: Float,
        noseY: Float,
        mouthX: Float,
        mouthY: Float,
        mouthW: Float,
        fw: Float,
        roll: Float,
    ) {
        // 1. Floppy Puppy Ears anchored above temples/forehead
        canvas.save()
        canvas.rotate(roll, foreheadX, foreheadY)
        val earTopY = foreheadY - fw * 0.14f
        drawDogEar(canvas, foreheadX - fw * 0.36f, earTopY, fw * 0.30f, fw * 0.44f, isLeft = true)
        drawDogEar(canvas, foreheadX + fw * 0.36f, earTopY, fw * 0.30f, fw * 0.44f, isLeft = false)
        canvas.restore()

        // 2. Cute Glossy Pink Dog Tongue curving below mouth
        canvas.save()
        canvas.rotate(roll, mouthX, mouthY)
        val tongueW = (mouthW * 0.62f).coerceIn(fw * 0.16f, fw * 0.28f)
        val tongueH = tongueW * 1.48f
        val tongueTop = mouthY + fw * 0.01f

        val tonguePath = Path().apply {
            moveTo(mouthX - tongueW * 0.48f, tongueTop)
            cubicTo(
                mouthX - tongueW * 0.54f, tongueTop + tongueH * 0.72f,
                mouthX - tongueW * 0.30f, tongueTop + tongueH,
                mouthX, tongueTop + tongueH,
            )
            cubicTo(
                mouthX + tongueW * 0.30f, tongueTop + tongueH,
                mouthX + tongueW * 0.54f, tongueTop + tongueH * 0.72f,
                mouthX + tongueW * 0.48f, tongueTop,
            )
            close()
        }
        val tonguePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                mouthX, tongueTop, mouthX, tongueTop + tongueH,
                intArrayOf(
                    Color.parseColor("#E11D48"),
                    Color.parseColor("#FB7185"),
                    Color.parseColor("#FDA4AF"),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
            setShadowLayer(fw * 0.025f, 0f, fw * 0.015f, Color.argb(120, 40, 0, 15))
        }
        canvas.drawPath(tonguePath, tonguePaint)

        // Tongue center crease & wet specular highlight
        val creasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, 159, 18, 57)
            strokeWidth = (tongueW * 0.075f).coerceAtLeast(2f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(mouthX, tongueTop + tongueH * 0.08f, mouthX, tongueTop + tongueH * 0.76f, creasePaint)

        val wetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(135, 255, 240, 245)
        }
        canvas.drawOval(
            RectF(
                mouthX + tongueW * 0.08f,
                tongueTop + tongueH * 0.42f,
                mouthX + tongueW * 0.30f,
                tongueTop + tongueH * 0.72f,
            ),
            wetPaint,
        )
        canvas.restore()

        // 3. Glossy 3D Puppy Nose on Nose Tip + cute cheek freckle dots
        canvas.save()
        canvas.rotate(roll, noseX, noseY)
        val noseW = fw * 0.27f
        val noseH = noseW * 0.72f

        // Subtle warm snout muzzle highlight under nose
        val muzzlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                noseX, noseY + noseH * 0.18f, noseW * 0.95f,
                intArrayOf(Color.argb(120, 255, 241, 224), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(noseX, noseY + noseH * 0.18f, noseW * 0.95f, muzzlePaint)

        val nosePath = Path().apply {
            moveTo(noseX, noseY + noseH * 0.56f)
            cubicTo(
                noseX - noseW * 0.46f, noseY + noseH * 0.44f,
                noseX - noseW * 0.58f, noseY - noseH * 0.20f,
                noseX - noseW * 0.34f, noseY - noseH * 0.42f,
            )
            cubicTo(
                noseX - noseW * 0.14f, noseY - noseH * 0.58f,
                noseX + noseW * 0.14f, noseY - noseH * 0.58f,
                noseX + noseW * 0.34f, noseY - noseH * 0.42f,
            )
            cubicTo(
                noseX + noseW * 0.58f, noseY - noseH * 0.20f,
                noseX + noseW * 0.46f, noseY + noseH * 0.44f,
                noseX, noseY + noseH * 0.56f,
            )
            close()
        }
        val nosePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                noseX, noseY - noseH * 0.55f, noseX, noseY + noseH * 0.55f,
                intArrayOf(
                    Color.parseColor("#451A03"),
                    Color.parseColor("#1C1917"),
                    Color.parseColor("#0C0A09"),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            setShadowLayer(fw * 0.024f, 0f, fw * 0.012f, Color.argb(130, 0, 0, 0))
        }
        canvas.drawPath(nosePath, nosePaint)

        // Wet nose specular glint + cute nostrils
        val nostrilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 0, 0, 0)
        }
        canvas.drawOval(
            RectF(noseX - noseW * 0.30f, noseY - noseH * 0.06f, noseX - noseW * 0.11f, noseY + noseH * 0.22f),
            nostrilPaint,
        )
        canvas.drawOval(
            RectF(noseX + noseW * 0.11f, noseY - noseH * 0.06f, noseX + noseW * 0.30f, noseY + noseH * 0.22f),
            nostrilPaint,
        )
        val noseShine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(195, 255, 255, 255)
        }
        canvas.drawOval(
            RectF(noseX - noseW * 0.22f, noseY - noseH * 0.38f, noseX + noseW * 0.08f, noseY - noseH * 0.18f),
            noseShine,
        )
        canvas.restore()
    }

    private fun drawDogEar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        earW: Float,
        earH: Float,
        isLeft: Boolean,
    ) {
        val dir = if (isLeft) -1f else 1f
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(if (isLeft) -18f else 18f)

        val earPath = Path().apply {
            moveTo(0f, -earH * 0.15f)
            cubicTo(
                dir * earW * 0.72f, -earH * 0.38f,
                dir * earW * 0.96f, earH * 0.32f,
                dir * earW * 0.44f, earH * 0.88f,
            )
            cubicTo(
                dir * earW * 0.14f, earH * 1.06f,
                -dir * earW * 0.24f, earH * 0.86f,
                -dir * earW * 0.16f, earH * 0.32f,
            )
            cubicTo(
                -dir * earW * 0.12f, earH * 0.04f,
                -dir * earW * 0.08f, -earH * 0.08f,
                0f, -earH * 0.15f,
            )
            close()
        }

        val furPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, -earH * 0.3f, dir * earW * 0.6f, earH * 0.9f,
                intArrayOf(
                    Color.parseColor("#B45309"),
                    Color.parseColor("#D97706"),
                    Color.parseColor("#92400E"),
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP,
            )
            setShadowLayer(earW * 0.14f, 0f, earH * 0.05f, Color.argb(120, 20, 10, 0))
        }
        canvas.drawPath(earPath, furPaint)

        // Cute soft inner ear highlight & dark brown spot
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 253, 230, 138)
        }
        canvas.drawOval(
            RectF(
                minOf(dir * earW * 0.06f, dir * earW * 0.46f),
                earH * 0.10f,
                maxOf(dir * earW * 0.06f, dir * earW * 0.46f),
                earH * 0.64f,
            ),
            innerPaint,
        )
        val spotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 69, 26, 3)
        }
        canvas.drawCircle(dir * earW * 0.45f, earH * 0.56f, earW * 0.16f, spotPaint)
        canvas.drawCircle(dir * earW * 0.24f, earH * 0.26f, earW * 0.10f, spotPaint)
        canvas.restore()
    }

    /**
     * Blazing Fire Eyes AR Lens: multi-layer animated fiery flames + glowing heat aura on each eye.
     */
    private fun drawFireEye(
        canvas: Canvas,
        ex: Float,
        ey: Float,
        eyeDist: Float,
        roll: Float,
        animPhase: Float,
        seedOffset: Float,
    ) {
        val flameW = eyeDist * 0.62f
        val sway1 = sin((animPhase * 2.0 * PI + seedOffset)).toFloat()
        val sway2 = sin((animPhase * 4.0 * PI + seedOffset + 1.1)).toFloat()
        val flameH = eyeDist * (0.98f + 0.12f * sway2)

        canvas.save()
        canvas.translate(ex, ey)
        canvas.rotate(roll * 0.45f)

        // 1. Intense radial heat aura over eye socket
        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                0f, -flameH * 0.15f, flameW * 1.15f,
                intArrayOf(
                    Color.argb(215, 255, 235, 90),
                    Color.argb(165, 255, 110, 15),
                    Color.argb(75, 220, 38, 38),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.36f, 0.72f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(0f, -flameH * 0.15f, flameW * 1.15f, auraPaint)

        // 2. Outer blazing crimson-orange flame tongue
        val outerPath = buildFlamePath(flameW * 0.60f, flameH, sway1 * flameW * 0.16f)
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, flameW * 0.28f, 0f, -flameH,
                intArrayOf(
                    Color.argb(235, 220, 38, 38),
                    Color.argb(230, 249, 115, 22),
                    Color.argb(190, 250, 204, 21),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(outerPath, outerPaint)

        // 3. Side licking flame wisps
        val leftWisp = buildFlamePath(flameW * 0.28f, flameH * 0.64f, -flameW * 0.24f + sway2 * flameW * 0.08f)
        canvas.save()
        canvas.translate(-flameW * 0.24f, flameW * 0.04f)
        canvas.rotate(-16f + sway1 * 6f)
        canvas.drawPath(leftWisp, outerPaint)
        canvas.restore()

        val rightWisp = buildFlamePath(flameW * 0.28f, flameH * 0.60f, flameW * 0.24f - sway2 * flameW * 0.08f)
        canvas.save()
        canvas.translate(flameW * 0.24f, flameW * 0.04f)
        canvas.rotate(16f - sway1 * 6f)
        canvas.drawPath(rightWisp, outerPaint)
        canvas.restore()

        // 4. Mid bright golden-yellow flame
        val midPath = buildFlamePath(flameW * 0.38f, flameH * 0.72f, -sway1 * flameW * 0.10f)
        val midPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, flameW * 0.22f, 0f, -flameH * 0.72f,
                intArrayOf(
                    Color.argb(245, 251, 146, 60),
                    Color.argb(245, 253, 224, 71),
                    Color.argb(220, 255, 251, 235),
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(midPath, midPaint)

        // 5. White-hot eye iris core + rising ember sparks
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(245, 255, 255, 240)
            setShadowLayer(flameW * 0.20f, 0f, 0f, Color.parseColor("#FDE047"))
        }
        canvas.drawCircle(0f, 0f, flameW * 0.18f, corePaint)

        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 254, 240, 138)
        }
        canvas.drawCircle(flameW * 0.28f + sway1 * 6f, -flameH * 0.78f, flameW * 0.055f, sparkPaint)
        canvas.drawCircle(-flameW * 0.26f - sway2 * 5f, -flameH * 0.88f, flameW * 0.045f, sparkPaint)
        canvas.drawCircle(sway2 * 7f, -flameH * 1.05f, flameW * 0.04f, sparkPaint)

        canvas.restore()
    }

    private fun buildFlamePath(halfW: Float, height: Float, tipOffsetX: Float): Path {
        return Path().apply {
            moveTo(0f, halfW * 0.42f)
            cubicTo(
                -halfW * 1.15f, halfW * 0.28f,
                -halfW * 0.95f, -height * 0.42f,
                tipOffsetX, -height,
            )
            cubicTo(
                halfW * 0.95f, -height * 0.42f,
                halfW * 1.15f, halfW * 0.28f,
                0f, halfW * 0.42f,
            )
            close()
        }
    }

    /**
     * Classic Snapchat Handlebar Mustache anchored seamlessly between nose and upper lip.
     */
    private fun drawHandlebarMustache(canvas: Canvas, cx: Float, cy: Float, width: Float) {
        val halfW = width * 0.5f
        val h = width * 0.28f

        fun buildSidePath(dir: Float): Path = Path().apply {
            moveTo(cx, cy - h * 0.18f)
            cubicTo(
                cx + dir * halfW * 0.28f, cy - h * 0.62f,
                cx + dir * halfW * 0.70f, cy - h * 0.20f,
                cx + dir * halfW * 0.88f, cy - h * 0.48f,
            )
            cubicTo(
                cx + dir * halfW * 1.06f, cy - h * 0.72f,
                cx + dir * halfW * 1.08f, cy - h * 0.04f,
                cx + dir * halfW * 0.86f, cy + h * 0.18f,
            )
            cubicTo(
                cx + dir * halfW * 0.62f, cy + h * 0.44f,
                cx + dir * halfW * 0.22f, cy + h * 0.48f,
                cx, cy + h * 0.24f,
            )
            close()
        }

        val hairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - h * 0.6f, cx, cy + h * 0.5f,
                intArrayOf(
                    Color.parseColor("#3B2314"),
                    Color.parseColor("#1C130E"),
                    Color.parseColor("#0D0907"),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            setShadowLayer(h * 0.22f, 0f, h * 0.12f, Color.argb(140, 0, 0, 0))
        }

        val leftPath = buildSidePath(-1f)
        val rightPath = buildSidePath(1f)
        canvas.drawPath(leftPath, hairPaint)
        canvas.drawPath(rightPath, hairPaint)

        // Subtle glossy hair highlight strokes
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 214, 180, 148)
            style = Paint.Style.STROKE
            strokeWidth = (h * 0.10f).coerceAtLeast(1.8f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx - halfW * 0.16f, cy - h * 0.12f, cx - halfW * 0.56f, cy - h * 0.02f, sheenPaint)
        canvas.drawLine(cx + halfW * 0.16f, cy - h * 0.12f, cx + halfW * 0.56f, cy - h * 0.02f, sheenPaint)
    }

    /**
     * Classic Stylish Fedora / Boss Hat with curved brim and gold ribbon band anchored on forehead.
     */
    private fun drawBossHat(canvas: Canvas, fx: Float, fy: Float, fw: Float) {
        val brimW = fw * 1.48f
        val brimH = fw * 0.28f
        val brimY = fy - fw * 0.06f
        val crownW = fw * 0.92f
        val crownH = fw * 0.54f

        // 1. Soft shadow cast onto forehead
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 0, 0, 0)
        }
        canvas.drawOval(
            RectF(
                fx - brimW * 0.44f,
                brimY - brimH * 0.15f,
                fx + brimW * 0.44f,
                brimY + brimH * 0.65f,
            ),
            shadowPaint,
        )

        // 2. Sculpted Hat Crown
        val crownPath = Path().apply {
            moveTo(fx - crownW * 0.50f, brimY + brimH * 0.05f)
            cubicTo(
                fx - crownW * 0.48f, brimY - crownH * 0.72f,
                fx - crownW * 0.28f, brimY - crownH * 1.05f,
                fx - crownW * 0.14f, brimY - crownH * 0.96f,
            )
            // Classic Fedora top dent
            cubicTo(
                fx - crownW * 0.05f, brimY - crownH * 0.86f,
                fx + crownW * 0.05f, brimY - crownH * 0.86f,
                fx + crownW * 0.14f, brimY - crownH * 0.96f,
            )
            cubicTo(
                fx + crownW * 0.28f, brimY - crownH * 1.05f,
                fx + crownW * 0.48f, brimY - crownH * 0.72f,
                fx + crownW * 0.50f, brimY + brimH * 0.05f,
            )
            close()
        }
        val crownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                fx - crownW * 0.5f, brimY - crownH,
                fx + crownW * 0.5f, brimY,
                intArrayOf(
                    Color.parseColor("#27272A"),
                    Color.parseColor("#18181B"),
                    Color.parseColor("#09090B"),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(crownPath, crownPaint)

        // 3. Satin Gold Ribbon Band around crown base
        val bandH = crownH * 0.22f
        val bandRect = RectF(
            fx - crownW * 0.495f,
            brimY - bandH * 1.08f,
            fx + crownW * 0.495f,
            brimY + bandH * 0.05f,
        )
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bandRect.left, bandRect.top, bandRect.right, bandRect.bottom,
                intArrayOf(
                    Color.parseColor("#B45309"),
                    Color.parseColor("#FACC15"),
                    Color.parseColor("#D97706"),
                    Color.parseColor("#78350F"),
                ),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(bandRect, bandH * 0.28f, bandH * 0.28f, bandPaint)

        // 4. Curved Wide Brim
        val brimPath = Path().apply {
            moveTo(fx - brimW * 0.50f, brimY + brimH * 0.08f)
            cubicTo(
                fx - brimW * 0.32f, brimY - brimH * 0.42f,
                fx + brimW * 0.32f, brimY - brimH * 0.42f,
                fx + brimW * 0.50f, brimY + brimH * 0.08f,
            )
            cubicTo(
                fx + brimW * 0.26f, brimY + brimH * 0.46f,
                fx - brimW * 0.26f, brimY + brimH * 0.46f,
                fx - brimW * 0.50f, brimY + brimH * 0.08f,
            )
            close()
        }
        val brimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                fx, brimY - brimH * 0.4f, fx, brimY + brimH * 0.5f,
                intArrayOf(
                    Color.parseColor("#3F3F46"),
                    Color.parseColor("#18181B"),
                    Color.parseColor("#09090B"),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
            setShadowLayer(fw * 0.03f, 0f, fw * 0.015f, Color.argb(145, 0, 0, 0))
        }
        canvas.drawPath(brimPath, brimPaint)

        // Subtle brim edge sheen
        val rimHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(75, 250, 204, 21)
            style = Paint.Style.STROKE
            strokeWidth = (fw * 0.012f).coerceAtLeast(1.8f)
        }
        canvas.drawPath(brimPath, rimHighlight)
    }
}

/**
 * Live Compose viewfinder overlay drawing tracked Snapchat AR accessories at 60fps.
 * Automatically animates live fire flicker when FIRE_EYES is active.
 */
@Composable
fun LiveFaceArOverlay(
    face: NormalizedFaceData,
    lens: ArFaceLens,
    modifier: Modifier = Modifier,
) {
    if (!face.hasFace || lens == ArFaceLens.NONE) return

    val animPhase = if (lens == ArFaceLens.FIRE_EYES) {
        val transition = rememberInfiniteTransition(label = "fireEyesAnim")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "firePhase",
        )
        phase
    } else {
        0f
    }

    ComposeCanvas(modifier = modifier.fillMaxSize()) {
        FaceArLensRenderer.drawArLens(
            canvas = drawContext.canvas.nativeCanvas,
            width = size.width,
            height = size.height,
            face = face,
            lens = lens,
            animPhase = animPhase,
        )
    }
}
