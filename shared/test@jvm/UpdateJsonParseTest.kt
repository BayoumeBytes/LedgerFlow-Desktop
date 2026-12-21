import org.bayoumebytes.ledgerflow.features.settings.presentation.parseUpdateJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UpdateJsonParseTest {

    @Test
    fun decodesEscapesInReleaseNotes() {
        val info = parseUpdateJson(
            """{"version":"1.1.0","downloadUrl":"https://example.com/a.exe","releaseNotes":"Changelog:\n- \"Colors\""}"""
        )

        assertEquals("Changelog:\n- \"Colors\"", info.releaseNotes)
    }

    @Test
    fun missingOrEmptyReleaseNotesAreNull() {
        val base = """"version":"1.1.0","downloadUrl":"https://example.com/a.exe""""

        assertNull(parseUpdateJson("{$base}").releaseNotes)
        assertNull(parseUpdateJson("""{$base,"releaseNotes":""}""").releaseNotes)
    }

    @Test
    fun ignoresUnknownKeys() {
        val info = parseUpdateJson(
            """{"version":"1.1.0","downloadUrl":"https://example.com/a.exe","mandatory":true}"""
        )

        assertEquals("1.1.0", info.version)
    }
}
