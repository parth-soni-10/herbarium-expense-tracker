package com.herbarium.app.domain

import androidx.compose.runtime.Immutable
import com.herbarium.app.util.Dates

enum class CollectibleKind(val label: String) {
    HERB("Herbs"),
    TEA("Tea sets"),
    HAIRPIN("Hairpins"),
    LANTERN("Lanterns"),
    OUTFIT("Outfits"),
}

@Immutable
data class Collectible(
    val id: String,
    val name: String,
    val kind: CollectibleKind,
    val threshold: Int,
    val tier: Int,
    val blurb: String,
)

@Immutable
data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val reward: Int,
    val goal: Int,
    val progress: Int,
    val claimed: Boolean,
) {
    val complete: Boolean get() = progress >= goal
    val claimable: Boolean get() = complete && !claimed
}

@Immutable
data class Challenge(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val goal: Int,
    val progress: Int,
    val reward: Int,
    val claimed: Boolean,
) {
    val complete: Boolean get() = progress >= goal
    val claimable: Boolean get() = complete && !claimed
}

@Immutable
data class CollectibleState(
    val item: Collectible,
    val unlocked: Boolean,
)

object RewardCatalog {

    const val POINTS_PER_LOG = 10
    const val POINTS_FIRST_OF_DAY = 5

    /** The reasons that award an entry. The once-a-day bonus counts both, by name. */
    const val POINT_REASON_LOG = "log"
    const val POINT_REASON_LOG_DAILY = "log+daily"
    val LOG_REASONS: List<String> = listOf(POINT_REASON_LOG, POINT_REASON_LOG_DAILY)

    val collectibles: List<Collectible> = listOf(
        Collectible("herb-mint", "Mint Sprig", CollectibleKind.HERB, 15, 0, "A tiny green hello — for your very first entries."),
        Collectible("lantern-paper", "Paper Lantern", CollectibleKind.LANTERN, 25, 0, "A warm glow for the evenings you check in."),
        Collectible("tea-clay", "Clay Tea Cup", CollectibleKind.TEA, 30, 0, "Steam curls up like a sleepy cat's tail."),
        Collectible("outfit-satchel", "Herb Satchel", CollectibleKind.OUTFIT, 40, 0, "Maomao's trusty satchel, smelling of rosemary."),
        Collectible("herb-chamomile", "Chamomile", CollectibleKind.HERB, 45, 1, "Little suns for anxious afternoons."),
        Collectible("hair-peach", "Peach Blossom Pin", CollectibleKind.HAIRPIN, 60, 0, "A petal that never quite falls."),
        Collectible("tea-jasmine", "Jasmine Teapot", CollectibleKind.TEA, 70, 1, "The palace garden in a single pour."),
        Collectible("lantern-rabbit", "Rabbit Lantern", CollectibleKind.LANTERN, 80, 1, "It hops when nobody is looking."),
        Collectible("herb-rosemary", "Rosemary", CollectibleKind.HERB, 90, 2, "For remembering every gentle win."),
        Collectible("outfit-spring", "Spring Hanfu", CollectibleKind.OUTFIT, 100, 1, "Sleeves wide enough to hide snacks in."),
        Collectible("hair-jade", "Jade Comb", CollectibleKind.HAIRPIN, 120, 1, "Cool to the touch, warm in the heart."),
        Collectible("tea-celadon", "Celadon Set", CollectibleKind.TEA, 130, 2, "Pale green cups that hum when filled."),
        Collectible("lantern-lotus", "Lotus Lantern", CollectibleKind.LANTERN, 150, 2, "It floats on the smallest of ponds."),
        Collectible("herb-ginseng", "Ginseng Root", CollectibleKind.HERB, 160, 3, "Looks grumpy. Is actually very kind."),
        Collectible("outfit-cloak", "Rain Cloak", CollectibleKind.OUTFIT, 180, 2, "Pat, pat, pat — the roof sings softly."),
        Collectible("hair-silk", "Silk Ribbon", CollectibleKind.HAIRPIN, 200, 2, "Tied with exactly two wishes."),
        Collectible("tea-gilded", "Gilded Gaiwan", CollectibleKind.TEA, 220, 3, "Sips from it feel slightly illegal."),
        Collectible("lantern-star", "Star Lantern", CollectibleKind.LANTERN, 250, 3, "A pocket-sized constellation."),
        Collectible("herb-lotus", "Lotus Root", CollectibleKind.HERB, 260, 4, "Crunchy, pretty, full of tiny holes."),
        Collectible("outfit-festival", "Festival Robe", CollectibleKind.OUTFIT, 290, 3, "For lantern nights and mooncakes."),
        Collectible("hair-pearl", "Pearl Tassel", CollectibleKind.HAIRPIN, 300, 3, "It clicks softly as you walk."),
        Collectible("tea-imperial", "Imperial Tea Chest", CollectibleKind.TEA, 340, 4, "Seven drawers, seven secret blends."),
        Collectible("lantern-dragon", "Dragon Lantern", CollectibleKind.LANTERN, 380, 4, "Only slightly singes the curtains."),
        Collectible("herb-orchid", "Moon Orchid", CollectibleKind.HERB, 400, 5, "Blooms once a season, right on time."),
        Collectible("hair-phoenix", "Phoenix Pin", CollectibleKind.HAIRPIN, 450, 4, "For hair that has survived everything."),
        Collectible("outfit-court", "Court Apothecary Robe", CollectibleKind.OUTFIT, 500, 4, "Pockets for every tincture. And one biscuit."),
    )

    fun collectibleStates(points: Int, unlocked: Set<String>): List<CollectibleState> =
        collectibles.map { CollectibleState(it, it.id in unlocked || points >= it.threshold) }

    fun nextCollectible(points: Int): Collectible? =
        collectibles.firstOrNull { it.threshold > points }

    val achievements: List<AchievementSpec> = listOf(
        AchievementSpec("first_entry", "First Entry", "Tuck your very first expense into the ledger.", "🌱", 20, 1),
        AchievementSpec("entries_10", "Apprentice Ledger-keeper", "Log 10 expenses.", "🗂️", 50, 10),
        AchievementSpec("entries_50", "Herb Master", "Log 50 expenses.", "📚", 120, 50),
        AchievementSpec("streak_3", "Three Sunny Days", "Check in 3 days in a row.", "🌿", 40, 3),
        AchievementSpec("streak_7", "A Week in Bloom", "Check in 7 days in a row.", "🪴", 100, 7),
        AchievementSpec("streak_30", "Garden of a Month", "Check in 30 days in a row.", "🌳", 300, 30),
        AchievementSpec("notes_10", "Diligent Scribe", "Add a note to 10 expenses.", "✒️", 40, 10),
        AchievementSpec("quiet_day", "Quiet Lantern", "Have a no-spend day this month.", "🏮", 30, 1),
        AchievementSpec("under_budget", "Jars Still Full", "Finish a month under budget.", "🍶", 150, 1),
        AchievementSpec("collector_5", "Curio Cabinet", "Unlock 5 collectibles.", "🎐", 80, 5),
        AchievementSpec("challenge_1", "Challenge Accepted", "Complete a weekly challenge.", "🎯", 60, 1),
    )

    fun achievementStates(
        snapshot: TrackerSnapshot,
        claims: Set<String>,
        challengesCompleted: Int,
    ): List<Achievement> = achievements.map { spec ->
        val progress = when (spec.id) {
            "first_entry", "entries_10", "entries_50" -> snapshot.entries
            "streak_3", "streak_7", "streak_30" -> snapshot.streak
            "notes_10" -> snapshot.notesCount
            "quiet_day" -> snapshot.noSpendDaysThisMonth
            "under_budget" -> if (snapshot.lastMonthUnderBudget) 1 else 0
            "collector_5" -> snapshot.collectiblesUnlocked
            "challenge_1" -> challengesCompleted
            else -> 0
        }
        Achievement(
            id = spec.id,
            title = spec.title,
            description = spec.description,
            emoji = spec.emoji,
            reward = spec.reward,
            goal = spec.goal,
            progress = progress.coerceAtMost(spec.goal),
            claimed = spec.id in claims,
        )
    }

    /** Deterministic weekly challenge, so everyone on the same week sees the same quest. */
    fun weeklyChallenge(
        weekStart: Long,
        weekExpenses: List<Expense>,
        today: Long,
        claims: Set<String>,
    ): Challenge {
        val end = weekStart + 7
        val completedDays = HashSet<Long>()
        var entries = 0
        var notes = 0
        for (e in weekExpenses) {
            if (e.epochDay < weekStart || e.epochDay >= end) continue
            entries++
            if (e.note.isNotBlank()) notes++
            if (e.epochDay < today) completedDays += e.epochDay
        }
        val noSpendSoFar = if (today > weekStart) {
            var quiet = 0
            var day = weekStart
            while (day < today) {
                if (!completedDays.contains(day)) quiet++
                day++
            }
            quiet
        } else 0

        val variant = (weekStart / 7).mod(3)
        val id = "challenge-$weekStart"
        val base = when (variant) {
            0 -> Challenge(
                id = id,
                title = "Two Quiet Lanterns",
                description = "Have two no-spend days this week. Rest is also medicine.",
                emoji = "🏮",
                goal = 2,
                progress = noSpendSoFar,
                reward = 60,
                claimed = false,
            )
            1 -> Challenge(
                id = id,
                title = "Five Little Notes",
                description = "Log five expenses this week — tiny entries count.",
                emoji = "🍃",
                goal = 5,
                progress = entries,
                reward = 60,
                claimed = false,
            )
            else -> Challenge(
                id = id,
                title = "Scribe's Garden",
                description = "Add a note to three expenses this week.",
                emoji = "✒️",
                goal = 3,
                progress = notes,
                reward = 60,
                claimed = false,
            )
        }
        return base.copy(progress = base.progress.coerceAtMost(base.goal), claimed = id in claims)
    }

    fun monthlyChallenge(
        monthKey: String,
        noSpendDays: Int,
        claims: Set<String>,
    ): Challenge {
        val id = "monthly-$monthKey"
        return Challenge(
            id = id,
            title = "Three Still Nights",
            description = "Collect three no-spend days this month. Lanterns need rest too.",
            emoji = "🌙",
            goal = 3,
            progress = noSpendDays.coerceAtMost(3),
            reward = 80,
            claimed = id in claims,
        )
    }

    fun weekExpenses(expenses: List<Expense>, today: Long): List<Expense> {
        val start = Dates.weekStart(today)
        return expenses.filter { it.epochDay in start..(start + 6) }
    }
}

@Immutable
data class AchievementSpec(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val reward: Int,
    val goal: Int,
)
