package com.example.camera

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Size
import android.view.Surface
import androidx.camera.core.CameraEffect
import androidx.camera.core.SurfaceOutput
import androidx.camera.core.SurfaceProcessor
import androidx.camera.core.SurfaceRequest
import androidx.core.util.Consumer
import com.example.model.BeautySettings
import com.example.model.CameraFilter
import com.example.model.NormalizedFaceData
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Combined real-time parameters fed into both the OpenGL ES 2.0 GPU shader
 * and the high-res captured photo processor for 1:1 WYSIWYG Korean Glass Skin & Snapchat-grade
 * AI beauty retouching.
 */
data class ActiveShaderParams(
    val smooth: Float = 0.52f,
    val whiten: Float = 0.36f,
    val dewySheen: Float = 0.48f,
    val faceSlim: Float = 0.26f,
    val eyeEnlarge: Float = 0.32f,
    val noseSlim: Float = 0.18f,
    val lipTint: Float = 0.34f,
    val lipR: Float = 0.94f,
    val lipG: Float = 0.36f,
    val lipB: Float = 0.48f,
    val blush: Float = 0.30f,
    val blushR: Float = 1.00f,
    val blushG: Float = 0.52f,
    val blushB: Float = 0.62f,
    val glow: Float = 0.34f,
    val brightness: Float = 0.07f,
    val shadowLift: Float = 0.30f,
    val clarity: Float = 0.06f,
    val contrast: Float = 1.04f,
    val warmth: Float = 0.01f,
    val tint: Float = 0.07f,
    val vibrance: Float = 0.08f,
    val skinRosy: Float = 0.22f,
    val fade: Float = 0.02f,
    val sepia: Float = 0f,
    val grayscale: Float = 0f,
    val oilPaint: Float = 0f,
    val vignette: Float = 0.04f,
    val sunFlare: Float = 0f,
) {
    fun lerpToward(target: ActiveShaderParams, alpha: Float): ActiveShaderParams {
        fun f(a: Float, b: Float) = a + (b - a) * alpha
        return ActiveShaderParams(
            smooth = f(smooth, target.smooth),
            whiten = f(whiten, target.whiten),
            dewySheen = f(dewySheen, target.dewySheen),
            faceSlim = f(faceSlim, target.faceSlim),
            eyeEnlarge = f(eyeEnlarge, target.eyeEnlarge),
            noseSlim = f(noseSlim, target.noseSlim),
            lipTint = f(lipTint, target.lipTint),
            lipR = f(lipR, target.lipR),
            lipG = f(lipG, target.lipG),
            lipB = f(lipB, target.lipB),
            blush = f(blush, target.blush),
            blushR = f(blushR, target.blushR),
            blushG = f(blushG, target.blushG),
            blushB = f(blushB, target.blushB),
            glow = f(glow, target.glow),
            brightness = f(brightness, target.brightness),
            shadowLift = f(shadowLift, target.shadowLift),
            clarity = f(clarity, target.clarity),
            contrast = f(contrast, target.contrast),
            warmth = f(warmth, target.warmth),
            tint = f(tint, target.tint),
            vibrance = f(vibrance, target.vibrance),
            skinRosy = f(skinRosy, target.skinRosy),
            fade = f(fade, target.fade),
            sepia = f(sepia, target.sepia),
            grayscale = f(grayscale, target.grayscale),
            oilPaint = f(oilPaint, target.oilPaint),
            vignette = f(vignette, target.vignette),
            sunFlare = f(sunFlare, target.sunFlare),
        )
    }

    companion object {
        fun from(filter: CameraFilter, beauty: BeautySettings): ActiveShaderParams {
            val look = filter.look
            val uSmooth = beauty.activeSmoothness
            val uGlow = beauty.activeGlow
            val uBright = beauty.activeBrightness
            val uShadow = beauty.activeShadowCorrection
            val uLip = beauty.activeLipTint
            val uBlush = beauty.activeBlush
            val uEye = beauty.activeEyeEnhance
            val uReshape = beauty.activeFaceReshape

            return ActiveShaderParams(
                smooth = (uSmooth * 0.68f + look.smoothBoost).coerceIn(0f, 0.92f),
                whiten = (uBright * 0.56f + look.whitenBoost).coerceIn(0f, 0.88f),
                dewySheen = (uGlow * 0.58f + look.dewySheen).coerceIn(0f, 0.90f),
                faceSlim = (uReshape * 0.62f + look.slimBoost).coerceIn(0f, 0.90f),
                eyeEnlarge = (uEye * 0.60f + look.eyeBoost).coerceIn(0f, 0.90f),
                noseSlim = (uReshape * 0.34f + look.noseSlim).coerceIn(0f, 0.72f),
                lipTint = (uLip * 0.62f + look.lipTintBoost).coerceIn(0f, 0.90f),
                lipR = look.lipR,
                lipG = look.lipG,
                lipB = look.lipB,
                blush = (uBlush * 0.62f + look.blushBoost).coerceIn(0f, 0.85f),
                blushR = look.blushR,
                blushG = look.blushG,
                blushB = look.blushB,
                glow = (uGlow * 0.52f + look.glowStrength).coerceIn(0f, 0.78f),
                brightness = (uBright * 0.14f + look.brightness).coerceIn(-0.10f, 0.24f),
                shadowLift = (uShadow * 0.44f + look.shadowLift).coerceIn(0f, 0.62f),
                clarity = look.clarity.coerceIn(0f, 0.48f),
                contrast = look.contrast.coerceIn(0.88f, 1.30f),
                warmth = look.warmth.coerceIn(-0.30f, 0.36f),
                tint = (look.tint + uBlush * 0.03f).coerceIn(-0.15f, 0.26f),
                vibrance = look.vibrance.coerceIn(-0.30f, 0.42f),
                skinRosy = (look.skinRosy + uGlow * 0.12f + uBlush * 0.10f).coerceIn(0f, 0.56f),
                fade = look.fade.coerceIn(0f, 0.16f),
                sepia = look.sepia.coerceIn(0f, 0.60f),
                grayscale = look.grayscale.coerceIn(0f, 1f),
                oilPaint = look.oilPaint.coerceIn(0f, 1f),
                vignette = look.vignette.coerceIn(0f, 0.45f),
                sunFlare = look.sunFlare.coerceIn(0f, 0.42f),
            )
        }
    }
}

/**
 * Hardware-accelerated OpenGL ES 2.0 CameraX SurfaceProcessor delivering 60fps real-time:
 * - Smooth interpolated filter transitions (zero harsh snap on preset change)
 * - Face-aware liquify contour reshaping (natural V-line jaw, cheek contour, eye enhance, nose refine)
 * - Frequency-separated texture-preserving bilateral skin smoothing (zero plastic look!)
 * - Korean Glass Skin dewy specular cheekbone sheen & adaptive face-aware exposure
 * - Targeted under-eye dark-circle shadow reduction
 * - Natural rosy lip tint, custom cheek blush, eye catchlight sparkle, HD clarity & cinematic LUTs
 */
class BeautyGlSurfaceProcessor(
    private val onGlFailure: (Throwable) -> Unit = {},
) : SurfaceProcessor {

    private val glThread = HandlerThread("GeoSnapGlRenderer").apply { start() }
    private val glHandler = Handler(glThread.looper)
    val glExecutor: Executor = Executor { command ->
        if (!released.get()) {
            glHandler.post(command)
        }
    }

    private val released = AtomicBoolean(false)

    @Volatile
    private var targetShaderParams: ActiveShaderParams = ActiveShaderParams()
    private var renderedParams: ActiveShaderParams? = null

    @Volatile
    private var faceData: NormalizedFaceData = NormalizedFaceData()

    // EGL state (owned exclusively by glThread)
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglConfig: EGLConfig? = null
    private var pbufferSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var isGlInitialized = false

    // Shader & uniform locations
    private var programId = 0
    private var oesTextureId = 0
    private var aPositionLoc = -1
    private var aTexCoordLoc = -1
    private var uTexMatrixLoc = -1
    private var uTextureLoc = -1
    private var uTexelSizeLoc = -1
    private var uAspectLoc = -1

    // AI Beauty & Filter uniforms
    private var uSmoothLoc = -1
    private var uWhitenLoc = -1
    private var uDewySheenLoc = -1
    private var uFaceSlimLoc = -1
    private var uEyeEnlargeLoc = -1
    private var uNoseSlimLoc = -1
    private var uLipTintLoc = -1
    private var uLipColorLoc = -1
    private var uBlushLoc = -1
    private var uBlushColorLoc = -1
    private var uGlowLoc = -1
    private var uBrightnessLoc = -1
    private var uShadowLiftLoc = -1
    private var uClarityLoc = -1
    private var uContrastLoc = -1
    private var uWarmthLoc = -1
    private var uTintLoc = -1
    private var uVibranceLoc = -1
    private var uSkinRosyLoc = -1
    private var uFadeLoc = -1
    private var uSepiaLoc = -1
    private var uGrayscaleLoc = -1
    private var uOilPaintLoc = -1
    private var uVignetteLoc = -1
    private var uSunFlareLoc = -1

    // Real-time tracked ML Kit Face Landmark uniforms (OpenGL bottom-left UV space)
    private var uHasFaceLoc = -1
    private var uFaceCenterLoc = -1
    private var uFaceSizeLoc = -1
    private var uLeftEyeLoc = -1
    private var uRightEyeLoc = -1
    private var uNoseTipLoc = -1
    private var uMouthCenterLoc = -1
    private var uMouthSizeLoc = -1
    private var uLeftCheekLoc = -1
    private var uRightCheekLoc = -1
    private var uLeftJawLoc = -1
    private var uRightJawLoc = -1
    private var uChinLoc = -1
    private var uForeheadLoc = -1

    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_VERTICES.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply { put(QUAD_VERTICES); position(0) }

    private val texCoordBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD_TEX_COORDS.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply { put(QUAD_TEX_COORDS); position(0) }

    private var activeSurfaceTexture: SurfaceTexture? = null
    private var activeInputSurface: Surface? = null
    private var inputWidth = 1080
    private var inputHeight = 1440

    private var activeOutput: SurfaceOutput? = null
    private var outputEglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var outputSize: Size = Size(1080, 1440)

    private val rawTexMatrix = FloatArray(16)
    private val finalTexMatrix = FloatArray(16)

    fun updateParams(filter: CameraFilter, beauty: BeautySettings) {
        targetShaderParams = ActiveShaderParams.from(filter, beauty)
    }

    fun updateFaceData(face: NormalizedFaceData) {
        faceData = face
    }

    fun createCameraEffect(): CameraEffect {
        return PreviewBeautyCameraEffect(
            executor = glExecutor,
            processor = this,
            errorListener = Consumer { err ->
                Log.w(TAG, "CameraEffect error", err)
                onGlFailure(err)
            },
        )
    }

    override fun onInputSurface(request: SurfaceRequest) {
        if (released.get()) {
            request.willNotProvideSurface()
            return
        }
        try {
            ensureGlInitialized()

            activeSurfaceTexture?.setOnFrameAvailableListener(null)
            activeInputSurface?.release()
            activeSurfaceTexture?.release()

            val res = request.resolution
            inputWidth = res.width.coerceAtLeast(1)
            inputHeight = res.height.coerceAtLeast(1)

            val surfaceTexture = SurfaceTexture(oesTextureId).apply {
                setDefaultBufferSize(inputWidth, inputHeight)
            }
            val surface = Surface(surfaceTexture)

            activeSurfaceTexture = surfaceTexture
            activeInputSurface = surface

            surfaceTexture.setOnFrameAvailableListener({ st ->
                if (!released.get() && st === activeSurfaceTexture) {
                    renderCurrentFrame(st)
                }
            }, glHandler)

            request.provideSurface(surface, glExecutor) {
                if (activeSurfaceTexture === surfaceTexture) {
                    activeSurfaceTexture = null
                    activeInputSurface = null
                }
                surfaceTexture.setOnFrameAvailableListener(null)
                runCatching { surface.release() }
                runCatching { surfaceTexture.release() }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to provide GL input surface", t)
            request.willNotProvideSurface()
            onGlFailure(t)
        }
    }

    override fun onOutputSurface(surfaceOutput: SurfaceOutput) {
        if (released.get()) {
            surfaceOutput.close()
            return
        }
        try {
            ensureGlInitialized()

            releaseCurrentOutput()
            val outSurface = surfaceOutput.getSurface(glExecutor) {
                if (activeOutput === surfaceOutput) {
                    releaseCurrentOutput()
                } else {
                    runCatching { surfaceOutput.close() }
                }
            }

            val config = eglConfig ?: throw IllegalStateException("EGL config not ready")
            val windowSurface = EGL14.eglCreateWindowSurface(
                eglDisplay,
                config,
                outSurface,
                intArrayOf(EGL14.EGL_NONE),
                0,
            )
            if (windowSurface == EGL14.EGL_NO_SURFACE) {
                throw IllegalStateException("eglCreateWindowSurface failed: ${EGL14.eglGetError()}")
            }

            activeOutput = surfaceOutput
            outputEglSurface = windowSurface
            outputSize = surfaceOutput.size
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to bind GL output surface", t)
            runCatching { surfaceOutput.close() }
            onGlFailure(t)
        }
    }

    private fun renderCurrentFrame(surfaceTexture: SurfaceTexture) {
        val out = activeOutput
        val outEgl = outputEglSurface
        if (!isGlInitialized) return

        try {
            if (out == null || outEgl == EGL14.EGL_NO_SURFACE) {
                EGL14.eglMakeCurrent(eglDisplay, pbufferSurface, pbufferSurface, eglContext)
                surfaceTexture.updateTexImage()
                return
            }

            if (!EGL14.eglMakeCurrent(eglDisplay, outEgl, outEgl, eglContext)) {
                return
            }

            surfaceTexture.updateTexImage()
            surfaceTexture.getTransformMatrix(rawTexMatrix)
            out.updateTransformMatrix(finalTexMatrix, rawTexMatrix)

            val outW = outputSize.width.coerceAtLeast(1)
            val outH = outputSize.height.coerceAtLeast(1)
            GLES20.glViewport(0, 0, outW, outH)
            GLES20.glUseProgram(programId)

            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
            GLES20.glUniform1i(uTextureLoc, 0)
            GLES20.glUniformMatrix4fv(uTexMatrixLoc, 1, false, finalTexMatrix, 0)

            // Smooth ~160ms GPU interpolation when switching filters or dragging beauty sliders
            val target = targetShaderParams
            val current = renderedParams?.lerpToward(target, 0.28f) ?: target
            renderedParams = current
            val p = current
            val f = faceData

            GLES20.glUniform2f(uTexelSizeLoc, 1f / inputWidth.toFloat(), 1f / inputHeight.toFloat())
            GLES20.glUniform1f(uAspectLoc, outW.toFloat() / outH.toFloat())

            GLES20.glUniform1f(uSmoothLoc, p.smooth)
            GLES20.glUniform1f(uWhitenLoc, p.whiten)
            GLES20.glUniform1f(uDewySheenLoc, p.dewySheen)
            GLES20.glUniform1f(uFaceSlimLoc, p.faceSlim)
            GLES20.glUniform1f(uEyeEnlargeLoc, p.eyeEnlarge)
            GLES20.glUniform1f(uNoseSlimLoc, p.noseSlim)
            GLES20.glUniform1f(uLipTintLoc, p.lipTint)
            GLES20.glUniform3f(uLipColorLoc, p.lipR, p.lipG, p.lipB)
            GLES20.glUniform1f(uBlushLoc, p.blush)
            GLES20.glUniform3f(uBlushColorLoc, p.blushR, p.blushG, p.blushB)
            GLES20.glUniform1f(uGlowLoc, p.glow)
            GLES20.glUniform1f(uBrightnessLoc, p.brightness)
            GLES20.glUniform1f(uShadowLiftLoc, p.shadowLift)
            GLES20.glUniform1f(uClarityLoc, p.clarity)
            GLES20.glUniform1f(uContrastLoc, p.contrast)
            GLES20.glUniform1f(uWarmthLoc, p.warmth)
            GLES20.glUniform1f(uTintLoc, p.tint)
            GLES20.glUniform1f(uVibranceLoc, p.vibrance)
            GLES20.glUniform1f(uSkinRosyLoc, p.skinRosy)
            GLES20.glUniform1f(uFadeLoc, p.fade)
            GLES20.glUniform1f(uSepiaLoc, p.sepia)
            GLES20.glUniform1f(uGrayscaleLoc, p.grayscale)
            GLES20.glUniform1f(uOilPaintLoc, p.oilPaint)
            GLES20.glUniform1f(uVignetteLoc, p.vignette)
            GLES20.glUniform1f(uSunFlareLoc, p.sunFlare)

            // Upload live face landmarks converted from top-left [0..1] to OpenGL bottom-left [0..1]
            GLES20.glUniform1f(uHasFaceLoc, if (f.hasFace) 1f else 0f)
            GLES20.glUniform2f(uFaceCenterLoc, f.faceCenterX, 1f - f.faceCenterY)
            GLES20.glUniform2f(uFaceSizeLoc, f.faceWidth.coerceAtLeast(0.05f), f.faceHeight.coerceAtLeast(0.05f))
            GLES20.glUniform2f(uLeftEyeLoc, f.leftEyeX, 1f - f.leftEyeY)
            GLES20.glUniform2f(uRightEyeLoc, f.rightEyeX, 1f - f.rightEyeY)
            GLES20.glUniform2f(uNoseTipLoc, f.noseTipX, 1f - f.noseTipY)
            GLES20.glUniform2f(uMouthCenterLoc, f.mouthCenterX, 1f - f.mouthCenterY)
            GLES20.glUniform2f(uMouthSizeLoc, f.mouthWidth.coerceAtLeast(0.03f), f.mouthHeight.coerceAtLeast(0.015f))
            GLES20.glUniform2f(uLeftCheekLoc, f.leftCheekX, 1f - f.leftCheekY)
            GLES20.glUniform2f(uRightCheekLoc, f.rightCheekX, 1f - f.rightCheekY)
            GLES20.glUniform2f(uLeftJawLoc, f.leftJawX, 1f - f.leftJawY)
            GLES20.glUniform2f(uRightJawLoc, f.rightJawX, 1f - f.rightJawY)
            GLES20.glUniform2f(uChinLoc, f.chinX, 1f - f.chinY)
            GLES20.glUniform2f(uForeheadLoc, f.foreheadX, 1f - f.foreheadY)

            GLES20.glEnableVertexAttribArray(aPositionLoc)
            GLES20.glVertexAttribPointer(aPositionLoc, 2, GLES20.GL_FLOAT, false, 0, vertexBuffer)

            GLES20.glEnableVertexAttribArray(aTexCoordLoc)
            GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, 0, texCoordBuffer)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

            GLES20.glDisableVertexAttribArray(aPositionLoc)
            GLES20.glDisableVertexAttribArray(aTexCoordLoc)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0)

            EGL14.eglSwapBuffers(eglDisplay, outEgl)
        } catch (t: Throwable) {
            Log.w(TAG, "Frame render error", t)
        }
    }

    private fun ensureGlInitialized() {
        if (isGlInitialized) return

        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (eglDisplay == EGL14.EGL_NO_DISPLAY) {
            throw IllegalStateException("Unable to get EGL14 display")
        }
        val version = IntArray(2)
        if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) {
            throw IllegalStateException("Unable to initialize EGL14")
        }

        val configAttribs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!EGL14.eglChooseConfig(eglDisplay, configAttribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] <= 0) {
            throw IllegalStateException("Unable to choose EGLConfig")
        }
        eglConfig = configs[0]

        val contextAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
            EGL14.EGL_NONE,
        )
        eglContext = EGL14.eglCreateContext(eglDisplay, eglConfig, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
        if (eglContext == EGL14.EGL_NO_CONTEXT) {
            throw IllegalStateException("Unable to create EGLContext")
        }

        val pbufferAttribs = intArrayOf(
            EGL14.EGL_WIDTH, 1,
            EGL14.EGL_HEIGHT, 1,
            EGL14.EGL_NONE,
        )
        pbufferSurface = EGL14.eglCreatePbufferSurface(eglDisplay, eglConfig, pbufferAttribs, 0)
        if (pbufferSurface == EGL14.EGL_NO_SURFACE) {
            throw IllegalStateException("Unable to create EGL Pbuffer surface")
        }
        if (!EGL14.eglMakeCurrent(eglDisplay, pbufferSurface, pbufferSurface, eglContext)) {
            throw IllegalStateException("Unable to make EGL context current")
        }

        programId = createShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aTexCoordLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")
        uTexMatrixLoc = GLES20.glGetUniformLocation(programId, "uTexMatrix")
        uTextureLoc = GLES20.glGetUniformLocation(programId, "uTexture")
        uTexelSizeLoc = GLES20.glGetUniformLocation(programId, "uTexelSize")
        uAspectLoc = GLES20.glGetUniformLocation(programId, "uAspect")

        uSmoothLoc = GLES20.glGetUniformLocation(programId, "uSmooth")
        uWhitenLoc = GLES20.glGetUniformLocation(programId, "uWhiten")
        uDewySheenLoc = GLES20.glGetUniformLocation(programId, "uDewySheen")
        uFaceSlimLoc = GLES20.glGetUniformLocation(programId, "uFaceSlim")
        uEyeEnlargeLoc = GLES20.glGetUniformLocation(programId, "uEyeEnlarge")
        uNoseSlimLoc = GLES20.glGetUniformLocation(programId, "uNoseSlim")
        uLipTintLoc = GLES20.glGetUniformLocation(programId, "uLipTint")
        uLipColorLoc = GLES20.glGetUniformLocation(programId, "uLipColor")
        uBlushLoc = GLES20.glGetUniformLocation(programId, "uBlush")
        uBlushColorLoc = GLES20.glGetUniformLocation(programId, "uBlushColor")
        uGlowLoc = GLES20.glGetUniformLocation(programId, "uGlow")
        uBrightnessLoc = GLES20.glGetUniformLocation(programId, "uBrightness")
        uShadowLiftLoc = GLES20.glGetUniformLocation(programId, "uShadowLift")
        uClarityLoc = GLES20.glGetUniformLocation(programId, "uClarity")
        uContrastLoc = GLES20.glGetUniformLocation(programId, "uContrast")
        uWarmthLoc = GLES20.glGetUniformLocation(programId, "uWarmth")
        uTintLoc = GLES20.glGetUniformLocation(programId, "uTint")
        uVibranceLoc = GLES20.glGetUniformLocation(programId, "uVibrance")
        uSkinRosyLoc = GLES20.glGetUniformLocation(programId, "uSkinRosy")
        uFadeLoc = GLES20.glGetUniformLocation(programId, "uFade")
        uSepiaLoc = GLES20.glGetUniformLocation(programId, "uSepia")
        uGrayscaleLoc = GLES20.glGetUniformLocation(programId, "uGrayscale")
        uOilPaintLoc = GLES20.glGetUniformLocation(programId, "uOilPaint")
        uVignetteLoc = GLES20.glGetUniformLocation(programId, "uVignette")
        uSunFlareLoc = GLES20.glGetUniformLocation(programId, "uSunFlare")

        uHasFaceLoc = GLES20.glGetUniformLocation(programId, "uHasFace")
        uFaceCenterLoc = GLES20.glGetUniformLocation(programId, "uFaceCenter")
        uFaceSizeLoc = GLES20.glGetUniformLocation(programId, "uFaceSize")
        uLeftEyeLoc = GLES20.glGetUniformLocation(programId, "uLeftEye")
        uRightEyeLoc = GLES20.glGetUniformLocation(programId, "uRightEye")
        uNoseTipLoc = GLES20.glGetUniformLocation(programId, "uNoseTip")
        uMouthCenterLoc = GLES20.glGetUniformLocation(programId, "uMouthCenter")
        uMouthSizeLoc = GLES20.glGetUniformLocation(programId, "uMouthSize")
        uLeftCheekLoc = GLES20.glGetUniformLocation(programId, "uLeftCheek")
        uRightCheekLoc = GLES20.glGetUniformLocation(programId, "uRightCheek")
        uLeftJawLoc = GLES20.glGetUniformLocation(programId, "uLeftJaw")
        uRightJawLoc = GLES20.glGetUniformLocation(programId, "uRightJaw")
        uChinLoc = GLES20.glGetUniformLocation(programId, "uChin")
        uForeheadLoc = GLES20.glGetUniformLocation(programId, "uForehead")

        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        oesTextureId = textures[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0)

        isGlInitialized = true
    }

    private fun releaseCurrentOutput() {
        if (outputEglSurface != EGL14.EGL_NO_SURFACE && eglDisplay != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(eglDisplay, pbufferSurface, pbufferSurface, eglContext)
            EGL14.eglDestroySurface(eglDisplay, outputEglSurface)
        }
        outputEglSurface = EGL14.EGL_NO_SURFACE
        val oldOut = activeOutput
        activeOutput = null
        runCatching { oldOut?.close() }
    }

    fun release() {
        if (!released.compareAndSet(false, true)) return
        glHandler.post {
            try {
                activeSurfaceTexture?.setOnFrameAvailableListener(null)
                runCatching { activeInputSurface?.release() }
                runCatching { activeSurfaceTexture?.release() }
                activeInputSurface = null
                activeSurfaceTexture = null

                releaseCurrentOutput()

                if (isGlInitialized) {
                    if (oesTextureId != 0) {
                        GLES20.glDeleteTextures(1, intArrayOf(oesTextureId), 0)
                        oesTextureId = 0
                    }
                    if (programId != 0) {
                        GLES20.glDeleteProgram(programId)
                        programId = 0
                    }
                }
                if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(
                        eglDisplay,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_CONTEXT,
                    )
                    if (pbufferSurface != EGL14.EGL_NO_SURFACE) {
                        EGL14.eglDestroySurface(eglDisplay, pbufferSurface)
                    }
                    if (eglContext != EGL14.EGL_NO_CONTEXT) {
                        EGL14.eglDestroyContext(eglDisplay, eglContext)
                    }
                    EGL14.eglTerminate(eglDisplay)
                }
            } catch (_: Throwable) {
            } finally {
                pbufferSurface = EGL14.EGL_NO_SURFACE
                eglContext = EGL14.EGL_NO_CONTEXT
                eglDisplay = EGL14.EGL_NO_DISPLAY
                isGlInitialized = false
                glThread.quitSafely()
            }
        }
    }

    private fun createShaderProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vShader)
        GLES20.glAttachShader(prog, fShader)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        GLES20.glDeleteShader(vShader)
        GLES20.glDeleteShader(fShader)
        if (status[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            throw IllegalStateException("Shader link failed: $info")
        }
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw IllegalStateException("Shader compile failed: $info")
        }
        return shader
    }

    private class PreviewBeautyCameraEffect(
        executor: Executor,
        processor: SurfaceProcessor,
        errorListener: Consumer<Throwable>,
    ) : CameraEffect(PREVIEW, executor, processor, errorListener)

    companion object {
        private const val TAG = "GeoSnapBeautyGL"

        private val QUAD_VERTICES = floatArrayOf(
            -1f, -1f,
             1f, -1f,
            -1f,  1f,
             1f,  1f,
        )

        private val QUAD_TEX_COORDS = floatArrayOf(
            0f, 0f,
            1f, 0f,
            0f, 1f,
            1f, 1f,
        )

        private const val VERTEX_SHADER = """
            attribute vec4 aPosition;
            attribute vec4 aTexCoord;
            varying vec2 vScreenUv;
            void main() {
                gl_Position = aPosition;
                vScreenUv = aTexCoord.xy;
            }
        """

        /**
         * Pro Snapchat / Korean Glass Skin Real-Time GPU Beauty Shader:
         * 1. Face-aware Liquify Contour Reshaping (natural V-line jaw, cheek contour, eye enhance, slim nose)
         * 2. Frequency-Separated 12-tap Bilateral Skin Smoothing (eliminates blemishes while preserving real skin texture)
         * 3. Adaptive Face-Aware Exposure & Targeted Under-Eye Shadow Reduction
         * 4. Korean Glass Skin Dewy Specular Sheen on upper cheekbones, nose bridge & forehead
         * 5. Natural Lip Tint (teeth-protected), Custom Cheek Blush, Eye Catchlight & HD Clarity
         * 6. Painterly Oil Paint, Vintage Sepia, Cinematic LUT, Leica B&W, Orton Glow & Sunlight Flare
         */
        private const val FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;

            uniform samplerExternalOES uTexture;
            uniform mat4 uTexMatrix;
            uniform vec2 uTexelSize;
            uniform float uAspect;

            uniform float uSmooth;
            uniform float uWhiten;
            uniform float uDewySheen;
            uniform float uFaceSlim;
            uniform float uEyeEnlarge;
            uniform float uNoseSlim;
            uniform float uLipTint;
            uniform vec3 uLipColor;
            uniform float uBlush;
            uniform vec3 uBlushColor;
            uniform float uGlow;
            uniform float uBrightness;
            uniform float uShadowLift;
            uniform float uClarity;
            uniform float uContrast;
            uniform float uWarmth;
            uniform float uTint;
            uniform float uVibrance;
            uniform float uSkinRosy;
            uniform float uFade;
            uniform float uSepia;
            uniform float uGrayscale;
            uniform float uOilPaint;
            uniform float uVignette;
            uniform float uSunFlare;

            uniform float uHasFace;
            uniform vec2 uFaceCenter;
            uniform vec2 uFaceSize;
            uniform vec2 uLeftEye;
            uniform vec2 uRightEye;
            uniform vec2 uNoseTip;
            uniform vec2 uMouthCenter;
            uniform vec2 uMouthSize;
            uniform vec2 uLeftCheek;
            uniform vec2 uRightCheek;
            uniform vec2 uLeftJaw;
            uniform vec2 uRightJaw;
            uniform vec2 uChin;
            uniform vec2 uForehead;

            varying vec2 vScreenUv;

            vec2 liquifyPush(vec2 uv, vec2 fromPt, vec2 toPt, float radius, float strength, vec2 asp) {
                vec2 diff = (uv - fromPt) * asp;
                float dist = length(diff);
                if (dist >= radius || radius <= 0.001) return uv;
                float t = 1.0 - dist / radius;
                float weight = t * t * (3.0 - 2.0 * t) * strength;
                return uv - (toPt - fromPt) * weight;
            }

            vec2 enlargeCircle(vec2 uv, vec2 center, float radius, float strength, vec2 asp) {
                vec2 diff = (uv - center) * asp;
                float dist = length(diff);
                if (dist >= radius || radius <= 0.001) return uv;
                float t = 1.0 - dist / radius;
                float scale = 1.0 - t * t * strength;
                return center + (uv - center) * scale;
            }

            float skinProbability(vec3 rgb) {
                float cb = -0.168736 * rgb.r - 0.331264 * rgb.g + 0.500000 * rgb.b + 0.5;
                float cr =  0.500000 * rgb.r - 0.418688 * rgb.g - 0.081312 * rgb.b + 0.5;
                float cbW = smoothstep(0.24, 0.34, cb) * (1.0 - smoothstep(0.49, 0.57, cb));
                float crW = smoothstep(0.495, 0.545, cr) * (1.0 - smoothstep(0.67, 0.75, cr));
                float lum = dot(rgb, vec3(0.299, 0.587, 0.114));
                float lumW = smoothstep(0.06, 0.18, lum) * (1.0 - smoothstep(0.94, 1.0, lum));
                return clamp(cbW * crW * lumW, 0.0, 1.0);
            }

            void main() {
                vec2 asp = vec2(uAspect, 1.0);
                vec2 uv = vScreenUv;

                // 1. NATURAL FACE-AWARE LIQUIFY CONTOUR RESHAPING
                if (uHasFace > 0.5) {
                    float fw = uFaceSize.x * uAspect;
                    if (uFaceSlim > 0.01) {
                        float jawRadius = fw * 0.58;
                        float jawStrength = uFaceSlim * 0.25;
                        vec2 leftTarget = vec2(uFaceCenter.x, uLeftJaw.y * 0.62 + uChin.y * 0.38);
                        vec2 rightTarget = vec2(uFaceCenter.x, uRightJaw.y * 0.62 + uChin.y * 0.38);
                        uv = liquifyPush(uv, uLeftJaw, leftTarget, jawRadius, jawStrength, asp);
                        uv = liquifyPush(uv, uRightJaw, rightTarget, jawRadius, jawStrength, asp);

                        float cheekRadius = fw * 0.48;
                        float cheekStrength = uFaceSlim * 0.13;
                        uv = liquifyPush(uv, uLeftCheek, vec2(uNoseTip.x, uLeftCheek.y), cheekRadius, cheekStrength, asp);
                        uv = liquifyPush(uv, uRightCheek, vec2(uNoseTip.x, uRightCheek.y), cheekRadius, cheekStrength, asp);

                        vec2 chinTarget = vec2(uChin.x, uChin.y + uFaceSize.y * 0.05);
                        uv = liquifyPush(uv, uChin, chinTarget, fw * 0.35, uFaceSlim * 0.12, asp);
                    }

                    if (uEyeEnlarge > 0.01) {
                        float eyeRadius = fw * 0.20;
                        float eyeStrength = uEyeEnlarge * 0.28;
                        uv = enlargeCircle(uv, uLeftEye, eyeRadius, eyeStrength, asp);
                        uv = enlargeCircle(uv, uRightEye, eyeRadius, eyeStrength, asp);
                    }

                    if (uNoseSlim > 0.01) {
                        float noseRadius = fw * 0.19;
                        float noseStrength = uNoseSlim * 0.18;
                        vec2 leftWing = uNoseTip + vec2(-uFaceSize.x * 0.105, 0.0);
                        vec2 rightWing = uNoseTip + vec2(uFaceSize.x * 0.105, 0.0);
                        uv = liquifyPush(uv, leftWing, uNoseTip, noseRadius, noseStrength, asp);
                        uv = liquifyPush(uv, rightWing, uNoseTip, noseRadius, noseStrength, asp);
                    }
                }

                vec2 texCoord = (uTexMatrix * vec4(clamp(uv, 0.0, 1.0), 0.0, 1.0)).xy;
                vec3 center = texture2D(uTexture, texCoord).rgb;

                float faceMask = 0.0;
                if (uHasFace > 0.5) {
                    vec2 fd = (vScreenUv - uFaceCenter) / max(uFaceSize * vec2(0.66, 0.74), vec2(0.04));
                    faceMask = 1.0 - smoothstep(0.60, 1.18, length(fd));
                }

                float skin = skinProbability(center);
                float effectiveSkin = clamp(max(skin, skin * 0.58 + faceMask * 0.50), 0.0, 1.0);

                vec3 col = center;
                vec3 softBlur = center;

                // 2. FREQUENCY-SEPARATED EDGE-PRESERVING SKIN SMOOTHING (PRESERVES NATURAL TEXTURE!)
                if (uSmooth > 0.01 || uGlow > 0.01 || uClarity > 0.01) {
                    vec2 step1 = uTexelSize * 2.2;
                    vec2 step2 = uTexelSize * 4.8;

                    vec3 s0  = texture2D(uTexture, texCoord + vec2( step1.x,  step1.y)).rgb;
                    vec3 s1  = texture2D(uTexture, texCoord + vec2(-step1.x,  step1.y)).rgb;
                    vec3 s2  = texture2D(uTexture, texCoord + vec2( step1.x, -step1.y)).rgb;
                    vec3 s3  = texture2D(uTexture, texCoord + vec2(-step1.x, -step1.y)).rgb;

                    vec3 s4  = texture2D(uTexture, texCoord + vec2( step2.x,  0.0)).rgb;
                    vec3 s5  = texture2D(uTexture, texCoord + vec2(-step2.x,  0.0)).rgb;
                    vec3 s6  = texture2D(uTexture, texCoord + vec2( 0.0,  step2.y)).rgb;
                    vec3 s7  = texture2D(uTexture, texCoord + vec2( 0.0, -step2.y)).rgb;

                    vec3 s8  = texture2D(uTexture, texCoord + vec2( step2.x * 0.72,  step2.y * 0.72)).rgb;
                    vec3 s9  = texture2D(uTexture, texCoord + vec2(-step2.x * 0.72,  step2.y * 0.72)).rgb;
                    vec3 s10 = texture2D(uTexture, texCoord + vec2( step2.x * 0.72, -step2.y * 0.72)).rgb;
                    vec3 s11 = texture2D(uTexture, texCoord + vec2(-step2.x * 0.72, -step2.y * 0.72)).rgb;

                    // Stricter edge-preserving sigma keeps eyebrows, lashes, nostrils & hair razor crisp
                    float invSigma = 28.0;
                    vec3 bSum = center * 1.20;
                    float wSum = 1.20;

                    vec3 d; float w;
                    d = s0 - center;  w = exp(-dot(d, d) * invSigma); bSum += s0 * w;  wSum += w;
                    d = s1 - center;  w = exp(-dot(d, d) * invSigma); bSum += s1 * w;  wSum += w;
                    d = s2 - center;  w = exp(-dot(d, d) * invSigma); bSum += s2 * w;  wSum += w;
                    d = s3 - center;  w = exp(-dot(d, d) * invSigma); bSum += s3 * w;  wSum += w;

                    d = s4 - center;  w = exp(-dot(d, d) * invSigma) * 0.88; bSum += s4 * w;  wSum += w;
                    d = s5 - center;  w = exp(-dot(d, d) * invSigma) * 0.88; bSum += s5 * w;  wSum += w;
                    d = s6 - center;  w = exp(-dot(d, d) * invSigma) * 0.88; bSum += s6 * w;  wSum += w;
                    d = s7 - center;  w = exp(-dot(d, d) * invSigma) * 0.88; bSum += s7 * w;  wSum += w;

                    d = s8 - center;  w = exp(-dot(d, d) * invSigma) * 0.75; bSum += s8 * w;  wSum += w;
                    d = s9 - center;  w = exp(-dot(d, d) * invSigma) * 0.75; bSum += s9 * w;  wSum += w;
                    d = s10 - center; w = exp(-dot(d, d) * invSigma) * 0.75; bSum += s10 * w; wSum += w;
                    d = s11 - center; w = exp(-dot(d, d) * invSigma) * 0.75; bSum += s11 * w; wSum += w;

                    vec3 bilateral = bSum / wSum;
                    softBlur = (center + s0 + s1 + s2 + s3 + s4 + s5 + s6 + s7 + s8 + s9 + s10 + s11) / 13.0;

                    if (uSmooth > 0.01) {
                        float smoothMix = clamp(uSmooth * (0.20 + 0.72 * effectiveSkin), 0.0, 0.86);
                        col = mix(center, bilateral, smoothMix);

                        // Re-inject subtle micro-texture high-pass so skin stays natural, never waxy/plastic
                        vec3 microTexture = clamp(center - bilateral, vec3(-0.028), vec3(0.028));
                        col = clamp(col + microTexture * (0.26 * effectiveSkin * smoothMix), 0.0, 1.0);

                        // Preserve & crispen non-skin details (eyes, eyelashes, hair, jewelry)
                        vec3 detail = center - softBlur;
                        float crispAmt = (1.0 - effectiveSkin) * uSmooth * 0.24;
                        col = clamp(col + detail * crispAmt, 0.0, 1.0);
                    }

                    // HD Portrait & Natural HDR clarity micro-contrast
                    if (uClarity > 0.01) {
                        vec3 highFreq = center - softBlur;
                        float clarityGuard = 0.28 + 0.72 * (1.0 - effectiveSkin);
                        col = clamp(col + highFreq * uClarity * clarityGuard * 0.85, 0.0, 1.0);
                    }
                }

                // 2B. PAINTERLY KUWAHARA OIL PAINT CANVAS FILTER (when Oil Paint lens is active)
                if (uOilPaint > 0.01) {
                    vec2 oStep = uTexelSize * 3.8;
                    vec3 m0 = vec3(0.0); vec3 sq0 = vec3(0.0);
                    vec3 m1 = vec3(0.0); vec3 sq1 = vec3(0.0);
                    vec3 m2 = vec3(0.0); vec3 sq2 = vec3(0.0);
                    vec3 m3 = vec3(0.0); vec3 sq3 = vec3(0.0);

                    for (int j = -2; j <= 0; j++) {
                        for (int i = -2; i <= 0; i++) {
                            vec3 c0 = texture2D(uTexture, texCoord + vec2(float(i), float(j)) * oStep).rgb;
                            m0 += c0; sq0 += c0 * c0;
                            vec3 c1 = texture2D(uTexture, texCoord + vec2(float(-i), float(j)) * oStep).rgb;
                            m1 += c1; sq1 += c1 * c1;
                            vec3 c2 = texture2D(uTexture, texCoord + vec2(float(i), float(-j)) * oStep).rgb;
                            m2 += c2; sq2 += c2 * c2;
                            vec3 c3 = texture2D(uTexture, texCoord + vec2(float(-i), float(-j)) * oStep).rgb;
                            m3 += c3; sq3 += c3 * c3;
                        }
                    }
                    m0 /= 9.0; m1 /= 9.0; m2 /= 9.0; m3 /= 9.0;
                    vec3 v0v = abs(sq0 / 9.0 - m0 * m0);
                    vec3 v1v = abs(sq1 / 9.0 - m1 * m1);
                    vec3 v2v = abs(sq2 / 9.0 - m2 * m2);
                    vec3 v3v = abs(sq3 / 9.0 - m3 * m3);
                    float v0 = v0v.r + v0v.g + v0v.b;
                    float v1 = v1v.r + v1v.g + v1v.b;
                    float v2 = v2v.r + v2v.g + v2v.b;
                    float v3 = v3v.r + v3v.g + v3v.b;

                    vec3 oilCol = m0;
                    float minV = v0;
                    if (v1 < minV) { minV = v1; oilCol = m1; }
                    if (v2 < minV) { minV = v2; oilCol = m2; }
                    if (v3 < minV) { oilCol = m3; }

                    vec3 poster = floor(oilCol * 11.0 + 0.5) / 11.0;
                    oilCol = mix(oilCol, poster, 0.34);
                    float weave = (sin(vScreenUv.x * 460.0) * sin(vScreenUv.y * 460.0)) * 0.018;
                    oilCol = clamp(oilCol + vec3(weave), 0.0, 1.0);
                    col = mix(col, oilCol, uOilPaint);
                }

                // 3. FACE-AWARE ADAPTIVE EXPOSURE & LUMINOUS SKIN CLARITY (KEEPS LASHES/HAIR DARK)
                float lum0 = dot(col, vec3(0.299, 0.587, 0.114));
                if (uWhiten > 0.01) {
                    float nonHairMask = smoothstep(0.11, 0.28, lum0);
                    float whitenMask = clamp(effectiveSkin * 0.84 + faceMask * 0.42, 0.0, 1.0) * nonHairMask;
                    float wPower = 1.0 - uWhiten * 0.36 * whitenMask;
                    vec3 fairCol = pow(max(col, vec3(0.0001)), vec3(wPower));
                    // Neutralize greenish/muddy indoor shadows gently without chalkiness
                    fairCol = clamp(fairCol + vec3(0.036, 0.028, 0.040) * uWhiten * whitenMask, 0.0, 1.0);
                    float fairLum = dot(fairCol, vec3(0.299, 0.587, 0.114));
                    fairCol = mix(fairCol, vec3(fairLum), uWhiten * 0.09 * whitenMask);
                    col = mix(col, fairCol, clamp(whitenMask * 0.92, 0.0, 1.0));
                }

                // Adaptive face-aware lighting correction (rescues backlit/dark faces, protects highlights)
                if (uHasFace > 0.5 && (uBrightness > 0.005 || uShadowLift > 0.005)) {
                    float curLum = dot(col, vec3(0.299, 0.587, 0.114));
                    float adaptiveFill = (1.0 - curLum) * (1.0 - curLum) * faceMask;
                    float fillAmt = clamp(uBrightness * 0.70 + uShadowLift * 0.35, 0.0, 0.32);
                    col = clamp(col + vec3(1.02, 1.00, 0.98) * adaptiveFill * fillAmt, 0.0, 1.0);
                }

                // 4. TARGETED UNDER-EYE DARK CIRCLE & SHADOW REDUCTION
                if (uShadowLift > 0.005) {
                    // Global gentle shadow lift
                    vec3 liftCurve = col * (1.0 - col) * (1.0 - col) * 1.65;
                    col = clamp(col + liftCurve * uShadowLift * (0.55 + 0.45 * effectiveSkin), 0.0, 1.0);

                    // Dedicated crescent mask directly beneath left & right eyes (GL bottom-left UV!)
                    if (uHasFace > 0.5) {
                        float fw = uFaceSize.x * uAspect;
                        vec2 underL = uLeftEye + vec2(0.0, -uFaceSize.y * 0.095);
                        vec2 underR = uRightEye + vec2(0.0, -uFaceSize.y * 0.095);
                        vec2 uScale = vec2(uAspect / max(fw * 0.22, 0.02), 1.0 / max(uFaceSize.y * 0.085, 0.015));
                        float mL = 1.0 - smoothstep(0.0, 1.0, length((vScreenUv - underL) * uScale));
                        float mR = 1.0 - smoothstep(0.0, 1.0, length((vScreenUv - underR) * uScale));
                        float underEyeMask = clamp((mL * mL + mR * mR) * effectiveSkin, 0.0, 1.0);
                        float darkWeight = 1.0 - smoothstep(0.35, 0.78, dot(col, vec3(0.299, 0.587, 0.114)));
                        // Warm-peach concealer lift cancels cool bluish/purple dark circles naturally
                        vec3 concealerLift = vec3(0.16, 0.135, 0.115) * uShadowLift * underEyeMask * (0.45 + 0.55 * darkWeight);
                        col = clamp(col + concealerLift, 0.0, 1.0);
                    }
                }

                // 5. SOFT EXPOSURE BRIGHTNESS + ROSY RADIANCE
                if (abs(uBrightness) > 0.001) {
                    float bf = uBrightness * (0.68 + 0.42 * effectiveSkin);
                    col = clamp(col + bf * (1.0 - col * 0.42), 0.0, 1.0);
                }
                if (uSkinRosy > 0.001) {
                    vec3 rosyLift = vec3(0.075, 0.020, 0.028) * uSkinRosy * effectiveSkin;
                    col = clamp(col + rosyLift, 0.0, 1.0);
                }

                // 6. KOREAN GLASS SKIN DEWY SHEEN + REAL-TIME MAKEUP (LIPS, BLUSH, EYE ENHANCE)
                if (uHasFace > 0.5) {
                    float fw = uFaceSize.x * uAspect;

                    // 6A. Korean Glass Skin Dewy Specular Hydration Glow (upper cheekbones, nose bridge, forehead)
                    if (uDewySheen > 0.01) {
                        vec2 highL = mix(uLeftCheek, uLeftEye, 0.34);
                        vec2 highR = mix(uRightCheek, uRightEye, 0.34);
                        vec2 noseBridge = mix(uNoseTip, (uLeftEye + uRightEye) * 0.5, 0.40);
                        vec2 foreGlow = mix(uForehead, uFaceCenter, 0.32);

                        float sheenR = fw * 0.22;
                        float gL = 1.0 - smoothstep(0.0, sheenR, length((vScreenUv - highL) * asp));
                        float gR = 1.0 - smoothstep(0.0, sheenR, length((vScreenUv - highR) * asp));
                        float gN = 1.0 - smoothstep(0.0, fw * 0.11, length((vScreenUv - noseBridge) * asp));
                        float gF = 1.0 - smoothstep(0.0, fw * 0.24, length((vScreenUv - foreGlow) * asp));

                        float dewyMask = clamp((gL * gL + gR * gR) * 0.85 + gN * gN * 0.55 + gF * gF * 0.45, 0.0, 1.0);
                        float specTone = smoothstep(0.28, 0.78, dot(col, vec3(0.299, 0.587, 0.114)));
                        vec3 pearlHighlight = vec3(1.00, 0.96, 0.95) * (0.14 * uDewySheen * dewyMask * effectiveSkin * (0.45 + 0.55 * specTone));
                        // Screen blend creates soft luminous glass-skin bounce without clipping
                        col = 1.0 - (1.0 - col) * (1.0 - clamp(pearlHighlight, 0.0, 0.24));
                    }

                    // 6B. Natural Lip Tint (protects bright white teeth when smiling)
                    if (uLipTint > 0.01) {
                        vec2 lipDelta = (vScreenUv - uMouthCenter) / max(uMouthSize * vec2(0.54, 0.62), vec2(0.012));
                        float lipDist = length(lipDelta);
                        float lipEllipse = 1.0 - smoothstep(0.50, 1.04, lipDist);
                        float lipLum = dot(col, vec3(0.299, 0.587, 0.114));
                        float lipSat = max(col.r, max(col.g, col.b)) - min(col.r, min(col.g, col.b));
                        float notTeeth = 1.0 - smoothstep(0.68, 0.85, lipLum) * (1.0 - smoothstep(0.06, 0.18, lipSat));
                        float lipMask = lipEllipse * notTeeth * uLipTint * 0.68;
                        vec3 tintedLip = mix(col * uLipColor * 1.42, uLipColor, 0.34);
                        float gloss = smoothstep(0.62, 0.15, lipDist) * (0.07 + 0.05 * uDewySheen) * uLipTint;
                        col = clamp(mix(col, tintedLip + vec3(gloss), clamp(lipMask, 0.0, 0.75)), 0.0, 1.0);
                    }

                    // 6C. Gentle Custom-Tinted Cheek Blush
                    if (uBlush > 0.01) {
                        float blushR = fw * 0.25;
                        float dL = length((vScreenUv - uLeftCheek) * asp);
                        float dR = length((vScreenUv - uRightCheek) * asp);
                        float bL = 1.0 - smoothstep(0.0, blushR, dL);
                        float bR = 1.0 - smoothstep(0.0, blushR, dR);
                        float blushMask = clamp((bL * bL + bR * bR) * uBlush * 0.36 * effectiveSkin, 0.0, 0.40);
                        col = mix(col, mix(col, uBlushColor, 0.44), blushMask);
                    }

                    // 6D. Subtle Eye Enhancement (iris clarity, sclera brightening & catchlight)
                    if (uEyeEnlarge > 0.01 || uDewySheen > 0.10) {
                        float eyeSparkR = fw * 0.115;
                        float eL = 1.0 - smoothstep(0.0, eyeSparkR, length((vScreenUv - uLeftEye) * asp));
                        float eR = 1.0 - smoothstep(0.0, eyeSparkR, length((vScreenUv - uRightEye) * asp));
                        float eyeMask = clamp(eL + eR, 0.0, 1.0) * (0.25 + 0.45 * uEyeEnlarge);
                        vec3 crispEye = clamp((col - 0.44) * 1.22 + 0.47, 0.0, 1.0);
                        col = mix(col, crispEye, clamp(eyeMask, 0.0, 0.55));
                    }
                }

                // 7. SOFT PORTRAIT LIGHT / ORTON HIGHLIGHT GLOW
                if (uGlow > 0.01) {
                    vec3 bloom = max(softBlur - vec3(0.32), vec3(0.0)) * 1.35;
                    col = 1.0 - (1.0 - col) * (1.0 - clamp(bloom * uGlow * 0.55, 0.0, 0.48));
                }

                // 8. TEMPERATURE, ROSY TINT & SKIN-PROTECTING VIBRANCE
                if (abs(uWarmth) > 0.001 || abs(uTint) > 0.001) {
                    col.r += uWarmth * 0.12 + uTint * 0.07;
                    col.g += uWarmth * 0.022 - uTint * 0.042;
                    col.b -= uWarmth * 0.11 - uTint * 0.052;
                    col = clamp(col, 0.0, 1.0);
                }
                if (abs(uVibrance) > 0.001) {
                    float lum = dot(col, vec3(0.299, 0.587, 0.114));
                    float maxC = max(col.r, max(col.g, col.b));
                    float minC = min(col.r, min(col.g, col.b));
                    float curSat = maxC - minC;
                    float skinGuard = 1.0 - effectiveSkin * 0.58;
                    float vibBoost = uVibrance * (1.0 - curSat * 0.72) * skinGuard;
                    col = clamp(mix(vec3(lum), col, 1.0 + vibBoost), 0.0, 1.0);
                }

                // 9. PORTRAIT CONTRAST, CREAMY FADE, VINTAGE SEPIA & STUDIO B&W
                if (abs(uContrast - 1.0) > 0.001) {
                    col = clamp((col - 0.5) * uContrast + 0.5, 0.0, 1.0);
                }
                if (uFade > 0.001) {
                    col = col * (1.0 - uFade) + vec3(uFade * 0.96, uFade * 0.94, uFade * 0.98);
                }
                if (uSepia > 0.01) {
                    vec3 sep = vec3(
                        dot(col, vec3(0.393, 0.769, 0.189)),
                        dot(col, vec3(0.349, 0.686, 0.168)),
                        dot(col, vec3(0.272, 0.534, 0.131))
                    );
                    col = mix(col, clamp(sep, 0.0, 1.0), uSepia);
                }
                if (uGrayscale > 0.01) {
                    float mono = dot(col, vec3(0.36, 0.52, 0.12));
                    col = mix(col, vec3(mono), uGrayscale);
                }

                // 10. GOLDEN SUNLIGHT FLARE & PORTRAIT VIGNETTE
                if (uSunFlare > 0.01) {
                    float dSun = distance(vScreenUv, vec2(0.16, 0.86));
                    float flare = smoothstep(0.88, 0.0, dSun) * uSunFlare;
                    vec3 sunColor = vec3(1.0, 0.84, 0.60) * flare * 0.62;
                    col = 1.0 - (1.0 - col) * (1.0 - clamp(sunColor, 0.0, 0.42));
                }
                if (uVignette > 0.01) {
                    float dist = distance(vScreenUv, vec2(0.5, 0.5));
                    float vig = smoothstep(0.44, 0.96, dist) * uVignette;
                    col *= (1.0 - vig);
                }

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """
    }
}
