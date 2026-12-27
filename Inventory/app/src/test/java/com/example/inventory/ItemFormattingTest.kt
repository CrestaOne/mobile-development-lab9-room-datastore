package com.example.inventory

import com.example.inventory.data.Item
import com.example.inventory.ui.item.formatedPrice
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemFormattingTest {

    @Test
    fun price_isFormattedInRublesWithTwoDigits() {
        assertEquals("120,50 ₽", Item(1, "Apples", 120.50, 12).formatedPrice())
        assertEquals("10,00 ₽", Item(2, "Pen", 10.0, 5).formatedPrice())
    }

    @Test
    fun price_roundsFractionToTwoDigits() {
        assertEquals("15,99 ₽", Item(3, "Coffee", 15.994, 1).formatedPrice())
    }
}
