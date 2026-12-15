package com.herbarium.app.data.db

import com.herbarium.app.domain.Account
import com.herbarium.app.domain.AccountKind
import com.herbarium.app.domain.AccountMove
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.CustomChallenge
import com.herbarium.app.domain.CustomChallengeKind
import com.herbarium.app.domain.Expense
import com.herbarium.app.domain.ExpenseSplit
import com.herbarium.app.domain.Frequency
import com.herbarium.app.domain.MoveKind
import com.herbarium.app.domain.Recurring

/**
 * The one place that turns a stored row into the plain type the app works with.
 *
 * These functions used to live in `domain`, which made `domain` import `data.db` while
 * `data.db` imported `domain`. They belong to the storage layer: the rules in `domain`
 * stay free of Room, and the only direction left is `data.db` → `domain`.
 */

fun CategoryEntity.toDomain() = Category(
    id = id,
    name = name,
    emoji = emoji,
    paletteIndex = paletteIndex,
    budgetMinor = budgetMinor,
    sortOrder = sortOrder,
    isCustom = isCustom,
)

fun ExpenseEntity.toDomain() = Expense(
    id = id,
    amountMinor = amountMinor,
    categoryId = categoryId,
    note = note,
    epochDay = epochDay,
    createdAt = createdAt,
    accountId = accountId,
    giftCardLast4 = giftCardLast4,
    isIncome = isIncome,
)

fun ExpenseSplitEntity.toDomain() = ExpenseSplit(
    id = id,
    expenseId = expenseId,
    accountId = accountId,
    amountMinor = amountMinor,
)

fun AccountEntity.toDomain() = Account(
    id = id,
    name = name,
    kind = AccountKind.from(kind),
    openingBalanceMinor = openingBalanceMinor,
    last4 = last4,
    sortOrder = sortOrder,
    emoji = emoji,
    paletteIndex = paletteIndex,
    isArchived = isArchived,
)

fun AccountMoveEntity.toDomain() = AccountMove(
    id = id,
    kind = MoveKind.from(kind),
    fromAccountId = fromAccountId,
    toAccountId = toAccountId,
    amountMinor = amountMinor,
    note = note,
    epochDay = epochDay,
    createdAt = createdAt,
)

fun RecurringEntity.toDomain() = Recurring(
    id = id,
    title = title,
    amountMinor = amountMinor,
    categoryId = categoryId,
    accountId = accountId,
    frequency = Frequency.from(frequency),
    dayOfMonth = dayOfMonth,
    nextEpochDay = nextEpochDay,
    note = note,
    isActive = isActive,
    createdAt = createdAt,
    isIncome = isIncome,
)

fun CustomChallengeEntity.toDomain() = CustomChallenge(
    id = id,
    title = title,
    description = description,
    emoji = emoji,
    kind = CustomChallengeKind.from(kind),
    goal = goal,
    categoryId = categoryId,
    targetMinor = targetMinor,
    startEpoch = startEpoch,
    endEpoch = endEpoch,
    reward = reward,
    createdAt = createdAt,
)
