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
import app.lightsky.domain.skyLook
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
private const val ScrubCloudSeconds = 0.12f
private const val EaseRate = 5f
private const val FenceStepMillis = 2L
private const val Slices = 16
private const val HoldStepMillis = 16L
private const val LongestHoldMillis = 4_000
private const val PictureScale = 1.5f
private const val PictureClouds = 0.6f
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

private class skyTarget(val width: Int, val height: Int, mips: Boolean = false) : Closeable {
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

private class skyValues(
    val look: skyLook,
    val band: skyBand,
    widthDp: Float,
    heightDp: Float,
    val shot: skyShot? = null,
    val time: Float = 20f + (shot?.drift ?: 0f),
    val windX: Float = (shot?.drift ?: 0f) * 0.31f,
    val windY: Float = (shot?.drift ?: 0f) * 0.17f,
    val leanX: Float = 0f,
    val leanY: Float = 0f,
    val flash: Float = shot?.flash ?: 0f,
    val flashAt: Float = 0.42f,
) {
    val glass = shot?.glass ?: look.air.wet
    val moonRadius = (shot?.moonRadius ?: 0f) / widthDp
    val side = shot == null || shot.hoursTop != null
    val limited = shot == null || shot.textBottom != null
    val sunX = when {
        moonRadius > 0f -> 0.5f - MoonFromEnd / widthDp
        shot?.sunX != null -> shot.sunX
        side && limited -> SunBesideText(look, (1f - band.horizon) * heightDp / widthDp, band.textBottom)
        else -> look.sunX
    }
    val sunY = if (moonRadius > 0f) (MoonFromBottom - heightDp / 2) / widthDp else shot?.sunY ?: look.sunY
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
    private var current: EGLSurface = EGL14.EGL_NO_SURFACE
    private var quality = 0

    private fun Post(work: Runnable) {
        handler.post(work)
    }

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
        noise = NoiseTexture()
        empty = Texture(1, 1, ByteBuffer.allocateDirect(4))
        return GLES30.glGetError() == GLES30.GL_NO_ERROR
    }

    private fun Fail() {
        ready = false
        current = EGL14.EGL_NO_SURFACE
    }

    private fun Use(surface: EGLSurface): Boolean {
        if (surface == EGL14.EGL_NO_SURFACE) return false
        if (current == surface) return true
        val done = EGL14.eglMakeCurrent(display, surface, surface, context)
        current = if (done) surface else EGL14.EGL_NO_SURFACE
        return done
    }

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
        values: skyValues, target: skyTarget? = null, surfaceSize: IntArray? = null,
        source: Int = noise, cloud: Int = empty, next: Int = cloud, mix: Float = 0f,
        slices: Int = 1, from: Float = 0f, to: Float = 1f,
    ) {
        val width = target?.width ?: requireNotNull(surfaceSize)[0]
        val height = target?.height ?: requireNotNull(surfaceSize)[1]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, target?.frame ?: 0)
        GLES30.glViewport(0, 0, width, height)
        val look = values.look
        val air = look.air
        GLES30.glUseProgram(id)
        fun One(name: String, x: Float) = GLES30.glUniform1f(Place(name), x)
        fun Two(name: String, x: Float, y: Float) = GLES30.glUniform2f(Place(name), x, y)
        fun Three(name: String, color: FloatArray) = GLES30.glUniform3f(Place(name), color[0], color[1], color[2])
        Two("uRes", width.toFloat(), height.toFloat())
        Two("uCam", values.leanX, values.leanY)
        Two("uSun", values.sunX, values.sunY)
        Two("uW", values.windX, values.windY)
        Two("uBand", values.band.textBottom, values.band.hoursTop)
        One("uHz", values.band.horizon)
        One("uT", values.time)
        One("uCover", air.cover)
        One("uDens", air.density)
        One("uDark", air.dark)
        One("uWet", air.wet)
        One("uSnow", air.snow)
        One("uFog", values.shot?.fog ?: air.fog)
        One("uFlash", values.flash)
        One("uFx", values.flashAt)
        One("uNight", look.night)
        One("uLim", if (values.limited) 1f else 0f)
        One("uMode", if (values.moonRadius > 0f) 1f else 0f)
        One("uStars", look.stars)
        One("uGlass", values.glass)
        One("uSide", if (values.side) 1f else 0f)
        One("uEnd", values.band.textEnd)
        One("uTrees", if (values.shot?.trees == true) 1f else 0f)
        One("uSeed", look.seed)
        One("uRel", look.relief)
        Three("uZen", look.zenith)
        Three("uHor", look.horizon)
        Three("uSunC", look.sunlight)
        Three("uAmb", look.ambient)
        if (values.moonRadius > 0f) GLES30.glUniform3f(Place("uMoon"), 1f, values.moonRadius, look.moonAge)
        else GLES30.glUniform3f(Place("uMoon"), look.moon, MoonRadius, look.moonAge)
        fun BindTexture(unit: Int, name: String, texture: Int) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
            GLES30.glUniform1i(Place(name), unit)
        }
        BindTexture(0, if (this == final) "uScene" else "uNoise", source)
        if (this == scene) {
            BindTexture(1, "uCloud", cloud)
            BindTexture(2, "uCloudNext", next)
            One("uMix", mix)
        }
        fun Row(index: Int) = when {
            slices == 1 -> (height * if (index == 0) from else to).roundToInt()
            this == clouds -> (height * (index.toFloat() / slices)).roundToInt()
            else -> height * index / slices
        }
        val clipped = slices > 1 || from != 0f || to != 1f
        if (clipped) GLES30.glEnable(GLES30.GL_SCISSOR_TEST)
        repeat(slices) { index ->
            if (clipped) {
                val first = Row(index)
                GLES30.glScissor(0, first, width, Row(index + 1) - first)
            }
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
            if (this == scene && index == slices - 1 && values.glass > GlassFloor) {
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, requireNotNull(target).texture)
                GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
            }
            if (slices > 1) WaitUntilDrawn(yieldToUi = true)
        }
        if (clipped) GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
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
        resources: Resources, shot: skyShot, widthDp: Float, heightDp: Float, scale: Float = PictureScale,
    ): Bitmap? = suspendCancellableCoroutine { waiting ->
        val work = Runnable {
            waiting.resume(runCatching { if (Start(resources)) Paint(shot, widthDp, heightDp, scale) else null }.getOrNull())
        }
        waiting.invokeOnCancellation { handler.removeCallbacks(work) }
        Post(work)
    }

    private fun CloudTarget(width: Float, height: Float, scale: Float) =
        skyTarget((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1), mips = false)

    private fun Paint(shot: skyShot, widthDp: Float, heightDp: Float, scale: Float): Bitmap? {
        if (!Use(bench)) {
            Fail()
            return null
        }
        while (GLES30.glGetError() != GLES30.GL_NO_ERROR) Unit
        val width = (widthDp * scale).roundToInt().coerceIn(1, MaxPicture)
        val height = (heightDp * scale).roundToInt().coerceIn(1, MaxPicture)
        val band = skyBand(shot.textBottom ?: 3f, shot.hoursTop ?: 4f, shot.horizon, shot.textEnd)
        val values = skyValues(SkyLook(shot.scene), band, widthDp, heightDp, shot)
        val cloudy = shot.moonRadius == 0f && values.look.air.cover > ClearCover
        val cloud = if (cloudy) CloudTarget(widthDp, heightDp, PictureClouds) else null
        return cloud.use {
            skyTarget(width, height, mips = true).use { drawn ->
                if (cloud != null) clouds.Draw(values, cloud, slices = Slices)
                scene.Draw(values, drawn, cloud = cloud?.texture ?: empty, slices = Slices)
                drawn.ReadImage(values).takeIf { GLES30.glGetError() == GLES30.GL_NO_ERROR }
            }
        }
    }

    private fun skyTarget.ReadImage(values: skyValues, divisor: Int = 1): Bitmap {
        val width = (this.width / divisor).coerceAtLeast(1)
        val height = (this.height / divisor).coerceAtLeast(1)
        return skyTarget(width, height).use { output ->
            final.Draw(values, output, source = texture)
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
        private var drawnValues: skyValues? = null
        private var texture: SurfaceTexture? = null
        private var surface: EGLSurface = EGL14.EGL_NO_SURFACE
        private val size = IntArray(2)
        private var widthDp = 0f
        private var heightDp = 0f
        private var level = -1
        private var picture: skyTarget? = null
        private val layers = ArrayDeque<skyTarget>(3)
        private var shown: skyScene? = null
        private var key: skyValues? = null
        private var keyDone = 0f
        private var mixFrom = 0f
        private var mixSeconds = CloudSeconds
        private var time = 20f
        private var windX = 0f
        private var windY = 0f
        private var last = 0L
        private var average = 0f
        private var flashFrom = -10f
        private var flashAt = 0f
        private var nextFlash = 25f

        fun Set(next: skyInput) {
            if (next == input) return
            input = next
            Post(wake)
        }

        fun Attach(next: SurfaceTexture, width: Float, height: Float) = Post {
            if (!Start(resources)) return@Post onFailed()
            Close()
            texture = next
            widthDp = width
            heightDp = height
            Step()
        }

        fun Resize(width: Float, height: Float) = Post {
            widthDp = width
            heightDp = height
            level = -1
            Step()
        }

        fun Detach(old: SurfaceTexture) = Post {
            runCatching {
                val values = drawnValues
                if (values != null && Use(surface)) onKeep(checkNotNull(picture).ReadImage(values, divisor = 2))
            }
            Close()
            texture = null
            old.release()
        }

        private fun Stop() {
            Fail()
            onFailed()
        }

        private fun Close() {
            handler.removeCallbacks(step)
            scheduled = false
            if (surface != EGL14.EGL_NO_SURFACE) {
                Use(bench)
                EGL14.eglDestroySurface(display, surface)
                surface = EGL14.EGL_NO_SURFACE
            }
            picture?.close()
            picture = null
            while (layers.isNotEmpty()) layers.removeFirst().close()
            key = null
            drawnValues = null
            level = -1
        }

        private fun Open(target: SurfaceTexture): Boolean {
            Close()
            val look = Qualities[quality]
            val width = (widthDp * look.scale).roundToInt().coerceAtLeast(1)
            val height = (heightDp * look.scale).roundToInt().coerceAtLeast(1)
            target.setDefaultBufferSize(width, height)
            surface = EGL14.eglCreateWindowSurface(display, config, target, intArrayOf(EGL14.EGL_NONE), 0)
            if (!Use(surface)) return false
            EGL14.eglSwapInterval(display, 0)
            picture = skyTarget(width, height, mips = true)
            repeat(3) { layers.add(CloudTarget(widthDp, heightDp, look.clouds)) }
            level = quality
            return true
        }

        private fun Schedule(delayMillis: Long) {
            handler.removeCallbacks(step)
            scheduled = true
            handler.postDelayed(step, delayMillis.coerceAtLeast(0L))
        }

        private fun Step() {
            val input = input ?: return
            val target = texture ?: return
            if (widthDp <= 0f || heightDp <= 0f || skyPace.weak) return
            val fresh = level != quality
            if (!fresh && input.paused) return
            val ready = if (fresh) Open(target) else Use(surface)
            if (!ready) return Stop()
            val picture = checkNotNull(this.picture)
            waitedMillis = 0
            val started = SystemClock.elapsedRealtimeNanos()
            val seconds = if (last == 0L) 0f else ((started - last) / 1e9f).coerceIn(0f, 0.1f)
            last = started
            val wanted = input.scene
            val now = shown?.let { old ->
                val mixed = Mix(old, wanted, 1f - exp(-seconds * EaseRate))
                if (old.dayShare >= 0f && wanted.dayShare >= 0f) mixed
                else mixed.copy(dayShare = wanted.dayShare, evening = wanted.evening)
            } ?: wanted
            shown = now
            time += seconds
            val speed = 0.01f + now.windKmh * 0.0016f
            windX -= seconds * speed
            windY -= seconds * speed * 0.35f
            val values = Values(SkyLook(now), input)
            if (values.look.air.cover > ClearCover || wanted.air.cover > ClearCover) {
                if (fresh) {
                    clouds.Draw(values, layers[1], slices = Slices)
                    key = null
                    mixFrom = time - mixSeconds
                } else {
                    AdvanceClouds(values, input.scrubbing || Far(now, wanted), seconds)
                }
                val mix = ((time - mixFrom) / mixSeconds).coerceIn(0f, 1f)
                scene.Draw(values, picture, cloud = layers.first().texture, next = layers[1].texture, mix = mix)
            } else {
                key = null
                scene.Draw(values, picture)
            }
            drawnValues = values
            EGL14.eglQuerySurface(display, surface, EGL14.EGL_WIDTH, size, 0)
            EGL14.eglQuerySurface(display, surface, EGL14.EGL_HEIGHT, size, 1)
            if (size[0] != picture.width || size[1] != picture.height) {
                target.setDefaultBufferSize(picture.width, picture.height)
            }
            final.Draw(values, surfaceSize = size, source = picture.texture)
            if (!EGL14.eglSwapBuffers(display, surface)) return Stop()
            WaitUntilDrawn()
            val cost = (SystemClock.elapsedRealtimeNanos() - started) / 1e6f - waitedMillis
            Judge(cost, fresh)
            if (!skyPace.weak && (!input.paused || level != quality)) Schedule(Wait(values, input, cost))
        }

        private fun Wait(values: skyValues, input: skyInput, cost: Float): Long {
            val busy = values.look.air.wet > 0f || values.look.air.snow > 0f || input.scrubbing || values.flash > 0f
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

        private fun Values(look: skyLook, input: skyInput): skyValues {
            if (look.air.storm > 0.6f && time > nextFlash) {
                flashFrom = time
                nextFlash = time + 6f + 5f * Random.nextFloat()
                flashAt = Random.nextFloat() * 1.5f - 0.4f
            }
            val since = time - flashFrom
            return skyValues(
                look, input.band, widthDp, heightDp, time = time, windX = windX, windY = windY,
                leanX = input.leanX, leanY = -input.leanY * 0.5f,
                flash = if (look.air.storm > 0.6f && since < 0.9f) 0.8f * exp(-since * 6f) else 0f, flashAt = flashAt,
            )
        }

        private fun AdvanceClouds(values: skyValues, hurry: Boolean, seconds: Float) {
            val length = if (hurry) ScrubCloudSeconds else CloudSeconds
            val plan = key ?: values.also {
                key = it
                keyDone = 0f
            }
            val until = (keyDone + (seconds / length).coerceIn(0.02f, 1f)).coerceAtMost(1f)
            clouds.Draw(plan, layers.last(), from = keyDone, to = until)
            keyDone = until
            if (until < 1f) return
            layers.addLast(layers.removeFirst())
            mixSeconds = (time - plan.time).coerceIn(0.05f, CloudSeconds * 1.5f)
            mixFrom = time
            key = null
        }
    }

    private const val NoiseSize = 256
    private const val MoonRadius = 0.062f
    private const val MaxPicture = 1600
    private const val GlassFloor = 0.01f
    private const val ClearCover = 0.02f
}
