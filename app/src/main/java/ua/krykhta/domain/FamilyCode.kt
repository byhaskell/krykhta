package ua.krykhta.domain

import kotlin.random.Random

const val CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

fun generateCode(random: Random = Random.Default): String =
    (1..6).map { CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)] }.joinToString("")

// Кириличні двійники латинських літер коду, набрані українською розкладкою.
private val CYRILLIC_LOOKALIKES = mapOf(
    'А' to 'A', 'В' to 'B', 'С' to 'C', 'Е' to 'E', 'Н' to 'H',
    'К' to 'K', 'М' to 'M', 'Р' to 'P', 'Т' to 'T', 'Х' to 'X',
)

fun normalizeCode(input: String): String =
    input.filterNot { it.isWhitespace() || it == '-' }.uppercase().map { CYRILLIC_LOOKALIKES[it] ?: it }.joinToString("")
