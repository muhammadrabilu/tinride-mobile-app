package com.tinride.ui.screens.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tinride.core.util.AppVersionInfo
import com.tinride.core.util.appBuildNumber
import com.tinride.core.util.appVersionName
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Yellow

/**
 * This build is below the server's minBuild. Covers the whole app (login included) with no close or
 * back, like WhatsApp's "date is wrong" screen: the only way out is updating from the store.
 */
@Composable
fun UpdateRequiredScreen(info: AppVersionInfo) {
    val uriHandler = LocalUriHandler.current
    Surface(Modifier.fillMaxSize(), color = com.tinride.shared.ui.theme.White) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(140.dp).background(Yellow, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = Ink,
                        modifier = Modifier.size(72.dp)
                    )
                }
                Text(
                    "Update Tin Ride",
                    modifier = Modifier.padding(top = 32.dp),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    info.message?.takeIf { it.isNotBlank() } ?: DEFAULT_MESSAGE,
                    modifier = Modifier.widthIn(max = 360.dp).padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Muted,
                    textAlign = TextAlign.Center
                )
            }

            AppButton(
                text = "Update now",
            ) {
                try {
                    uriHandler.openUri(info.updateUrl)
                } catch (e: Exception) {
                    println("ForceUpdate: can't open ${info.updateUrl}: ${e.message}")
                }
            }
            Spacer(Modifier.height(12.dp))
            // Tells support which build someone is stuck on
            Text(
                "Your version: $appVersionName ($appBuildNumber)",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

private const val DEFAULT_MESSAGE =
    "This version of Tin Ride is no longer supported. Update to the latest version."
