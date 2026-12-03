package com.tinride.ui.screens.trip

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppCard
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.HeroHeader
import com.tinride.shared.ui.component.ScreenPadding
import com.tinride.shared.ui.theme.DangerBadgeFill
import com.tinride.shared.ui.theme.DangerBadgeText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.ScanWindowCenter
import com.tinride.shared.ui.theme.ScanWindowEdge
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.support.ComplaintScreenDestination
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.publicvalue.multiplatform.qrcode.CodeType
import org.publicvalue.multiplatform.qrcode.ScannerWithPermissions

@Serializable
data class ScanDriverScreenDestination(val rideId: String)

/**
 * Spec 27 Scan Driver ID: before getting in, the passenger scans the QR on the driver's Tin Ride ID card and the
 * server confirms it belongs to this ride's driver (POST /rides/{id}/verify-driver).
 *
 * "Report" opens 30 Complaint with Safety and this ride chosen.
 */
@Composable
fun ScanDriverScreen(navController: NavController, rideId: String, viewModel: TripViewModel = koinViewModel()) {
    val check by viewModel.driverCheck.collectAsStateWithLifecycle()
    var scanning by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) { onDispose { viewModel.resetDriverCheck() } }
    LaunchedEffect(check) {
        if (check !is UIResponse.Loading) scanning = false
    }

    val result = (check as? UIResponse.Success)?.data
    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        HeroHeader(
            eyebrow = "Safety check",
            title = "Scan driver’s ID card",
            subtitle = "Your driver has arrived. Confirm they are a real Tin Ride driver before you get in.",
            onBack = { navController.popBackStack() },
            // Wraps after "real Tin" as on the design
            subtitleEnd = 16.dp,
        )
        // Design 27: everything flows from the header, 24 from the sides
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ScanWindow(scanning) { code ->
                scanning = false
                viewModel.verifyDriver(rideId, code)
            }
            when {
                result?.valid == true -> AppCard(Modifier.padding(top = 16.dp).fillMaxWidth(), fill = SuccessBadgeFill, border = null) {
                    Text("Driver confirmed", style = MaterialTheme.typography.titleLarge, color = SuccessBadgeText)
                    Text(result.message ?: "This is your Tin Ride driver. You can get in.", style = MaterialTheme.typography.bodyMedium, color = SuccessBadgeText)
                }
                result != null -> AppCard(Modifier.padding(top = 16.dp).fillMaxWidth(), fill = DangerBadgeFill, border = null) {
                    Text("Don't get in", style = MaterialTheme.typography.titleLarge, color = DangerBadgeText)
                    Text(result.message ?: "This ID card doesn't match your driver. Stay where you are and report it.",
                        style = MaterialTheme.typography.bodyMedium, color = DangerBadgeText)
                }
                check is UIResponse.Error -> Text((check as UIResponse.Error).error, style = MaterialTheme.typography.bodyMedium, color = DangerBadgeText,
                    modifier = Modifier.padding(top = 16.dp))
                else -> Text(
                    "Point your camera at the QR code on the driver’s ID card",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 19.6.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 30.dp).paddingFromBaseline(top = 29.dp),
                )
            }
            if (result?.valid == true) {
                AppButton("Back to my trip", modifier = Modifier.padding(top = 14.dp).fillMaxWidth()) { navController.popBackStack() }
            } else {
                AppButton(
                    text = if (result != null || check is UIResponse.Error) "Scan again" else "Scan ID card",
                    style = ButtonStyle.Dark,
                    enabled = !scanning,
                    loading = (check as? UIResponse.Loading)?.isLoading == true,
                    height = 58.dp,
                    radius = 18.dp,
                    outline = Yellow,
                    textStyle = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 14.dp).fillMaxWidth(),
                ) {
                    viewModel.resetDriverCheck()
                    scanning = true
                }
                Text(
                    "Driver can’t show an ID? Report",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline),
                    color = Ink,
                    modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 26.dp).clickable { navController.navigate(ComplaintScreenDestination(topic = "Safety", rideId = rideId)) },
                )
            }
        }
    }
}

/**
 * The scan window (design: 342 × 300, r28, dark radial gradient): yellow corner brackets, the dashed card outline,
 * the glowing scan line with "ID CARD HERE". The camera runs inside while [scanning].
 */
@Composable
private fun ScanWindow(scanning: Boolean, onCode: (String) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(342f / 300f)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.radialGradient(listOf(ScanWindowCenter, ScanWindowEdge))),
        contentAlignment = Alignment.Center,
    ) {
        if (scanning) {
            ScannerWithPermissions(
                modifier = Modifier.fillMaxSize(),
                onScanned = { code ->
                    onCode(code)
                    true
                },
                types = listOf(CodeType.QR),
                enableTorch = false,
                permissionText = "Tin Ride needs the camera to scan the driver’s ID card. Allow it in Settings.",
                openSettingsLabel = "Open Settings",
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / 342f
            val corner = 52f * s
            val inset = 22f * s
            val stroke = Stroke(width = 6f * s)
            val r = CornerRadius(12f * s)
            listOf(
                Offset(inset, inset), Offset(size.width - inset - corner, inset),
                Offset(inset, size.height - inset - corner), Offset(size.width - inset - corner, size.height - inset - corner),
            ).forEach { drawRoundRect(Yellow, it, Size(corner, corner), r, style = stroke) }
            if (!scanning) {
                drawRoundRect(
                    Yellow,
                    Offset(65f * s, 83f * s),
                    Size(212f * s, 134f * s),
                    CornerRadius(13f * s),
                    style = Stroke(2f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * s, 4f * s))),
                )
            }
            // The scan line with its glow
            val y = 150f * s
            drawLine(Yellow.copy(alpha = 0.25f), Offset(22f * s, y), Offset(size.width - 22f * s, y), 14f * s)
            drawLine(Yellow, Offset(22f * s, y), Offset(size.width - 22f * s, y), 3f * s)
        }
        if (!scanning) {
            Text(
                "ID CARD HERE",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp),
                color = Yellow,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
