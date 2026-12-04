package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyCodeTest {
    @Test fun generateCode_sixCharsFromAlphabet() = repeat(1000) {
        val code = generateCode()
        assertEquals(6, code.length)
        assertTrue(code, code.all { it in CODE_ALPHABET })
    }

    @Test fun normalizeCode_trimsSpacesAndUppercases() =
        assertEquals("ABC23X", normalizeCode(" abc 23x "))

    @Test fun normalizeCode_mapsCyrillicLookalikes() =
        assertEquals("KM7P4X", normalizeCode("км7р4х"))

    @Test fun normalizeCode_removesDashes() =
        assertEquals("ABC23X", normalizeCode("abc-23x"))
}
