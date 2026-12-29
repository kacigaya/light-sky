package app.lightsky.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class baselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun Generate() = rule.collect(packageName = PackageName, includeInStartupProfile = true) {
        GrantLocation()
        pressHome()
        startActivityAndWait()
        WaitForForecast()
        DragHours()
        ScrollForecast()
        OpenDay()
        OpenPlaces()
        OpenAlerts()
        OpenRadar()
        PlayRadar()
    }
}
