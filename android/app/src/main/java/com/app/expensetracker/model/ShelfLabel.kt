package com.app.expensetracker.model

import java.text.Normalizer

/** A line of text on a photo, with the height of its letters. */
data class TextLine(val text: String, val height: Float)

/** What a shop's shelf label says about a product. */
data class ShelfLabel(
    /** The most likely one first. The others can be an old price or one per kilo. */
    val prices: List<Double>,
    /** The product without its size and codes, or null when there is none. */
    val name: String?,
    /** The product as printed: the same on every scan of the label. */
    val productLine: String?,
    val barcode: String?,
    /** True when the price is for a kilo or a litre, and not for a pack. */
    val isPriceByMeasure: Boolean,
)

/**
 * Tells the price and the product from the rest of a label: the price is the
 * tallest number, and the product is on the line with a pack size, or else the
 * one with the tallest words.
 */
fun readShelfLabel(lines: List<TextLine>): ShelfLabel {
    val product = lines.filter { PACK_SIZE.containsMatchIn(it.text) && productName(it.text) != null }
        .maxByOrNull { it.height }
        ?: lines.filter { productName(it.text) != null }.maxByOrNull { it.height }
    val hasPackSize = product != null && PACK_SIZE.containsMatchIn(product.text)

    val others = lines - setOfNotNull(product)
    val (byMeasure, normal) = others.partition { BY_MEASURE.containsMatchIn(it.text) }
    val prices = (pricesByHeight(normal) + pricesByHeight(byMeasure)).distinct()
    return ShelfLabel(
        prices = prices,
        name = product?.let { productName(it.text) },
        productLine = product?.text?.trim(),
        barcode = lines.firstNotNullOfOrNull { barcode(it.text) },
        isPriceByMeasure = !hasPackSize && prices.isNotEmpty() &&
            (pricesByHeight(normal).isEmpty() || normal.any { MEASURE_ALONE.matches(it.text.trim()) }),
    )
}

/** The user's own word for the product: the longest of [names] that the label contains, or null. */
fun ShelfLabel.knownName(names: List<String>): String? {
    val words = productLine?.let(::wordsOf) ?: return null
    return names.filter { name -> wordsOf(name).let { it.isNotEmpty() && words.containsAll(it) } }
        .maxByOrNull { it.length }
}

private fun pricesByHeight(lines: List<TextLine>): List<Double> = lines
    .flatMap { line -> pricesIn(line.text).map { it to line.height } }
    .sortedByDescending { (_, height) -> height }
    .map { (price, _) -> price }

private fun pricesIn(text: String): List<Double> {
    val cleaned = NOT_PRICES.fold(text.replace(ZERO_AS_LETTER, "0").replace(ONE_AS_LETTER, "1")) { rest, pattern ->
        rest.replace(pattern, " | ")
    }
    return PRICE.findAll(cleaned)
        .map { match -> match.groupValues[1].filter { it.isDigit() }.toDouble() }
        .filter { it > 0 }
        .toList()
}

/** Null when the text has no real words, as in "1 kg = 32 500 Ar". */
private fun productName(text: String): String? {
    if (pricesIn(text.replace(PACK_SIZE, " ")).isNotEmpty() && CURRENCY.containsMatchIn(text)) return null
    val size = PACK_SIZE.find(text)
    val before = productWords(if (size == null) text else text.substring(0, size.range.first))
    val after = productWords(if (size == null) "" else text.substring(size.range.last + 1))
    val words = when {
        // What follows the size is mostly cut-off words and the shop's codes.
        before.isNotEmpty() -> before + after.dropLastWhile { it.length <= 3 }
        else -> after
    }.toMutableList()
    while (words.size > 1 && words.last().let { it.length <= 3 && it.none(::isVowel) }) words.removeAt(words.lastIndex)
    if (words.none { it.length >= 3 }) return null

    val name = words.joinToString(" ")
    return if (name == name.uppercase()) name.lowercase().replaceFirstChar { it.uppercase() } else name
}

private fun productWords(text: String): List<String> = text
    .replace(LEADING_CODE, "")
    .split(SPACES)
    .map { word -> word.trim { !it.isLetterOrDigit() } }
    .filter { word -> word.isNotEmpty() && word.none { it.isDigit() } && wordsOf(word).none { it in NOT_PRODUCTS } }

private fun isVowel(letter: Char) = withoutAccents(letter.toString()).lowercase() in "aeiouy"

/** The 13 digits under the bars, when the last one confirms that they were read right. */
private fun barcode(text: String): String? = BARCODE.findAll(text)
    .map { match -> match.value.filter { it.isDigit() } }
    .find { digits ->
        val sum = digits.dropLast(1).mapIndexed { i, digit -> digit.digitToInt() * if (i % 2 == 0) 1 else 3 }.sum()
        (10 - sum % 10) % 10 == digits.last().digitToInt()
    }

private fun wordsOf(text: String): Set<String> =
    withoutAccents(text).lowercase().split(NOT_LETTERS).filterTo(mutableSetOf()) { it.isNotEmpty() }

private fun withoutAccents(text: String) = Normalizer.normalize(text, Normalizer.Form.NFD).replace(ACCENTS, "")

private val NOT_PRODUCTS = setOf(
    "promotion", "promo", "promos", "offre", "special", "speciale", "solde", "soldes", "nouveau", "prix", "remise",
    "colis", "ar", "mga", "ariary", "kg", "kilo", "litre", "ttc",
)

private const val UNIT = "(?:KG|KILOS?|GRS?|G|MG|ML|CL|LITRES?|L)"

/** "400G", "1,5 L" or "6x33cl". */
private val PACK_SIZE =
    Regex("(?<![\\p{L}\\d.,])(?:\\d+\\s?X\\s?)?\\d+(?:[.,]\\d+)?\\s?$UNIT(?![\\p{L}\\d])", RegexOption.IGNORE_CASE)

/** "Ar/kg", "le kilo" or "au litre". */
private val BY_MEASURE =
    Regex("(?:/|\\ble|\\bau|\\bpar)\\s?(?:KG|KILO|L|LITRE)\\b|\\b1\\s?(?:KG|L)\\s?=", RegexOption.IGNORE_CASE)
private val MEASURE_ALONE = Regex("KG|KILO|L|LITRE", RegexOption.IGNORE_CASE)

private val BARCODE = Regex("(?<!\\d)\\d(?: ?\\d){12}(?!\\d)")

/** Everything with digits that isn't a price. The long codes come first. */
private val NOT_PRICES = listOf(
    Regex("\\d(?: ?\\d){7,}"),
    Regex("\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4}"),
    Regex("\\d{1,2}:\\d{2}(?::\\d{2})?"),
    Regex("COLIS\\s*:?\\s*\\d+", RegexOption.IGNORE_CASE),
    Regex("\\d+(?:[.,]\\d+)?\\s?%"),
    PACK_SIZE,
    Regex("\\p{L}+\\d+"),
)

/** "13 990", "13.990", "13990", and "13 990,00" without its cents. */
private val PRICE = Regex("(?<![\\d.,])(\\d{1,3}(?:[ .,\u00A0\u202F]\\d{3})+|\\d{3,7})(?:[.,]\\d{2})?(?!\\d)")
private val CURRENCY = Regex("(?<!\\p{L})(?:AR|MGA|ARIARY)(?!\\p{L})", RegexOption.IGNORE_CASE)

// Letters that a reader takes for digits, only when they touch real digits.
private val ZERO_AS_LETTER = Regex("(?<=\\d)[Oo](?![\\p{L}&&[^Oo]])|(?<=\\d[Oo])[Oo](?!\\p{L})")
private val ONE_AS_LETTER = Regex("(?<!\\p{L})[Il|](?=\\d)")

private val LEADING_CODE = Regex("^\\W*\\d+")
private val SPACES = Regex("\\s+")
private val NOT_LETTERS = Regex("[^\\p{L}]+")
private val ACCENTS = Regex("\\p{M}+")
