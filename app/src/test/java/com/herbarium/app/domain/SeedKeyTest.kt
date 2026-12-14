package com.herbarium.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The seed rows are found by a stable key, not by the id they happen to get,
 * so a different seed order still picks the right drawer and account.
 */
class SeedKeyTest {

    private fun drawer(id: Long, name: String) = Category(
        id = id,
        name = name,
        emoji = "🫙",
        paletteIndex = 0,
        budgetMinor = 0,
        sortOrder = 0,
        isCustom = false,
    )

    private fun account(id: Long, name: String, sortOrder: Int, archived: Boolean = false) = Account(
        id = id,
        name = name,
        kind = AccountKind.BANK,
        openingBalanceMinor = 0,
        last4 = "",
        sortOrder = sortOrder,
        isArchived = archived,
    )

    @Test
    fun aReorderedSeedStillFindsTheOtherDrawer() {
        // The same drawers, but Other now sits at id 3 instead of 8.
        val drawers = listOf(drawer(1, "Food"), drawer(2, "Transport"), drawer(3, "Other"))
        assertEquals(3L, newHomeFor(drawers, deletedId = 1)?.id)
        assertEquals("Other", newHomeFor(drawers, deletedId = 1)?.name)
    }

    @Test
    fun withNoDrawerCalledOtherTheFirstRemainingOneCatchesTheRecords() {
        val drawers = listOf(drawer(4, "Food"), drawer(9, "Fun"))
        assertEquals(9L, newHomeFor(drawers, deletedId = 4)?.id)
        assertNull(newHomeFor(listOf(drawer(4, "Food")), deletedId = 4))
    }

    @Test
    fun theDefaultAccountIsTheFirstOneShownNotSeedIdOne() {
        val accounts = listOf(
            account(id = 7, name = "Revolut", sortOrder = 0),
            account(id = 1, name = "AIB", sortOrder = 1),
        )
        assertEquals(7L, defaultAccountId(accounts))
        assertEquals(
            1L,
            defaultAccountId(
                listOf(
                    account(id = 7, name = "Revolut", sortOrder = 0, archived = true),
                    account(id = 1, name = "AIB", sortOrder = 1),
                ),
            ),
        )
        assertEquals(0L, defaultAccountId(emptyList()))
    }
}
