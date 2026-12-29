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
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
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

private class skyTarget(val width: Int, val height: Int, private val mips: Boolean) {
    val texture = IntArray(1).also { GLES30.glGenTextures(1, it, 0) }[0]
    val frame = IntArray(1).also { GLES30.glGenFramebuffers(1, it, 0) }[0]

    init {
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, width, height, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
        TextureLook(if (mips) GLES30.GL_LINEAR_MIPMAP_LINEAR else GLES30.GL_LINEAR, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, frame)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, texture, 0)
        GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        if (mips) FillMips()
    }

    fun FillMips() {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
    }

    fun Release() {
        GLES30.glDeleteTextures(1, intArrayOf(texture), 0)
        GLES30.glDeleteFramebuffers(1, intArrayOf(frame), 0)
    }
}

private fun TextureLook(smaller: Int, edge: Int) {
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, smaller)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, edge)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, edge)
}

private class skyValues(
    val look: skyLook,
    val time: Float,
    val windX: Float,
    val windY: Float,
    val horizon: Float,
    val textBottom: Float = 3f,
    val hoursTop: Float = 4f,
    val textEnd: Float = 1f,
    val limited: Boolean = false,
    val side: Boolean = false,
    val leanX: Float = 0f,
    val leanY: Float = 0f,
    val flash: Float = 0f,
    val flashAt: Float = 0f,
    val glass: Float = look.air.wet,
    val fog: Float = look.air.fog,
    val trees: Boolean = false,
    val sunX: Float = look.sunX,
    val sunY: Float = look.sunY,
    val moonRadius: Float = 0f,
)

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
    private val thread by lazy { HandlerThread("sky", Process.THREAD_PRIORITY_DEFAULT + 4 * Process.THREAD_PRIORITY_LESS_FAVORABLE).apply { start() } }
    private val handler by lazy { Handler(thread.looper) }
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

    internal fun Post(delayMillis: Long = 0, work: Runnable) {
        handler.postDelayed(work, delayMillis)
    }

    internal fun Cancel(work: Runnable) = handler.removeCallbacks(work)

    internal fun Start(resources: Resources): Boolean = ready ?: runCatching { Open(resources) }.getOrDefault(false).also { ready = it }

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
        val asked = if (low) version + intArrayOf(EglContextPriorityLevel, EglContextPriorityLow, EGL14.EGL_NONE) else version + EGL14.EGL_NONE
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, asked, 0)
        if (context == EGL14.EGL_NO_CONTEXT) return false
        bench = EGL14.eglCreatePbufferSurface(display, config, intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
        if (!Use(bench)) return false
        fun Source(@RawRes id: Int) = resources.openRawResource(id).bufferedReader().use { it.readText() }
        val head = Source(R.raw.sky_head)
        val corner = Compile(GLES30.GL_VERTEX_SHADER, "#version 300 es\nvoid main(){gl_Position=vec4(vec2(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.),0.,1.);}")
        clouds = Link(corner, head + Source(R.raw.sky_clouds))
        scene = Link(corner, head + Source(R.raw.sky_scene))
        final = Link(corner, head + Source(R.raw.sky_final))
        noise = NoiseTexture()
        empty = skyTarget(1, 1, mips = false).texture
        return GLES30.glGetError() == GLES30.GL_NO_ERROR
    }

    private fun Fail() {
        ready = false
        current = EGL14.EGL_NO_SURFACE
    }

    private fun Use(surface: EGLSurface): Boolean {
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
        val values = ByteArray(NoiseSize * NoiseSize).also { Random(7).nextBytes(it) }
        val pixels = ByteBuffer.allocateDirect(values.size * 4)
        for (y in 0 until NoiseSize) for (x in 0 until NoiseSize) {
            pixels.put(values[(y + 239) % NoiseSize * NoiseSize + (x + 37) % NoiseSize]).put(values[y * NoiseSize + x]).put(0).put(-1)
        }
        pixels.rewind()
        val texture = IntArray(1).also { GLES30.glGenTextures(1, it, 0) }[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, NoiseSize, NoiseSize, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pixels)
        TextureLook(GLES30.GL_LINEAR, GLES30.GL_REPEAT)
        return texture
    }

    private fun Bind(program: skyProgram, values: skyValues, width: Int, height: Int, textures: List<Pair<String, Int>>) {
        val look = values.look
        val air = look.air
        GLES30.glUseProgram(program.id)
        fun One(name: String, x: Float) = GLES30.glUniform1f(program.Place(name), x)
        fun Two(name: String, x: Float, y: Float) = GLES30.glUniform2f(program.Place(name), x, y)
        fun Three(name: String, color: FloatArray) = GLES30.glUniform3f(program.Place(name), color[0], color[1], color[2])
        Two("uRes", width.toFloat(), height.toFloat())
        Two("uCam", values.leanX, values.leanY)
        Two("uSun", values.sunX, values.sunY)
        Two("uW", values.windX, values.windY)
        Two("uBand", values.textBottom, values.hoursTop)
        One("uHz", values.horizon)
        One("uT", values.time)
        One("uCover", air.cover)
        One("uDens", air.density)
        One("uDark", air.dark)
        One("uWet", air.wet)
        One("uSnow", air.snow)
        One("uFog", values.fog)
        One("uFlash", values.flash)
        One("uFx", values.flashAt)
        One("uNight", look.night)
        One("uLim", if (values.limited) 1f else 0f)
        One("uMode", if (values.moonRadius > 0f) 1f else 0f)
        One("uStars", look.stars)
        One("uGlass", values.glass)
        One("uSide", if (values.side) 1f else 0f)
        One("uEnd", values.textEnd)
        One("uTrees", if (values.trees) 1f else 0f)
        One("uSeed", look.seed)
        One("uRel", look.relief)
        Three("uZen", look.zenith)
        Three("uHor", look.horizon)
        Three("uSunC", look.sunlight)
        Three("uAmb", look.ambient)
        if (values.moonRadius > 0f) GLES30.glUniform3f(program.Place("uMoon"), 1f, values.moonRadius, look.moonAge)
        else GLES30.glUniform3f(program.Place("uMoon"), look.moon, MoonRadius, look.moonAge)
        textures.forEachIndexed { unit, (name, texture) ->
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
            GLES30.glUniform1i(program.Place(name), unit)
        }
    }

    private fun Fill() = GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)

    private fun DrawClouds(target: skyTarget, values: skyValues, from: Float = 0f, to: Float = 1f) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, target.frame)
        GLES30.glViewport(0, 0, target.width, target.height)
        val first = (target.height * from).roundToInt()
        GLES30.glEnable(GLES30.GL_SCISSOR_TEST)
        GLES30.glScissor(0, first, target.width, (target.height * to).roundToInt() - first)
        Bind(clouds, values, target.width, target.height, listOf("uNoise" to noise))
        Fill()
        GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
    }

    private fun WaitUntilDrawn() {
        val fence = GLES30.glFenceSync(GLES30.GL_SYNC_GPU_COMMANDS_COMPLETE, 0)
        GLES30.glFlush()
        while (GLES30.glClientWaitSync(fence, 0, 0) == GLES30.GL_TIMEOUT_EXPIRED) Thread.sleep(FenceStepMillis)
        GLES30.glDeleteSync(fence)
    }

    private var waitedMillis = 0

    private fun GiveWay() {
        WaitUntilDrawn()
        var waited = 0
        while (skyPace.hold && waited < LongestHoldMillis) {
            Thread.sleep(HoldStepMillis)
            waited += HoldStepMillis.toInt()
        }
        waitedMillis += waited
    }

    private fun DrawCloudsInSlices(target: skyTarget, values: skyValues) = repeat(Slices) {
        DrawClouds(target, values, it / Slices.toFloat(), (it + 1) / Slices.toFloat())
        GiveWay()
    }

    private fun DrawSceneInSlices(target: skyTarget, values: skyValues, cloud: Int) {
        GLES30.glEnable(GLES30.GL_SCISSOR_TEST)
        repeat(Slices) {
            val from = target.height * it / Slices
            GLES30.glScissor(0, from, target.width, target.height * (it + 1) / Slices - from)
            DrawScene(target, values, cloud, cloud, 0f, mips = it == Slices - 1)
            GiveWay()
        }
        GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
    }

    private fun DrawScene(target: skyTarget, values: skyValues, cloud: Int, next: Int, mix: Float, mips: Boolean = true) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, target.frame)
        GLES30.glViewport(0, 0, target.width, target.height)
        Bind(scene, values, target.width, target.height, listOf("uNoise" to noise, "uCloud" to cloud, "uCloudNext" to next))
        GLES30.glUniform1f(scene.Place("uMix"), mix)
        Fill()
        if (mips && values.glass > GlassFloor) target.FillMips()
    }

    private fun DrawFinal(frame: Int, width: Int, height: Int, values: skyValues, source: skyTarget) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, frame)
        GLES30.glViewport(0, 0, width, height)
        Bind(final, values, width, height, listOf("uScene" to source.texture))
        Fill()
    }

    suspend fun Picture(resources: Resources, shot: skyShot, widthDp: Float, heightDp: Float, scale: Float = PictureScale): Bitmap? = suspendCancellableCoroutine { waiting ->
        val work = Runnable { waiting.resume(runCatching { if (Start(resources)) Paint(shot, widthDp, heightDp, scale) else null }.getOrNull()) }
        waiting.invokeOnCancellation { Cancel(work) }
        Post(work = work)
    }

    private fun Paint(shot: skyShot, widthDp: Float, heightDp: Float, scale: Float): Bitmap? {
        if (!Use(bench)) {
            Fail()
            return null
        }
        while (GLES30.glGetError() != GLES30.GL_NO_ERROR) Unit
        val width = (widthDp * scale).roundToInt().coerceIn(1, MaxPicture)
        val height = (heightDp * scale).roundToInt().coerceIn(1, MaxPicture)
        val look = SkyLook(shot.scene)
        val moon = shot.moonRadius > 0f
        val values = skyValues(
            look, time = 20f + shot.drift, windX = shot.drift * 0.31f, windY = shot.drift * 0.17f, horizon = shot.horizon,
            textBottom = shot.textBottom ?: 3f, hoursTop = shot.hoursTop ?: 4f, limited = shot.textBottom != null, side = shot.hoursTop != null, textEnd = shot.textEnd, flash = shot.flash, flashAt = 0.42f,
            glass = shot.glass ?: look.air.wet, fog = shot.fog ?: look.air.fog, trees = shot.trees,
            sunX = when {
                moon -> 0.5f - MoonFromEnd / widthDp
                shot.sunX != null -> shot.sunX
                shot.hoursTop != null && shot.textBottom != null -> SunBesideText(look, (1f - shot.horizon) * heightDp / widthDp, shot.textBottom)
                else -> look.sunX
            },
            sunY = if (moon) (MoonFromBottom - heightDp / 2) / widthDp else shot.sunY ?: look.sunY,
            moonRadius = shot.moonRadius / widthDp,
        )
        val cloudy = shot.moonRadius == 0f && look.air.cover > ClearCover
        val cloud = if (cloudy) skyTarget((widthDp * PictureClouds).roundToInt().coerceAtLeast(1), (heightDp * PictureClouds).roundToInt().coerceAtLeast(1), mips = false) else null
        val drawn = skyTarget(width, height, mips = true)
        val done = skyTarget(width, height, mips = false)
        try {
            cloud?.let { DrawCloudsInSlices(it, values) }
            DrawSceneInSlices(drawn, values, cloud?.texture ?: empty)
            DrawFinal(done.frame, width, height, values, drawn)
            return ReadBitmap(width, height).takeIf { GLES30.glGetError() == GLES30.GL_NO_ERROR }
        } finally {
            cloud?.Release()
            drawn.Release()
            done.Release()
        }
    }

    private fun ReadBitmap(width: Int, height: Int): Bitmap {
        val pixels = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        GLES30.glReadPixels(0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pixels)
        val upright = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        val row = ByteArray(width * 4)
        for (y in height - 1 downTo 0) {
            pixels.position(y * row.size)
            pixels.get(row)
            upright.put(row)
        }
        upright.rewind()
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(upright) }
    }

    class skyPainter(private val resources: Resources, private val onKeep: (Bitmap) -> Unit, private val onFailed: () -> Unit) {
        @Volatile private var input: skyInput? = null
        private val step = Runnable {
            scheduled = false
            Step()
        }
        private val wake = Runnable { if (!scheduled) Schedule(WetIntervalMillis - (SystemClock.elapsedRealtimeNanos() - last) / 1_000_000) }
        private var scheduled = false
        private var drawnValues: skyValues? = null
        private var texture: SurfaceTexture? = null
        private var surface: EGLSurface = EGL14.EGL_NO_SURFACE
        private var widthDp = 0f
        private var heightDp = 0f
        private var level = -1
        private var picture: skyTarget? = null
        private var before: skyTarget? = null
        private var after: skyTarget? = null
        private var making: skyTarget? = null
        private var shown: skyScene? = null
        private var key: skyValues? = null
        private var keyDone = 0f
        private var mixFrom = 0f
        private var mixSeconds = CloudSeconds
        private var keyFrom = 0f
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
            Post(work = wake)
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
            runCatching { Keep() }
            Close()
            texture = null
            old.release()
        }

        private fun Stop() {
            Fail()
            onFailed()
        }

        private fun Keep() {
            val source = picture ?: return
            val values = drawnValues ?: return
            if (!Use(surface)) return
            val kept = skyTarget(source.width / 2, source.height / 2, mips = false)
            DrawFinal(kept.frame, kept.width, kept.height, values, source)
            onKeep(ReadBitmap(kept.width, kept.height))
            kept.Release()
        }

        private fun Close() {
            Cancel(step)
            scheduled = false
            if (surface != EGL14.EGL_NO_SURFACE) {
                Use(bench)
                EGL14.eglDestroySurface(display, surface)
                surface = EGL14.EGL_NO_SURFACE
            }
            listOf(picture, before, after, making).forEach { it?.Release() }
            picture = null
            before = null
            after = null
            making = null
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
            if (surface == EGL14.EGL_NO_SURFACE || !Use(surface)) return false
            EGL14.eglSwapInterval(display, 0)
            picture = skyTarget(width, height, mips = true)
            val cloudWidth = (widthDp * look.clouds).roundToInt().coerceAtLeast(1)
            val cloudHeight = (heightDp * look.clouds).roundToInt().coerceAtLeast(1)
            before = skyTarget(cloudWidth, cloudHeight, mips = false)
            after = skyTarget(cloudWidth, cloudHeight, mips = false)
            making = skyTarget(cloudWidth, cloudHeight, mips = false)
            level = quality
            return true
        }

        private fun Schedule(delayMillis: Long) {
            Cancel(step)
            scheduled = true
            Post(delayMillis.coerceAtLeast(0L), step)
        }

        private fun Step() {
            val input = input ?: return
            val target = texture ?: return
            if (widthDp <= 0f || heightDp <= 0f || skyPace.weak) return
            val fresh = level != quality
            if (fresh && !Open(target)) return Stop()
            if (!fresh && input.paused) return
            if (!Use(surface)) return Stop()
            waitedMillis = 0
            val started = SystemClock.elapsedRealtimeNanos()
            val seconds = if (last == 0L) 0f else ((started - last) / 1e9f).coerceIn(0f, 0.1f)
            last = started
            val wanted = input.scene
            val now = shown?.let { old ->
                Mix(old, wanted, 1f - exp(-seconds * EaseRate)).let { if (old.dayShare >= 0f && wanted.dayShare >= 0f) it else it.copy(dayShare = wanted.dayShare, evening = wanted.evening) }
            } ?: wanted
            shown = now
            time += seconds
            val speed = 0.01f + now.windKmh * 0.0016f
            windX -= seconds * speed
            windY -= seconds * speed * 0.35f
            val values = Values(SkyLook(now), input)
            if (values.look.air.cover > ClearCover || wanted.air.cover > ClearCover) {
                if (fresh) {
                    DrawCloudsInSlices(after!!, values)
                    key = null
                    mixFrom = time - mixSeconds
                } else {
                    AdvanceClouds(values, input.scrubbing || Far(now, wanted), seconds)
                }
                DrawScene(picture!!, values, before!!.texture, after!!.texture, ((time - mixFrom) / mixSeconds).coerceIn(0f, 1f))
            } else {
                key = null
                DrawScene(picture!!, values, empty, empty, 0f)
            }
            drawnValues = values
            val (width, height) = SurfaceSize(picture!!)
            DrawFinal(0, width, height, values, picture!!)
            if (!EGL14.eglSwapBuffers(display, surface)) return Stop()
            WaitUntilDrawn()
            val cost = (SystemClock.elapsedRealtimeNanos() - started) / 1e6f - waitedMillis
            Judge(cost, fresh)
            if (!skyPace.weak && (!input.paused || level != quality)) Schedule(Wait(values, input, cost))
        }

        private fun SurfaceSize(wanted: skyTarget): Pair<Int, Int> {
            val size = IntArray(2)
            EGL14.eglQuerySurface(display, surface, EGL14.EGL_WIDTH, size, 0)
            EGL14.eglQuerySurface(display, surface, EGL14.EGL_HEIGHT, size, 1)
            if (size[0] != wanted.width || size[1] != wanted.height) texture?.setDefaultBufferSize(wanted.width, wanted.height)
            return size[0] to size[1]
        }

        private fun Wait(values: skyValues, input: skyInput, cost: Float): Long {
            val busy = values.look.air.wet > 0f || values.look.air.snow > 0f || input.scrubbing || values.flash > 0f
            val interval = if (busy) minOf(WetIntervalMillis, Qualities[quality].intervalMillis) else Qualities[quality].intervalMillis
            return maxOf(interval - cost.toLong(), cost.toLong(), 1L)
        }

        private fun Judge(cost: Float, fresh: Boolean) {
            if (quality != level) return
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
            kotlin.math.abs(now.air.cover - wanted.air.cover) > 0.03f || kotlin.math.abs(now.elevation - wanted.elevation) > 0.8f || kotlin.math.abs(now.air.dark - wanted.air.dark) > 0.05f

        private fun Values(look: skyLook, input: skyInput): skyValues {
            if (look.air.storm > 0.6f && time > nextFlash) {
                flashFrom = time
                nextFlash = time + 6f + 5f * Random.nextFloat()
                flashAt = Random.nextFloat() * 1.5f - 0.4f
            }
            val since = time - flashFrom
            return skyValues(
                look, time, windX, windY, input.band.horizon, input.band.textBottom, input.band.hoursTop, input.band.textEnd, limited = true, side = true,
                leanX = input.leanX, leanY = -input.leanY * 0.5f,
                sunX = SunBesideText(look, (1f - input.band.horizon) * heightDp / widthDp, input.band.textBottom),
                flash = if (look.air.storm > 0.6f && since < 0.9f) 0.8f * exp(-since * 6f) else 0f, flashAt = flashAt,
            )
        }

        private fun AdvanceClouds(values: skyValues, hurry: Boolean, seconds: Float) {
            val length = if (hurry) ScrubCloudSeconds else CloudSeconds
            val plan = key ?: values.also {
                key = it
                keyDone = 0f
                keyFrom = time
            }
            val until = (keyDone + (seconds / length).coerceIn(0.02f, 1f)).coerceAtMost(1f)
            DrawClouds(making!!, plan, keyDone, until)
            keyDone = until
            if (until < 1f) return
            val spare = before!!
            before = after
            after = making
            making = spare
            mixSeconds = (time - keyFrom).coerceIn(0.05f, CloudSeconds * 1.5f)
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
