package com.diniy.duit.domain.automation

import com.diniy.duit.core.currency.MyrFormatter
import java.security.MessageDigest

/**
 * Bank / e-wallet providers the notification listener may read. [formatValidated] stays false until real
 * notification samples for that app have been checked; the UI shows such providers as "Beta".
 */
data class Provider(val key: String, val displayName: String, val packages: Set<String>, val formatValidated: Boolean = false)

object Providers {
    // shortcut: package names below are best-known public IDs, not yet confirmed on device; add/verify when samples exist.
    val all = listOf(
        Provider("MAYBANK_MAE", "Maybank MAE", setOf("com.maybank2u.life")),
        Provider("TNG", "Touch 'n Go eWallet", setOf("my.com.tngdigital.ewallet")),
        Provider("GRABPAY", "GrabPay", setOf("com.grabtaxi.passenger")),
        Provider("SHOPEEPAY", "ShopeePay", setOf("com.shopee.my")),
        Provider("BOOST", "Boost", setOf("my.com.myboost")),
        Provider("CIMB_OCTO", "CIMB OCTO", setOf("com.cimb.cimbocto")),
        Provider("RHB", "RHB", setOf("com.rhbgroup.rhbmobilebanking")),
        Provider("PUBLIC_BANK", "Public Bank", setOf("com.pbb.mypb")),
        Provider("HONG_LEONG", "Hong Leong Bank", setOf("my.com.hongleongconnect.mobileconnect")),
        Provider("BANK_ISLAM", "Bank Islam", setOf("com.bankislam.go")),
        Provider("GXBANK", "GXBank", setOf("my.com.gxbank.app")),
        Provider("AEON_BANK", "AEON Bank", setOf("my.com.aeonbank.app")),
        Provider("BOOST_BANK", "Boost Bank", setOf("my.com.boostbank.app"))
    )
    private val byPackage = all.flatMap { p -> p.packages.map { it to p } }.toMap()
    fun forPackage(pkg: String): Provider? = byPackage[pkg]
    fun forKey(key: String): Provider? = all.firstOrNull { it.key == key }
}

enum class Direction { EXPENSE, INCOME }

data class ParsedNotification(
    val providerKey: String,
    val direction: Direction,
    val amountSen: Long,
    val merchant: String,
    val confidence: Int
)

/**
 * Local, rule-based parser. Never returns anything for OTP / TAC / password style messages, and returns null
 * whenever the amount or the direction is unclear (uncertain text is ignored, never guessed).
 */
object NotificationParser {
    private val sensitive = Regex("""(?i)\b(otp|tac|one[- ]?time|password|kata laluan|pin|verification code|kod pengesahan|secure2u|approve|login|log masuk)\b""")
    private val amountRx = Regex("""(?i)(?:RM|MYR)\s?(\d{1,3}(?:,\d{3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""")
    private val incomeRx = Regex("""(?i)\b(received|receive|credited|credit of|refund(?:ed)?|cashback|deposit(?:ed)?|transfer(?:red)? in|terima|diterima|masuk|dikreditkan)\b""")
    private val expenseRx = Regex("""(?i)\b(paid|payment|spent|debited|purchase|deducted|charged|transferred to|sent|pay(?:ing)?|bayar(?:an)?|pembayaran|dibayar|didebit|belanja)\b""")
    private val merchantRx = Regex("""(?i)\b(?:at|to|from|kepada|di|daripada)\s+([A-Za-z0-9&'@.\- ]{2,40}?)(?=\s+(?:on|for|via|using|with|pada|ref|is|has)\b|[.,!]|\s*$)""")

    fun parse(packageName: String, title: String?, text: String?): ParsedNotification? {
        val provider = Providers.forPackage(packageName) ?: return null
        val body = listOfNotNull(title, text).joinToString(". ").replace('\n', ' ').trim()
        if (body.isEmpty() || sensitive.containsMatchIn(body)) return null
        val amounts = amountRx.findAll(body).mapNotNull { MyrFormatter.parseToSen(it.groupValues[1]) }.filter { it > 0 }.toList()
        if (amounts.isEmpty()) return null
        val isIncome = incomeRx.containsMatchIn(body)
        val isExpense = expenseRx.containsMatchIn(body)
        val direction = when {
            isIncome && !isExpense -> Direction.INCOME
            isExpense && !isIncome -> Direction.EXPENSE
            else -> return null
        }
        val merchant = merchantRx.find(body)?.groupValues?.get(1)?.trim()?.takeIf { amountRx.find(it) == null }.orEmpty()
        var confidence = 50
        if (provider.formatValidated) confidence += 20
        if (merchant.isNotEmpty()) confidence += 15
        if (amounts.distinct().size == 1) confidence += 15 else confidence -= 20
        return ParsedNotification(provider.key, direction, amounts.first(), merchant, confidence.coerceIn(0, 100))
    }

    /** Same provider, amount, direction and merchant within the same minute = the same money movement. */
    fun fingerprint(p: ParsedNotification, postedAtEpochMs: Long): String {
        val key = "${p.providerKey}|${p.direction}|${p.amountSen}|${p.merchant.lowercase()}|${postedAtEpochMs / 60_000}"
        return MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}

/** Recording behaviour chosen by the user. Default is OFF: nothing is read until the user opts in. */
enum class AutomationMode(val label: String, val description: String) {
    OFF("Manual", "Notifications are not read. You record everything yourself."),
    SUGGEST("Smart Suggestion", "Detected payments wait in the Automation Inbox for you to accept."),
    AUTO("Automatic", "Confident matches with a saved rule are recorded for you. Everything else waits in the Inbox.")
}

/** Merchant -> category suggestion. User rules beat learned rules; built-in keywords are the fallback. */
object MerchantCategorizer {
    data class Rule(val matchText: String, val categoryId: Long?, val walletId: Long?, val isUser: Boolean)

    private val keywordCategories = listOf(
        "Food & Dining" to listOf("mcd", "mcdonald", "kfc", "grabfood", "foodpanda", "starbucks", "zus", "tealive", "restoran", "mamak", "nasi", "pizza", "domino", "subway", "secret recipe", "texas"),
        "Groceries" to listOf("lotus", "mydin", "aeon", "jaya grocer", "speedmart", "giant", "econsave", "village grocer", "family mart", "familymart", "7-eleven", "7 eleven", "kk mart"),
        "Transport" to listOf("grab", "petronas", "shell", "petron", "caltex", "bhpetrol", "plus", "toll", "rapid", "mrt", "lrt", "ktm", "parking", "airasia ride"),
        "Bills & Utilities" to listOf("tnb", "tenaga", "air selangor", "syabas", "unifi", "tm ", "maxis", "celcom", "digi", "u mobile", "yes ", "astro", "indah water", "iwk"),
        "Shopping" to listOf("shopee", "lazada", "zalora", "uniqlo", "ikea", "mr diy", "mr. diy", "watsons", "guardian", "decathlon"),
        "Health" to listOf("clinic", "klinik", "hospital", "pharmacy", "farmasi", "caring", "alpro")
    )

    fun normalize(merchant: String): String = merchant.lowercase().replace(Regex("""\s+"""), " ").trim().take(32)

    fun ruleFor(merchant: String, rules: List<Rule>): Rule? {
        val m = normalize(merchant)
        if (m.isEmpty()) return null
        return rules.filter { it.matchText.isNotEmpty() && m.contains(it.matchText) }
            .sortedWith(compareByDescending<Rule> { it.isUser }.thenByDescending { it.matchText.length })
            .firstOrNull()
    }

    /** Built-in category NAME for a merchant, or null. */
    fun keywordCategory(merchant: String): String? {
        val m = " ${normalize(merchant)} "
        return keywordCategories.firstOrNull { (_, keys) -> keys.any { m.contains(it) } }?.first
    }
}
