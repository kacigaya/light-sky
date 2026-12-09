package app.lightsky.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class mapStyleRepositoryTest {
    private val style = """{"version":8,"layers":[{"id":"place","layout":{"text-field":["case",["has","name:nonlatin"],["get","name:latin"],["coalesce",["get","name_en"],["get","name"]]]}},{"id":"road","layout":{"text-field":["to-string",["get","ref"]]}}]}"""

    @Test
    fun PrefersTheAppLanguageThenEnglish() {
        val localized = LocalizeMapStyle(style, "fr")
        assertEquals(
            """{"version":8,"layers":[{"id":"place","layout":{"text-field":["case",["has","name:nonlatin"],["get","name:latin"],["coalesce",["coalesce",["get","name:fr"],["get","name_en"]],["get","name"]]]}},{"id":"road","layout":{"text-field":["to-string",["get","ref"]]}}]}""",
            localized,
        )
    }

    @Test
    fun CachesAndFallsBackOnBadJson() = runBlocking {
        var calls = 0
        val styles = mapStyleRepository { calls++; style }
        styles.Localized("https://tiles/dark", "fr")
        styles.Localized("https://tiles/dark", "fr")
        assertEquals(1, calls)
        assertNull(mapStyleRepository { "not json" }.Localized("https://tiles/dark", "fr"))
    }
}
