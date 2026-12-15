package com.herbarium.app.domain

import androidx.compose.runtime.Immutable

/** The part of a payment that left one account. */
@Immutable
data class PaymentLeg(
    val accountId: Long,
    val amountMinor: Long,
)

/**
 * A payment that two accounts share: exactly two legs, on two different accounts,
 * and the legs add up to the entry total.
 *
 * This is the only shape a split can be written in. A payment with one leg, or with
 * legs that do not add up, cannot be built, so no writer can store a half split or a
 * total that disagrees with its legs. The database rows are unchanged: two rows in
 * `expense_splits`, one per leg.
 */
@Immutable
class Payment private constructor(
    val totalMinor: Long,
    val legs: List<PaymentLeg>,
) {
    val firstLeg: PaymentLeg get() = legs[0]
    val secondLeg: PaymentLeg get() = legs[1]

    override fun equals(other: Any?): Boolean =
        other is Payment && other.totalMinor == totalMinor && other.legs == legs

    override fun hashCode(): Int = 31 * totalMinor.hashCode() + legs.hashCode()

    override fun toString(): String = "Payment(total=$totalMinor, legs=$legs)"

    companion object {

        /** A payment from two whole legs, checked against [totalMinor]. */
        fun of(totalMinor: Long, legs: List<PaymentLeg>): Payment? {
            if (totalMinor <= 0L || legs.size != 2) return null
            if (legs.any { it.accountId <= 0L || it.amountMinor <= 0L }) return null
            if (legs[0].accountId == legs[1].accountId) return null
            if (legs[0].amountMinor + legs[1].amountMinor != totalMinor) return null
            return Payment(totalMinor, legs.toList())
        }

        /**
         * A payment where the first account takes the rest and [secondMinor] is the
         * second account's share.
         */
        fun of(
            totalMinor: Long,
            firstAccountId: Long,
            secondAccountId: Long,
            secondMinor: Long,
        ): Payment? = of(
            totalMinor = totalMinor,
            legs = listOf(
                PaymentLeg(firstAccountId, totalMinor - secondMinor),
                PaymentLeg(secondAccountId, secondMinor),
            ),
        )
    }
}
