package com.app.expensetracker.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfLabelTest {
    private fun read(vararg lines: Pair<String, Int>) =
        readShelfLabel(lines.map { (text, height) -> TextLine(text, height.toFloat()) })

    // The first two are real labels.
    @Test
    fun `a promotion label, with its old price and a stray Kg`() {
        val label = read(
            "PROMOTION" to 48,
            "13 990" to 55,
            "Ar" to 34,
            "Kg" to 14,
            "16090" to 16,
            "400G SPRITS NATURE PPB P27" to 15,
        )
        assertEquals(listOf(13_990.0, 16_090.0), label.prices)
        assertEquals("Sprits nature", label.name)
        assertEquals("400G SPRITS NATURE PPB P27", label.productLine)
        assertNull(label.barcode)
        assertFalse(label.isPriceByMeasure)
    }

    @Test
    fun `a label with a barcode, a date and a pack count`() {
        val label = read(
            "17MAYONNAISE BOCAL 470GR CO" to 20,
            "15 300 Ar" to 60,
            "3 222477 793316" to 9,
            "18/12/26 17:37:28" to 7,
            "Colis: 12" to 8,
        )
        assertEquals(listOf(15_300.0), label.prices)
        assertEquals("Mayonnaise bocal", label.name)
        assertEquals("3222477793316", label.barcode)
    }

    @Test
    fun `a product sold by weight`() {
        val label = read("TOMATES" to 25, "4 500 Ar" to 60, "Kg" to 20)
        assertEquals(listOf(4_500.0), label.prices)
        assertEquals("Tomates", label.name)
        assertTrue(label.isPriceByMeasure)
        assertTrue(read("BOEUF HACHE" to 25, "32 000 Ar/Kg" to 60).isPriceByMeasure)
    }

    @Test
    fun `the price of the pack wins over the one per litre`() {
        val label = read("HUILE TOURNESOL 0,75L" to 20, "12 000 Ar/L" to 70, "9 000 Ar" to 50)
        assertEquals(listOf(9_000.0, 12_000.0), label.prices)
        assertEquals("Huile tournesol", label.name)
        assertFalse(label.isPriceByMeasure)
    }

    @Test
    fun `prices in every form, and letters read instead of digits`() {
        listOf("12 500 Ar", "12.500", "12,500 Ar", "12500", "Ar 12 500", "12 5OO Ar", "l2 500 Ar", "12 500,00 Ar")
            .forEach { assertEquals(it, listOf(12_500.0), read(it to 50).prices) }
        assertEquals(listOf(1_250_000.0), read("1 250 000 Ar" to 50).prices)
        listOf("-20%", "500 g", "6x33cl", "P27", "12/12/2026", "3 222477 793316", "Colis: 120")
            .forEach { assertTrue(it, read(it to 50).prices.isEmpty()) }
    }

    @Test
    fun `names keep their words and lose the codes`() {
        mapOf(
            "1KG RIZ BLANC" to "Riz blanc",
            "1KG GROS SEL" to "Gros sel",
            "EAU VIVE 6X1,5L" to "Eau vive",
            "Café moulu 250 g" to "Café moulu",
            "SAVON DE MARSEILLE" to "Savon de marseille",
        ).forEach { (line, name) -> assertEquals(name, read(line to 20).name) }
        assertNull(read("1 KG = 32 500 Ar" to 20, "PROMOTION" to 60).name)
    }

    @Test
    fun `a barcode with a wrong digit is ignored`() {
        assertNull(read("3 222477 793318" to 9).barcode)
    }

    @Test
    fun `finds the user's own name on the label`() {
        val label = read("LAIT CONCENTRE SUCRE 397G" to 20)
        assertEquals("Lait concentré", label.knownName(listOf("Lait", "Riz", "Lait concentré")))
        assertNull(label.knownName(listOf("Sel", "Lai", "")))
    }
}
