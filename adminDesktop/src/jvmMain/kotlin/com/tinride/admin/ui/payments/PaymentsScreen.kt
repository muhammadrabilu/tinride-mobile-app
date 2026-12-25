package com.tinride.admin.ui.payments

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tinride.admin.api.AdminPayment
import com.tinride.admin.api.ApiResult
import com.tinride.admin.api.Page
import com.tinride.admin.ui.Badge
import com.tinride.admin.ui.DialogField
import com.tinride.admin.ui.DialogState
import com.tinride.admin.ui.EmptyState
import com.tinride.admin.ui.ErrorText
import com.tinride.admin.ui.Field
import com.tinride.admin.ui.FieldsDialog
import com.tinride.admin.ui.Loading
import com.tinride.admin.ui.Pager
import com.tinride.admin.ui.ScreenContext
import com.tinride.admin.ui.ScreenTitle
import com.tinride.admin.ui.StatusFilter
import com.tinride.admin.ui.formatIso
import com.tinride.admin.ui.naira
import com.tinride.admin.ui.openLink
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Success
import kotlinx.coroutines.launch

private val STATUSES = listOf("pending", "approved", "rejected", "all")

internal enum class PaymentAction { APPROVE, REJECT, REVERSE }

/**
 * Commission payments: drivers' bank-transfer receipts waiting to be checked first, then the history. Approving
 * (with the amount actually received) issues a Tin Ride receipt and clears an automatic flag once they're under the
 * limit; rejecting tells the driver why. A mistaken approval is reversed, never edited.
 */
@Composable
fun PaymentsScreen(ctx: ScreenContext) {
    var status by remember { mutableStateOf("pending") }
    var page by remember { mutableIntStateOf(0) }
    var reload by remember { mutableIntStateOf(0) }
    var list by remember { mutableStateOf<ApiResult<Page<AdminPayment>>?>(null) }
    var selected by remember { mutableStateOf<AdminPayment?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val dialog = remember { DialogState<PaymentAction>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(status, page, reload) {
        list = null
        list = ctx.api.payments(status, page)
    }

    fun done(result: ApiResult<AdminPayment>, message: String) {
        when (result) {
            is ApiResult.Ok -> {
                dialog.close()
                selected = result.data
                notice = message
                reload++
                ctx.onChanged()
            }
            is ApiResult.Failed -> {
                dialog.busy = false
                dialog.error = result.message
            }
        }
    }

    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(420.dp).fillMaxHeight().padding(24.dp)) {
            ScreenTitle("Payments", "Commission paid by drivers")
            StatusFilter(STATUSES, status) { status = it; page = 0; selected = null; notice = null }
            when (val current = list) {
                null -> Loading(Modifier.weight(1f))
                is ApiResult.Failed -> Column(Modifier.weight(1f)) {
                    ErrorText(current.message)
                    Button(onClick = { reload++ }) { Text("Try again") }
                }
                is ApiResult.Ok -> {
                    if (current.data.items.isEmpty()) {
                        Column(Modifier.weight(1f)) { EmptyState(if (status == "pending") "No receipts to check. Drivers' uploads show here." else "No payments.") }
                    } else {
                        LazyColumn(Modifier.weight(1f)) {
                            items(current.data.items, key = { it.id }) { p ->
                                PaymentRow(p, selected = p.id == selected?.id) { selected = p; notice = null }
                                HorizontalDivider()
                            }
                        }
                    }
                    Pager(current.data.page, current.data.size, current.data.total) { page = it }
                }
            }
        }
        VerticalDivider()
        Column(Modifier.weight(1f).fillMaxHeight().padding(24.dp).verticalScroll(rememberScrollState())) {
            val p = selected
            if (p == null) EmptyState("Choose a payment to check it.") else PaymentDetails(p, notice) { dialog.show(it) }
        }
    }

    selected?.let { p -> PaymentDialogs(p, dialog, onApprove = { amount -> scope.launch { done(ctx.api.approvePayment(p.id, amount), "Approved. The receipt is issued and the driver was told.") } },
        onReject = { reason -> scope.launch { done(ctx.api.rejectPayment(p.id, reason), "Rejected. The driver will see your reason.") } },
        onReverse = { reason -> scope.launch { done(ctx.api.reversePayment(p.id, reason), "Reversed. A reversal receipt was issued.") } }) }
}

/** Approve (amount received), reject (reason) and reverse (reason) for [p]; shared with the driver's commission panel. */
@Composable
internal fun PaymentDialogs(p: AdminPayment, dialog: DialogState<PaymentAction>, onApprove: (Long) -> Unit, onReject: (String) -> Unit,
                            onReverse: (String) -> Unit) {
    when (dialog.open) {
        PaymentAction.APPROVE -> FieldsDialog(
            title = "Approve ${p.driverName ?: "this"} payment?",
            text = "Only once the money is in the company account. Enter what actually arrived: a receipt is issued for it, " +
                "and it can't be changed later (only reversed).\n\nThey owe ${naira(p.driverOwes)}.",
            fields = listOf(DialogField("Amount received (₦)", required = true, initial = (p.claimedAmount ?: p.driverOwes).toString())),
            confirmText = "Approve and issue receipt",
            busy = dialog.busy,
            error = dialog.error,
            onConfirm = { values ->
                val amount = values[0].filter { it.isDigit() }.toLongOrNull()
                if (amount == null || amount <= 0) dialog.error = "Enter the amount in naira, e.g. 5200." else {
                    dialog.busy = true
                    onApprove(amount)
                }
            },
            onDismiss = { dialog.close() },
        )
        PaymentAction.REJECT -> FieldsDialog(
            title = "Reject this receipt?",
            text = "The driver sees your reason and can send another.",
            fields = listOf(DialogField("Reason, e.g. the money hasn't arrived", required = true, singleLine = false)),
            confirmText = "Reject",
            busy = dialog.busy,
            error = dialog.error,
            onConfirm = { values -> dialog.busy = true; onReject(values[0]) },
            onDismiss = { dialog.close() },
        )
        PaymentAction.REVERSE -> FieldsDialog(
            title = "Reverse ${p.receiptNumber ?: "this payment"}?",
            text = "For a mistake, e.g. a transfer that bounced. The receipt stays; a reversal receipt of ${naira(-(p.amount ?: 0))} " +
                "is issued and the driver owes it again (they're flagged if that reaches the limit).",
            fields = listOf(DialogField("Why", required = true, singleLine = false)),
            confirmText = "Reverse",
            busy = dialog.busy,
            error = dialog.error,
            onConfirm = { values -> dialog.busy = true; onReverse(values[0]) },
            onDismiss = { dialog.close() },
        )
        null -> Unit
    }
}

@Composable
internal fun PaymentRow(p: AdminPayment, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(p.driverName ?: "–", style = if (selected) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge)
            Text(listOfNotNull(naira(p.amount ?: p.claimedAmount), methodLabel(p.method), formatIso(p.createdAt)).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        StatusBadge(p)
    }
}

@Composable
internal fun StatusBadge(p: AdminPayment) {
    when {
        p.reversed -> Badge("Reversed", Danger)
        p.status == "PENDING" -> Badge("To check", Muted)
        p.status == "APPROVED" -> Badge(p.receiptNumber ?: "Approved", Success)
        else -> Badge("Rejected", Danger)
    }
}

@Composable
private fun PaymentDetails(p: AdminPayment, notice: String?, onAction: (PaymentAction) -> Unit) {
    Text(p.driverName ?: "–", style = MaterialTheme.typography.headlineSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) { StatusBadge(p) }
    notice?.let { Text(it, color = Success, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp)) }

    Field("Phone", p.driverPhone, copyable = true)
    Field("Tin Ride ID", p.driverIdNumber, copyable = true)
    Field("Method", methodLabel(p.method))
    Field("Amount they entered", p.claimedAmount?.let { naira(it) })
    Field("Amount received", p.amount?.let { naira(it) })
    Field("They owe now", naira(p.driverOwes))
    Field("Sent", formatIso(p.createdAt))
    Field(if (p.status == "REJECTED") "Rejected by" else "Approved by", p.reviewedBy)
    Field("Checked", p.reviewedAt?.let { formatIso(it) })
    p.rejectReason?.let { Field("Rejected because", it) }
    p.note?.let { Field("Note", it) }
    Field("Receipt", p.receiptNumber, copyable = true)

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 20.dp)) {
        if (p.proofUrl != null) OutlinedButton(onClick = { openLink(p.proofUrl) }) { Text("Open their bank receipt") }
        if (p.receiptUrl != null) OutlinedButton(onClick = { openLink(p.receiptUrl) }) { Text("Open Tin Ride receipt") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 12.dp)) {
        when {
            p.status == "PENDING" -> {
                Button(onClick = { onAction(PaymentAction.APPROVE) }) { Text("Approve") }
                OutlinedButton(onClick = { onAction(PaymentAction.REJECT) }) { Text("Reject") }
            }
            p.status == "APPROVED" && p.method != "REVERSAL" && !p.reversed ->
                OutlinedButton(onClick = { onAction(PaymentAction.REVERSE) }) { Text("Reverse") }
        }
    }
    if (p.status == "PENDING") {
        Text("Open their bank receipt and check the money is in the company account before approving.",
            style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(top = 8.dp))
    }
}

internal fun methodLabel(method: String) = when (method) {
    "BANK_TRANSFER" -> "Bank transfer"
    "CASH" -> "Cash at the office"
    "REVERSAL" -> "Reversal"
    else -> method
}
