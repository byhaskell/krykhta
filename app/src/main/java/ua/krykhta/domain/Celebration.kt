package ua.krykhta.domain

enum class Celebration(val text: String?) {
    CONFETTI("Ура! 🎉"),
    HEARTS(null),
    STARS("Солодких снів"),
    BUBBLES(null),
    BURST(null),
}

// За іконкою, а не назвою: батьки можуть перейменувати тип, а іконка лишається впізнаваною.
fun celebrationFor(icon: String): Celebration = when (icon) {
    "🚽", "🧷" -> Celebration.CONFETTI
    "🍼", "🤱", "🥣", "🍎", "🥕", "🧃" -> Celebration.HEARTS
    "😴", "🌙", "🛏️" -> Celebration.STARS
    "🛁", "🧼", "🪥" -> Celebration.BUBBLES
    else -> Celebration.BURST
}
