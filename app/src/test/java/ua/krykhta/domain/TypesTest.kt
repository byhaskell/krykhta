package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TypesTest {
    private fun type(name: String, order: Int, quick: Boolean, hidden: Boolean = false) =
        EventType(name, name, "", hidden, order, ReminderRule.Off, quick = quick)

    @Test fun parseTags_trimsAndDropsEmpty() =
        assertEquals(listOf("твердий", "нормальний", "рідкий"), parseTags(" твердий, нормальний,, рідкий "))

    @Test fun quickTypes_visibleQuickInOrderUpToFour() =
        assertEquals(
            listOf("a", "c", "e", "f"),
            quickTypes(
                listOf(
                    type("f", 5, quick = true), type("a", 0, quick = true), type("b", 1, quick = false),
                    type("c", 2, quick = true), type("d", 3, quick = true, hidden = true), type("e", 4, quick = true),
                    type("g", 6, quick = true),
                ),
            ).map { it.id },
        )
}
