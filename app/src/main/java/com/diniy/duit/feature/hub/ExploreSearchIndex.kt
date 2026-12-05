package com.diniy.duit.feature.hub

import android.content.Context
import com.diniy.duit.R
import com.diniy.duit.core.locale.ModelText

/**
 * Primary top-level Explore buckets displayed on the Personal Explore landing screen.
 * Keeps discovery simple (4 clear destinations instead of a dense 35-row vertical wall).
 */
enum class ExploreGroup(
    val titleRes: Int,
    val subtitleRes: Int
) {
    MANAGE(
        titleRes = R.string.ex_group_manage,
        subtitleRes = R.string.ex_group_manage_sub
    ),
    UNDERSTAND(
        titleRes = R.string.ex_group_understand,
        subtitleRes = R.string.ex_group_understand_sub
    ),
    AUTOMATE(
        titleRes = R.string.ex_group_automate,
        subtitleRes = R.string.ex_group_automate_sub
    ),
    MORE_TOOLS(
        titleRes = R.string.ex_group_more,
        subtitleRes = R.string.ex_group_more_sub
    )
}

/**
 * Secondary sub-groups nested cleanly inside [ExploreGroup.MORE_TOOLS].
 */
enum class MoreToolsSubgroup(
    val titleRes: Int
) {
    MALAYSIAN_FINANCE(R.string.ex_sub_malaysian),
    CALCULATORS(R.string.ex_sub_calculators),
    BUSINESS_FAMILY_LIFE(R.string.ex_sub_business_family)
}

val HubTool.exploreGroup: ExploreGroup
    get() = when (this) {
        HubTool.BUDGETS,
        HubTool.SAVINGS_GOALS,
        HubTool.COMMITMENTS,
        HubTool.DEBT_DASHBOARD,
        HubTool.EMERGENCY_FUND,
        HubTool.CARDS -> ExploreGroup.MANAGE

        HubTool.INSIGHTS_OVERVIEW,
        HubTool.HEALTH,
        HubTool.MONTHLY_REPLAY,
        HubTool.ASSISTANT,
        HubTool.NET_WORTH,
        HubTool.FINANCIAL_FREEDOM -> ExploreGroup.UNDERSTAND

        HubTool.AUTOMATION,
        HubTool.SCAN_RECEIPT,
        HubTool.RECEIPT_VAULT,
        HubTool.IMPORT_CSV,
        HubTool.AUTO_BACKUP,
        HubTool.DEVICE_SYNC -> ExploreGroup.AUTOMATE

        HubTool.TAX_POCKET,
        HubTool.SALARY,
        HubTool.MTD,
        HubTool.INCOME_TAX,
        HubTool.PTPTN,
        HubTool.ROAD_TAX,
        HubTool.ZAKAT,
        HubTool.AFFORDABILITY,
        HubTool.HOUSING_LOAN,
        HubTool.CAR_LOAN,
        HubTool.DEBT_PAYOFF,
        HubTool.BILL_SPLIT,
        HubTool.BUSINESS,
        HubTool.SHARED_FINANCE,
        HubTool.LIFE,
        HubTool.LIFE_GOALS,
        HubTool.MONEY_CALENDAR -> ExploreGroup.MORE_TOOLS
    }

val HubTool.moreToolsSubgroup: MoreToolsSubgroup?
    get() = when (this) {
        HubTool.TAX_POCKET,
        HubTool.SALARY,
        HubTool.MTD,
        HubTool.INCOME_TAX,
        HubTool.PTPTN,
        HubTool.ROAD_TAX,
        HubTool.ZAKAT -> MoreToolsSubgroup.MALAYSIAN_FINANCE

        HubTool.AFFORDABILITY,
        HubTool.HOUSING_LOAN,
        HubTool.CAR_LOAN,
        HubTool.DEBT_PAYOFF,
        HubTool.BILL_SPLIT -> MoreToolsSubgroup.CALCULATORS

        HubTool.BUSINESS,
        HubTool.SHARED_FINANCE,
        HubTool.LIFE,
        HubTool.LIFE_GOALS,
        HubTool.MONEY_CALENDAR -> MoreToolsSubgroup.BUSINESS_FAMILY_LIFE

        else -> null
    }

/**
 * Bilingual EN/BM synonym index for Explore universal search.
 * Maps everyday user vocabulary (e.g. "Gaji", "Hutang", "Simpan duit", "KWSP", "Auto record",
 * "Kad bank", "Resit", "Mampu beli") to canonical [HubTool] destinations without exposing any
 * developer or owner-only diagnostics.
 */
object ExploreSearchIndex {

    private val keywordsByTool: Map<HubTool, List<String>> = mapOf(
        HubTool.BUDGETS to listOf(
            "budget", "bajet", "limit", "had", "spending limit", "had belanja",
            "50/30/20", "50 30 20", "gaji", "salary", "payday", "category limit"
        ),
        HubTool.SAVINGS_GOALS to listOf(
            "save", "saving", "savings", "simpan", "simpanan", "simpan duit",
            "tabung", "goal", "matlamat", "vault", "peti simpanan", "target"
        ),
        HubTool.COMMITMENTS to listOf(
            "bill", "bills", "bil", "commitment", "commitments", "komitmen",
            "rent", "sewa", "subscription", "langganan", "monthly payment",
            "bayaran bulanan", "recurring", "berulang", "tnb", "unifi", "wifi",
            "insurance", "insurans", "paylater", "bnpl", "ansuran", "utilities"
        ),
        HubTool.CARDS to listOf(
            "card", "cards", "kad", "kad bank", "bank card", "credit card",
            "kad kredit", "debit", "debit card", "kad debit", "prepaid",
            "prabayar", "cashback", "pulangan tunai", "points", "limit", "statement"
        ),
        HubTool.DEBT_DASHBOARD to listOf(
            "debt", "debts", "hutang", "pinjaman", "borrow", "lend", "pinjam",
            "paylater", "bnpl", "atome", "spaylater", "grab paylater",
            "ansuran", "installment", "credit owed"
        ),
        HubTool.EMERGENCY_FUND to listOf(
            "emergency", "emergency fund", "kecemasan", "dana kecemasan",
            "simpan duit", "tabung kecemasan", "buffer", "3 months", "6 months"
        ),
        HubTool.AUTOMATION to listOf(
            "auto", "automatic", "automatik", "auto record", "auto track",
            "tracking", "penjejakan", "notification", "notifikasi", "alert",
            "inbox", "review", "semak", "bayaran untuk disemak", "payments to review",
            "rule", "rules", "peraturan", "bank alert", "ewallet", "maybank", "tng"
        ),
        HubTool.SCAN_RECEIPT to listOf(
            "receipt", "resit", "scan", "imbas", "ocr", "camera", "kamera",
            "photo", "gambar", "auto record"
        ),
        HubTool.RECEIPT_VAULT to listOf(
            "receipt", "resit", "vault", "peti resit", "saved receipt", "archive",
            "tax relief", "pelepasan cukai", "bukti"
        ),
        HubTool.IMPORT_CSV to listOf(
            "import", "statement", "penyata", "bank statement", "penyata bank",
            "csv", "excel", "xlsx", "pdf", "upload", "muat naik", "duplicate"
        ),
        HubTool.MONEY_CALENDAR to listOf(
            "calendar", "kalendar", "schedule", "jadual", "due date", "tarikh akhir",
            "bil", "bill", "reminder", "peringatan", "timeline"
        ),
        HubTool.AUTO_BACKUP to listOf(
            "backup", "sandaran", "restore", "pulih", "drive", "google drive",
            "encrypted", "tersulit", "duitbackup", "safe copy"
        ),
        HubTool.DEVICE_SYNC to listOf(
            "sync", "segerak", "device sync", "duitsync", "multiple phones",
            "dua telefon", "merge", "folder"
        ),
        HubTool.INSIGHTS_OVERVIEW to listOf(
            "insight", "insights", "wawasan", "spending", "belanja", "trend",
            "personality", "breakdown", "pecahan", "chart", "graf", "report"
        ),
        HubTool.HEALTH to listOf(
            "health", "kesihatan", "money health", "kesihatan wang", "score",
            "skor", "forecast", "ramalan", "future balance", "baki masa hadapan",
            "30 day", "30 hari", "subscription", "langganan", "unusual", "anomaly"
        ),
        HubTool.ASSISTANT to listOf(
            "assistant", "pembantu", "ask", "tanya", "question", "soalan",
            "help", "coach", "summary", "ringkasan"
        ),
        HubTool.MONTHLY_REPLAY to listOf(
            "replay", "recap", "ulang tayang", "ringkasan", "report", "reports",
            "laporan", "pdf", "excel", "monthly", "bulanan", "yearly", "tahunan",
            "weekly", "mingguan", "penyata", "export"
        ),
        HubTool.NET_WORTH to listOf(
            "net worth", "nilai bersih", "asset", "assets", "aset", "liability",
            "liabilities", "liabiliti", "kwsp", "epf", "asb", "asm",
            "tabung haji", "th", "prs", "invest", "investment", "pelaburan",
            "dividend", "dividen", "xirr", "annual return", "pulangan tahunan",
            "property", "hartanah", "gold", "emas", "unit trust"
        ),
        HubTool.FINANCIAL_FREEDOM to listOf(
            "freedom", "kebebasan", "fire", "retire", "retirement", "persaraan",
            "fi number", "bersara", "investment", "pelaburan"
        ),
        HubTool.DEBT_PAYOFF to listOf(
            "debt", "hutang", "snowball", "avalanche", "payoff", "pelunasan",
            "loan", "pinjaman", "interest", "faedah"
        ),
        HubTool.HOUSING_LOAN to listOf(
            "housing", "house", "rumah", "mortgage", "gadai janji", "pinjaman rumah",
            "personal loan", "pinjaman peribadi", "loan", "pinjaman", "instalment", "ansuran"
        ),
        HubTool.CAR_LOAN to listOf(
            "car", "kereta", "hire purchase", "sewa beli", "pinjaman kereta",
            "flat rate", "kadar rata", "loan", "pinjaman", "instalment", "ansuran"
        ),
        HubTool.AFFORDABILITY to listOf(
            "afford", "affordability", "mampu", "mampu beli", "mampukah",
            "dsr", "loan limit", "had pinjaman", "how much can i borrow"
        ),
        HubTool.TAX_POCKET to listOf(
            "tax", "cukai", "lhdn", "tax relief", "pelepasan cukai", "tax pocket",
            "poket cukai", "resit", "receipt", "lifestyle", "ya"
        ),
        HubTool.SALARY to listOf(
            "salary", "gaji", "pay", "payday", "take home", "gaji bersih",
            "pendapatan", "epf", "kwsp", "socso", "perkeso", "eis", "sip", "pcb", "mtd",
            "komisen", "commission", "payslip"
        ),
        HubTool.MTD to listOf(
            "pcb", "mtd", "potongan cukai bulanan", "lhdn", "tax", "cukai",
            "salary", "gaji", "ytd", "ea form"
        ),
        HubTool.INCOME_TAX to listOf(
            "income tax", "cukai pendapatan", "lhdn", "tax", "cukai", "rebate",
            "rebat", "relief", "pelepasan", "gaji", "salary", "ya 2025"
        ),
        HubTool.PTPTN to listOf(
            "ptptn", "study loan", "pinjaman pelajaran", "ujrah", "hutang", "debt"
        ),
        HubTool.ROAD_TAX to listOf(
            "road tax", "roadtax", "cukai jalan", "jpj", "car", "kereta", "cc", "lkm"
        ),
        HubTool.ZAKAT to listOf(
            "zakat", "nisab", "emas", "gold", "2.5%", "zakat pendapatan", "zakat simpanan"
        ),
        HubTool.BUSINESS to listOf(
            "business", "bisnes", "perniagaan", "sme", "kedai", "shop",
            "invoice", "invois", "quotation", "sebut harga", "inventory", "stok",
            "customer", "pelanggan", "supplier", "pembekal", "profit", "loss",
            "untung", "rugi", "p&l", "sales", "jualan", "receivable", "payable"
        ),
        HubTool.SHARED_FINANCE to listOf(
            "shared", "kongsi", "family", "keluarga", "couple", "pasangan",
            "spouse", "suami", "isteri", "housemate", "rakan serumah", "split",
            "bahagi", "invite", "jemputan"
        ),
        HubTool.LIFE to listOf(
            "life", "kehidupan", "family", "keluarga", "wishlist", "senarai hajat",
            "event", "acara", "group", "kumpulan", "no spend", "journal", "jurnal"
        ),
        HubTool.LIFE_GOALS to listOf(
            "raya", "aidilfitri", "wedding", "kahwin", "perkahwinan", "haji",
            "umrah", "life event", "acara besar", "simpan duit", "tabung"
        ),
        HubTool.BILL_SPLIT to listOf(
            "split", "bill split", "kongsi bil", "bahagi bil", "makan",
            "sst", "service charge", "caj perkhidmatan", "bil", "bill", "kawan"
        )
    )

    fun keywordsFor(tool: HubTool): List<String> = keywordsByTool[tool].orEmpty()

    /**
     * Searches [availableTools] using Android string localization (`ModelText` + resources).
     */
    fun search(
        query: String,
        availableTools: List<HubTool>,
        context: Context
    ): List<HubTool> = search(
        query = query,
        availableTools = availableTools,
        localizedText = { tool ->
            val title = ModelText.get(context, tool.title)
            val subtitle = ModelText.get(context, tool.subtitle)
            val group = context.getString(tool.exploreGroup.titleRes)
            title to "$subtitle $group"
        }
    )

    /**
     * Pure Kotlin overload for unit testing without Android Context.
     * Results are ranked descending by relevance score; ties preserve natural [HubTool] order.
     */
    fun search(
        query: String,
        availableTools: List<HubTool> = HubTool.entries,
        localizedText: (HubTool) -> Pair<String, String> = { it.title to it.subtitle }
    ): List<HubTool> {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return availableTools
        val tokens = normalizedQuery.split(" ").filter { it.isNotEmpty() }

        return availableTools
            .mapIndexedNotNull { index, tool ->
                val (localTitleRaw, localSubRaw) = localizedText(tool)
                val titleEn = normalize(tool.title)
                val subEn = normalize(tool.subtitle)
                val titleLoc = normalize(localTitleRaw)
                val subLoc = normalize(localSubRaw)
                val keywords = keywordsByTool[tool].orEmpty()

                val score = scoreMatch(
                    query = normalizedQuery,
                    tokens = tokens,
                    titles = listOf(titleEn, titleLoc).distinct(),
                    subtitles = listOf(subEn, subLoc).distinct(),
                    keywords = keywords
                )
                if (score > 0) Triple(score, index, tool) else null
            }
            .sortedWith(compareByDescending<Triple<Int, Int, HubTool>> { it.first }.thenBy { it.second })
            .map { it.third }
    }

    private fun scoreMatch(
        query: String,
        tokens: List<String>,
        titles: List<String>,
        subtitles: List<String>,
        keywords: List<String>
    ): Int {
        var score = 0
        for (title in titles) {
            if (title == query) score += 120
            else if (title.startsWith(query)) score += 80
            else if (title.contains(query)) score += 55
        }
        if (keywords.any { it == query }) score += 75
        else if (keywords.any { it.startsWith(query) }) score += 50
        else if (keywords.any { it.contains(query) || query.contains(it) }) score += 35

        for (sub in subtitles) {
            if (sub.contains(query)) score += 25
        }

        if (score == 0 && tokens.size > 1) {
            val haystack = (titles + subtitles + keywords).joinToString(" ")
            val matchedTokens = tokens.count { token -> haystack.contains(token) }
            if (matchedTokens == tokens.size) {
                score += 20 + tokens.size * 5
            }
        }
        return score
    }

    private fun normalize(raw: String): String =
        raw.lowercase().trim().replace(Regex("\\s+"), " ")
}
