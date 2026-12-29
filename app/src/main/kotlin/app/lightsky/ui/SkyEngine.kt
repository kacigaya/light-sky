package app.lightsky.ui

import java.util.concurrent.atomic.AtomicInteger
import app.lightsky.BuildConfig
import androidx.core.content.edit
import android.content.Context
import app.lightsky.domain.SunBesideText
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import android.content.res.Resources
import android.graphics.Bitmap
import android.util.SizeF
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import androidx.annotation.RawRes
import app.lightsky.R
import app.lightsky.domain.Mix
import app.lightsky.domain.SkyLook
import app.lightsky.domain.skyScene
import java.io.Closeable
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.suspendCancellableCoroutine

data class skyBand(val textBottom: Float, val hoursTop: Float, val horizon: Float, val textEnd: Float = 1f)

data class skyInput(
    val scene: skyScene,
    val band: skyBand,
    val paused: Boolean,
    val scrubbing: Boolean,
    val leanX: Float,
    val leanY: Float,
)

data class skyShot(
    val scene: skyScene,
    val horizon: Float,
    val sunX: Float? = null,
    val sunY: Float? = null,
    val glass: Float? = null,
    val fog: Float? = null,
    val trees: Boolean = false,
    val textBottom: Float? = null,
    val hoursTop: Float? = null,
    val textEnd: Float = 1f,
    val flash: Float = 0f,
    val moonRadius: Float = 0f,
    val drift: Float = 0f,
)

private class skyQuality(val scale: Float, val clouds: Float, val intervalMillis: Long)

private val Qualities = listOf(
    skyQuality(1.3f, 0.5f, 50),
    skyQuality(1f, 0.42f, 50),
    skyQuality(0.75f, 0.34f, 80),
)
private const val WetIntervalMillis = 33L
private const val SlowFrameMillis = 11f
private const val FirstFrameLimitMillis = 260f
private const val CloudSeconds = 0.7f
private const val FenceStepMillis = 2L
private const val Slices = 16
private const val HoldStepMillis = 16L
private const val LongestHoldMillis = 4_000
const val MoonFromEnd = 62f
const val MoonFromBottom = 44f
const val MoonSize = 46f
private const val EglOpenGlEs3Bit = 0x40
private const val EglContextPriorityLevel = 0x3100
private const val EglContextPriorityLow = 0x3103

private class skyProgram(val id: Int) {
    private val places = HashMap<String, Int>()
    fun Place(name: String) = places.getOrPut(name) { GLES30.glGetUniformLocation(id, name) }
}

private class skyTarget(size: SizeF, scale: Float, mips: Boolean = false, max: Int = Int.MAX_VALUE) : Closeable {
    val width = (size.width * scale).roundToInt().coerceIn(1, max)
    val height = (size.height * scale).roundToInt().coerceIn(1, max)
    val texture = Texture(width, height, mips = mips)
    val frame = IntArray(1).also { GLES30.glGenFramebuffers(1, it, 0) }[0]

    init {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, frame)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, texture, 0)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        if (mips) GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
    }

    override fun close() {
        GLES30.glDeleteTextures(1, intArrayOf(texture), 0)
        GLES30.glDeleteFramebuffers(1, intArrayOf(frame), 0)
    }
}

private fun Texture(width: Int, height: Int, pixels: ByteBuffer? = null, mips: Boolean = false): Int {
    val texture = IntArray(1).also { GLES30.glGenTextures(1, it, 0) }[0]
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
    GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, width, height, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pixels)
    val smaller = if (mips) GLES30.GL_LINEAR_MIPMAP_LINEAR else GLES30.GL_LINEAR
    val edge = if (pixels == null) GLES30.GL_CLAMP_TO_EDGE else GLES30.GL_REPEAT
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, smaller)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, edge)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, edge)
    return texture
}

private class skyFrame(
    val shot: skyShot, size: SizeF, val input: skyInput? = null,
    val time: Float = 20f + shot.drift,
    val windX: Float = shot.drift * 0.31f,
    val windY: Float = shot.drift * 0.17f,
    val flashAt: Float = 0.42f,
) {
    val look = SkyLook(shot.scene)
    val glass = shot.glass ?: look.air.wet
    val moonRadius = shot.moonRadius / size.width
    val sunX = when {
        moonRadius > 0f -> 0.5f - MoonFromEnd / size.width
        shot.sunX != null -> shot.sunX
        shot.hoursTop == null || shot.textBottom == null -> look.sunX
        else -> SunBesideText(look, (1f - shot.horizon) * size.height / size.width, shot.textBottom)
    }
    val sunY = if (moonRadius > 0f) (MoonFromBottom - size.height / 2) / size.width else shot.sunY ?: look.sunY
}

object skyPace {
    var weak by mutableStateOf(false)
        internal set

    @Volatile var scrolling = false
    val pagesMoving = AtomicInteger()
    val hold get() = scrolling || pagesMoving.get() > 0

    private var loaded = false

    fun Load(context: Context): Boolean {
        if (!loaded) weak = Store(context).getInt(WeakSince, 0) == BuildConfig.VERSION_CODE
        loaded = true
        return weak
    }

    fun Save(context: Context) = Store(context).edit { putInt(WeakSince, BuildConfig.VERSION_CODE) }

    private fun Store(context: Context) = context.getSharedPreferences("sky", Context.MODE_PRIVATE)

    private const val WeakSince = "weak_since_version"
}

object skyEngine {
    private val handler by lazy {
        val priority = Process.THREAD_PRIORITY_DEFAULT + 4 * Process.THREAD_PRIORITY_LESS_FAVORABLE
        Handler(HandlerThread("sky", priority).apply { start() }.looper)
    }
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var config: EGLConfig? = null
    private var bench: EGLSurface = EGL14.EGL_NO_SURFACE
    private lateinit var clouds: skyProgram
    private lateinit var scene: skyProgram
    private lateinit var final: skyProgram
    private var noise = 0
    private var empty = 0
    private var ready: Boolean? = null
    private var quality = 0

    private fun Start(resources: Resources): Boolean = ready ?: runCatching { Open(resources) }.getOrDefault(false).also { ready = it }

    private fun Open(resources: Resources): Boolean {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (!EGL14.eglInitialize(display, IntArray(1), 0, IntArray(1), 0)) return false
        val configs = arrayOfNulls<EGLConfig>(1)
        val found = IntArray(1)
        val wanted = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EglOpenGlEs3Bit,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_NONE,
        )
        if (!EGL14.eglChooseConfig(display, wanted, 0, configs, 0, 1, found, 0) || found[0] == 0) return false
        config = configs[0]
        val low = EGL14.eglQueryString(display, EGL14.EGL_EXTENSIONS).orEmpty().contains("EGL_IMG_context_priority")
        val version = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3)
        val priority = if (low) intArrayOf(EglContextPriorityLevel, EglContextPriorityLow) else intArrayOf()
        val asked = version + priority + EGL14.EGL_NONE
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, asked, 0)
        if (context == EGL14.EGL_NO_CONTEXT) return false
        bench = EGL14.eglCreatePbufferSurface(display, config, intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
        if (!Use(bench)) return false
        fun Source(@RawRes id: Int) = resources.openRawResource(id).bufferedReader().use { it.readText() }
        val head = Source(R.raw.sky_head)
        val corner = Compile(GLES30.GL_VERTEX_SHADER, """#version 300 es
            void main() {
                gl_Position=vec4(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.,0.,1.);
            }
        """)
        clouds = Link(corner, head + Source(R.raw.sky_clouds))
        scene = Link(corner, head + Source(R.raw.sky_scene))
        final = Link(corner, head + Source(R.raw.sky_final))
        GLES30.glUseProgram(scene.id)
        GLES30.glUniform1i(scene.Place("uCloud"), 1)
        GLES30.glUniform1i(scene.Place("uCloudNext"), 2)
        noise = NoiseTexture()
        empty = Texture(1, 1, ByteBuffer.allocateDirect(4))
        return GLES30.glGetError() == GLES30.GL_NO_ERROR
    }

    private fun Use(surface: EGLSurface) = surface != EGL14.EGL_NO_SURFACE &&
        (EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW) == surface || EGL14.eglMakeCurrent(display, surface, surface, context))

    private fun Compile(kind: Int, source: String): Int {
        val shader = GLES30.glCreateShader(kind)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        val done = IntArray(1).also { GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, it, 0) }
        check(done[0] != 0) { GLES30.glGetShaderInfoLog(shader) }
        return shader
    }

    private fun Link(corner: Int, source: String): skyProgram {
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, corner)
        GLES30.glAttachShader(program, Compile(GLES30.GL_FRAGMENT_SHADER, source))
        GLES30.glLinkProgram(program)
        val done = IntArray(1).also { GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, it, 0) }
        check(done[0] != 0) { GLES30.glGetProgramInfoLog(program) }
        return skyProgram(program)
    }

    private fun NoiseTexture(): Int {
        val values = Random(7).nextBytes(NoiseSize * NoiseSize)
        val pixels = ByteBuffer.allocateDirect(values.size * 4)
        for (y in 0 until NoiseSize) for (x in 0 until NoiseSize) {
            pixels.put(values[(y + 239) % NoiseSize * NoiseSize + (x + 37) % NoiseSize]).put(values[y * NoiseSize + x]).put(0).put(-1)
        }
        pixels.rewind()
        return Texture(NoiseSize, NoiseSize, pixels)
    }

    private fun skyProgram.Draw(
        values: skyFrame, target: skyTarget, source: Int = noise, blend: ArrayDeque<skyTarget>? = null,
        mix: Float = 0f, rows: IntRange? = null, screen: IntArray? = null,
    ) {
        val width = screen?.get(0) ?: target.width
        val height = screen?.get(1) ?: target.height
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, if (screen == null) target.frame else 0)
        GLES30.glViewport(0, 0, width, height)
        val shot = values.shot
        val look = values.look
        val air = look.air
        GLES30.glUseProgram(id)
        fun One(name: String, x: Float) = GLES30.glUniform1f(Place(name), x)
        fun Two(name: String, x: Float, y: Float) = GLES30.glUniform2f(Place(name), x, y)
        fun Three(name: String, color: FloatArray) = GLES30.glUniform3f(Place(name), color[0], color[1], color[2])
        Two("uRes", width.toFloat(), height.toFloat())
        Two("uCam", values.input?.leanX ?: 0f, (values.input?.leanY ?: 0f) * -0.5f)
        Two("uSun", values.sunX, values.sunY)
        Two("uW", values.windX, values.windY)
        GLES30.glUniform3f(Place("uBand"), shot.textBottom ?: 3f, shot.hoursTop ?: 4f, shot.textEnd)
        One("uHz", shot.horizon)
        One("uT", values.time)
        One("uCover", air.cover)
        One("uDens", air.density)
        One("uDark", air.dark)
        One("uWet", air.wet)
        One("uSnow", air.snow)
        One("uFog", shot.fog ?: air.fog)
        Two("uFlash", shot.flash, values.flashAt)
        One("uNight", look.night)
        One("uLim", if (shot.textBottom != null) 1f else 0f)
        One("uStars", look.stars)
        One("uGlass", values.glass)
        One("uSide", if (shot.hoursTop != null) 1f else 0f)
        One("uTrees", if (shot.trees) 1f else 0f)
        One("uSeed", look.seed)
        One("uRel", look.relief)
        Three("uZen", look.zenith)
        Three("uHor", look.horizon)
        Three("uSunC", look.sunlight)
        Three("uAmb", look.ambient)
        if (values.moonRadius > 0f) GLES30.glUniform4f(Place("uMoon"), 1f, values.moonRadius, look.moonAge, 1f)
        else GLES30.glUniform4f(Place("uMoon"), look.moon, 0.062f, look.moonAge, 0f)
        fun Bind(unit: Int, texture: Int) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
        }
        Bind(0, if (this == scene) noise else source)
        if (this == scene) {
            Bind(1, blend?.first()?.texture ?: source)
            Bind(2, blend?.get(1)?.texture ?: source)
            One("uMix", mix)
        }
        val sliced = (this == clouds && rows == null) || (this == scene && values.input == null)
        val count = if (sliced) Slices else 1
        val rounding = if (this == clouds) count / 2 else 0
        if (sliced || rows != null) GLES30.glEnable(GLES30.GL_SCISSOR_TEST)
        repeat(count) { index ->
            if (sliced || rows != null) {
                val first = rows?.first ?: (height * index + rounding) / count
                val end = rows?.let { it.last + 1 } ?: (height * (index + 1) + rounding) / count
                GLES30.glScissor(0, first, width, end - first)
            }
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
            if (this == scene && index == count - 1 && values.glass > 0.01f) {
                Bind(0, target.texture)
                GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
            }
            if (sliced) WaitUntilDrawn(yieldToUi = true)
        }
        if (sliced || rows != null) GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
    }

    private var waitedMillis = 0

    private fun WaitUntilDrawn(yieldToUi: Boolean = false) {
        val fence = GLES30.glFenceSync(GLES30.GL_SYNC_GPU_COMMANDS_COMPLETE, 0)
        GLES30.glFlush()
        while (GLES30.glClientWaitSync(fence, 0, 0) == GLES30.GL_TIMEOUT_EXPIRED) Thread.sleep(FenceStepMillis)
        GLES30.glDeleteSync(fence)
        if (!yieldToUi) return
        var waited = 0
        while (skyPace.hold && waited < LongestHoldMillis) {
            Thread.sleep(HoldStepMillis)
            waited += HoldStepMillis.toInt()
        }
        waitedMillis += waited
    }

    suspend fun Picture(
        resources: Resources, shot: skyShot, widthDp: Float, heightDp: Float, scale: Float = 1.5f,
    ): Bitmap? = suspendCancellableCoroutine { waiting ->
        val work = Runnable {
            waiting.resume(runCatching { if (Start(resources)) Paint(shot, SizeF(widthDp, heightDp), scale) else null }.getOrNull())
        }
        waiting.invokeOnCancellation { handler.removeCallbacks(work) }
        handler.post(work)
    }

    private fun Paint(shot: skyShot, size: SizeF, scale: Float): Bitmap? {
        if (!Use(bench)) {
            ready = false
            return null
        }
        while (GLES30.glGetError() != GLES30.GL_NO_ERROR) Unit
        val values = skyFrame(shot, size)
        val cloudy = shot.moonRadius == 0f && shot.scene.air.cover > ClearCover
        val cloud = if (cloudy) skyTarget(size, 0.6f) else null
        return cloud.use {
            skyTarget(size, scale, mips = true, max = 1600).use { drawn ->
                if (cloud != null) clouds.Draw(values, cloud)
                scene.Draw(values, drawn, cloud?.texture ?: empty)
                drawn.ReadImage(values).takeIf { GLES30.glGetError() == GLES30.GL_NO_ERROR }
            }
        }
    }

    private fun skyTarget.ReadImage(values: skyFrame, divisor: Int = 1): Bitmap {
        val size = SizeF((width / divisor).toFloat(), (height / divisor).toFloat())
        return skyTarget(size, 1f).use { output ->
            final.Draw(values, output, texture)
            val width = output.width
            val height = output.height
            val pixels = ByteBuffer.allocateDirect(width * height * 4)
            GLES30.glReadPixels(0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pixels)
            val upright = ByteBuffer.allocateDirect(pixels.capacity())
            for (row in height - 1 downTo 0) {
                pixels.position(row * width * 4)
                pixels.limit((row + 1) * width * 4)
                upright.put(pixels)
            }
            upright.rewind()
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(upright) }
        }
    }

    class skyPainter(private val resources: Resources, private val onKeep: (Bitmap) -> Unit, private val onFailed: () -> Unit) {
        @Volatile private var input: skyInput? = null
        private val step = Runnable {
            scheduled = false
            Step()
        }
        private val wake = Runnable {
            if (!scheduled) Schedule(WetIntervalMillis - (SystemClock.elapsedRealtimeNanos() - last) / 1_000_000)
        }
        private var scheduled = false
        private var texture: SurfaceTexture? = null
        private lateinit var size: SizeF
        private var window: skyWindow? = null
        private val viewport = IntArray(2)
        private var previous: skyFrame? = null
        private var time = 20f
        private var last = 0L
        private var average = 0f
        private var flashFrom = -10f
        private var flashAt = 0f
        private var nextFlash = 25f

        fun Set(next: skyInput) {
            if (next == input) return
            input = next
            handler.post(wake)
        }

        private fun OnThread(work: Runnable) {
            handler.post(work)
        }

        fun Attach(next: SurfaceTexture, width: Float, height: Float) = OnThread {
            if (!Start(resources)) return@OnThread onFailed()
            texture = next
            ResizeTo(width, height)
        }

        fun Resize(width: Float, height: Float) = OnThread { ResizeTo(width, height) }

        private fun ResizeTo(width: Float, height: Float) {
            CloseWindow()
            size = SizeF(width, height)
            Step()
        }

        private fun CloseWindow() {
            handler.removeCallbacks(step)
            scheduled = false
            window?.close()
            window = null
        }

        fun Detach(old: SurfaceTexture) = OnThread {
            window?.runCatching {
                val frame = previous
                if (frame != null && Use(surface)) onKeep(picture.ReadImage(frame, divisor = 2))
            }
            CloseWindow()
            texture = null
            old.release()
        }

        private fun Stop() {
            CloseWindow()
            skyEngine.ready = false
            onFailed()
        }

        private inner class skyWindow(target: SurfaceTexture, val level: Int) : Closeable {
            private val detail = Qualities[level]
            val picture = skyTarget(size, detail.scale, mips = true)
            val layers = ArrayDeque(List(3) { skyTarget(size, detail.clouds) })
            val surface: EGLSurface
            var key: skyFrame? = null
            var keyDone = 0f
            var mixFrom = 0f
            var mixSeconds = CloudSeconds

            init {
                target.setDefaultBufferSize(picture.width, picture.height)
                surface = EGL14.eglCreateWindowSurface(display, config, target, intArrayOf(EGL14.EGL_NONE), 0)
            }

            override fun close() {
                Use(bench)
                if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                picture.close()
                layers.forEach { it.close() }
            }
        }

        private fun Schedule(delayMillis: Long) {
            handler.removeCallbacks(step)
            scheduled = true
            handler.postDelayed(step, delayMillis.coerceAtLeast(0L))
        }

        private fun Step() {
            val input = input ?: return
            val target = texture ?: return
            if (size.width <= 0f || size.height <= 0f || skyPace.weak) return
            val fresh = window?.level != quality
            if (fresh) {
                window?.close()
                window = skyWindow(target, quality)
            } else if (input.paused) return
            val active = checkNotNull(window)
            if (!Use(active.surface)) return Stop()
            if (fresh) EGL14.eglSwapInterval(display, 0)
            val picture = active.picture
            waitedMillis = 0
            val started = SystemClock.elapsedRealtimeNanos()
            val seconds = if (last == 0L) 0f else ((started - last) / 1e9f).coerceIn(0f, 0.1f)
            last = started
            val wanted = input.scene
            val now = previous?.shot?.scene?.let { old ->
                val mixed = Mix(old, wanted, 1f - exp(-seconds * 5f))
                if (old.dayShare >= 0f && wanted.dayShare >= 0f) mixed
                else mixed.copy(dayShare = wanted.dayShare, evening = wanted.evening)
            } ?: wanted
            time += seconds
            val values = Values(now, input, seconds)
            previous = values
            if (now.air.cover > ClearCover || wanted.air.cover > ClearCover) {
                if (fresh) {
                    clouds.Draw(values, active.layers[1])
                    active.mixFrom = time - active.mixSeconds
                } else active.AdvanceClouds(values, input.scrubbing || Far(now, wanted), seconds)
                val mix = ((time - active.mixFrom) / active.mixSeconds).coerceIn(0f, 1f)
                scene.Draw(values, picture, blend = active.layers, mix = mix)
            } else {
                active.key = null
                scene.Draw(values, picture, empty)
            }
            EGL14.eglQuerySurface(display, active.surface, EGL14.EGL_WIDTH, viewport, 0)
            EGL14.eglQuerySurface(display, active.surface, EGL14.EGL_HEIGHT, viewport, 1)
            if (viewport[0] != picture.width || viewport[1] != picture.height) {
                target.setDefaultBufferSize(picture.width, picture.height)
            }
            final.Draw(values, picture, picture.texture, screen = viewport)
            if (!EGL14.eglSwapBuffers(display, active.surface)) return Stop()
            WaitUntilDrawn()
            val cost = (SystemClock.elapsedRealtimeNanos() - started) / 1e6f - waitedMillis
            Judge(cost, fresh)
            if (!skyPace.weak && (!input.paused || active.level != quality)) Schedule(Wait(values, input, cost))
        }

        private fun Wait(values: skyFrame, input: skyInput, cost: Float): Long {
            val busy = values.look.air.wet > 0f || values.look.air.snow > 0f || input.scrubbing || values.shot.flash > 0f
            val interval = if (busy) WetIntervalMillis else Qualities[quality].intervalMillis
            return maxOf(interval - cost.toLong(), cost.toLong(), 1L)
        }

        private fun Judge(cost: Float, fresh: Boolean) {
            if (fresh) {
                if (cost > FirstFrameLimitMillis) skyPace.weak = true
                return
            }
            average = if (average == 0f) cost else average * 0.9f + cost * 0.1f
            if (average <= SlowFrameMillis * (1 + quality)) return
            average = 0f
            if (quality < Qualities.lastIndex) quality++ else skyPace.weak = true
        }

        private fun Far(now: skyScene, wanted: skyScene) =
            abs(now.air.cover - wanted.air.cover) > 0.03f || abs(now.elevation - wanted.elevation) > 0.8f ||
                abs(now.air.dark - wanted.air.dark) > 0.05f

        private fun Values(now: skyScene, input: skyInput, seconds: Float): skyFrame {
            val storm = now.air.storm > 0.6f
            if (storm && time > nextFlash) {
                flashFrom = time
                nextFlash = time + 6f + 5f * Random.nextFloat()
                flashAt = Random.nextFloat() * 1.5f - 0.4f
            }
            val since = time - flashFrom
            val flash = if (storm && since < 0.9f) 0.8f * exp(-since * 6f) else 0f
            val shot = with(input.band) {
                skyShot(now, horizon, textBottom = textBottom, hoursTop = hoursTop, textEnd = textEnd, flash = flash)
            }
            val distance = seconds * (0.01f + now.windKmh * 0.0016f)
            val windX = (previous?.windX ?: 0f) - distance
            val windY = (previous?.windY ?: 0f) - distance * 0.35f
            return skyFrame(shot, size, input, time, windX, windY, flashAt)
        }

        private fun skyWindow.AdvanceClouds(values: skyFrame, hurry: Boolean, seconds: Float) {
            val length = if (hurry) 0.12f else CloudSeconds
            val plan = key ?: values.also {
                key = it
                keyDone = 0f
            }
            val until = (keyDone + (seconds / length).coerceIn(0.02f, 1f)).coerceAtMost(1f)
            val target = layers.last()
            val rows = (target.height * keyDone).roundToInt() until (target.height * until).roundToInt()
            clouds.Draw(plan, target, rows = rows)
            keyDone = until
            if (until < 1f) return
            layers.addLast(layers.removeFirst())
            mixSeconds = (time - plan.time).coerceIn(0.05f, CloudSeconds * 1.5f)
            mixFrom = time
            key = null
        }
    }

    private const val NoiseSize = 256
    private const val ClearCover = 0.02f
}
