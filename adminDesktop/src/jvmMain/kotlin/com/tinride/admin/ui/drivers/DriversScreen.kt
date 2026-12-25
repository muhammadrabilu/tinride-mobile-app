package com.tinride.admin.ui.drivers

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.tinride.admin.api.AdminDriver
import com.tinride.admin.api.ratingText
import com.tinride.admin.api.ApiResult
import com.tinride.admin.api.DriverApproval
import com.tinride.admin.api.Page
import com.tinride.admin.ui.Badge
import com.tinride.admin.ui.ConfirmDialog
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
import com.tinride.admin.ui.humanize
import com.tinride.admin.ui.naira
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Success
import kotlinx.coroutines.launch

private val STATUSES = listOf("pending", "approved", "flagged", "rejected", "suspended")
private val VEHICLES = listOf("CAR" to "Car", "KEKE" to "Keke", "MOTORCYCLE" to "Motorcycle")

private enum class Action { VEHICLE, APPROVE, REJECT, SUSPEND }

/**
 * Drivers waiting for approval, and the approved, rejected and suspended ones. Checks (NIN, licence, vehicle papers,
 * the vehicle itself) are done in person at the office: HQ records the vehicle seen there (Add vehicle, any time, also
 * when a driver changes vehicle), then Approve gives the driver a Tin Ride ID.
 */
@Composable
fun DriversScreen(ctx: ScreenContext) {
    var status by remember { mutableStateOf("pending") }
    var page by remember { mutableIntStateOf(0) }
    var reload by remember { mutableIntStateOf(0) }
    var list by remember { mutableStateOf<ApiResult<Page<AdminDriver>>?>(null) }
    var selected by remember { mutableStateOf<AdminDriver?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val dialog = remember { DialogState<Action>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(status, page, reload) {
        list = null
        list = ctx.api.drivers(status, page)
    }

    /** After an action: the driver usually moves to another tab, so refresh the list and show the new state. */
    fun done(result: ApiResult<AdminDriver>, message: String) {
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
            ScreenTitle("Drivers", "Approve drivers after their office visit")
            StatusFilter(STATUSES, status) { status = it; page = 0; selected = null; notice = null }
            when (val current = list) {
                null -> Loading(Modifier.weight(1f))
                is ApiResult.Failed -> Column(Modifier.weight(1f)) {
                    ErrorText(current.message)
                    Button(onClick = { reload++ }) { Text("Try again") }
                }
                is ApiResult.Ok -> {
                    if (current.data.items.isEmpty()) {
                        Column(Modifier.weight(1f)) { EmptyState(emptyText(status)) }
                    } else {
                        LazyColumn(Modifier.weight(1f)) {
                            items(current.data.items, key = { it.id }) { d ->
                                DriverRow(d, selected = d.id == selected?.id) { selected = d; notice = null }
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
            val d = selected
            if (d == null) {
                EmptyState("Choose a driver to see their details.")
            } else {
                DriverDetails(d, notice, onAction = { dialog.show(it) })
                if (d.status == "APPROVED" || d.flagged || d.commissionOwed > 0) {
                    DriverCommissionPanel(ctx, d, onChanged = { reload++; ctx.onChanged() })
                }
                if (d.ratingCount > 0) DriverRatingsPanel(ctx, d)
            }
        }
    }

    val d = selected
    when (dialog.open) {
        Action.VEHICLE -> if (d != null) VehicleDialog(d, dialog.busy, dialog.error,
            onConfirm = { vehicle ->
                dialog.busy = true
                scope.launch { done(ctx.api.saveDriverVehicle(d.id, vehicle), "Vehicle saved.") }
            },
            onDismiss = { dialog.close() })
        Action.APPROVE -> if (d != null) ConfirmDialog(
            title = "Approve ${d.name ?: "this driver"}?",
            text = "Only after their NIN, licence, vehicle papers and vehicle were checked at the office. They get a Tin Ride ID " +
                "and can go online.\n\nVehicle: ${vehicleLine(d)}",
            confirmText = "Approve",
            busy = dialog.busy,
            error = dialog.error,
            onConfirm = {
                dialog.busy = true
                scope.launch { done(ctx.api.approveDriver(d.id), "Approved. ${d.name ?: "The driver"} can go online now.") }
            },
            onDismiss = { dialog.close() },
        )
        Action.REJECT -> if (d != null) FieldsDialog(
            title = "Reject ${d.name ?: "this driver"}?",
            text = "They'll see your reason in the app.",
            fields = listOf(DialogField("Reason, e.g. the licence had expired", required = true, singleLine = false)),
            confirmText = "Reject",
            busy = dialog.busy,
            error = dialog.error,
            onConfirm = { values ->
                dialog.busy = true
                scope.launch { done(ctx.api.rejectDriver(d.id, values[0]), "Rejected. They'll see your reason.") }
            },
            onDismiss = { dialog.close() },
        )
        Action.SUSPEND -> if (d != null) FieldsDialog(
            title = "Suspend ${d.name ?: "this driver"}?",
            text = "They go offline and are logged out at once, and can't take rides until approved again.",
            fields = listOf(DialogField("Reason they'll see, e.g. commission unpaid", required = true, singleLine = false)),
            confirmText = "Suspend",
            busy = dialog.busy,
            error = dialog.error,
            onConfirm = { values ->
                dialog.busy = true
                scope.launch { done(ctx.api.suspendDriver(d.id, values[0]), "Suspended and logged out.") }
            },
            onDismiss = { dialog.close() },
        )
        null -> Unit
    }
}

@Composable
private fun DriverRow(d: AdminDriver, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(d.name ?: "–", style = if (selected) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge,
                color = if (d.deleted) Muted else androidx.compose.ui.graphics.Color.Unspecified)
            Text(listOfNotNull(d.phoneNumber, d.idNumber, d.plateNumber).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (d.deleted) Badge("Deleted", Muted)
            else if (d.flagged) Badge("Flagged", Danger) else if (d.commissionOwed > 0) Badge("Owes ${naira(d.commissionOwed)}", Muted)
            if (d.lowRating) Badge("Low rating", Danger)
            if (d.online) Badge("Online", Success)
        }
    }
}

@Composable
private fun DriverDetails(d: AdminDriver, notice: String?, onAction: (Action) -> Unit) {
    Text(d.name ?: "–", style = MaterialTheme.typography.headlineSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        Badge(humanize(d.status), if (d.status == "APPROVED") Success else if (d.status == "PENDING") Muted else Danger)
        if (d.online) Badge("Online", Success)
        if (d.flagged) Badge("Flagged for commission", Danger)
        if (d.deleted) Badge("Account deleted", Muted)
        if (d.lowRating) Badge("Low rating", Danger)
    }
    notice?.let { Text(it, color = Success, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp)) }

    Field("Phone", d.phoneNumber, copyable = true)
    Field("Date of birth", d.dateOfBirth)
    Field("Gender", humanize(d.gender))
    Field("Signed up", d.signedUpAt?.take(10))
    Field("Tin Ride ID", d.idNumber, copyable = true)
    Field("Approved", d.approvedAt?.take(10))
    Field("Trips completed", d.completedTrips.toString())
    Field("Rating", if (d.ratingCount == 0) "No ratings yet" else "${ratingText(d.rating)} ★ from ${d.ratingCount} rating${if (d.ratingCount == 1) "" else "s"}")
    d.statusReason?.let { Field(if (d.status == "REJECTED") "Rejected because" else "Suspended because", it) }

    // The vehicle, as checked at the office: added or changed here at any time
    Text("VEHICLE", style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
    if (d.plateNumber == null) {
        Text("No vehicle yet. Add it when HQ has seen the vehicle and its papers.", style = MaterialTheme.typography.bodyMedium, color = Muted)
    } else {
        Field("Type", humanize(d.vehicleType))
        Field("Make and model", d.vehicleModel)
        Field("Colour", d.vehicleColor)
        Field("Plate", d.plateNumber, copyable = true)
    }
    OutlinedButton(onClick = { onAction(Action.VEHICLE) }, modifier = Modifier.padding(top = 8.dp)) {
        Text(if (d.plateNumber == null) "Add vehicle" else "Edit vehicle")
    }

    val needsVehicle = d.plateNumber == null
    // Approving needs the vehicle: with none saved, Approve opens the vehicle form first
    val approve = { onAction(if (needsVehicle) Action.VEHICLE else Action.APPROVE) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 20.dp)) {
        when (d.status) {
            "PENDING" -> {
                Button(onClick = approve) { Text("Approve") }
                OutlinedButton(onClick = { onAction(Action.REJECT) }) { Text("Reject") }
            }
            "APPROVED" -> OutlinedButton(onClick = { onAction(Action.SUSPEND) }) { Text("Suspend") }
            // Rejected or suspended: approve again after another visit
            else -> Button(onClick = approve) { Text("Approve") }
        }
    }
    if (d.status != "APPROVED") {
        Text(if (needsVehicle) "Add the vehicle before approving." else "Approve only after checking their NIN, driver's licence, vehicle papers and the vehicle at the office.",
            style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(top = 8.dp))
    }
}

/** The vehicle checked at the office: type, make and model, colour, plate. Prefilled with what's saved. */
@Composable
private fun VehicleDialog(d: AdminDriver, busy: Boolean, error: String?, onConfirm: (DriverApproval) -> Unit, onDismiss: () -> Unit) {
    var type by remember { mutableStateOf(d.vehicleType) }
    var model by remember { mutableStateOf(d.vehicleModel.orEmpty()) }
    var colour by remember { mutableStateOf(d.vehicleColor.orEmpty()) }
    var plate by remember { mutableStateOf(d.plateNumber.orEmpty()) }
    val ready = type != null && model.isNotBlank() && colour.isNotBlank() && plate.isNotBlank()
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (d.plateNumber == null) "Add ${d.name ?: "the driver"}'s vehicle" else "Edit ${d.name ?: "the driver"}'s vehicle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter the vehicle as checked at the office. Passengers see it when this driver accepts their ride.",
                    style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VEHICLES.forEach { (value, label) ->
                        FilterChip(selected = type == value, onClick = { type = value }, label = { Text(label) }, enabled = !busy)
                    }
                }
                OutlinedTextField(model, { model = it }, label = { Text("Make and model, e.g. Toyota Corolla") },
                    singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(colour, { colour = it }, label = { Text("Colour") }, singleLine = true, enabled = !busy,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(plate, { plate = it.uppercase() }, label = { Text("Plate number") }, singleLine = true,
                    enabled = !busy, modifier = Modifier.fillMaxWidth())
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(DriverApproval(type!!, model.trim(), colour.trim(), plate.trim())) },
                enabled = ready && !busy,
            ) { Text(if (busy) "Working…" else "Save vehicle") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}

private fun vehicleLine(d: AdminDriver) =
    listOfNotNull(d.vehicleType?.let { humanize(it) }, d.vehicleModel, d.vehicleColor, d.plateNumber).joinToString(" · ")

private fun emptyText(status: String) = when (status) {
    "pending" -> "No drivers waiting. New sign-ups show here."
    "approved" -> "No approved drivers yet."
    "rejected" -> "No rejected drivers."
    "flagged" -> "No drivers flagged for unpaid commission."
    else -> "No suspended drivers."
}
