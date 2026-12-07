package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CelebrationTest {
    @Test fun celebrationFor_byIcon() =
        assertEquals(
            listOf(Celebration.CONFETTI, Celebration.HEARTS, Celebration.STARS, Celebration.BUBBLES, Celebration.BURST),
            listOf("🚽", "🍼", "😴", "🛁", "💧").map(::celebrationFor),
        )
}
