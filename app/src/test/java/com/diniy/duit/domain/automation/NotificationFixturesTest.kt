package com.diniy.duit.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regression fixtures. These are SYNTHETIC messages written in the style of Malaysian bank and e-wallet alerts
 * (no real customer data). They pin parser behaviour; they do not prove a provider's real format, which is why
 * every provider stays formatValidated = false until sanitised real samples are added here.
 */
class NotificationFixturesTest {
    private data class Case(val pkg: String, val title: String?, val text: String, val kind: Kind?, val sen: Long = 0, val merchant: String? = null)

    private val cases = listOf(
        Case("my.com.tngdigital.ewallet", "Payment Successful", "You have paid RM8.90 to FamilyMart Kepong.", Kind.PAYMENT, 890, "FamilyMart Kepong"),
        Case("my.com.tngdigital.ewallet", null, "You've received RM50.00 from ALI BIN ABU.", Kind.TRANSFER_IN, 5_000, "ALI BIN ABU"),
        Case("my.com.tngdigital.ewallet", null, "Refund of RM12.00 for your order at Lazada has been credited.", Kind.REFUND, 1_200),
        Case("my.com.tngdigital.ewallet", null, "Your payment of RM10.00 has failed. Please try again.", null),
        Case("my.com.tngdigital.ewallet", null, "Stand a chance to win RM1,000 cashback this weekend!", null),
        Case("com.maybank2u.life", "DuitNow", "You have transferred RM200.00 to SITI AMINAH via DuitNow.", Kind.TRANSFER_OUT, 20_000, "SITI AMINAH"),
        Case("com.maybank2u.life", null, "Your Secure2u approval is required for RM300.00", null),
        Case("com.maybank2u.life", null, "Your TAC is 123456 for a transfer of RM300.00", null),
        Case("com.cimb.cimbocto", null, "Card purchase RM45.60 at SHELL BANGSAR was successful.", Kind.PAYMENT, 4_560, "SHELL BANGSAR"),
        Case("my.com.gxbank.app", null, "Salary of RM3,500.00 has been credited to your account.", Kind.INCOME, 350_000),
        Case("com.grabtaxi.passenger", "GrabPay", "You paid RM15.20 at GrabFood - Nasi Kandar Pelita.", Kind.PAYMENT, 1_520),
        Case("com.shopeepay.my", null, "Pembayaran RM25.00 kepada Mydin berjaya.", Kind.PAYMENT, 2_500, "Mydin"),
        Case("com.shopeepay.my", null, "Transaksi RM25.00 tidak berjaya.", null),
        Case("com.maybank2u.life", null, "MSOS code 998877 for RM250.00 purchase.", null),
        Case("com.maybank2u.life", null, "3DS passcode 123456 to authorise RM88.00.", null),
        Case("com.cimb.cimbocto", null, "Approval required for RM450.00. Sahkan transaksi.", null),
        Case("com.cimb.cimbocto", null, "Pembayaran RM40.00 dibatalkan (batal).", null),
        Case("com.cimb.cimbocto", null, "Unauthorized purchase RM99.00 void / expired pending.", null),
        Case("my.com.myboost", null, "You received RM5.00 cashback.", Kind.INCOME, 500),
        Case("com.whatsapp", null, "You paid RM5.00 to Ali", null)
    )

    @Test fun fixturesParseAsExpected() {
        cases.forEach { c ->
            val p = NotificationParser.parse(c.pkg, c.title, c.text)
            if (c.kind == null) {
                assertNull("should ignore: ${c.text}", p)
            } else {
                requireNotNull(p) { "should parse: ${c.text}" }
                assertEquals(c.text, c.kind, p.kind)
                assertEquals(c.text, c.sen, p.amountSen)
                c.merchant?.let { assertEquals(c.text, it, p.merchant) }
            }
        }
    }

    @Test fun everyProviderIsBetaUntilRealSamplesExist() {
        Providers.all.forEach { assertEquals(it.displayName, false, it.formatValidated) }
        assertEquals(Providers.all.flatMap { it.packages }.size, Providers.all.flatMap { it.packages }.toSet().size)
    }
}
