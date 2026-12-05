package com.diniy.duit.domain.automation

import com.diniy.duit.core.currency.MyrFormatter
import java.security.MessageDigest

/**
 * Bank / e-wallet apps the notification listener may read.
 * [packageVerified]: the package ID was checked against its Google Play listing (2 Dec 2026).
 * [formatValidated]: real, sanitised notification samples were checked. Until then the provider shows as Beta
 * and nothing from it is ever recorded automatically.
 */
data class Provider(
    val key: String,
    val displayName: String,
    val packages: Set<String>,
    val packageVerified: Boolean = true,
    val formatValidated: Boolean = false
)

object Providers {
    val all = listOf(
        Provider("MAYBANK_MAE", "MAE by Maybank2u", setOf("com.maybank2u.life")),
        Provider("CIMB_OCTO", "CIMB OCTO MY", setOf("com.cimb.cimbocto")),
        Provider("RHB", "RHB Mobile Banking", setOf("com.rhbgroup.rhbmobilebanking")),
        Provider("PUBLIC_BANK", "MyPB by Public Bank", setOf("com.pbb.mypb")),
        Provider("HONG_LEONG", "HLB Connect", setOf("my.com.hongleongconnect.mobileconnect")),
        Provider("BANK_ISLAM", "Bank Islam (BIMB Mobile)", setOf("com.bankislam.bimbmobile")),
        Provider("GXBANK", "GXBank", setOf("my.com.gxbank.app")),
        Provider("AEON_BANK", "AEON Bank", setOf("com.personal.adb")),
        Provider("BOOST_BANK", "Boost Bank", setOf("co.myboostbank.boostberhad")),
        Provider("TNG", "Touch 'n Go eWallet", setOf("my.com.tngdigital.ewallet")),
        Provider("GRABPAY", "GrabPay (Grab)", setOf("com.grabtaxi.passenger")),
        Provider("SHOPEEPAY", "ShopeePay", setOf("com.shopeepay.my", "com.shopee.my")),
        Provider("BOOST", "Boost", setOf("my.com.myboost"))
    )
    private val byPackage = all.flatMap { p -> p.packages.map { it to p } }.toMap()
    fun forPackage(pkg: String): Provider? = byPackage[pkg]
    fun forKey(key: String): Provider? = all.firstOrNull { it.key == key }
}

enum class Direction { EXPENSE, INCOME }

/** What kind of money movement it is. Only PAYMENT may ever be recorded automatically. */
enum class Kind(val direction: Direction, val label: String) {
    PAYMENT(Direction.EXPENSE, "Payment"),
    INCOME(Direction.INCOME, "Money in"),
    REFUND(Direction.INCOME, "Refund"),
    TRANSFER_OUT(Direction.EXPENSE, "Transfer out"),
    TRANSFER_IN(Direction.INCOME, "Transfer in")
}

data class ParsedNotification(
    val providerKey: String,
    val kind: Kind,
    val amountSen: Long,
    val merchant: String,
    val confidence: Int
) {
    val direction: Direction get() = kind.direction
}

/**
 * Local, rule-based parser. Never returns anything for OTP / TAC / password style messages, and returns null
 * whenever the amount or the direction is unclear (uncertain text is ignored, never guessed).
 */
object NotificationParser {
    private val sensitive = Regex("""(?i)\b(otp|tac|one[- ]?time|password|kata laluan|pin|verification code|kod pengesahan|secure2u|approve|approval|authori[sz]ed?|sahkan|msos|3ds|passcode|cvv|cvc|login|log masuk)\b""")
    private val amountRx = Regex("""(?i)(?:RM|MYR)\s?(\d{1,3}(?:,\d{3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""")
    private val failedRx = Regex("""(?i)\b(failed|unsuccessful|declined|rejected|reversed|reversal|cancell?ed|insufficient|tidak berjaya|gagal|ditolak|dibatalkan|batal|unauthori[sz]ed|expired|pending|void)\b""")
    private val promoRx = Regex("""(?i)\b(promo(?:tion)?|voucher|up to|deals?|offer|win|giveaway|stand a chance|limited time|sale)\b""")
    private val refundRx = Regex("""(?i)\b(refund(?:ed)?|bayaran balik|pemulangan|dikembalikan)\b""")
    private val transferOutRx = Regex("""(?i)\b(transferred to|transfer(?:red)? (?:of )?(?:RM\s?[\d,.]+ )?to|sent to|duitnow (?:transfer )?to|pindahan (?:dana )?ke|dipindahkan ke)\b""")
    private val transferInRx = Regex("""(?i)\b(received (?:RM[\d,.]+ )?from|transfer(?:red)? from|duitnow (?:transfer )?from|terima(?:\s+RM[\d,.]+)? daripada|menerima)\b""")
    private val incomeRx = Regex("""(?i)\b(received|receive|credited|credit of|refund(?:ed)?|cashback|deposit(?:ed)?|transfer(?:red)? in|terima|diterima|masuk|dikreditkan)\b""")
    private val expenseRx = Regex("""(?i)\b(paid|payment|spent|debited|purchase|deducted|charged|transferred to|sent|pay(?:ing)?|bayar(?:an)?|pembayaran|dibayar|didebit|belanja)\b""")
    private val merchantRx = Regex("""(?i)\b(?:at|to|from|kepada|di|daripada)\s+([A-Za-z0-9&'@.\- ]{2,40}?)(?=\s+(?:on|for|via|using|with|pada|ref|is|has|was|berjaya|successful)\b|[.,!]|\s*$)""")

    fun parse(packageName: String, title: String?, text: String?): ParsedNotification? {
        val provider = Providers.forPackage(packageName) ?: return null
        val body = listOfNotNull(title, text).joinToString(". ").replace('\n', ' ').trim()
        if (body.isEmpty() || sensitive.containsMatchIn(body)) return null
        val amounts = amountRx.findAll(body).mapNotNull { MyrFormatter.parseToSen(it.groupValues[1]) }.filter { it > 0 }.toList()
        if (amounts.isEmpty()) return null
        if (failedRx.containsMatchIn(body) || promoRx.containsMatchIn(body)) return null
        val kind = when {
            refundRx.containsMatchIn(body) -> Kind.REFUND
            transferOutRx.containsMatchIn(body) && !transferInRx.containsMatchIn(body) -> Kind.TRANSFER_OUT
            transferInRx.containsMatchIn(body) && !transferOutRx.containsMatchIn(body) -> Kind.TRANSFER_IN
            else -> {
                val isIncome = incomeRx.containsMatchIn(body)
                val isExpense = expenseRx.containsMatchIn(body)
                when {
                    isIncome && !isExpense -> Kind.INCOME
                    isExpense && !isIncome -> Kind.PAYMENT
                    else -> return null
                }
            }
        }
        val merchant = merchantRx.find(body)?.groupValues?.get(1)?.trim()?.takeIf { amountRx.find(it) == null }.orEmpty()
        var confidence = 50
        if (provider.formatValidated) confidence += 20
        if (merchant.isNotEmpty()) confidence += 15
        if (amounts.distinct().size == 1) confidence += 15 else confidence -= 20
        if (kind != Kind.PAYMENT && kind != Kind.INCOME) confidence -= 10
        return ParsedNotification(provider.key, kind, amounts.first(), merchant, confidence.coerceIn(0, 100))
    }

    /** Same provider, amount, direction and merchant within the same minute = the same money movement. */
    fun fingerprint(p: ParsedNotification, postedAtEpochMs: Long): String {
        val key = "${p.providerKey}|${p.kind.direction}|${p.amountSen}|${p.merchant.lowercase()}|${postedAtEpochMs / 60_000}"
        return MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}

/** Recording behaviour chosen by the user. Default is OFF: nothing is read until the user opts in. */
enum class AutomationMode(val label: String, val description: String) {
    OFF("Manual", "Notifications are not read. You record everything yourself."),
    SUGGEST("Smart Suggestion", "Detected payments wait in Payments to Review for you to accept."),
    AUTO("Automatic", "Confident matches with a saved rule are recorded for you. Everything else waits in Payments to Review.")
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
