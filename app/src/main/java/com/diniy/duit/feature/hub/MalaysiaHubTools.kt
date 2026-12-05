package com.diniy.duit.feature.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticMoneyField
import com.diniy.duit.domain.hub.MalaysiaStatutory
import com.diniy.duit.domain.hub.PtptnCalculator

internal fun LazyListScope.mtdTool() = item(key = "mtd") {
    var gross by rememberSaveable { mutableStateOf("") }
    var epf by rememberSaveable { mutableStateOf("") }
    var month by rememberSaveable { mutableStateOf("1") }
    var ytdGross by rememberSaveable { mutableStateOf("") }
    var ytdEpf by rememberSaveable { mutableStateOf("") }
    var ytdPaid by rememberSaveable { mutableStateOf("") }
    var ytdZakat by rememberSaveable { mutableStateOf("") }
    var children by rememberSaveable { mutableStateOf("0") }
    var category by rememberSaveable { mutableStateOf(MalaysiaStatutory.MtdCategory.SINGLE_OR_SPOUSE_WORKING.name) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(gross, { gross = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_this_month_s_gross_pay_1ea0))
            PrismaticMoneyField(epf, { epf = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_this_month_s_epf_your_share_f543), supportingText = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_leave_empty_to_use_11_64c7))
            CountField(month, { month = it }, "Month of the year (1-12)", "")
            MalaysiaStatutory.MtdCategory.entries.forEach { c ->
                PrismaticButton(text = c.label, onClick = { category = c.name }, modifier = Modifier.fillMaxWidth(),
                    variant = if (category == c.name) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
            }
            CountField(children, { children = it }, "Children under 18", "")
        }
        val m = int(month, 1..12)
        if (m != null && m > 1) InputsCard {
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_year_to_date_before_this_month_from_))
            PrismaticMoneyField(ytdGross, { ytdGross = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_gross_pay_so_far_417a))
            PrismaticMoneyField(ytdEpf, { ytdEpf = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_epf_so_far_3e23))
            PrismaticMoneyField(ytdPaid, { ytdPaid = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_pcb_already_deducted_6868))
            PrismaticMoneyField(ytdZakat, { ytdZakat = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_zakat_paid_through_payroll_2f93))
        }
        val g = sen(gross)
        val kids = int(children, 0..20)
        if (g == null || m == null || kids == null) NeedInput() else {
            val epfSen = sen(epf) ?: MalaysiaStatutory.epf(g).employeeSen
            val r = MalaysiaStatutory.mtd(
                g, epfSen, 12 - m, sen(ytdGross) ?: 0, sen(ytdEpf) ?: 0, sen(ytdPaid) ?: 0, sen(ytdZakat) ?: 0,
                MalaysiaStatutory.MtdCategory.valueOf(category), kids
            )
            ResultCard(
                "PCB this month ${rmMasked(r.mtdSen)}",
                listOf("Projected chargeable income" to rmMasked(r.chargeableEstimateSen), "Months left after this" to (12 - m).toString()),
                note = (if (r.belowMinimum) "Below RM10, so no PCB is deducted this month. " else "") +
                    "LHDN computerised MTD formula, YA 2025 bands. Bonus, allowances in kind and extra reliefs are not included; e-PCB is the official check."
            )
        }
    }
}

internal fun LazyListScope.roadTaxTool() = item(key = "roadtax") {
    var cc by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard { CountField(cc, { cc = it }, "Engine capacity", "cc") }
        val c = int(cc, 1..9_999)
        if (c == null) NeedInput() else {
            ResultCard(
                "Road tax ${rmMasked(MalaysiaStatutory.roadTaxPeninsularSaloon(c))} / year",
                listOf("Engine" to "$c cc", "Region" to "Peninsular Malaysia"),
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_private_petrol_diesel_saloon_o_36f6)
            )
        }
    }
}

internal fun LazyListScope.ptptnTool() = item(key = "ptptn") {
    var balance by rememberSaveable { mutableStateOf("") }
    var ujrah by rememberSaveable { mutableStateOf("1") }
    var monthly by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            PrismaticMoneyField(balance, { balance = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_outstanding_balance_e9fd))
            PercentField(ujrah, { ujrah = it }, "Ujrah per year")
            PrismaticMoneyField(monthly, { monthly = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_monthly_repayment_f874))
        }
        val b = sen(balance)
        val u = bps(ujrah)
        val p = sen(monthly)
        if (b == null || u == null || p == null) NeedInput() else {
            val r = PtptnCalculator.payoff(b, u, p)
            ResultCard(
                r.months?.let { "Settled in ${duration(it)}" } ?: "Not settled in 50 years",
                listOf("Ujrah paid" to rmMasked(r.totalUjrahSen)),
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_ujrah_is_applied_once_a_year_o_f1fb)
            )
        }
    }
}
