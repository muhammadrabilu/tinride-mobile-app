package com.tinride.admin.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tinride.admin.api.AdminApi
import com.tinride.admin.api.Session
import com.tinride.admin.ui.drivers.DriversScreen
import com.tinride.admin.ui.fares.FaresScreen
import com.tinride.admin.ui.payments.PaymentsScreen
import com.tinride.admin.ui.login.LoginScreen
import com.tinride.admin.ui.overview.OverviewScreen
import com.tinride.shared.ui.theme.AppTheme
import com.tinride.shared.ui.theme.Muted
import kotlinx.coroutines.launch

/** The rail's sections. A new screen: add an entry here and a branch in Shell's `when`. */
private enum class Section(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Filled.Dashboard),
    DRIVERS("Drivers", Icons.Filled.DirectionsCar),
    PAYMENTS("Payments", Icons.AutoMirrored.Filled.ReceiptLong),
    FARES("Fares", Icons.Filled.Payments),
}

/** What every screen gets: the API, and a callback after it changed something (to refresh badges). */
class ScreenContext(val api: AdminApi, val onChanged: () -> Unit)

@Composable
fun AdminApp(api: AdminApi, session: Session) {
    AppTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (session.token == null) LoginScreen(api, session) else Shell(api, session)
        }
    }
}

@Composable
private fun Shell(api: AdminApi, session: Session) {
    var section by remember { mutableStateOf(Section.OVERVIEW) }
    val scope = rememberCoroutineScope()
    val ctx = remember { ScreenContext(api) {} }

    Row(Modifier.fillMaxSize()) {
        NavigationRail(Modifier.fillMaxHeight()) {
            Text(
                "Tinride\nAdmin",
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            Section.entries.forEach { item ->
                NavigationRailItem(
                    selected = section == item,
                    onClick = { section = item },
                    label = { Text(item.label) },
                    icon = { Icon(item.icon, contentDescription = item.label) },
                )
            }
            Spacer(Modifier.weight(1f))
            Column(Modifier.padding(8.dp)) {
                Text(session.phoneNumber.orEmpty(), style = MaterialTheme.typography.labelSmall, color = Muted)
                session.endsAt?.let {
                    Text("Session ends ${formatClock(it)}", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
            }
            NavigationRailItem(
                selected = false,
                onClick = {
                    scope.launch {
                        api.logout()
                        session.end()
                    }
                },
                label = { Text("Log out") },
                icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Log out") },
            )
        }
        VerticalDivider()
        when (section) {
            Section.OVERVIEW -> OverviewScreen(ctx)
            Section.DRIVERS -> DriversScreen(ctx)
            Section.PAYMENTS -> PaymentsScreen(ctx)
            Section.FARES -> FaresScreen(ctx)
        }
    }
}
