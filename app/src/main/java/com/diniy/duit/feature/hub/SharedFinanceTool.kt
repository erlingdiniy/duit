package com.diniy.duit.feature.hub

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.FeatureFirstTimeGuideCard
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticMoneyField
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.model.AppSettingsSnapshot
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.sharedspace.MemberStatus
import com.diniy.duit.sharedspace.QrCodes
import com.diniy.duit.sharedspace.SharedExpense
import com.diniy.duit.sharedspace.ShortCode
import com.diniy.duit.sharedspace.SignedInvite
import com.diniy.duit.sharedspace.SpaceState
import com.diniy.duit.sharedspace.SpaceStore
import com.diniy.duit.sharedspace.personalShareSubmissionId
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shared Finance (Beta): shared expenses with people you trust, kept apart from your own ledger. Invites are
 * authenticated in person (QR + matching safety code); there is no duit. server.
 */
@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.sharedFinanceTool() = item(key = "sharedfinance") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableStateOf(0) }
    val spaces = remember(tick) { SpaceStore.list(context) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var mode by rememberSaveable { mutableStateOf("list") } // list, create, join
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var spaceName by rememberSaveable { mutableStateOf("") }
    var myName by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var invite by remember { mutableStateOf<SignedInvite?>(null) }
    var cameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    androidx.activity.compose.BackHandler(enabled = openId != null || mode != "list") {
        if (openId != null) {
            openId = null
            tick++
        } else {
            mode = "list"
            invite = null
        }
    }

    fun io(done: (Throwable?) -> Unit = {}, block: suspend () -> Unit) {
        busy = true
        scope.launch {
            val err = runCatching { withContext(Dispatchers.IO) { block() } }.exceptionOrNull()
            message = err?.message; busy = false; tick++; done(err)
        }
    }

    val createFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) io({ if (it == null) mode = "list" }) { openId = SpaceStore.create(context, spaceName, myName, uri).id }
    }
    val joinFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val scanned = invite
        io({ if (it == null) { mode = "list"; invite = null; code = "" } }) {
            // A typed code is looked up in the folder the joiner picked; a scanned QR already carries the invite.
            val inv = scanned ?: SpaceStore.lookupInvite(context, uri, code)
            openId = SpaceStore.join(context, inv, myName, uri).id
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val path = cameraFilePath ?: return@rememberLauncherForActivityResult
        cameraFilePath = null
        val f = File(path)
        val text = if (ok) runCatching { QrCodes.decode(f) }.getOrNull() else null
        f.delete() // the photo is only needed for decoding
        if (text == null) { if (ok) message = context.getString(com.diniy.duit.R.string.t_no_duit_invite_qr_found_hold_the_p_842c) ; return@rememberLauncherForActivityResult }
        runCatching { SignedInvite.fromQr(text, System.currentTimeMillis()) }.onSuccess { invite = it; message = null }.onFailure { message = it.message }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val open = openId?.let { id -> spaces.firstOrNull { it.id == id } }
        when {
            open != null -> SpaceScreen(open.id, onBack = { openId = null; tick++ })
            mode == "create" -> InputsCard {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_new_shared_space), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                PrismaticTextField(spaceName, { spaceName = it.take(40) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_space_name_e_g_rumah_trip_lang_2a79))
                PrismaticTextField(myName, { myName = it.take(40) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_your_name_in_this_space_b61f))
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_next_choose_a_folder_everyone_can_re))
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_choose_shared_folder), enabled = spaceName.isNotBlank() && myName.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth(), onClick = { createFolder.launch(null) })
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { mode = "list" })
            }
            mode == "join" -> InputsCard {
                val inv = invite
                Text(if (inv == null) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_join_a_shared_space_b02d) else "Join \"${inv.invite.spaceName}\"", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                if (inv == null) {
                    Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_stand_with_the_person_who_invited_yo))
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_scan_qr_with_camera), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                        runCatching { (context.applicationContext as DuitApplication).container.receiptFileStorage.createTempCameraTarget(context) }
                            .onSuccess { cameraFilePath = it.first.absolutePath; camera.launch(it.second) }.onFailure { message = context.getString(com.diniy.duit.R.string.t_camera_isn_t_available_7c0e) }
                    })
                    PrismaticTextField(code, { code = it.take(20) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_or_type_the_invite_code_e_g_ab_5387))
                }
                PrismaticTextField(myName, { myName = it.take(40) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_your_name_in_this_space_b61f))
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_then_choose_the_same_shared_folder_t))
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_choose_shared_folder_and_join),
                    enabled = !busy && myName.isNotBlank() && (inv != null || ShortCode.normalize(code).length == ShortCode.LENGTH),
                    modifier = Modifier.fillMaxWidth(), onClick = { joinFolder.launch(null) })
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { mode = "list"; invite = null })
            }
            else -> {
                spaces.forEach { s ->
                    HubRow(
                        s.name,
                        if (s.isAdmin) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_space_manage)
                        else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_space_member_as, s.myName)
                    ) { openId = s.id }
                }
                if (spaces.isEmpty()) {
                    FeatureFirstTimeGuideCard(
                        icon = Icons.Rounded.Group,
                        title = stringResource(R.string.guide_shared_title),
                        description = stringResource(R.string.guide_shared_desc),
                        highlights = listOf(
                            stringResource(R.string.guide_shared_h1),
                            stringResource(R.string.guide_shared_h2),
                            stringResource(R.string.guide_shared_h3)
                        ),
                        tone = CandyTone.Sky
                    )
                }
                InputsCard {
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_create_a_shared_space), modifier = Modifier.fillMaxWidth(), onClick = { mode = "create" })
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_join_with_an_invite), variant = PrismaticButtonVariant.Secondary, modifier = Modifier.fillMaxWidth(), onClick = { mode = "join" })
                }
            }
        }
        message?.let { Text(it, style = SpatialTheme.typography.supportingInfo, color = SpatialTheme.colors.primaryText) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@androidx.compose.runtime.Composable
private fun SpaceScreen(id: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as DuitApplication).container
    val scope = rememberCoroutineScope()
    val space = remember(id) { SpaceStore.get(context, id) }
    val allWallets by container.walletRepository.observeWallets().collectAsState(initial = emptyList())
    val activeWallets = remember(allWallets) { allWallets.filter { !it.isArchived } }
    val appSettings by container.userPreferencesRepository.observeAppSettings().collectAsState(initial = AppSettingsSnapshot())
    val personalTxs by container.transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    val recordedShareIds = remember(personalTxs) {
        personalTxs.mapNotNull { it.submissionId }.filter { it.startsWith("shared:") }.toSet()
    }
    var state by remember { mutableStateOf<SpaceState?>(null) }
    var tick by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showInvite by remember { mutableStateOf<SignedInvite?>(null) }
    var confirmRevoke by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<String?>(null) } // entry key, or "leave"
    var walletShareExpense by remember { mutableStateOf<SharedExpense?>(null) }
    var selectedWalletId by remember { mutableStateOf<Long?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var split by remember { mutableStateOf<Set<String>?>(null) }

    LaunchedEffect(id, tick) {
        busy = true
        runCatching { withContext(Dispatchers.IO) { SpaceStore.refresh(context, id) } }.onSuccess { state = it }.onFailure { message = it.message }
        busy = false
    }
    /** Runs [block] on IO. Read form fields into vals before calling; clear them in [onSuccess], which runs after the save. */
    fun act(done: String, onSuccess: () -> Unit = {}, block: () -> Unit) {
        busy = true
        scope.launch { runCatching { withContext(Dispatchers.IO) { block() } }.onSuccess { message = done; onSuccess() }.onFailure { message = it.message }; busy = false; tick++ }
    }

    val st = state
    val meMember = st?.members?.firstOrNull { it.id == space.me }
    InputsCard {
        Text(space.name, style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_refresh), enabled = !busy, modifier = Modifier.weight(1f), onClick = { tick++ })
            PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_back), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = onBack)
        }
        if (st == null) Caption(androidx.compose.ui.res.stringResource(if (busy) com.diniy.duit.R.string.hub_reading_folder else com.diniy.duit.R.string.hub_cant_read_folder))
        st?.warnings?.forEach { Caption(it) }
        if (!space.isAdmin && st != null && meMember?.status != MemberStatus.APPROVED) {
            if (!st.awaitingApproval && (meMember?.status == MemberStatus.REVOKED || st.lockedFiles > 0)) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_your_access_to_this_space_was_remove))
            else {
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_waiting_for_the_admin_to_approve_you))
                Text(com.diniy.duit.sharedspace.SpaceCrypto.safetyCode(space.id, space.myPublicKey), fontSize = 34.sp, fontWeight = FontWeight.Black,
                    color = SpatialTheme.colors.primaryText, modifier = Modifier.semantics { contentDescription = context.getString(com.diniy.duit.R.string.t_your_safety_code_ec96) })
            }
        }
    }
    message?.let { Text(it, style = SpatialTheme.typography.supportingInfo, color = SpatialTheme.colors.primaryText) }
    if (st == null || st.awaitingApproval) return

    // Members
    InputsCard {
        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_members), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
        st.members.forEach { m ->
            val label = m.name +
                (if (m.id == space.me) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_you_suffix) else "") +
                (if (m.isAdmin) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_admin_suffix) else "")
            val statusStr = androidx.compose.ui.res.stringResource(when (m.status) {
                MemberStatus.PENDING -> com.diniy.duit.R.string.sf_status_pending
                MemberStatus.APPROVED -> com.diniy.duit.R.string.sf_status_approved
                MemberStatus.APPROVED_SYNCING -> com.diniy.duit.R.string.sf_status_syncing
                MemberStatus.REVOKED -> com.diniy.duit.R.string.sf_status_revoked
            })
            Caption("$label · $statusStr")
            if (space.isAdmin && m.status == MemberStatus.PENDING) {
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_ask_x_to_show_their_safety_code_ap_930a, m.name))
                Text(m.safetyCode(space.id), fontSize = 28.sp, fontWeight = FontWeight.Black, color = SpatialTheme.colors.primaryText)
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_codes_match_approve_x_5edd, m.name), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    act("${m.name} can now see and add shared expenses.") { SpaceStore.approve(context, id, m) }
                })
            }
            if (space.isAdmin && (m.status == MemberStatus.APPROVED || m.status == MemberStatus.APPROVED_SYNCING) && !m.isAdmin) {
                if (confirmRevoke == m.id) {
                    Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_keeps_what_they_already_saw_but__817b, m.name))
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_remove_x_s_access_42cf, m.name), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                        act("${m.name}'s access was removed and the space key was changed.") {
                            SpaceStore.revoke(context, id, m, SpaceStore.seenSeq(context, id, m.id), st.members)
                        }
                        confirmRevoke = null
                    })
                } else PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_remove_access), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { confirmRevoke = m.id })
            }
        }
        if (space.isAdmin) {
            val inv = showInvite
            if (inv == null) PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_invite_someone_in_person), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { SpaceStore.invite(context, space) } }.onSuccess { showInvite = it }.onFailure { message = it.message }
                    busy = false
                }
            }) else {
                val qr = remember(inv) { QrCodes.encode(inv.qrText(), 720).asImageBitmap() }
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_let_them_scan_this_or_read_out_the_c))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Image(qr, contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_invite_qr_code_for_x_0053, space.name), modifier = Modifier.size(260.dp))
                }
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_can_t_scan_they_type_this_code_after))
                Text(ShortCode.pretty(inv.shortCode), fontSize = 30.sp, fontWeight = FontWeight.Black, color = SpatialTheme.colors.primaryText,
                    modifier = Modifier.semantics { contentDescription = "Invite code " + inv.shortCode.toList().joinToString(" ") })
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_hide_invite), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { showInvite = null })
            }
        }
    }

    val canWrite = meMember?.status == MemberStatus.APPROVED
    val active = st.members.filter { it.status == MemberStatus.APPROVED }
    if (canWrite) InputsCard {
        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_a_shared_expense_you_paid), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
        PrismaticTextField(title, { title = it.take(60) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_what_for_e_g_groceries_b6e8))
        PrismaticMoneyField(amount, { amount = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_amount_you_paid_b0eb))
        val chosen = split ?: active.map { it.id }.toSet()
        Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_split_equally_between))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            active.forEach { m ->
                PrismaticButton(text = m.name, variant = if (m.id in chosen) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost,
                    onClick = { split = if (m.id in chosen) chosen - m.id else chosen + m.id })
            }
        }
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add), enabled = !busy && title.isNotBlank() && (sen(amount) ?: 0) > 0 && chosen.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
            val sen = sen(amount) ?: return@PrismaticButton
            // Capture now: the block runs later on IO.
            val what = title.trim(); val who = chosen.toList()
            act("Added.", onSuccess = { title = ""; amount = "" }) { SpaceStore.addExpense(context, id, what, sen, who, LocalDate.now().toEpochDay()) }
        })
    }

    val sfPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
    val sfAmt: (Long) -> String = { com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(it, sfPrivacy) }
    val sfBal: (Long) -> String = { com.diniy.duit.core.ui.state.PrivacyMask.formatBalance(it, sfPrivacy) }
    ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_who_owes_whom_b415), st.members.filter { it.status == MemberStatus.APPROVED || it.status == MemberStatus.REVOKED }.map { m ->
        val b = st.balances[m.id] ?: 0L
        m.name to when { b > 0 -> "is owed ${sfBal(b)}"; b < 0 -> "owes ${sfBal(-b)}"; else -> "square" }
    }, note = if (st.suggested.isEmpty()) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_everyone_is_square_0751) else "Simplest way to settle: " + st.suggested.joinToString("; ") { "${st.name(it.from)} pays ${st.name(it.to)} ${sfBal(it.amountSen)}" } + ".")
    if (canWrite) st.suggested.filter { it.from == space.me }.forEach { t ->
        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_i_paid_x_x_d48c, (st.name(t.to)), (sfBal(t.amountSen))), variant = PrismaticButtonVariant.Secondary, enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            act("Payment recorded.") { SpaceStore.settle(context, id, t.to, t.amountSen, LocalDate.now().toEpochDay()) }
        })
    }

    val defaultExpenseTitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_shared_expense_default)
    if (st.expenses.isNotEmpty() || st.settlements.isNotEmpty()) InputsCard {
        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_shared_history), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
        st.expenses.sortedByDescending { it.epochDay }.take(30).forEach { x ->
            val mine = x.author == space.me && canWrite
            val myShareSen = x.shareFor(space.me)
            val subId = personalShareSubmissionId(id, x.key, space.me)
            val alreadyInWallet = subId in recordedShareIds
            HubRow("${x.title.ifBlank { defaultExpenseTitle }} · ${sfAmt(x.amountSen)}", "${LocalDate.ofEpochDay(x.epochDay)} · paid by ${st.name(x.author)} · split ${x.split.size} ways" +
                if (!mine) "" else if (confirmDelete == x.key) " · tap again to delete it for everyone" else " · tap to delete") {
                if (mine) {
                    if (confirmDelete == x.key) { confirmDelete = null; act("Deleted.") { SpaceStore.delete(context, id, x.key) } } else confirmDelete = x.key
                }
            }
            if (myShareSen > 0L) {
                PrismaticButton(
                    text = if (alreadyInWallet) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_added_share_btn, sfAmt(myShareSen))
                    else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_add_share_btn, sfAmt(myShareSen)),
                    variant = PrismaticButtonVariant.Ghost,
                    enabled = !busy && !alreadyInWallet && activeWallets.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        selectedWalletId = appSettings.defaultWalletId?.takeIf { def -> activeWallets.any { it.id == def } }
                            ?: activeWallets.firstOrNull()?.id
                        walletShareExpense = x
                    }
                )
            }
        }
        st.settlements.sortedByDescending { it.epochDay }.take(30).forEach { s ->
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_x_paid_x_x_4a88, (LocalDate.ofEpochDay(s.epochDay)), (st.name(s.from)), (st.name(s.to)), (sfAmt(s.amountSen))))
        }
    }
    walletShareExpense?.let { exp ->
        val shareSen = exp.shareFor(space.me)
        val pickedWallet = activeWallets.firstOrNull { it.id == selectedWalletId } ?: activeWallets.firstOrNull()
        val expTitleDisplay = exp.title.ifBlank { defaultExpenseTitle }
        AlertDialog(
            onDismissRequest = { walletShareExpense = null },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_add_share_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_add_share_desc, sfAmt(shareSen), expTitleDisplay),
                        style = SpatialTheme.typography.supportingInfo
                    )
                    if (activeWallets.isEmpty()) {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_no_active_wallet), style = SpatialTheme.typography.supportingInfo)
                    } else {
                        activeWallets.forEach { w ->
                            PrismaticButton(
                                text = "${w.name} (${sfBal(w.balanceSen)})",
                                variant = if (w.id == pickedWallet?.id) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { selectedWalletId = w.id }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && pickedWallet != null && shareSen > 0L,
                    onClick = {
                        val target = pickedWallet ?: return@TextButton
                        val subId = personalShareSubmissionId(id, exp.key, space.me)
                        val whenMs = LocalDate.ofEpochDay(exp.epochDay)
                            .atStartOfDay(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
                        val nowMs = System.currentTimeMillis()
                        val txTitle = exp.title.ifBlank { defaultExpenseTitle }
                        val doneMsg = context.getString(com.diniy.duit.R.string.sf_added_wallet_toast, sfAmt(shareSen), target.name)
                        walletShareExpense = null
                        act(doneMsg) {
                            kotlinx.coroutines.runBlocking {
                                container.transactionRepository.recordTransaction(
                                    FinanceTransaction(
                                        id = 0L,
                                        walletId = target.id,
                                        targetWalletId = null,
                                        type = TransactionType.EXPENSE,
                                        amountSen = shareSen,
                                        category = "Other Expense",
                                        title = txTitle,
                                        note = "Shared space: ${space.name}",
                                        commitmentId = null,
                                        occurredAtEpochMs = whenMs,
                                        createdAtEpochMs = nowMs,
                                        submissionId = subId
                                    )
                                )
                            }
                        }
                    }
                ) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.sf_add_expense_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { walletShareExpense = null }) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel))
                }
            }
        )
    }
    if (confirmDelete == "leave") Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_this_phone_forgets_the_space_and_its))
    PrismaticButton(
        text = androidx.compose.ui.res.stringResource(if (confirmDelete == "leave") com.diniy.duit.R.string.sf_leave_confirm else com.diniy.duit.R.string.sf_leave_btn),
        variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = {
            if (confirmDelete == "leave") { SpaceStore.leave(context, id); onBack() } else confirmDelete = "leave"
        })
}
