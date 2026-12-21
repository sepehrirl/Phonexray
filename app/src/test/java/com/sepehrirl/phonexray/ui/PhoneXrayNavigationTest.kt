package com.sepehrirl.phonexray.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneXrayNavigationTest {
    @Test
    fun toolsItemRemainsSelectedForItsNestedDestinations() {
        listOf(4, 5, 6, 7, 9).forEach { destination ->
            assertTrue(isFloatingNavigationItemSelected(destination, 4))
        }
    }

    @Test
    fun directNavigationItemsAreSelectedOnlyForTheirOwnDestination() {
        listOf(0, 1, 2, 3, 10, 11).forEach { destination ->
            assertTrue(isFloatingNavigationItemSelected(destination, destination))
            listOf(0, 1, 2, 3, 10).filter { it != destination }.forEach { otherItem ->
                assertFalse(isFloatingNavigationItemSelected(destination, otherItem))
            }
        }
    }

    @Test
    fun floatingIndicatorUsesTheCorrectSlotForEveryDestination() {
        assertTrue(floatingNavigationIndexForTab(0) == 0)
        assertTrue(floatingNavigationIndexForTab(1) == 1)
        assertTrue(floatingNavigationIndexForTab(2) == 2)
        assertTrue(floatingNavigationIndexForTab(3) == 3)
        assertTrue(floatingNavigationIndexForTab(10) == 4)
        assertTrue(floatingNavigationIndexForTab(11) == 5)
        listOf(4, 5, 6, 7, 9).forEach { destination ->
            assertTrue(floatingNavigationIndexForTab(destination) == 6)
        }
        assertNull(floatingNavigationIndexForTab(8))
    }

    @Test
    fun toolsItemIsNotSelectedOnUnrelatedDestinations() {
        listOf(0, 1, 2, 3, 10, 11, 8).forEach { destination ->
            assertFalse(isFloatingNavigationItemSelected(destination, 4))
        }
    }
}
