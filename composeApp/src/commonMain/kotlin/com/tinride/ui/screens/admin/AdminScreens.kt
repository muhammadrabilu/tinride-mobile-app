package com.tinride.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.LightStatusBarIcons
import com.tinride.core.util.naira
import com.tinride.data.repositories.AdminRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.AdminErrand
import com.tinride.shared.data.local.model.Aika
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppToggle
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.SegmentedTabs
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.UnavailableEdge
import com.tinride.shared.ui.theme.UnavailableFill
import com.tinride.shared.ui.theme.UnavailableText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.auth.AuthViewModel
import com.tinride.ui.screens.auth.WelcomeScreenDestination
import com.tinride.ui.screens.errand.AikaPhoto
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@Serializable object AdminAikaScreenDestination
@Serializable object AdminDriversScreenDestination
@Serializable object AdminAlertsScreenDestination
@Serializable object AdminSupportScreenDestination

@KoinViewModel
class AdminViewModel(private val admin: AdminRepository) : ViewModel() {
    val overview = admin.overview
    val summary = admin.summary
    val errands = admin.errands
    val roster = admin.roster
    val busy = admin.busy
    fun loadOverview() { viewModelScope.launch { admin.loadOverview() } }
    fun loadDispatch() { viewModelScope.launch { admin.loadDispatch() } }
    fun act(errandId: String, verb: String, aikaId: String? = null, done: String) {
        viewModelScope.launch { admin.act(errandId, verb, aikaId)?.let { AppToast.showMessage(it, isError = true) } ?: AppToast.showMessage(done) }
    }
    fun setAvailable(aika: Aika, on: Boolean) {
        viewModelScope.launch { admin.setAvailable(aika.id, on)?.let { AppToast.showMessage(it, isError = true) } }
    }
}

/** The ink header of the admin screens (design 41: 194 tall below the status bar, r30): eyebrow, pill, title, line. */
@Composable
private fun AdminHeader(title: String, subtitle: String, pill: String, height: Dp = 194.dp, content: @Composable () -> Unit = {}) {
    LightStatusBarIcons()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)).background(Ink)) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Box(Modifier.fillMaxWidth().height(height).padding(horizontal = 20.dp)) {
            Text("TIN RIDE ADMIN", style = ds(12f, 800, 0.5f), color = Yellow, modifier = Modifier.baselineAt(baseline = 38.dp))
            Box(Modifier.align(Alignment.TopEnd).padding(top = 24.dp).height(19.dp).clip(CircleShape).background(Yellow).padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center) { Text(pill, style = ds(10.5f, 800)) }
            Text(title, style = ds(27f, 800, -1f), color = White, modifier = Modifier.baselineAt(baseline = 78.dp))
            Text(subtitle, style = ds(11f, 400), color = White, modifier = Modifier.baselineAt(baseline = 98.dp))
            content()
        }
    }
}

@Composable
private fun RowScope.Stat(value: String, label: String, highlight: Boolean = false) {
    Box(Modifier.weight(1f).height(61.dp).clip(RoundedCornerShape(14.dp)).background(White.copy(alpha = 0.08f)).padding(horizontal = 12.dp)) {
        Text(value, style = ds(22f, 800), color = if (highlight) Yellow else White, modifier = Modifier.baselineAt(baseline = 32.dp))
        Text(label, style = ds(11f, 400), color = White, modifier = Modifier.baselineAt(baseline = 48.dp))
    }
}

// ── Overview (the admin's Home tab) ──────────────────────────────────────────────────────────────────────────────

/** Admin Home on the phone: the overview numbers (GET /admin/overview, as in the desktop app) and Log out. Not in the designs. */
@Composable
fun AdminOverviewScreen(navController: NavController, viewModel: AdminViewModel = koinViewModel(), auth: AuthViewModel = koinViewModel()) {
    val state by viewModel.overview.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadOverview() }
    var confirmLogout by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        AdminHeader("Overview", "Today across Tin Ride. Full tools are in the desktop admin app.", "Admin", height = 120.dp)
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (val s = state) {
                is UIResponse.Error -> Text(s.error, style = ds(12f, 600), color = Danger)
                is UIResponse.Success -> s.data.orEmpty().entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (key, value) ->
                            Box(Modifier.weight(1f).height(76.dp).clip(RoundedCornerShape(18.dp)).background(CardFill).border(1.dp, Line, RoundedCornerShape(18.dp))
                                .padding(horizontal = 15.dp)) {
                                Text(humanize(key), style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(baseline = 26.dp))
                                Text(if (value % 1.0 == 0.0) value.toLong().toString() else value.toString(), style = ds(22f, 800), modifier = Modifier.baselineAt(baseline = 56.dp))
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                else -> Unit
            }
            AppButton("Log out", style = ButtonStyle.Outline, textStyle = ds(15f, 800), modifier = Modifier.padding(top = 14.dp).fillMaxWidth()) { confirmLogout = true }
        }
    }
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false }, containerColor = White,
            title = { Text("Log out of this phone?", style = ds(16f, 800)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    auth.logout { navController.navigate(WelcomeScreenDestination) { popUpTo(navController.graph.id) { inclusive = true } } }
                }) { Text("Log out", style = ds(13f, 800), color = Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Stay", style = ds(13f, 800), color = Ink) } },
        )
    }
}

/** "ridesToday" → "Rides today" */
private fun humanize(key: String) = key.replace(Regex("([a-z])([A-Z])"), "$1 $2").lowercase().replaceFirstChar(Char::uppercase)

// ── 41 Aika dispatch ─────────────────────────────────────────────────────────────────────────────────────────────

private val TABS = listOf("requests", "active", "roster")

/**
 * Design 41 Aika dispatch (admin tab): waiting, on jobs, Aikas free; Requests (confirm the passenger's Aika, reassign,
 * decline), Active errands, and the Aika roster with who is free. Refreshes every 15 seconds.
 */
@Composable
fun AdminAikaScreen(navController: NavController, viewModel: AdminViewModel = koinViewModel()) {
    var tab by rememberSaveable { mutableStateOf("requests") }
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val errands by viewModel.errands.collectAsStateWithLifecycle()
    val roster by viewModel.roster.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    var reassign by remember { mutableStateOf<AdminErrand?>(null) }
    LaunchedEffect(Unit) { while (true) { viewModel.loadDispatch(); delay(15_000) } }
    val requests = (errands["requests"] as? UIResponse.Success)?.data.orEmpty()
    val active = (errands["active"] as? UIResponse.Success)?.data.orEmpty()

    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        AdminHeader("Aika dispatch", "Approve requests and control who is free to work", "Dispatch") {
            Row(Modifier.at(y = 115.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("${summary?.waiting ?: requests.size}", "Waiting", highlight = true)
                Stat("${summary?.onJobs ?: active.size}", "On jobs")
                Stat("${summary?.aikasFree ?: "—"}", "Aikas free")
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            SegmentedTabs(
                TABS, tab, { tab = it },
                label = { when (it) { "requests" -> "Requests (${requests.size})"; "active" -> "Active (${active.size})"; else -> "Aika roster" } },
                modifier = Modifier.padding(top = 14.dp).fillMaxWidth(), height = 45.dp, radius = 14.dp,
            )
            when (tab) {
                "requests" -> {
                    if (requests.isNotEmpty()) {
                        Row(
                            Modifier.padding(top = 12.dp).fillMaxWidth().height(39.dp).clip(RoundedCornerShape(14.dp)).background(UnavailableFill)
                                .border(1.dp, UnavailableEdge, RoundedCornerShape(14.dp)).padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(Danger))
                            Text("${requests.size} new Aika request${if (requests.size > 1) "s" else ""} needs your approval".replace("requests needs", "requests need"),
                                style = ds(12f, 800), color = UnavailableText, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                    (errands["requests"] as? UIResponse.Error)?.let { Text(it.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(top = 16.dp)) }
                    if (requests.isEmpty() && errands["requests"] is UIResponse.Success) Empty("No requests waiting. New ones show here.")
                    requests.forEach { e ->
                        RequestCard(e, busy == e.id,
                            onConfirm = { viewModel.act(e.id, "confirm", done = "Confirmed. ${e.aika.name.substringBefore(' ')} is on it.") },
                            onReassign = { reassign = e },
                            onDecline = { viewModel.act(e.id, "decline", done = "Declined. The passenger is told.") })
                    }
                }
                "active" -> {
                    if (active.isEmpty() && errands["active"] is UIResponse.Success) Empty("No errands under way.")
                    active.forEach { ActiveCard(it) }
                }
                else -> {
                    (roster as? UIResponse.Error)?.let { Text(it.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(top = 16.dp)) }
                    (roster as? UIResponse.Success)?.data.orEmpty().forEach { a -> RosterRow(a, busy == a.id) { viewModel.setAvailable(a, it) } }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    reassign?.let { e ->
        val free = (roster as? UIResponse.Success)?.data.orEmpty().filter { it.available && it.id != e.aika.id }
        AlertDialog(
            onDismissRequest = { reassign = null }, containerColor = White,
            title = { Text("Give this errand to…", style = ds(16f, 800)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (free.isEmpty()) Text("No other Aika is free right now.", style = ds(13f, 600), color = Muted)
                    free.forEach { a ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardFill).clickable {
                            reassign = null
                            viewModel.act(e.id, "reassign", a.id, done = "Given to ${a.name.substringBefore(' ')}.")
                        }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            AikaPhoto(a, 36.dp, 12.dp, Modifier)
                            Text(a.name, style = ds(13f, 800), modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { reassign = null }) { Text("Cancel", style = ds(13f, 800), color = Ink) } },
        )
    }
}

@Composable
private fun Empty(text: String) = Text(text, style = ds(12f, 600), color = Muted, modifier = Modifier.padding(top = 20.dp))

/** A request (design: 350 wide, r18): NEW, code and time, total; passenger; the errand; the Aika they chose; actions. */
@Composable
private fun RequestCard(e: AdminErrand, busy: Boolean, onConfirm: () -> Unit, onReassign: () -> Unit, onDecline: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(shape).background(White).border(1.dp, Line, shape).padding(start = 15.dp, end = 15.dp, bottom = 15.dp)) {
        Box(Modifier.fillMaxWidth().height(92.dp)) {
            Box(Modifier.at(y = 16.dp).height(19.dp).clip(CircleShape).background(Yellow).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
                Text("NEW", style = ds(10.5f, 800))
            }
            Text(listOf(e.code, time(e.at)).joinToString(" · "), style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 54.dp, baseline = 29.5.dp))
            Text(naira(e.total), style = ds(17f, 700), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 32.dp))
            Box(Modifier.at(y = 46.dp).size(36.dp).clip(RoundedCornerShape(13.dp)).background(Ink), contentAlignment = Alignment.Center) {
                Text(initials(e.passengerName), style = ds(12f, 800), color = Yellow)
            }
            Text(e.passengerName, style = ds(12f, 800), modifier = Modifier.baselineAt(x = 46.dp, baseline = 61.5.dp))
            Text(listOfNotNull(e.passengerPhone, e.payment).joinToString(" · "), style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 46.dp, baseline = 75.5.dp))
        }
        // The errand (design: card fill 320 × 131, r12)
        val r = e.request
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardFill).padding(start = 12.dp, end = 12.dp, bottom = 13.dp)) {
            Row(Modifier.paddingFromBaseline(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(TinIcons.Home, null, tint = Ink, modifier = Modifier.size(13.dp))
                Text(listOfNotNull(r.need.label, e.title ?: r.shopping).joinToString(" · "), style = ds(12f, 800), modifier = Modifier.padding(start = 4.dp))
            }
            Text(listOfNotNull(r.size.label, e.distanceKm?.let { "${it.toLong()} km" }, "${r.weightKg} kg").joinToString(" · "), style = ds(11f, 400), color = Muted,
                modifier = Modifier.paddingFromBaseline(top = 15.dp))
            r.note?.let { Text("“$it”", style = ds(12f, 600, lineHeight = 16.8f), modifier = Modifier.padding(end = 14.dp).paddingFromBaseline(top = 19.dp)) }
            r.deliverTo?.let { place ->
                Row(Modifier.padding(top = 8.dp)) {
                    Box(Modifier.padding(top = 3.dp).size(10.dp).clip(RoundedCornerShape(3.dp)).background(Ink))
                    Column(Modifier.padding(start = 10.dp)) {
                        Text(if (r.need.name == "HOME_SERVICE" || r.need.name == "INSPECTION") "Service at" else "Deliver to", style = ds(11f, 400), color = Muted)
                        Text(place.name, style = ds(12f, 800))
                    }
                }
            }
        }
        // The Aika the passenger chose (design: 319 × 65, r11.5, 1 px ink edge)
        Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(65.dp).clip(RoundedCornerShape(11.5.dp)).border(1.dp, Ink, RoundedCornerShape(11.5.dp)).padding(horizontal = 12.dp)) {
            AikaPhoto(e.aika, 40.dp, 12.dp, Modifier.align(Alignment.CenterStart))
            Text("Passenger chose", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 52.dp, baseline = 29.dp))
            Text(e.aika.name, style = ds(12f, 800), modifier = Modifier.baselineAt(x = 52.dp, baseline = 44.dp))
            val (label, fill, color) = if (e.aika.available) Triple("Available", SuccessBadgeFill, SuccessBadgeText) else Triple("Busy", UnavailableFill, UnavailableText)
            Box(Modifier.align(Alignment.CenterEnd).height(19.dp).clip(CircleShape).background(fill).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
                Text(label, style = ds(10.5f, 800), color = color)
            }
        }
        AppButton(
            "Confirm and mark ${e.aika.name.substringBefore(' ')} unavailable", style = ButtonStyle.Dark, height = 48.dp, textStyle = ds(15f, 800), loading = busy,
            enabled = e.aika.available, modifier = Modifier.padding(top = 10.dp).fillMaxWidth(), onClick = onConfirm,
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineAction("Reassign", Ink, onReassign)
            OutlineAction("Decline", UnavailableText, onDecline)
        }
    }
}

@Composable
private fun RowScope.OutlineAction(text: String, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(White).border(1.dp, Line, RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) { Text(text, style = ds(13f, 800), color = color) }
}

/** An errand under way: code, status, passenger → Aika, what. */
@Composable
private fun ActiveCard(e: AdminErrand) {
    val shape = RoundedCornerShape(18.dp)
    Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(shape).background(White).border(1.dp, Line, shape).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        AikaPhoto(e.aika, 44.dp, 14.dp, Modifier)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text("${e.aika.name} → ${e.passengerName}", style = ds(13f, 800), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull(e.code, e.request.need.label, e.title).joinToString(" · "), style = ds(11f, 400), color = Muted, maxLines = 1)
        }
        Box(Modifier.height(19.dp).clip(CircleShape).background(Yellow).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
            Text(e.status.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase), style = ds(10.5f, 800))
        }
    }
}

/** An Aika on the roster with a switch for whether they're free to take errands. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RosterRow(a: Aika, busy: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        AikaPhoto(a, 44.dp, 14.dp, Modifier)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(a.name, style = ds(13f, 800))
            Text(listOfNotNull(a.aikaId, a.rating?.let { "★ $it" }, if (a.available) "Free" else a.backInMin?.let { "Back in ~$it min" } ?: "Busy").joinToString(" · "),
                style = ds(11f, 400), color = Muted)
        }
        AppToggle(a.available, { if (!busy) onChange(it) })
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
}

// ── Drivers, Alerts, Support (not designed yet) ─────────────────────────────────────────────────────────────────

/** Admin tabs without a phone design yet: they point to the desktop admin app. */
@Composable
fun AdminDesktopOnlyScreen(title: String, what: String) {
    Column(Modifier.fillMaxSize().background(White)) {
        AdminHeader(title, what, "Desktop", height = 120.dp)
        Text("$title is in the desktop admin app for now. It comes to the phone once it's designed.", style = ds(13f, 600, lineHeight = 18f), color = Muted,
            modifier = Modifier.padding(20.dp))
    }
}

private fun initials(name: String) = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

@OptIn(ExperimentalTime::class)
private fun time(at: Long): String {
    if (at == 0L) return ""
    val t = Instant.fromEpochMilliseconds(at).toLocalDateTime(TimeZone.currentSystemDefault())
    val h = if (t.hour % 12 == 0) 12 else t.hour % 12
    return "$h:${t.minute.toString().padStart(2, '0')} ${if (t.hour < 12) "AM" else "PM"}"
}
