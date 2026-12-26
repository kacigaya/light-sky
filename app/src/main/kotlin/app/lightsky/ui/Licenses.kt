package app.lightsky.ui

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import app.kit.ui.LicenseEntry
import app.lightsky.R

open class license(val name: String, val short: String, @RawRes val text: Int)

class componentLicense(name: String, short: String, @RawRes text: Int, @StringRes val summary: Int, val entries: List<LicenseEntry>) : license(name, short, text)

val AppLicense = license("GNU General Public License 3.0", "GPL 3.0", R.raw.license_gpl_3_0)

val OpenSourceLicenses = listOf(
    componentLicense(
        "Apache License 2.0",
        "Apache 2.0",
        R.raw.license_apache_2_0,
        R.string.license_summary_notice,
        listOf(
            LicenseEntry("Jetpack Compose and Material 3", "BOM 2026.12.00"),
            LicenseEntry("AndroidX Activity", "1.13.0"),
            LicenseEntry("AndroidX Annotation", "1.10.0 · 1.5.1"),
            LicenseEntry("AndroidX Arch Core", "2.2.0"),
            LicenseEntry("AndroidX Autofill", "1.0.0"),
            LicenseEntry("AndroidX Collection", "1.6.0"),
            LicenseEntry("AndroidX Concurrent", "1.1.0"),
            LicenseEntry("AndroidX Core", "1.19.0 · 1.1.0 · 1.0.0"),
            LicenseEntry("AndroidX CustomView", "1.0.0"),
            LicenseEntry("AndroidX Emoji2", "1.7.0"),
            LicenseEntry("AndroidX Graphics", "1.1.0"),
            LicenseEntry("AndroidX Interpolator", "1.0.0"),
            LicenseEntry("AndroidX Lifecycle", "2.11.1"),
            LicenseEntry("AndroidX SavedState", "1.5.0"),
            LicenseEntry("AndroidX Tracing", "2.0.1"),
            LicenseEntry("AndroidX VersionedParcelable", "1.1.1"),
            LicenseEntry("App Startup", "1.1.1"),
            LicenseEntry("DataStore", "1.3.0"),
            LicenseEntry("Glance", "1.2.0"),
            LicenseEntry("Navigation 3", "1.2.2"),
            LicenseEntry("NavigationEvent", "1.1.1"),
            LicenseEntry("ProfileInstaller", "1.4.0"),
            LicenseEntry("Room", "2.7.0"),
            LicenseEntry("SQLite", "2.5.0"),
            LicenseEntry("WindowManager", "1.5.0"),
            LicenseEntry("WorkManager", "2.12.0"),
            LicenseEntry("Compose Multiplatform", "1.13.0"),
            LicenseEntry("Compose Multiplatform Lifecycle and SavedState", "2.11.0 · 1.3.6"),
            LicenseEntry("Kotlin standard library", "2.5.0"),
            LicenseEntry("Kotlin coroutines", "1.11.0"),
            LicenseEntry("kotlinx.serialization", "1.13.0"),
            LicenseEntry("kotlinx-io", "0.9.3"),
            LicenseEntry("atomicfu", "0.33.0"),
            LicenseEntry("JetBrains Java Annotations", "26.1.0"),
            LicenseEntry("Okio", "3.17.0"),
            LicenseEntry("Guava ListenableFuture", "1.0"),
            LicenseEntry("JSpecify", "1.0.0"),
            LicenseEntry("ktxml", "1.0.0"),
            LicenseEntry("HtmlConverterCompose", "1.1.1"),
        ),
    ),
    componentLicense(
        "BSD 3-Clause License",
        "BSD 3-Clause",
        R.raw.license_bsd_3_clause,
        R.string.license_summary_bsd_3,
        listOf(
            LicenseEntry("MapLibre Compose", "0.21.0"),
            LicenseEntry("Protocol Buffers", "DataStore 1.3.0 · Glance 1.2.0"),
        ),
    ),
    componentLicense("BSD 2-Clause License", "BSD 2-Clause", R.raw.license_bsd_2_clause, R.string.license_summary_notice, listOf(LicenseEntry("MapLibre Native FFI", "0.202611.0"))),
    componentLicense("MIT License", "MIT", R.raw.license_mit, R.string.license_summary_notice, listOf(LicenseEntry("Spatial K", "0.8.0"))),
    componentLicense("SIL Open Font License 1.1", "OFL 1.1", R.raw.license_ofl_1_1, R.string.license_summary_ofl, listOf(LicenseEntry("Allo typeface", "1.2.4"))),
)

fun FindLicense(name: String): license = (OpenSourceLicenses + AppLicense).first { it.name == name }

fun LicenseParagraphs(text: String): List<String> =
    text.split(Regex("\\n\\s*\\n")).map { block -> block.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ") }.filter { it.isNotEmpty() }
