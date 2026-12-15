package com.herbarium.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentTest {

    @Test
    fun aGoodPaymentKeepsBothLegs() {
        val payment = Payment.of(
            totalMinor = 1_000L,
            firstAccountId = 1L,
            secondAccountId = 2L,
            secondMinor = 400L,
        )
        assertNotNull(payment)
        assertEquals(1_000L, payment!!.totalMinor)
        assertEquals(PaymentLeg(1L, 600L), payment.firstLeg)
        assertEquals(PaymentLeg(2L, 400L), payment.secondLeg)
    }

    @Test
    fun oneLegCannotBeBuilt() {
        assertNull(Payment.of(1_000L, listOf(PaymentLeg(1L, 1_000L))))
        assertNull(Payment.of(1_000L, emptyList()))
    }

    @Test
    fun legsThatDoNotAddUpCannotBeBuilt() {
        assertNull(
            Payment.of(
                1_000L,
                listOf(PaymentLeg(1L, 600L), PaymentLeg(2L, 300L)),
            ),
        )
        assertNull(
            Payment.of(
                1_000L,
                listOf(PaymentLeg(1L, 700L), PaymentLeg(2L, 400L)),
            ),
        )
    }

    @Test
    fun aSplitOnTheSameAccountCannotBeBuilt() {
        assertNull(
            Payment.of(
                1_000L,
                listOf(PaymentLeg(2L, 600L), PaymentLeg(2L, 400L)),
            ),
        )
        assertNull(Payment.of(totalMinor = 1_000L, firstAccountId = 3L, secondAccountId = 3L, secondMinor = 250L))
    }

    @Test
    fun aLegWithNoMoneyOrNoAccountCannotBeBuilt() {
        assertNull(
            Payment.of(
                1_000L,
                listOf(PaymentLeg(1L, 1_000L), PaymentLeg(2L, 0L)),
            ),
        )
        assertNull(
            Payment.of(
                1_000L,
                listOf(PaymentLeg(0L, 600L), PaymentLeg(2L, 400L)),
            ),
        )
        assertNull(
            Payment.of(
                1_000L,
                listOf(PaymentLeg(1L, 1_100L), PaymentLeg(2L, -100L)),
            ),
        )
    }

    @Test
    fun aTotalOfZeroCannotBeBuilt() {
        assertNull(
            Payment.of(
                0L,
                listOf(PaymentLeg(1L, 0L), PaymentLeg(2L, 0L)),
            ),
        )
    }

    @Test
    fun aSecondShareOfTheWholeCannotBeBuilt() {
        // The first leg would be zero, so the second account would pay everything.
        assertNull(Payment.of(totalMinor = 1_000L, firstAccountId = 1L, secondAccountId = 2L, secondMinor = 1_000L))
    }
}
