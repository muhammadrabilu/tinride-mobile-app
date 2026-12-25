package com.tinride.admin.ui.drivers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tinride.admin.api.AdminDriver
import com.tinride.admin.api.AdminPayment
import com.tinride.admin.api.ApiResult
import com.tinride.admin.api.DriverCommission
import com.tinride.admin.ui.Badge
import com.tinride.admin.ui.DialogField
import com.tinride.admin.ui.DialogState
import com.tinride.admin.ui.ErrorText
import com.tinride.admin.ui.Field
import com.tinride.admin.ui.FieldsDialog
import com.tinride.admin.ui.Loading
import com.tinride.admin.ui.ScreenContext
import com.tinride.admin.ui.formatIso
import com.tinride.admin.ui.naira
import com.tinride.admin.ui.openLink
import com.tinride.admin.ui.payments.PaymentAction
import com.tinride.admin.ui.payments.PaymentDialogs
import com.tinride.admin.ui.payments.PaymentRow
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Success
import kotlinx.coroutines.launch

private enum class Money { CASH, FLAG, UNFLAG }

/**
 * A driver's commission on their page: what they owe, the flag (the system sets it at the limit; HQ can set or clear
 * it by hand), cash paid at the office, and every payment with its receipt.
 */
@Composable
internal fun DriverCommissionPanel(ctx: ScreenContext, d: AdminDriver, onChanged: () -> Unit) {
    var reload by remember { mutableIntStateOf(0) }
    var result by remember(d.id) { mutableStateOf<ApiResult<DriverCommission>?>(null) }
    var notice by remember(d.id) { mutableStateOf<String?>(null) }
    var payment by remember(d.id) { mutableStateOf<AdminPayment?>(null) }
    val dialog = remember { DialogState<Money>() }
    val paymentDialog = remember { DialogState<PaymentAction>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(d.id, reload) { result = ctx.api.driverCommission(d.id) }

    fun <T> done(r: ApiResult<T>, message: String, state: DialogState<*>) {
        when (r) {
            is ApiResult.Ok -> {
                state.close()
                notice = message
                payment = null
                reload++
                onChanged()
            }
            is ApiResult.Failed -> {
                state.busy = false
                state.error = r.message
            }
        }
    }

    Text("COMMISSION", style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
    when (val current = result) {
        null -> Loading()
        is ApiResult.Failed -> ErrorText(current.message)
        is ApiResult.Ok -> {
            val c = current.data
            notice?.let { Text(it, color = Success, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                if (c.flagged) Badge(if (c.flaggedManually) "Flagged by HQ" else "Flagged", Danger) else Badge("Clear", Success)
            }
            Field("Owes", naira(c.owed) + " of the ${naira(c.limit)} limit")
            if (c.credit > 0) Field("Paid ahead", naira(c.credit))
            if (c.flagged) {
                Field("Flagged because", c.flagReason)
                Field("Flagged", formatIso(c.flaggedAt))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                Button(onClick = { dialog.show(Money.CASH) }) { Text("Record cash payment") }
                if (c.flagged) OutlinedButton(onClick = { dialog.show(Money.UNFLAG) }) { Text("Clear flag") }
                else OutlinedButton(onClick = { dialog.show(Money.FLAG) }) { Text("Flag") }
            }

            Text("PAYMENTS", style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
            if (c.payments.isEmpty()) Text("No payments yet.", style = MaterialTheme.typography.bodyMedium, color = Muted)
            Column {
                c.payments.forEach { p ->
                    PaymentRow(p, selected = p.id == payment?.id) { payment = p }
                    if (p.id == payment?.id) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                            if (p.proofUrl != null) OutlinedButton(onClick = { openLink(p.proofUrl) }) { Text("Their bank receipt") }
                            if (p.receiptUrl != null) OutlinedButton(onClick = { openLink(p.receiptUrl) }) { Text("Tin Ride receipt") }
                            if (p.status == "PENDING") {
                                Button(onClick = { paymentDialog.show(PaymentAction.APPROVE) }) { Text("Approve") }
                                OutlinedButton(onClick = { paymentDialog.show(PaymentAction.REJECT) }) { Text("Reject") }
                            }
                            if (p.status == "APPROVED" && p.method != "REVERSAL" && !p.reversed) {
                                OutlinedButton(onClick = { paymentDialog.show(PaymentAction.REVERSE) }) { Text("Reverse") }
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }

            if (c.flagHistory.isNotEmpty()) {
                Text("FLAG HISTORY", style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
                c.flagHistory.forEach { f ->
                    Text("${formatIso(f.at)} · ${if (f.flagged) "Flagged" else "Cleared"} by ${f.by} · owed ${naira(f.owed)}",
                        style = MaterialTheme.typography.bodySmall)
                    f.reason?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(bottom = 6.dp)) }
                }
            }
        }
    }

    when (dialog.open) {
        Money.CASH -> FieldsDialog(
            title = "Record a cash payment from ${d.name ?: "this driver"}",
            text = "Only for cash Tin HQ has in hand. A receipt is issued at once and can't be changed later (only reversed).",
            fields = listOf(DialogField("Amount (₦)", required = true), DialogField("Note, e.g. paid at the Jos office")),
            confirmText = "Record and issue receipt",
            busy = dialog.busy,
            error = dialog.error,
            onConfirm = { values ->
                val amount = values[0].filter { it.isDigit() }.toLongOrNull()
                if (amount == null || amount <= 0) dialog.error = "Enter the amount in naira, e.g. 5200." else {
                    dialog.busy = true
                    scope.launch { done(ctx.api.recordCash(d.id, amount, values[1].ifBlank { null }), "Payment recorded and receipted.", dialog) }
                }
            },
            onDismiss = { dialog.close() },
        )
        Money.FLAG -> FieldsDialog(
            title = "Flag ${d.name ?: "this driver"}?",
            text = "They go offline (after a trip in progress) and can't go online until you clear it. Payments don't clear a flag you set.",
            fields = listOf(DialogField("Reason they'll see, e.g. disputed payment", required = true, singleLine = false)),
            confirmText = "Flag",
            busy = dialog.busy,
            error = dialog.error,
            onConfirm = { values -> dialog.busy = true; scope.launch { done(ctx.api.flagDriver(d.id, values[0]), "Flagged.", dialog) } },
            onDismiss = { dialog.close() },
        )
        Money.UNFLAG -> FieldsDialog(
            title = "Clear ${d.name ?: "this driver"}'s flag?",
            text = "They can go online again. If they still owe over the limit, their next completed ride flags them again.",
            fields = listOf(DialogField("Why, e.g. promised to pay on Friday", required = true, singleLine = false)),
            confirmText = "Clear flag",
            busy = dialog.busy,
            error = dialog.error,
            onConfirm = { values -> dialog.busy = true; scope.launch { done(ctx.api.unflagDriver(d.id, values[0]), "Flag cleared.", dialog) } },
            onDismiss = { dialog.close() },
        )
        null -> Unit
    }
    payment?.let { p ->
        PaymentDialogs(p, paymentDialog,
            onApprove = { amount -> scope.launch { done(ctx.api.approvePayment(p.id, amount), "Approved. The receipt is issued.", paymentDialog) } },
            onReject = { reason -> scope.launch { done(ctx.api.rejectPayment(p.id, reason), "Rejected.", paymentDialog) } },
            onReverse = { reason -> scope.launch { done(ctx.api.reversePayment(p.id, reason), "Reversed with a reversal receipt.", paymentDialog) } })
    }
}
