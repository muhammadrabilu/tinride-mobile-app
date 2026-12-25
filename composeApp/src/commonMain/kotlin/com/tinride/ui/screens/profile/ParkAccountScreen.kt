package com.tinride.ui.screens.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.data.local.model.CurrentUser
import com.tinride.data.repositories.ParkRepository
import com.tinride.shared.data.local.model.ParkStaff
import com.tinride.shared.ui.component.InitialsAvatar
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.auth.AuthViewModel
import com.tinride.ui.screens.auth.WelcomeScreenDestination
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object ParkAccountScreenDestination

@KoinViewModel
class ParkAccountViewModel(private val parks: ParkRepository) : ViewModel() {
    val account = parks.account

    fun load() {
        viewModelScope.launch { parks.loadAccount() }
    }
}

/**
 * Design 16 Park account (the park's Account tab), at the design's coordinates: header, verification, plaque & gate
 * QR, money ledger, team, plan, support, Log out. Data from GET /park/account (docs/api/park.md); sections show "—"
 * or a short note until it arrives. Reports, inviting staff and support say they're coming soon.
 */
@Composable
fun ParkAccountScreen(
    navController: NavController,
    viewModel: ParkAccountViewModel = koinViewModel(),
    authViewModel: AuthViewModel = koinViewModel(),
) {
    val user by koinInject<CurrentUser>().user.collectAsState()
    val account by viewModel.account.collectAsStateWithLifecycle()
    var confirmLogout by remember { mutableStateOf(false) }
    val soon: (String) -> Unit = { AppToast.showMessage("$it is coming soon.") }
    LaunchedEffect(Unit) { viewModel.load() }
    val a = account
    val park = a?.park
    val name = park?.name?.ifBlank { null } ?: user.name ?: "Your park"

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        // Header (y 22)
        Box(Modifier.fillMaxWidth().height(78.dp)) {
            InitialsAvatar(name, size = 56.dp, corner = 18.dp, fill = Yellow, textColor = Ink, modifier = Modifier.padding(top = 22.dp))
            Text(name, style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 66.dp).paddingFromBaseline(top = 50.dp))
            Text(
                listOfNotNull(park?.address ?: user.area, park?.since?.let { "since $it" }).joinToString(" · "),
                style = small11, color = Muted, modifier = Modifier.padding(start = 66.dp).paddingFromBaseline(top = 66.dp),
            )
        }

        // Verification (ink 89 tall at y 92)
        val v = a?.verification
        Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(89.dp).clip(RoundedCornerShape(20.dp)).background(Ink).padding(horizontal = 16.dp)) {
            Icon(TinIcons.Crown, contentDescription = null, tint = Yellow, modifier = Modifier.padding(top = 19.5.dp).size(24.dp))
            Text(v?.title ?: "Verification", style = MaterialTheme.typography.titleSmall, color = White, modifier = Modifier.padding(start = 34.dp).paddingFromBaseline(top = 30.dp))
            Text(v?.detail ?: "Tin Ride visits every park before it goes live", style = small11, color = White,
                modifier = Modifier.padding(start = 34.dp).paddingFromBaseline(top = 44.dp))
            if (v?.level != null && v.levels != null) {
                Pill("Level ${v.level} of ${v.levels}", Yellow, Ink, Modifier.align(Alignment.TopEnd).padding(top = 22.dp))
            }
            Row(Modifier.paddingFromBaseline(top = 70.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                (v?.checks ?: listOf("On-site visit", "50+ trips", "4.5★ rating")).forEach { check ->
                    Text(if (v != null) "✓ $check" else check, style = small11, color = White)
                }
            }
        }

        // Plaque & gate QR
        SectionLabel("Plaque & gate QR", 32.dp)
        Box(Modifier.fillMaxWidth().height(114.dp).clip(RoundedCornerShape(18.dp)).background(White).border(1.dp, Line, RoundedCornerShape(18.dp))) {
            val qr = a?.plaque?.qr
            if (qr != null) {
                Image(rememberQrCodePainter(qr), contentDescription = "Your park's gate QR", modifier = Modifier.padding(start = 15.dp, top = 18.dp).size(89.dp, 78.dp))
            } else {
                Icon(TinIcons.Qr, contentDescription = null, tint = Line, modifier = Modifier.padding(start = 35.dp, top = 32.dp).size(50.dp))
            }
            Text("Verified plaque", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 103.dp).paddingFromBaseline(top = 27.dp))
            Text(
                "Passengers scan this at your gate to confirm your park is real and see live departures.",
                style = small11.copy(lineHeight = 14.sp), color = Muted,
                modifier = Modifier.padding(start = 103.dp, end = 30.dp).paddingFromBaseline(top = 43.dp),
            )
            a?.plaque?.installedOn?.let {
                Pill("Installed $it", SuccessBadgeFill, SuccessBadgeText, Modifier.padding(start = 103.dp, top = 80.dp))
            }
        }

        // Money ledger
        SectionLabel("Money ledger · this month", 32.dp)
        val l = a?.ledger
        Box(Modifier.fillMaxWidth().height(198.dp).clip(RoundedCornerShape(18.dp)).background(White).border(1.dp, Line, RoundedCornerShape(18.dp)).padding(horizontal = 15.dp)) {
            Figure("Tickets sold", l?.ticketsSold?.toString(), 0.dp, 26.dp, large = true)
            Figure("Collected at park", l?.collected?.let(::naira), 165.dp, 26.dp, large = true)
            Figure("Cash", l?.cash?.let(::naira), 0.dp, 75.dp, large = false)
            Figure("Transfer", l?.transfer?.let(::naira), 165.dp, 75.dp, large = false)
            OutlineAction("PDF report", TinIcons.File, Modifier.padding(top = 107.dp).width(156.dp)) { soon("Reports") }
            OutlineAction("Excel", TinIcons.List, Modifier.padding(start = 164.dp, top = 107.dp).width(156.dp)) { soon("Reports") }
            Text("Passengers pay you directly. This ledger only tracks what your staff mark as paid.", style = small11.copy(lineHeight = 14.sp), color = Muted,
                modifier = Modifier.padding(end = 30.dp).paddingFromBaseline(top = 166.dp))
        }

        // Your team
        SectionLabel("Your team", 32.dp)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(White).border(1.dp, Line, RoundedCornerShape(18.dp)).padding(horizontal = 15.dp)) {
            val team = a?.team.orEmpty()
            if (team.isEmpty()) {
                Text("No staff added yet.", style = small11, color = Muted, modifier = Modifier.paddingFromBaseline(top = 30.dp))
            }
            team.forEachIndexed { i, staff -> StaffRow(staff, divider = i < team.lastIndex) }
            Row(
                Modifier.padding(top = if (team.isEmpty()) 16.dp else 1.dp, bottom = 15.dp).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp))
                    .background(Ink).clickable { soon("Inviting staff") },
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(TinIcons.Plus, contentDescription = null, tint = Yellow, modifier = Modifier.size(16.dp))
                Text("Invite staff by phone", style = MaterialTheme.typography.labelLarge, color = Yellow)
            }
        }

        a?.plan?.let { plan ->
            SectionLabel("Plan", 32.dp)
            InfoCard(TinIcons.Bolt, plan.name, plan.detail, Modifier) {
                if (plan.active) Pill("Active", Yellow, Ink, Modifier.align(Alignment.CenterEnd))
            }
        }

        SectionLabel("Support", 32.dp)
        InfoCard(TinIcons.Help, "Talk to Tin Ride", "Chat or call your account officer", Modifier.clickable { soon("Talking to Tin Ride") }) {
            Icon(TinIcons.ChevronRight, contentDescription = null, tint = Ink, modifier = Modifier.align(Alignment.CenterEnd).size(18.dp))
        }

        // Log out (white 54, r16, line)
        Box(
            Modifier.padding(top = 14.dp, bottom = 12.dp).fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(White)
                .border(1.dp, Line, RoundedCornerShape(16.dp)).clickable { confirmLogout = true },
            contentAlignment = Alignment.Center,
        ) { Text("Log out", style = MaterialTheme.typography.titleMedium) }
        Text("Delete my account", style = MaterialTheme.typography.titleSmall, color = com.tinride.shared.ui.theme.Danger,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 28.dp)
                .clickable { navController.navigate(DeleteAccountScreenDestination) }.padding(8.dp))
    }

    if (confirmLogout) {
        LogoutDialog(onDismiss = { confirmLogout = false }) {
            confirmLogout = false
            authViewModel.logout { navController.navigate(WelcomeScreenDestination) { popUpTo(navController.graph.id) { inclusive = true } } }
        }
    }
}

private val small11: TextStyle
    @Composable get() = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal)

/** 12 px ExtraBold caps label; [baseline] below the previous block's bottom. */
@Composable
private fun SectionLabel(text: String, baseline: Dp) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.6.sp), color = Muted,
        modifier = Modifier.paddingFromBaseline(top = baseline, bottom = 11.dp))
}

/** A 19-tall badge (10.5 px ExtraBold). */
@Composable
private fun Pill(text: String, fill: Color, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.height(19.dp).clip(CircleShape).background(fill).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun Figure(label: String, value: String?, x: Dp, labelBaseline: Dp, large: Boolean) {
    Text(label, style = small11, color = Muted, modifier = Modifier.padding(start = x).paddingFromBaseline(top = labelBaseline))
    Text(
        value ?: "—",
        style = if (large) MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp) else MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = x).paddingFromBaseline(top = labelBaseline + if (large) 23.dp else 17.dp),
    )
}

@Composable
private fun OutlineAction(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(40.dp).clip(RoundedCornerShape(12.dp)).background(White).border(1.dp, Line, RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** A team member (design: 34 avatar r11, name and role, Active badge; 51 pitch with a divider 42 below the top). */
@Composable
private fun StaffRow(staff: ParkStaff, divider: Boolean) {
    Box(Modifier.fillMaxWidth().height(51.dp).padding(top = 8.dp)) {
        InitialsAvatar(staff.name, size = 34.dp, corner = 11.dp, fill = Ink, textColor = Yellow, modifier = Modifier.padding(top = 15.dp))
        Text(staff.name, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 44.dp).paddingFromBaseline(top = 29.5.dp))
        Text(staff.role, style = small11, color = Muted, modifier = Modifier.padding(start = 44.dp).paddingFromBaseline(top = 43.5.dp))
        if (staff.active) Pill("Active", SuccessBadgeFill, SuccessBadgeText, Modifier.align(Alignment.TopEnd).padding(top = 22.5.dp))
        if (divider) Box(Modifier.padding(top = 57.dp).fillMaxWidth().height(1.dp).background(Line))
    }
}

/** A 59-tall white card with a 22 px icon, title and detail, and a trailing slot. */
@Composable
private fun InfoCard(icon: ImageVector, title: String, detail: String?, modifier: Modifier, trailing: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    Box(modifier.fillMaxWidth().height(59.dp).clip(RoundedCornerShape(18.dp)).background(White).border(1.dp, Line, RoundedCornerShape(18.dp)).padding(horizontal = 15.dp)) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.padding(top = 18.5.dp).size(22.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 32.dp).paddingFromBaseline(top = 27.dp))
        detail?.let { Text(it, style = small11, color = Muted, modifier = Modifier.padding(start = 32.dp).paddingFromBaseline(top = 41.dp)) }
        trailing()
    }
}
