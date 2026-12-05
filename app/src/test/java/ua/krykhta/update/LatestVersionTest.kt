package ua.krykhta.update

import org.junit.Assert.assertEquals
import org.junit.Test

class LatestVersionTest {
    @Test fun parse_readsCodeAndName() =
        assertEquals(LatestVersion(2, "1.1"), parseLatestVersion("""{"versionCode": 2, "versionName": "1.1"}"""))

    @Test fun parse_ignoresUnknownFields() =
        assertEquals(
            LatestVersion(3, "1.2"),
            parseLatestVersion("""{"versionCode": 3, "versionName": "1.2", "notes": "нові типи"}"""),
        )
}
