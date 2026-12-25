package app.lightsky.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.kit.theme.Space
import app.kit.ui.AboutDeveloperRow
import app.kit.ui.AboutLinkRow
import app.kit.ui.AboutScreen
import app.kit.ui.LicenseTextScreen
import app.kit.ui.LicensesScreen
import app.kit.ui.SettingsGroup
import app.lightsky.R

private data class dataCredit(val name: Int, val icon: Int, val url: String)

private val DataCredits = listOf(
    dataCredit(R.string.data_open_meteo, R.drawable.ic_sun_cloud, "https://open-meteo.com"),
    dataCredit(R.string.data_librewxr, R.drawable.ic_radar, "https://github.com/JoshuaKimsey/LibreWXR"),
    dataCredit(R.string.data_met_norway, R.drawable.ic_rain, "https://api.met.no"),
)

val LicenseCount = OpenSourceLicenses.sumOf { it.entries.size }

@Composable
private fun KitListPadding() = PaddingValues(start = Space.ScreenMargin, top = Space.S8, end = Space.ScreenMargin, bottom = Space.S8 + LocalBottomBarSpace.current)

@Composable
fun AboutPage(version: String, onBack: () -> Unit, onLicenses: () -> Unit, onLicense: (title: String, license: String) -> Unit) {
    val uriHandler = LocalUriHandler.current
    val open = painterResource(R.drawable.ic_open)
    val chevron = painterResource(R.drawable.ic_chevron_right)
    val appName = stringResource(R.string.app_name)
    AboutScreen(
        title = stringResource(R.string.about),
        appName = appName,
        version = stringResource(R.string.about_version, version),
        backIcon = painterResource(R.drawable.ic_arrow_back),
        backLabel = stringResource(R.string.back),
        onBack = onBack,
        contentPadding = KitListPadding(),
    ) {
        item(key = "developer") {
            SettingsGroup(title = stringResource(R.string.about_developer)) {
                AboutDeveloperRow(
                    name = stringResource(R.string.developer_name),
                    summary = stringResource(R.string.developer_link),
                    avatar = painterResource(R.drawable.developer_avatar),
                    openIcon = open,
                    onClick = { uriHandler.openUri("https://github.com/kacigaya") },
                )
            }
        }
        item(key = "credits") {
            SettingsGroup(title = stringResource(R.string.about_credits)) {
                AboutLinkRow(
                    title = stringResource(R.string.source_code),
                    summary = stringResource(R.string.source_code_link),
                    openIcon = open,
                    onClick = { uriHandler.openUri("https://github.com/kacigaya/light-sky") },
                    icon = painterResource(R.drawable.ic_code),
                    index = 0,
                    count = 3,
                )
                AboutLinkRow(
                    title = stringResource(R.string.app_license, appName),
                    summary = stringResource(R.string.app_license_name),
                    openIcon = chevron,
                    onClick = { onLicense(appName, AppLicense.name) },
                    icon = painterResource(R.drawable.ic_license),
                    index = 1,
                    count = 3,
                )
                AboutLinkRow(
                    title = stringResource(R.string.open_source_licenses),
                    summary = pluralStringResource(R.plurals.open_source_summary, LicenseCount, LicenseCount, OpenSourceLicenses.joinToString(", ") { it.short }),
                    openIcon = chevron,
                    onClick = onLicenses,
                    icon = painterResource(R.drawable.ic_document),
                    index = 2,
                    count = 3,
                )
            }
        }
        item(key = "data") {
            SettingsGroup(title = stringResource(R.string.about_data)) {
                DataCredits.forEachIndexed { index, credit ->
                    AboutLinkRow(
                        title = stringResource(credit.name),
                        summary = stringResource(R.string.data_license),
                        openIcon = open,
                        onClick = { uriHandler.openUri(credit.url) },
                        icon = painterResource(credit.icon),
                        index = index,
                        count = DataCredits.size,
                    )
                }
            }
        }
    }
}

@Composable
fun LicensesPage(onBack: () -> Unit, onLicense: (title: String, license: String) -> Unit) {
    LicensesScreen(
        title = stringResource(R.string.licenses),
        groups = LicenseGroups,
        onOpen = { group, entry -> onLicense(entry.name, group.license) },
        openIcon = painterResource(R.drawable.ic_chevron_right),
        backIcon = painterResource(R.drawable.ic_arrow_back),
        backLabel = stringResource(R.string.back),
        onBack = onBack,
        contentPadding = KitListPadding(),
        subtitle = pluralStringResource(R.plurals.licenses_subtitle, LicenseCount, LicenseCount),
    )
}

@Composable
fun LicenseTextPage(title: String, license: String, onBack: () -> Unit) {
    val kind = FindLicense(license)
    val res = LocalResources.current
    val paragraphs by produceState(emptyList<String>(), kind) {
        value = withContext(Dispatchers.IO) { res.openRawResource(kind.text).bufferedReader().use { LicenseParagraphs(it.readText()) } }
    }
    LicenseTextScreen(
        title = title,
        paragraphs = paragraphs,
        backIcon = painterResource(R.drawable.ic_arrow_back),
        backLabel = stringResource(R.string.back),
        onBack = onBack,
        contentPadding = KitListPadding(),
        subtitle = if (kind == AppLicense) stringResource(R.string.app_license_name) else kind.name,
    )
}
