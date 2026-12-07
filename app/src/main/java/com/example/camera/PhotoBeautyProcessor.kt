package com.example.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.model.BeautySettings
import com.example.model.CameraFilter
import com.example.model.NormalizedFaceData
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Fast high-resolution Snapchat/BeautyCam photo processor matching BeautyGlSurfaceProcessor 1:1:
 * 1. Localized face-cut liquify warping (V-line jaw slim, cheek taper, big eyes, slim nose)
 * 2. Face-masked porcelain skin whitening + edge-preserving bilateral airbrush smoothing
 * 3. Lip tint / lipstick, rosy cheek blush, eye sparkle, Orton glow & color grading
 * 4. Tracked Snapchat AR Face Lens accessories (glasses, hearts, butterflies, sparkles)
 */
object PhotoBeautyProcessor {

    fun applyBeautyAndFilter(
        source: Bitmap,
        filter: CameraFilter,
        beauty: BeautySettings,
        detectedFace: NormalizedFaceData = NormalizedFaceData(),
    ): Bitmap {
        val params = ActiveShaderParams.from(filter, beauty)
        val w = source.width
        val h = source.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)

        val isIdentity = filter == CameraFilter.NORMAL &&
            params.smooth <= 0.005f &&
            params.whiten <= 0.005f &&
            params.dewySheen <= 0.005f &&
            params.faceSlim <= 0.005f &&
            params.eyeEnlarge <= 0.005f &&
            params.lipTint <= 0.005f &&
            params.blush <= 0.005f &&
            params.glow <= 0.005f &&
            params.clarity <= 0.005f &&
            params.sepia <= 0.005f &&
            abs(params.brightness) <= 0.005f &&
            params.shadowLift <= 0.005f &&
            params.skinRosy <= 0.005f

        if (isIdentity) {
            Canvas(output).drawBitmap(source, 0f, 0f, null)
            return output
        }

        val pixelCount = w * h
        val rawPixels = IntArray(pixelCount)
        source.getPixels(rawPixels, 0, w, 0, 0, w, h)

        // 1. Apply localized Face-Cut Liquify Warping (V-Line Jaw, Big Eyes, Slim Nose) inside face ROI
        val warpedPixels = if (
            detectedFace.hasFace &&
            (params.faceSlim > 0.01f || params.eyeEnlarge > 0.01f || params.noseSlim > 0.01f)
        ) {
            applyFaceLiquifyWarp(rawPixels, w, h, detectedFace, params)
        } else {
            rawPixels
        }

        // 1B. Apply painterly Oil Paint brushstroke pass when Oil Paint lens is active
        val workPixels = if (params.oilPaint > 0.01f) {
            applyOilPaintEffect(warpedPixels, w, h, params.oilPaint)
        } else {
            warpedPixels
        }

        // Build soft blur layer from warped bitmap for bilateral smoothing, clarity & Orton bloom
        val needBlur = params.smooth > 0.01f || params.glow > 0.01f || params.clarity > 0.01f
        val blurPixels = if (needBlur) {
            val warpedBmp = if (workPixels === rawPixels) {
                source
            } else {
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                    setPixels(workPixels, 0, w, 0, 0, w, h)
                }
            }
            val blurred = createFastSoftBlurPixels(warpedBmp, w, h)
            if (warpedBmp !== source && !warpedBmp.isRecycled) warpedBmp.recycle()
            blurred
        } else {
            null
        }

        val uSmooth = params.smooth
        val uWhiten = params.whiten
        val uDewy = params.dewySheen
        val uLipTint = params.lipTint
        val lipR = params.lipR
        val lipG = params.lipG
        val lipB = params.lipB
        val uBlush = params.blush
        val blushRCol = params.blushR
        val blushGCol = params.blushG
        val blushBCol = params.blushB
        val uGlow = params.glow
        val uBright = params.brightness
        val uShadowLift = params.shadowLift
        val uClarity = params.clarity
        val uContrast = params.contrast
        val uWarmth = params.warmth
        val uTint = params.tint
        val uVibrance = params.vibrance
        val uSkinRosy = params.skinRosy
        val uFade = params.fade
        val uSepia = params.sepia
        val uGray = params.grayscale
        val inv255 = 1f / 255f

        val hasFace = detectedFace.hasFace
        val wf = w.toFloat().coerceAtLeast(1f)
        val hf = h.toFloat().coerceAtLeast(1f)
        val aspect = wf / hf

        // Precompute face geometry in pixel coordinates for fast per-pixel checks
        val fcx = detectedFace.faceCenterX * wf
        val fcy = detectedFace.faceCenterY * hf
        val faceWpx = (detectedFace.faceWidth * wf).coerceAtLeast(12f)
        val faceHpx = (detectedFace.faceHeight * hf).coerceAtLeast(12f)
        val invFaceRx = 1f / (faceWpx * 0.66f)
        val invFaceRy = 1f / (faceHpx * 0.74f)

        val mcx = detectedFace.mouthCenterX * wf
        val mcy = detectedFace.mouthCenterY * hf
        val invMouthRx = 1f / (detectedFace.mouthWidth * wf * 0.54f).coerceAtLeast(4f)
        val invMouthRy = 1f / (detectedFace.mouthHeight * hf * 0.62f).coerceAtLeast(3f)

        val lcx = detectedFace.leftCheekX * wf
        val lcy = detectedFace.leftCheekY * hf
        val rcx = detectedFace.rightCheekX * wf
        val rcy = detectedFace.rightCheekY * hf
        val blushRad = (faceWpx * 0.25f).coerceAtLeast(8f)

        val lex = detectedFace.leftEyeX * wf
        val ley = detectedFace.leftEyeY * hf
        val rex = detectedFace.rightEyeX * wf
        val rey = detectedFace.rightEyeY * hf
        val eyeSparkR = (faceWpx * 0.115f).coerceAtLeast(4f)

        // Under-eye dark circle centers (top-left coordinates: Y increases downward)
        val underLy = ley + faceHpx * 0.095f
        val underRy = rey + faceHpx * 0.095f
        val invUnderRx = 1f / (faceWpx * 0.22f).coerceAtLeast(6f)
        val invUnderRy = 1f / (faceHpx * 0.085f).coerceAtLeast(4f)

        // Korean Glass Skin specular dewy anchor points
        val highLx = lcx * 0.66f + lex * 0.34f
        val highLy = lcy * 0.66f + ley * 0.34f
        val highRx = rcx * 0.66f + rex * 0.34f
        val highRy = rcy * 0.66f + rey * 0.34f
        val noseBridgeX = detectedFace.noseTipX * wf * 0.60f + (lex + rex) * 0.20f
        val noseBridgeY = detectedFace.noseTipY * hf * 0.60f + (ley + rey) * 0.20f
        val foreGlowX = detectedFace.foreheadX * wf * 0.68f + fcx * 0.32f
        val foreGlowY = detectedFace.foreheadY * hf * 0.68f + fcy * 0.32f
        val sheenR = (faceWpx * 0.22f).coerceAtLeast(6f)
        val noseSheenR = (faceWpx * 0.11f).coerceAtLeast(4f)
        val foreSheenR = (faceWpx * 0.24f).coerceAtLeast(6f)

        // Precompute bounding box for face-only ops so background pixels skip extra sqrt calls
        val faceMinX = if (hasFace) (fcx - faceWpx * 0.90f).toInt().coerceIn(0, w) else 0
        val faceMaxX = if (hasFace) (fcx + faceWpx * 0.90f).toInt().coerceIn(0, w) else 0
        val faceMinY = if (hasFace) (fcy - faceHpx * 0.90f).toInt().coerceIn(0, h) else 0
        val faceMaxY = if (hasFace) (fcy + faceHpx * 0.90f).toInt().coerceIn(0, h) else 0

        // Process pixels IN-PLACE into workPixels to minimize memory allocations
        for (y in 0 until h) {
            val rowOffset = y * w
            val inFaceY = hasFace && y in faceMinY until faceMaxY
            for (x in 0 until w) {
                val i = rowOffset + x
                val px = workPixels[i]
                val sr = ((px ushr 16) and 0xFF) * inv255
                val sg = ((px ushr 8) and 0xFF) * inv255
                val sb = (px and 0xFF) * inv255

                var faceMask = 0f
                val inFaceBox = inFaceY && x in faceMinX until faceMaxX
                if (inFaceBox) {
                    val fdx = (x - fcx) * invFaceRx
                    val fdy = (y - fcy) * invFaceRy
                    faceMask = 1f - smoothstep(0.60f, 1.18f, sqrt(fdx * fdx + fdy * fdy))
                }

                val skin = skinProbability(sr, sg, sb)
                val effectiveSkin = clamp01(max(skin, skin * 0.58f + faceMask * 0.50f))

                var r = sr
                var g = sg
                var b = sb
                var br = sr
                var bg = sg
                var bb = sb

                // 2. Frequency-separated texture-preserving bilateral smoothing + HD clarity
                if (blurPixels != null) {
                    val bpx = blurPixels[i]
                    br = ((bpx ushr 16) and 0xFF) * inv255
                    bg = ((bpx ushr 8) and 0xFF) * inv255
                    bb = (bpx and 0xFF) * inv255

                    val dr = sr - br
                    val dg = sg - bg
                    val db = sb - bb

                    if (uSmooth > 0.01f) {
                        val distSq = dr * dr + dg * dg + db * db
                        val edgeWeight = 1f / (1f + distSq * 42f)
                        val smoothMix = (uSmooth * (0.20f + 0.72f * effectiveSkin) * edgeWeight).coerceIn(0f, 0.86f)
                        r = sr + (br - sr) * smoothMix
                        g = sg + (bg - sg) * smoothMix
                        b = sb + (bb - sb) * smoothMix

                        // Re-inject clamped natural micro-texture so skin stays authentic (no plastic look)
                        val texScale = 0.26f * effectiveSkin * smoothMix
                        r = clamp01(r + dr.coerceIn(-0.028f, 0.028f) * texScale)
                        g = clamp01(g + dg.coerceIn(-0.028f, 0.028f) * texScale)
                        b = clamp01(b + db.coerceIn(-0.028f, 0.028f) * texScale)

                        val crisp = (1f - effectiveSkin) * uSmooth * 0.24f
                        if (crisp > 0.005f) {
                            r = clamp01(r + dr * crisp)
                            g = clamp01(g + dg * crisp)
                            b = clamp01(b + db * crisp)
                        }
                    }

                    if (uClarity > 0.01f) {
                        val clarityGuard = (0.28f + 0.72f * (1f - effectiveSkin)) * uClarity * 0.85f
                        r = clamp01(r + dr * clarityGuard)
                        g = clamp01(g + dg * clarityGuard)
                        b = clamp01(b + db * clarityGuard)
                    }
                }

                // 3. Luminous Skin Clarity + Face-Aware Adaptive Exposure
                val lum0 = 0.299f * r + 0.587f * g + 0.114f * b
                if (uWhiten > 0.01f) {
                    val nonHairMask = smoothstep(0.11f, 0.28f, lum0)
                    val whitenMask = clamp01(effectiveSkin * 0.84f + faceMask * 0.42f) * nonHairMask
                    if (whitenMask > 0.005f) {
                        val wPower = 1f - uWhiten * 0.36f * whitenMask
                        var fr = clamp01(max(r, 0.0001f).pow(wPower) + 0.036f * uWhiten * whitenMask)
                        var fg = clamp01(max(g, 0.0001f).pow(wPower) + 0.028f * uWhiten * whitenMask)
                        var fb = clamp01(max(b, 0.0001f).pow(wPower) + 0.040f * uWhiten * whitenMask)
                        val fairLum = 0.299f * fr + 0.587f * fg + 0.114f * fb
                        val desat = uWhiten * 0.09f * whitenMask
                        fr += (fairLum - fr) * desat
                        fg += (fairLum - fg) * desat
                        fb += (fairLum - fb) * desat
                        val mixW = clamp01(whitenMask * 0.92f)
                        r += (fr - r) * mixW
                        g += (fg - g) * mixW
                        b += (fb - b) * mixW
                    }
                }

                if (inFaceBox && (uBright > 0.005f || uShadowLift > 0.005f)) {
                    val curLum = 0.299f * r + 0.587f * g + 0.114f * b
                    val adaptiveFill = (1f - curLum) * (1f - curLum) * faceMask
                    val fillAmt = (uBright * 0.70f + uShadowLift * 0.35f).coerceIn(0f, 0.32f)
                    if (adaptiveFill * fillAmt > 0.001f) {
                        r = clamp01(r + 1.02f * adaptiveFill * fillAmt)
                        g = clamp01(g + 1.00f * adaptiveFill * fillAmt)
                        b = clamp01(b + 0.98f * adaptiveFill * fillAmt)
                    }
                }

                // 4. Global shadow lift + targeted under-eye dark-circle reduction
                if (uShadowLift > 0.005f) {
                    val liftScale = uShadowLift * (0.55f + 0.45f * effectiveSkin) * 1.65f
                    r = clamp01(r + r * (1f - r) * (1f - r) * liftScale)
                    g = clamp01(g + g * (1f - g) * (1f - g) * liftScale)
                    b = clamp01(b + b * (1f - b) * (1f - b) * liftScale)

                    if (inFaceBox) {
                        val uLx = (x - lex) * invUnderRx
                        val uLy = (y - underLy) * invUnderRy
                        val uRx = (x - rex) * invUnderRx
                        val uRy = (y - underRy) * invUnderRy
                        val mL = 1f - smoothstep(0f, 1f, sqrt(uLx * uLx + uLy * uLy))
                        val mR = 1f - smoothstep(0f, 1f, sqrt(uRx * uRx + uRy * uRy))
                        val underEyeMask = clamp01((mL * mL + mR * mR) * effectiveSkin)
                        if (underEyeMask > 0.005f) {
                            val curL = 0.299f * r + 0.587f * g + 0.114f * b
                            val darkWeight = 1f - smoothstep(0.35f, 0.78f, curL)
                            val cScale = uShadowLift * underEyeMask * (0.45f + 0.55f * darkWeight)
                            r = clamp01(r + 0.16f * cScale)
                            g = clamp01(g + 0.135f * cScale)
                            b = clamp01(b + 0.115f * cScale)
                        }
                    }
                }

                // 5. Soft exposure brightness & rosy radiance
                if (abs(uBright) > 0.001f) {
                    val bf = uBright * (0.68f + 0.42f * effectiveSkin)
                    r = clamp01(r + bf * (1f - r * 0.42f))
                    g = clamp01(g + bf * (1f - g * 0.42f))
                    b = clamp01(b + bf * (1f - b * 0.42f))
                }
                if (uSkinRosy > 0.001f && effectiveSkin > 0.005f) {
                    val factor = uSkinRosy * effectiveSkin
                    r = clamp01(r + 0.075f * factor)
                    g = clamp01(g + 0.020f * factor)
                    b = clamp01(b + 0.028f * factor)
                }

                // 6. Korean Glass Dewy Sheen + Face Makeup (Lip Tint, Custom Cheek Blush, Eye Enhance)
                if (inFaceBox) {
                    if (uDewy > 0.01f && effectiveSkin > 0.02f) {
                        val gL = 1f - smoothstep(0f, sheenR, sqrt((x - highLx) * (x - highLx) + (y - highLy) * (y - highLy)))
                        val gR = 1f - smoothstep(0f, sheenR, sqrt((x - highRx) * (x - highRx) + (y - highRy) * (y - highRy)))
                        val gN = 1f - smoothstep(0f, noseSheenR, sqrt((x - noseBridgeX) * (x - noseBridgeX) + (y - noseBridgeY) * (y - noseBridgeY)))
                        val gF = 1f - smoothstep(0f, foreSheenR, sqrt((x - foreGlowX) * (x - foreGlowX) + (y - foreGlowY) * (y - foreGlowY)))
                        val dewyMask = clamp01((gL * gL + gR * gR) * 0.85f + gN * gN * 0.55f + gF * gF * 0.45f)
                        if (dewyMask > 0.005f) {
                            val specTone = smoothstep(0.28f, 0.78f, 0.299f * r + 0.587f * g + 0.114f * b)
                            val pAmt = (0.14f * uDewy * dewyMask * effectiveSkin * (0.45f + 0.55f * specTone)).coerceIn(0f, 0.24f)
                            r = 1f - (1f - r) * (1f - pAmt)
                            g = 1f - (1f - g) * (1f - pAmt * 0.96f)
                            b = 1f - (1f - b) * (1f - pAmt * 0.95f)
                        }
                    }

                    if (uLipTint > 0.01f) {
                        val ldx = (x - mcx) * invMouthRx
                        val ldy = (y - mcy) * invMouthRy
                        val lipDist = sqrt(ldx * ldx + ldy * ldy)
                        if (lipDist < 1.04f) {
                            val lipEllipse = 1f - smoothstep(0.50f, 1.04f, lipDist)
                            val lipLum = 0.299f * r + 0.587f * g + 0.114f * b
                            val lipSat = max(r, max(g, b)) - min(r, min(g, b))
                            val notTeeth = 1f - smoothstep(0.68f, 0.85f, lipLum) * (1f - smoothstep(0.06f, 0.18f, lipSat))
                            val lipMask = clamp01(lipEllipse * notTeeth * uLipTint * 0.68f).coerceAtMost(0.75f)
                            val gloss = smoothstep(0.62f, 0.15f, lipDist) * (0.07f + 0.05f * uDewy) * uLipTint
                            val tr = clamp01((r * lipR * 1.42f) * 0.66f + lipR * 0.34f + gloss)
                            val tg = clamp01((g * lipG * 1.42f) * 0.66f + lipG * 0.34f + gloss)
                            val tb = clamp01((b * lipB * 1.42f) * 0.66f + lipB * 0.34f + gloss)
                            r += (tr - r) * lipMask
                            g += (tg - g) * lipMask
                            b += (tb - b) * lipMask
                        }
                    }

                    if (uBlush > 0.01f) {
                        val dL = sqrt((x - lcx) * (x - lcx) + (y - lcy) * (y - lcy))
                        val dR = sqrt((x - rcx) * (x - rcx) + (y - rcy) * (y - rcy))
                        val bL = 1f - smoothstep(0f, blushRad, dL)
                        val bR = 1f - smoothstep(0f, blushRad, dR)
                        val blushMask = ((bL * bL + bR * bR) * uBlush * 0.36f * effectiveSkin).coerceIn(0f, 0.40f)
                        if (blushMask > 0.002f) {
                            r = clamp01(r + (blushRCol - r) * 0.44f * blushMask)
                            g = clamp01(g + (blushGCol - g) * 0.44f * blushMask)
                            b = clamp01(b + (blushBCol - b) * 0.44f * blushMask)
                        }
                    }

                    if (params.eyeEnlarge > 0.01f || uDewy > 0.10f) {
                        val eL = 1f - smoothstep(0f, eyeSparkR, sqrt((x - lex) * (x - lex) + (y - ley) * (y - ley)))
                        val eR = 1f - smoothstep(0f, eyeSparkR, sqrt((x - rex) * (x - rex) + (y - rey) * (y - rey)))
                        val eyeMask = (clamp01(eL + eR) * (0.25f + 0.45f * params.eyeEnlarge)).coerceAtMost(0.55f)
                        if (eyeMask > 0.005f) {
                            val er = clamp01((r - 0.44f) * 1.22f + 0.47f)
                            val eg = clamp01((g - 0.44f) * 1.22f + 0.47f)
                            val eb = clamp01((b - 0.44f) * 1.22f + 0.47f)
                            r += (er - r) * eyeMask
                            g += (eg - g) * eyeMask
                            b += (eb - b) * eyeMask
                        }
                    }
                }

                // 7. Soft Portrait Light / Orton Highlight Glow
                if (uGlow > 0.01f) {
                    val glowScale = uGlow * 0.55f
                    val bloomR = (max(br - 0.32f, 0f) * 1.35f * glowScale).coerceIn(0f, 0.48f)
                    val bloomG = (max(bg - 0.32f, 0f) * 1.35f * glowScale).coerceIn(0f, 0.48f)
                    val bloomB = (max(bb - 0.32f, 0f) * 1.35f * glowScale).coerceIn(0f, 0.48f)
                    r = 1f - (1f - r) * (1f - bloomR)
                    g = 1f - (1f - g) * (1f - bloomG)
                    b = 1f - (1f - b) * (1f - bloomB)
                }

                // 8. Temperature, tint & skin-protecting vibrance
                if (abs(uWarmth) > 0.001f || abs(uTint) > 0.001f) {
                    r = clamp01(r + uWarmth * 0.12f + uTint * 0.07f)
                    g = clamp01(g + uWarmth * 0.022f - uTint * 0.042f)
                    b = clamp01(b - uWarmth * 0.11f + uTint * 0.052f)
                }
                if (abs(uVibrance) > 0.001f) {
                    val lum = 0.299f * r + 0.587f * g + 0.114f * b
                    val maxC = max(r, max(g, b))
                    val minC = min(r, min(g, b))
                    val curSat = maxC - minC
                    val skinGuard = 1f - effectiveSkin * 0.58f
                    val boost = 1f + uVibrance * (1f - curSat * 0.72f) * skinGuard
                    r = clamp01(lum + (r - lum) * boost)
                    g = clamp01(lum + (g - lum) * boost)
                    b = clamp01(lum + (b - lum) * boost)
                }

                // 9. Portrait contrast, creamy fade, vintage sepia & Leica B&W
                if (abs(uContrast - 1f) > 0.001f) {
                    r = clamp01((r - 0.5f) * uContrast + 0.5f)
                    g = clamp01((g - 0.5f) * uContrast + 0.5f)
                    b = clamp01((b - 0.5f) * uContrast + 0.5f)
                }
                if (uFade > 0.001f) {
                    val keep = 1f - uFade
                    r = clamp01(r * keep + uFade * 0.96f)
                    g = clamp01(g * keep + uFade * 0.94f)
                    b = clamp01(b * keep + uFade * 0.98f)
                }
                if (uSepia > 0.01f) {
                    val sepR = clamp01(0.393f * r + 0.769f * g + 0.189f * b)
                    val sepG = clamp01(0.349f * r + 0.686f * g + 0.168f * b)
                    val sepB = clamp01(0.272f * r + 0.534f * g + 0.131f * b)
                    r += (sepR - r) * uSepia
                    g += (sepG - g) * uSepia
                    b += (sepB - b) * uSepia
                }
                if (uGray > 0.01f) {
                    val mono = clamp01(0.36f * r + 0.52f * g + 0.12f * b)
                    r += (mono - r) * uGray
                    g += (mono - g) * uGray
                    b += (mono - b) * uGray
                }

                val ir = (r * 255f + 0.5f).toInt().coerceIn(0, 255)
                val ig = (g * 255f + 0.5f).toInt().coerceIn(0, 255)
                val ib = (b * 255f + 0.5f).toInt().coerceIn(0, 255)
                workPixels[i] = (0xFF shl 24) or (ir shl 16) or (ig shl 8) or ib
            }
        }

        output.setPixels(workPixels, 0, w, 0, 0, w, h)

        val canvas = Canvas(output)

        // 10. Sunlight flare + portrait vignette
        if (params.sunFlare > 0.01f) {
            val flareAlpha = (params.sunFlare * 150f).roundToInt().coerceIn(0, 115)
            val flarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                shader = RadialGradient(
                    wf * 0.16f,
                    hf * 0.14f,
                    max(wf, hf) * 0.78f,
                    intArrayOf(
                        Color.argb(flareAlpha, 255, 212, 148),
                        Color.argb((flareAlpha * 0.45f).roundToInt(), 255, 184, 118),
                        Color.TRANSPARENT,
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, wf, hf, flarePaint)
        }

        if (params.vignette > 0.01f) {
            val vigAlpha = (params.vignette * 190f).roundToInt().coerceIn(0, 175)
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    wf * 0.5f,
                    hf * 0.5f,
                    max(wf, hf) * 0.78f,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                        Color.argb(vigAlpha, 0, 0, 0),
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, wf, hf, vignettePaint)
        }

        // 11. Draw tracked Snapchat AR Face Lens (Shades, Pixel Glasses, Hearts, Butterflies, Sparkles)
        if (detectedFace.hasFace && filter.look.arLens != com.example.model.ArFaceLens.NONE) {
            FaceArLensRenderer.drawArLens(
                canvas = canvas,
                width = wf,
                height = hf,
                face = detectedFace,
                lens = filter.look.arLens,
            )
        }

        // Suppress unused variable warning for aspect (kept consistent with shader math)
        if (aspect < 0f) return output

        return output
    }

    /**
     * Fast painterly Oil-Paint Kuwahara brushstroke filter (runs on a scaled work buffer for
     * authentic painterly strokes and blazing capture speed on high-res photos).
     */
    private fun applyOilPaintEffect(src: IntArray, w: Int, h: Int, strength: Float): IntArray {
        val workScale = (max(w, h) / 480f).coerceAtLeast(1f)
        val sw = (w / workScale).roundToInt().coerceAtLeast(32)
        val sh = (h / workScale).roundToInt().coerceAtLeast(32)

        val srcBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(src, 0, w, 0, 0, w, h)
        }
        val smallBmp = Bitmap.createScaledBitmap(srcBmp, sw, sh, true)
        srcBmp.recycle()

        val smallPx = IntArray(sw * sh)
        smallBmp.getPixels(smallPx, 0, sw, 0, 0, sw, sh)
        smallBmp.recycle()

        val oilSmall = IntArray(sw * sh)
        val rad = 3
        val levels = 12f
        val invLevels = 1f / levels

        for (y in 0 until sh) {
            val rowOff = y * sw
            for (x in 0 until sw) {
                var bestVar = Float.MAX_VALUE
                var bestR = 0
                var bestG = 0
                var bestB = 0

                // 4 overlapping Kuwahara quadrants around (x, y)
                for (q in 0 until 4) {
                    val x0 = if (q == 0 || q == 2) (x - rad).coerceAtLeast(0) else x
                    val x1 = if (q == 0 || q == 2) x else (x + rad).coerceAtMost(sw - 1)
                    val y0 = if (q == 0 || q == 1) (y - rad).coerceAtLeast(0) else y
                    val y1 = if (q == 0 || q == 1) y else (y + rad).coerceAtMost(sh - 1)

                    var sumR = 0
                    var sumG = 0
                    var sumB = 0
                    var sumSq = 0L
                    var cnt = 0
                    for (py in y0..y1) {
                        val pRow = py * sw
                        for (px in x0..x1) {
                            val c = smallPx[pRow + px]
                            val r = (c ushr 16) and 0xFF
                            val g = (c ushr 8) and 0xFF
                            val b = c and 0xFF
                            sumR += r
                            sumG += g
                            sumB += b
                            val lum = (r * 3 + g * 6 + b) / 10
                            sumSq += (lum * lum).toLong()
                            cnt++
                        }
                    }
                    if (cnt > 0) {
                        val mr = sumR / cnt
                        val mg = sumG / cnt
                        val mb = sumB / cnt
                        val mLum = (mr * 3 + mg * 6 + mb) / 10f
                        val variance = (sumSq.toFloat() / cnt) - mLum * mLum
                        if (variance < bestVar) {
                            bestVar = variance
                            bestR = mr
                            bestG = mg
                            bestB = mb
                        }
                    }
                }

                // Soft painterly pigment quantization
                val qr = (((bestR / 255f) * levels + 0.5f).toInt() * invLevels * 255f).roundToInt()
                val qg = (((bestG / 255f) * levels + 0.5f).toInt() * invLevels * 255f).roundToInt()
                val qb = (((bestB / 255f) * levels + 0.5f).toInt() * invLevels * 255f).roundToInt()
                val fr = (bestR * 0.66f + qr * 0.34f).roundToInt().coerceIn(0, 255)
                val fg = (bestG * 0.66f + qg * 0.34f).roundToInt().coerceIn(0, 255)
                val fb = (bestB * 0.66f + qb * 0.34f).roundToInt().coerceIn(0, 255)
                oilSmall[rowOff + x] = (0xFF shl 24) or (fr shl 16) or (fg shl 8) or fb
            }
        }

        val oilBmpSmall = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888).apply {
            setPixels(oilSmall, 0, sw, 0, 0, sw, sh)
        }
        val oilFullBmp = Bitmap.createScaledBitmap(oilBmpSmall, w, h, true)
        oilBmpSmall.recycle()

        val oilFull = IntArray(w * h)
        oilFullBmp.getPixels(oilFull, 0, w, 0, 0, w, h)
        oilFullBmp.recycle()

        if (strength >= 0.99f) return oilFull

        val blended = IntArray(w * h)
        val keep = 1f - strength
        for (i in oilFull.indices) {
            val s = src[i]
            val o = oilFull[i]
            val r = (((s ushr 16) and 0xFF) * keep + ((o ushr 16) and 0xFF) * strength).roundToInt().coerceIn(0, 255)
            val g = (((s ushr 8) and 0xFF) * keep + ((o ushr 8) and 0xFF) * strength).roundToInt().coerceIn(0, 255)
            val b = ((s and 0xFF) * keep + (o and 0xFF) * strength).roundToInt().coerceIn(0, 255)
            blended[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        return blended
    }

    /**
     * Localized inverse-bilinear face liquify warping matching BeautyGlSurfaceProcessor's GPU shader
     * (V-line jaw slimming, cheek sculpting, chin lift, big eyes, slim nose). Only loops over the
     * expanded face bounding box for blazing speed (~30ms on a 2048px photo).
     */
    private fun applyFaceLiquifyWarp(
        src: IntArray,
        w: Int,
        h: Int,
        face: NormalizedFaceData,
        params: ActiveShaderParams,
    ): IntArray {
        val dst = src.copyOf()
        val wf = w.toFloat()
        val hf = h.toFloat()
        val fw = face.faceWidth * wf
        val fh = face.faceHeight * hf
        if (fw < 16f || fh < 16f) return dst

        val fcx = face.faceCenterX * wf
        val fcy = face.faceCenterY * hf

        val minX = (fcx - fw * 1.05f).toInt().coerceIn(0, w - 1)
        val maxX = (fcx + fw * 1.05f).toInt().coerceIn(0, w - 1)
        val minY = (fcy - fh * 0.95f).toInt().coerceIn(0, h - 1)
        val maxY = (fcy + fh * 1.05f).toInt().coerceIn(0, h - 1)

        val lJawX = face.leftJawX * wf
        val lJawY = face.leftJawY * hf
        val rJawX = face.rightJawX * wf
        val rJawY = face.rightJawY * hf
        val chinX = face.chinX * wf
        val chinY = face.chinY * hf
        val lCheekX = face.leftCheekX * wf
        val lCheekY = face.leftCheekY * hf
        val rCheekX = face.rightCheekX * wf
        val rCheekY = face.rightCheekY * hf
        val lEyeX = face.leftEyeX * wf
        val lEyeY = face.leftEyeY * hf
        val rEyeX = face.rightEyeX * wf
        val rEyeY = face.rightEyeY * hf
        val noseX = face.noseTipX * wf
        val noseY = face.noseTipY * hf

        val jawR = fw * 0.58f
        val jawStr = params.faceSlim * 0.28f
        val cheekR = fw * 0.48f
        val cheekStr = params.faceSlim * 0.15f
        val chinR = fw * 0.36f
        val chinStr = params.faceSlim * 0.14f
        val eyeR = fw * 0.21f
        val eyeStr = params.eyeEnlarge * 0.34f
        val noseR = fw * 0.20f
        val noseStr = params.noseSlim * 0.22f

        val lJawTargetX = fcx
        val lJawTargetY = lJawY * 0.60f + chinY * 0.40f
        val rJawTargetX = fcx
        val rJawTargetY = rJawY * 0.60f + chinY * 0.40f
        val chinTargetY = chinY - fh * 0.06f
        val leftWingX = noseX - fw * 0.11f
        val rightWingX = noseX + fw * 0.11f

        val doSlim = params.faceSlim > 0.01f
        val doEye = params.eyeEnlarge > 0.01f
        val doNose = params.noseSlim > 0.01f

        for (y in minY..maxY) {
            val rowOff = y * w
            for (x in minX..maxX) {
                var sx = x.toFloat()
                var sy = y.toFloat()

                if (doSlim) {
                    // Left jaw push inward
                    val dlx = sx - lJawX
                    val dly = sy - lJawY
                    val dl = hypot(dlx.toDouble(), dly.toDouble()).toFloat()
                    if (dl < jawR) {
                        val t = 1f - dl / jawR
                        val wgt = t * t * (3f - 2f * t) * jawStr
                        sx -= (lJawTargetX - lJawX) * wgt
                        sy -= (lJawTargetY - lJawY) * wgt
                    }
                    // Right jaw push inward
                    val drx = sx - rJawX
                    val dry = sy - rJawY
                    val dr = hypot(drx.toDouble(), dry.toDouble()).toFloat()
                    if (dr < jawR) {
                        val t = 1f - dr / jawR
                        val wgt = t * t * (3f - 2f * t) * jawStr
                        sx -= (rJawTargetX - rJawX) * wgt
                        sy -= (rJawTargetY - rJawY) * wgt
                    }
                    // Subtle cheekbone taper
                    val cl = hypot((sx - lCheekX).toDouble(), (sy - lCheekY).toDouble()).toFloat()
                    if (cl < cheekR) {
                        val t = 1f - cl / cheekR
                        val wgt = t * t * (3f - 2f * t) * cheekStr
                        sx -= (noseX - lCheekX) * wgt
                    }
                    val cr = hypot((sx - rCheekX).toDouble(), (sy - rCheekY).toDouble()).toFloat()
                    if (cr < cheekR) {
                        val t = 1f - cr / cheekR
                        val wgt = t * t * (3f - 2f * t) * cheekStr
                        sx -= (noseX - rCheekX) * wgt
                    }
                    // Gentle chin lift
                    val dc = hypot((sx - chinX).toDouble(), (sy - chinY).toDouble()).toFloat()
                    if (dc < chinR) {
                        val t = 1f - dc / chinR
                        val wgt = t * t * (3f - 2f * t) * chinStr
                        sy -= (chinTargetY - chinY) * wgt
                    }
                }

                if (doEye) {
                    val el = hypot((sx - lEyeX).toDouble(), (sy - lEyeY).toDouble()).toFloat()
                    if (el < eyeR) {
                        val t = 1f - el / eyeR
                        val sc = 1f - t * t * eyeStr
                        sx = lEyeX + (sx - lEyeX) * sc
                        sy = lEyeY + (sy - lEyeY) * sc
                    }
                    val er = hypot((sx - rEyeX).toDouble(), (sy - rEyeY).toDouble()).toFloat()
                    if (er < eyeR) {
                        val t = 1f - er / eyeR
                        val sc = 1f - t * t * eyeStr
                        sx = rEyeX + (sx - rEyeX) * sc
                        sy = rEyeY + (sy - rEyeY) * sc
                    }
                }

                if (doNose) {
                    val nl = hypot((sx - leftWingX).toDouble(), (sy - noseY).toDouble()).toFloat()
                    if (nl < noseR) {
                        val t = 1f - nl / noseR
                        val wgt = t * t * (3f - 2f * t) * noseStr
                        sx -= (noseX - leftWingX) * wgt
                    }
                    val nr = hypot((sx - rightWingX).toDouble(), (sy - noseY).toDouble()).toFloat()
                    if (nr < noseR) {
                        val t = 1f - nr / noseR
                        val wgt = t * t * (3f - 2f * t) * noseStr
                        sx -= (noseX - rightWingX) * wgt
                    }
                }

                dst[rowOff + x] = sampleBilinear(src, w, h, sx, sy)
            }
        }
        return dst
    }

    private fun sampleBilinear(src: IntArray, w: Int, h: Int, fx: Float, fy: Float): Int {
        val cx = fx.coerceIn(0f, (w - 1).toFloat())
        val cy = fy.coerceIn(0f, (h - 1).toFloat())
        val x0 = cx.toInt()
        val y0 = cy.toInt()
        val x1 = (x0 + 1).coerceAtMost(w - 1)
        val y1 = (y0 + 1).coerceAtMost(h - 1)
        val dx = cx - x0
        val dy = cy - y0
        val w00 = (1f - dx) * (1f - dy)
        val w10 = dx * (1f - dy)
        val w01 = (1f - dx) * dy
        val w11 = dx * dy

        val p00 = src[y0 * w + x0]
        val p10 = src[y0 * w + x1]
        val p01 = src[y1 * w + x0]
        val p11 = src[y1 * w + x1]

        val r = (((p00 ushr 16) and 0xFF) * w00 +
            ((p10 ushr 16) and 0xFF) * w10 +
            ((p01 ushr 16) and 0xFF) * w01 +
            ((p11 ushr 16) and 0xFF) * w11).toInt().coerceIn(0, 255)
        val g = (((p00 ushr 8) and 0xFF) * w00 +
            ((p10 ushr 8) and 0xFF) * w10 +
            ((p01 ushr 8) and 0xFF) * w01 +
            ((p11 ushr 8) and 0xFF) * w11).toInt().coerceIn(0, 255)
        val b = ((p00 and 0xFF) * w00 +
            (p10 and 0xFF) * w10 +
            (p01 and 0xFF) * w01 +
            (p11 and 0xFF) * w11).toInt().coerceIn(0, 255)

        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun createFastSoftBlurPixels(source: Bitmap, fullW: Int, fullH: Int): IntArray {
        val bw = (fullW / 4).coerceAtLeast(16)
        val bh = (fullH / 4).coerceAtLeast(16)
        val small = Bitmap.createScaledBitmap(source, bw, bh, true)
        val pixels = IntArray(bw * bh)
        small.getPixels(pixels, 0, bw, 0, 0, bw, bh)

        val temp = IntArray(bw * bh)
        val radius = (min(bw, bh) / 42).coerceIn(2, 6)
        boxBlurHorizontal(pixels, temp, bw, bh, radius)
        boxBlurVertical(temp, pixels, bw, bh, radius)
        boxBlurHorizontal(pixels, temp, bw, bh, (radius - 1).coerceAtLeast(1))
        boxBlurVertical(temp, pixels, bw, bh, (radius - 1).coerceAtLeast(1))

        val blurredSmall = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        blurredSmall.setPixels(pixels, 0, bw, 0, 0, bw, bh)
        if (small !== source) small.recycle()

        val upscaled = Bitmap.createScaledBitmap(blurredSmall, fullW, fullH, true)
        blurredSmall.recycle()

        val result = IntArray(fullW * fullH)
        upscaled.getPixels(result, 0, fullW, 0, 0, fullW, fullH)
        upscaled.recycle()
        return result
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val window = radius * 2 + 1
        for (y in 0 until h) {
            val rowOffset = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = src[rowOffset + k.coerceIn(0, w - 1)]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until w) {
                dst[rowOffset + x] = (0xFF shl 24) or
                    ((rSum / window) shl 16) or
                    ((gSum / window) shl 8) or
                    (bSum / window)
                val outIdx = rowOffset + (x - radius).coerceIn(0, w - 1)
                val inIdx = rowOffset + (x + radius + 1).coerceIn(0, w - 1)
                val outPx = src[outIdx]
                val inPx = src[inIdx]
                rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                bSum += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val window = radius * 2 + 1
        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = src[k.coerceIn(0, h - 1) * w + x]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = (0xFF shl 24) or
                    ((rSum / window) shl 16) or
                    ((gSum / window) shl 8) or
                    (bSum / window)
                val outPx = src[(y - radius).coerceIn(0, h - 1) * w + x]
                val inPx = src[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                bSum += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
    }

    private fun skinProbability(r: Float, g: Float, b: Float): Float {
        val cb = -0.168736f * r - 0.331264f * g + 0.500000f * b + 0.5f
        val cr = 0.500000f * r - 0.418688f * g - 0.081312f * b + 0.5f
        val cbW = smoothstep(0.24f, 0.34f, cb) * (1f - smoothstep(0.49f, 0.57f, cb))
        val crW = smoothstep(0.495f, 0.545f, cr) * (1f - smoothstep(0.67f, 0.75f, cr))
        val lum = 0.299f * r + 0.587f * g + 0.114f * b
        val lumW = smoothstep(0.06f, 0.18f, lum) * (1f - smoothstep(0.94f, 1.0f, lum))
        return clamp01(cbW * crW * lumW)
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp01((x - edge0) / (edge1 - edge0))
        return t * t * (3f - 2f * t)
    }

    private fun clamp01(v: Float): Float = when {
        v < 0f -> 0f
        v > 1f -> 1f
        else -> v
    }
}
