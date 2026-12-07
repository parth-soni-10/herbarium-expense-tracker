package com.herbarium.app.data.db

/** Default apothecary drawers, mirrored by the seed SQL in [HerbariumDatabase]. */
val DefaultCategories: List<CategoryEntity> = listOf(
    CategoryEntity(1, "Food", "🍜", 0, 900_000, 0),
    CategoryEntity(2, "Transport", "🚌", 1, 250_000, 1),
    CategoryEntity(3, "Shopping", "🛍️", 2, 300_000, 2),
    CategoryEntity(4, "Bills", "🧾", 3, 450_000, 3),
    CategoryEntity(5, "Fun", "🎠", 4, 200_000, 4),
    CategoryEntity(6, "Health", "🌿", 5, 150_000, 5),
    CategoryEntity(7, "Savings", "🏮", 6, 500_000, 6),
    CategoryEntity(8, "Other", "🫙", 7, 100_000, 7),
)
