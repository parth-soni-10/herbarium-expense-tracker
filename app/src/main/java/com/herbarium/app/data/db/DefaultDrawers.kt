package com.herbarium.app.data.db

/** One of the eight drawers that every fresh ledger starts with. */
data class DefaultDrawer(
    val id: Long,
    val name: String,
    val emoji: String,
    val paletteIndex: Int,
    val budgetMinor: Long,
    val sortOrder: Int,
)

/** The defaults that are not in [existingIds]. */
fun missingDefaultDrawers(existingIds: Set<Long>): List<DefaultDrawer> =
    DEFAULT_DRAWERS.filterNot { it.id in existingIds }

/** Shared by the first-launch seed and the "bring back" action in the budget page. */
val DEFAULT_DRAWERS: List<DefaultDrawer> = listOf(
    DefaultDrawer(1, "Food", "🍜", 0, 900_000L, 0),
    DefaultDrawer(2, "Transport", "🚌", 1, 250_000L, 1),
    DefaultDrawer(3, "Shopping", "🛍️", 2, 300_000L, 2),
    DefaultDrawer(4, "Bills", "🧾", 3, 450_000L, 3),
    DefaultDrawer(5, "Fun", "🎠", 4, 200_000L, 4),
    DefaultDrawer(6, "Health", "🌿", 5, 150_000L, 5),
    DefaultDrawer(7, "Savings", "🏮", 6, 500_000L, 6),
    DefaultDrawer(8, "Other", "🫙", 7, 100_000L, 7),
)
