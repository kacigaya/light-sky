package app.lightsky.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.glance.material3.ColorProviders
import androidx.test.core.app.ApplicationProvider
import app.lightsky.ui.theme.DarkColors
import app.lightsky.ui.theme.LightColors
import app.lightsky.ui.widget.WidgetContent
import app.lightsky.ui.widget.widgetData
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", application = Application::class)
class widgetScreenshotTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    private fun Capture(name: String, size: DpSize, dark: Boolean = false) {
        val data = widgetData("Kreuzberg, Berlin", SampleForecast, SampleNowcast, SampleSettings)
        val result = runBlocking {
            GlanceRemoteViews().compose(context, size) {
                GlanceTheme(colors = ColorProviders(if (dark) DarkColors else LightColors)) { WidgetContent(data) }
            }
        }
        val view = result.remoteViews.apply(context, FrameLayout(context))
        val density = context.resources.displayMetrics.density
        val width = (size.width.value * density).toInt()
        val height = (size.height.value * density).toInt()
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        bitmap.captureRoboImage(
            "src/test/screenshots/$name.png",
            roborazziOptions = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(outputDirectoryPath = "build/outputs/roborazzi", imageComparator = SimpleImageComparator(maxDistance = 0.02f))),
        )
    }

    @Test
    fun WideLight() = Capture("widget-wide-light", DpSize(330.dp, 180.dp))

    @Test
    fun WideDark() = Capture("widget-wide-dark", DpSize(330.dp, 180.dp), dark = true)

    @Test
    fun Small() = Capture("widget-small-light", DpSize(150.dp, 150.dp))
}
