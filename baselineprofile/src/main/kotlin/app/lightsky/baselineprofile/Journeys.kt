package app.lightsky.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

const val PackageName = "app.lightsky"
private const val WaitMillis = 30_000L

fun MacrobenchmarkScope.GrantLocation() {
    device.executeShellCommand("pm grant $PackageName android.permission.ACCESS_COARSE_LOCATION")
}

fun MacrobenchmarkScope.WaitForForecast() {
    device.wait(Until.hasObject(By.text(Pattern.compile(".*pdated.*|Choose a place"))), WaitMillis)
    device.findObject(By.text("Choose a place"))?.let { ChoosePlace() }
    check(device.wait(Until.hasObject(By.textContains("pdated")), WaitMillis)) { "Forecast did not load" }
}

private fun MacrobenchmarkScope.ChoosePlace() {
    device.findObject(By.text("Choose a place")).click()
    check(device.wait(Until.hasObject(By.clazz("android.widget.EditText")), WaitMillis)) { "Places did not open" }
    device.findObject(By.clazz("android.widget.EditText")).text = "Berlin"
    check(device.wait(Until.hasObject(By.textContains("Germany")), WaitMillis)) { "Place search failed" }
    device.findObject(By.textContains("Germany")).click()
}

private fun MacrobenchmarkScope.Tap(name: String) {
    checkNotNull(device.wait(Until.findObject(By.desc(name)), WaitMillis)) { "$name did not show" }.click()
    device.waitForIdle()
}

private fun MacrobenchmarkScope.Scroll(from: Int, to: Int, times: Int = 2) {
    repeat(times) { device.swipe(device.displayWidth / 2, device.displayHeight * from / 4, device.displayWidth / 2, device.displayHeight * to / 4, 10) }
    device.waitForIdle()
}

fun MacrobenchmarkScope.ScrollForecast() {
    Scroll(3, 1)
    Scroll(1, 3)
}

fun MacrobenchmarkScope.DragHours() {
    val y = device.findObject(By.desc("Play the next 24 hours")).visibleBounds.bottom + 120
    repeat(2) { device.swipe(device.displayWidth * 5 / 6, y, device.displayWidth / 5, y, 12) }
    Tap("Play the next 24 hours")
    Thread.sleep(3_000)
    Tap("Pause")
    Tap("Back to now")
}

fun MacrobenchmarkScope.OpenPages() {
    Tap("Places")
    Thread.sleep(1_500)
    Tap("Back")
    Tap("Alerts")
    ScrollForecast()
    Tap("Now")
    Scroll(3, 1, times = 6)
    device.findObjects(By.text(Pattern.compile("(Mon|Tues|Wednes|Thurs|Fri|Satur|Sun)day"))).let { it[it.size / 2] }.click()
    Thread.sleep(1_500)
    Tap("Back")
    Scroll(1, 3, times = 1)
}

fun MacrobenchmarkScope.OpenRadar() {
    device.findObject(By.desc("Radar")).click()
    check(device.wait(Until.hasObject(By.desc("Play radar")), WaitMillis)) { "Radar did not load" }
}

fun MacrobenchmarkScope.PlayRadar() {
    device.findObject(By.desc("Play radar")).click()
    device.wait(Until.hasObject(By.desc("Pause radar")), WaitMillis)
    Thread.sleep(3_000)
    device.findObject(By.desc("Pause radar"))?.click()
}
