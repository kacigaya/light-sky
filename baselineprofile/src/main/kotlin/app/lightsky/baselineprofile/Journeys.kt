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

fun MacrobenchmarkScope.ScrollForecast() {
    val x = device.displayWidth / 2
    val top = device.displayHeight / 4
    val bottom = device.displayHeight * 3 / 4
    repeat(2) { device.swipe(x, bottom, x, top, 10) }
    repeat(2) { device.swipe(x, top, x, bottom, 10) }
    device.waitForIdle()
}

fun MacrobenchmarkScope.DragHours() {
    val y = device.findObject(By.desc("Play the next 24 hours"))?.visibleBounds?.bottom?.plus(120) ?: return
    repeat(2) { device.swipe(device.displayWidth * 5 / 6, y, device.displayWidth / 5, y, 12) }
    device.findObject(By.desc("Play the next 24 hours"))?.click()
    Thread.sleep(3_000)
    device.findObject(By.desc("Pause"))?.click()
    device.findObject(By.desc("Back to now"))?.click()
    device.waitForIdle()
}

fun MacrobenchmarkScope.OpenDay() {
    repeat(6) { device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4, device.displayWidth / 2, device.displayHeight / 4, 10) }
    device.waitForIdle()
    val day = listOf("Thursday", "Wednesday", "Tuesday", "Monday", "Sunday", "Saturday", "Friday").firstNotNullOfOrNull { device.findObject(By.text(it)) }
    day?.click()
    if (day != null && device.wait(Until.hasObject(By.desc("Back")), WaitMillis)) {
        Thread.sleep(1_500)
        device.findObject(By.desc("Back"))?.click()
        device.waitForIdle()
    }
    ShowTabs()
}

private fun MacrobenchmarkScope.ShowTabs() {
    device.swipe(device.displayWidth / 2, device.displayHeight / 3, device.displayWidth / 2, device.displayHeight * 2 / 3, 10)
    check(device.wait(Until.hasObject(By.desc("Radar")), WaitMillis)) { "Tabs did not come back" }
}

fun MacrobenchmarkScope.OpenAlerts() {
    device.findObject(By.desc("Alerts")).click()
    check(device.wait(Until.hasObject(By.text("Notify me about")), WaitMillis)) { "Alerts did not open" }
    ScrollForecast()
    ShowTabs()
    device.findObject(By.desc("Now")).click()
    device.wait(Until.hasObject(By.textContains("pdated")), WaitMillis)
}

fun MacrobenchmarkScope.OpenPlaces() {
    device.findObject(By.desc("Places"))?.click()
    device.wait(Until.hasObject(By.clazz("android.widget.EditText")), WaitMillis)
    Thread.sleep(1_500)
    device.pressBack()
    device.wait(Until.hasObject(By.textContains("pdated")), WaitMillis)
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
