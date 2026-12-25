package com.tinride.ui.screens.profile

import androidx.compose.ui.graphics.vector.ImageVector
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher
import kotlinx.coroutines.launch
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.FileKitType
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.Line
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.LightStatusBarIcons
import com.tinride.core.util.appBuildNumber
import com.tinride.core.util.appVersionName
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.User
import com.tinride.shared.data.local.model.UserRole
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppTextField
import com.tinride.shared.ui.component.AppToggle
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.BackButtonOn
import com.tinride.shared.ui.component.ScreenPadding
import com.tinride.shared.ui.component.ToggleStyle
import com.tinride.shared.ui.component.initials
import com.tinride.shared.ui.theme.BuddyCat
import com.tinride.shared.ui.theme.BuddyFox
import com.tinride.shared.ui.theme.BuddyPanda
import com.tinride.shared.ui.theme.BuddyRabbit
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.auth.AuthViewModel
import com.tinride.ui.screens.auth.WelcomeScreenDestination
import com.tinride.ui.screens.trip.oneDecimal
import com.tinride.ui.screens.passenger.LanguageScreenDestination
import com.tinride.ui.screens.passenger.SettingsScreenDestination
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object ProfileScreenDestination

/** The buddy avatars from design 29: id sent to the server, emoji, background. */
enum class Buddy(val id: String, val emoji: String, val fill: Color) {
    BEAR("bear", "🐻", Yellow),
    RABBIT("rabbit", "🐰", BuddyRabbit),
    FOX("fox", "🦊", BuddyFox),
    PANDA("panda", "🐼", BuddyPanda),
    CAT("cat", "🐱", BuddyCat);

    companion object {
        fun from(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/**
 * Design 29 Profile: the ink header (buddy, name, area, rating), the buddy picker, name and phone with Save profile,
 * then the settings card. A tab for passengers; drivers open it from their avatar, so it has a back button then.
 *
 * Differences from the design: the phone is read-only (it's the login), and Log out is added at the end of the
 * settings card. The upload tile offers Take a photo (camera) or Choose from gallery, and uploads at once; with a
 * photo, the tile shows it and also offers Remove. A photo and a buddy are one choice: saving a buddy removes the photo (the server does it).
 * Not yet: dark mode, calendar, privacy, sign-in & security, language, complaints, help.
 */
@Composable
fun ProfileScreen(
    navController: NavController,
    viewModel: ProfileViewModel = koinViewModel(),
    authViewModel: AuthViewModel = koinViewModel(),
) {
    val user by koinInject<CurrentUser>().user.collectAsState()
    val save by viewModel.save.collectAsStateWithLifecycle()
    val photoState by viewModel.photo.collectAsStateWithLifecycle()
    val uploading = (photoState as? UIResponse.Loading)?.isLoading == true
    var photoMenu by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sendPhoto: (PlatformFile?) -> Unit = { file ->
        file?.let {
            scope.launch {
                val bytes = it.readBytes()
                // Checked here too, so a large photo isn't sent only to be refused
                if (bytes.size > 10 * 1024 * 1024) AppToast.showMessage("This photo is too large. Choose one under 10 MB.", isError = true)
                else viewModel.uploadPhoto(it.name, bytes)
            }
        }
    }
    val gallery = rememberFilePickerLauncher(type = FileKitType.Image, onResult = sendPhoto)
    // FileKit asks for the camera permission itself; a refusal comes back as no photo
    val camera = rememberCameraPickerLauncher(onResult = sendPhoto)
    val useLocation by viewModel.useLocation.collectAsStateWithLifecycle()
    val notifications by viewModel.rideNotifications.collectAsStateWithLifecycle()
    var name by rememberSaveable(user.name) { mutableStateOf(user.name.orEmpty()) }
    var buddy by rememberSaveable(user.avatar) { mutableStateOf(Buddy.from(user.avatar)) }
    var confirmLogout by remember { mutableStateOf(false) }
    var showSecurity by remember { mutableStateOf(false) }
    var phone by rememberSaveable(user.phoneNumber) { mutableStateOf(localPhone(user.phoneNumber)) }
    val soon: (String) -> Unit = { AppToast.showMessage("$it is coming soon.") }
    val fromAvatar = user.userRole == UserRole.DRIVER
    LightStatusBarIcons()

    LaunchedEffect(save) {
        when (val s = save) {
            is UIResponse.Success -> {
                AppToast.showMessage("Profile saved.")
                viewModel.resetSave()
            }
            is UIResponse.Error -> {
                AppToast.showMessage(s.error, isError = true)
                viewModel.resetSave()
            }
            else -> Unit
        }
    }
    LaunchedEffect(photoState) {
        when (val s = photoState) {
            is UIResponse.Success -> {
                AppToast.showMessage(if (user.profileImage != null) "Photo saved." else "Photo removed.")
                viewModel.resetPhoto()
            }
            is UIResponse.Error -> {
                AppToast.showMessage(s.error, isError = true)
                viewModel.resetPhoto()
            }
            else -> Unit
        }
    }
    val phoneChanged = phone.filter { it.isDigit() } != localPhone(user.phoneNumber).filter { it.isDigit() }
    val changed = name.trim() != user.name.orEmpty() || buddy?.id != user.avatar || phoneChanged

    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Ink))
        // Design 29 coordinates from here (y 0 = below the status bar)
        Box(Modifier.fillMaxWidth().height(772.dp)) {
            ProfileHeader(user, buddy, onBack = if (fromAvatar) ({ navController.popBackStack() }) else null)
            Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                Text("PICK YOUR BUDDY OR UPLOAD A PHOTO", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp), color = MutedStrong,
                    modifier = Modifier.paddingFromBaseline(top = 154.dp))
                Buddy.entries.forEachIndexed { i, option ->
                    BuddyChoice(option, selected = option == buddy, modifier = Modifier.padding(start = (i * 59.445).dp, top = 169.dp)) { buddy = option }
                }
                UploadChoice(
                    photoUrl = user.profileImage,
                    // The photo is the current choice unless a buddy was just picked (not saved yet)
                    selected = user.profileImage != null && buddy == null,
                    busy = uploading,
                    modifier = Modifier.padding(start = 298.03.dp, top = 168.dp),
                ) { photoMenu = true }

                FieldTitle("Full name", 0.dp)
                FieldTitle("Phone", 179.dp)
                AppTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    placeholder = "Your name",
                    height = 46.dp,
                    borderWidth = 0.dp,
                    textStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(top = 253.dp).width(171.dp),
                    shapeRadius = 12.dp,
                )
                AppTextField(
                    value = phone,
                    onValueChange = { input -> phone = input.filter { it.isDigit() || it == ' ' }.take(13) },
                    placeholder = "803 123 4567",
                    height = 46.dp,
                    borderWidth = 0.dp,
                    textStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.padding(start = 179.dp, top = 253.dp).width(171.dp),
                    shapeRadius = 12.dp,
                )
                AppButton(
                    text = "Save profile",
                    enabled = name.isNotBlank(),
                    loading = (save as? UIResponse.Loading)?.isLoading == true,
                    height = 39.23.dp,
                    radius = 14.dp,
                    textStyle = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 309.dp).fillMaxWidth(),
                ) {
                    when {
                        !changed -> AppToast.showMessage("Your profile is up to date.")
                        phoneChanged -> {
                            AppToast.showMessage("Changing your phone number is coming soon. Your name was saved.")
                            viewModel.save(name, buddy?.id)
                        }
                        else -> viewModel.save(name, buddy?.id)
                    }
                }

                // Settings card (y 360.23, 411.42 tall; rows 45.22 apart with a divider between)
                Column(Modifier.padding(top = 360.23.dp).fillMaxWidth().height(411.42.dp).clip(RoundedCornerShape(18.dp)).background(CardFill)) {
                    SettingRow("Location", subtitle = if (useLocation) "On · used to find your pickup spot" else "Off", height = 48.63.dp) {
                        AppToggle(useLocation, viewModel::setUseLocation, style = ToggleStyle.Yellow)
                    }
                    SettingRow("Dark mode") { AppToggle(false, { soon("Dark mode") }, style = ToggleStyle.Yellow) }
                    SettingRow("Ride notifications") { AppToggle(notifications, viewModel::setRideNotifications, style = ToggleStyle.Yellow) }
                    SettingRow("Calendar · scheduled drives", value = "›", onClick = { soon("Calendar") })
                    SettingRow("Privacy", value = "›", onClick = { navController.navigate(SettingsScreenDestination) })
                    SettingRow("Sign-in & security", value = "›", onClick = { showSecurity = true })
                    SettingRow("Language", value = "English ›", onClick = { navController.navigate(LanguageScreenDestination) })
                    SettingRow("Send a complaint to Tin HQ", value = "›", strongValue = true, onClick = { navController.navigate(com.tinride.ui.screens.support.ComplaintScreenDestination()) })
                    SettingRow("Help and FAQ", value = "›", strongValue = true, divider = false, onClick = { soon("Help") })
                }
            }
        }
        Text(
            "Version $appVersionName ($appBuildNumber)",
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }

    // Camera or gallery, and Remove with a photo (the design draws only the upload tile)
    if (photoMenu) {
        PhotoMenu(
            hasPhoto = user.profileImage != null,
            onCamera = { photoMenu = false; camera.launch() },
            onGallery = { photoMenu = false; gallery.launch() },
            onRemove = { photoMenu = false; viewModel.removePhoto() },
            onDismiss = { photoMenu = false },
        )
    }

    // Sign-in & security: a sheet the design doesn't draw, holding Log out (the passenger designs have no other)
    if (showSecurity) {
        AlertDialog(
            onDismissRequest = { showSecurity = false },
            containerColor = White,
            title = { Text("Sign-in & security", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text("2-step verification, fingerprint unlock and devices are in Settings. You can also log out of this phone.",
                    style = MaterialTheme.typography.bodySmall, color = Muted)
            },
            confirmButton = {
                TextButton(onClick = { showSecurity = false; confirmLogout = true }) {
                    Text("Log out", color = Danger, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSecurity = false; navController.navigate(SettingsScreenDestination) }) {
                    Text("Open Settings", color = Ink, style = MaterialTheme.typography.labelLarge)
                }
            },
        )
    }
    if (confirmLogout) {
        LogoutDialog(onDismiss = { confirmLogout = false }) {
            confirmLogout = false
            authViewModel.logout {
                navController.navigate(WelcomeScreenDestination) { popUpTo(navController.graph.id) { inclusive = true } }
            }
        }
    }
}

/** The ink header (design: 128 tall, bottom r32; buddy 82 r26 at 24,26; name 22 px; area in yellow; rating). */
@Composable
private fun ProfileHeader(user: User, buddy: Buddy?, onBack: (() -> Unit)?) {
    Box(Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)).background(Ink).padding(horizontal = 24.dp)) {
        Box(
            Modifier.padding(top = 26.dp).size(82.dp).clip(RoundedCornerShape(26.dp)).background(buddy?.fill ?: Yellow)
                .border(3.dp, Yellow, RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center,
        ) {
            when {
                buddy != null -> Text(buddy.emoji, fontSize = 44.sp)
                user.profileImage != null -> AsyncImage(user.profileImage, contentDescription = user.name,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else -> Text(initials(user.name), style = MaterialTheme.typography.displaySmall, color = Ink)
            }
        }
        Text(user.name ?: "Your name", style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = (-0.5).sp), color = White,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 98.dp).paddingFromBaseline(top = 59.5.dp))
        listOfNotNull(user.state, user.localGovernment).joinToString(" · ").ifEmpty { null }?.let {
            Text(it, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Yellow,
                modifier = Modifier.padding(start = 98.dp).paddingFromBaseline(top = 76.5.dp))
        }
        val stats = listOfNotNull(
            user.rating?.let { "★ ${oneDecimal(it)} ${if (user.userRole == UserRole.DRIVER) "driver" else "rider"} rating" },
            user.trips?.let { "$it trips" },
        ).joinToString(" · ")
        if (stats.isNotEmpty()) {
            Text(stats, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = DisabledText,
                modifier = Modifier.padding(start = 98.dp).paddingFromBaseline(top = 93.5.dp))
        }
        // Drivers open Profile from their avatar; their way back (not in the passenger design)
        onBack?.let { BackButton(it, on = BackButtonOn.Dark, size = 32.dp, modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp)) }
    }
}

/** Where the profile photo comes from: take one with the camera or pick one from the gallery; remove the current one. */
@Composable
private fun PhotoMenu(hasPhoto: Boolean, onCamera: () -> Unit, onGallery: () -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text(if (hasPhoto) "Change your photo" else "Add a photo", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                PhotoMenuRow("Take a photo", TinIcons.Camera, Ink, onCamera)
                PhotoMenuRow("Choose from gallery", TinIcons.Upload, Ink, onGallery)
                if (hasPhoto) PhotoMenuRow("Remove photo", TinIcons.Close, Danger, onRemove)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Ink, style = MaterialTheme.typography.labelLarge) }
        },
    )
}

@Composable
private fun PhotoMenuRow(text: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, color = color, modifier = Modifier.padding(start = 14.dp))
    }
}

/** A buddy (design: 50 circle in its colour, 28 px emoji; selected has a 3 px ink ring). */
@Composable
private fun BuddyChoice(buddy: Buddy, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(50.dp).clip(CircleShape).background(buddy.fill)
            .then(if (selected) Modifier.border(3.dp, Ink, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(buddy.emoji, fontSize = 28.sp)
    }
}

/**
 * Upload a photo (design: 51 × 52 dashed outline, r24, camera 22). With a photo it shows the photo, with the 3 px ink
 * ring of a selected buddy when the photo is the current choice; a spinner while uploading.
 */
@Composable
private fun UploadChoice(photoUrl: String?, selected: Boolean, busy: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(50.97.dp, 52.dp).clip(RoundedCornerShape(24.dp))
            .then(if (selected) Modifier.border(3.dp, Ink, RoundedCornerShape(24.dp)) else Modifier)
            .drawBehind {
                if (photoUrl != null) return@drawBehind
                val w = 2.dp.toPx()
                drawRoundRect(
                    MutedStrong,
                    topLeft = Offset(w / 2, w / 2),
                    size = Size(size.width - w, size.height - w),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()),
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .clickable(enabled = !busy, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            busy -> CircularProgressIndicator(color = Ink, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            photoUrl != null -> AsyncImage(photoUrl, contentDescription = "Your photo", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(if (selected) 3.dp else 0.dp).clip(RoundedCornerShape(21.dp)))
            else -> Icon(TinIcons.CameraProfile, contentDescription = "Upload a photo", tint = Ink, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun FieldTitle(text: String, x: androidx.compose.ui.unit.Dp) {
    Text(text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = MutedStrong,
        modifier = Modifier.padding(start = x).paddingFromBaseline(top = 246.dp))
}

/** A settings row (design: 45.22 tall; 14 px ExtraBold title, 11 px subtitle, 13 px value; 1 px divider below). */
@Composable
private fun SettingRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    strongValue: Boolean = false,
    height: androidx.compose.ui.unit.Dp = 45.22.dp,
    divider: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Box(Modifier.fillMaxWidth().height(height).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Column(Modifier.align(Alignment.CenterStart).padding(start = 15.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = MutedStrong)
            }
        }
        Row(Modifier.align(Alignment.CenterEnd).padding(end = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            value?.let {
                Text(it, style = if (strongValue) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, color = MutedStrong)
            }
            trailing()
        }
        if (divider) Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 1.dp).fillMaxWidth().height(1.dp).background(Line))
    }
}

/** Confirm before logging out (used by Profile and Park Account). */
@Composable
fun LogoutDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text("Log out?", style = MaterialTheme.typography.titleLarge) },
        text = { Text("You'll need a new code to log back in.", style = MaterialTheme.typography.bodySmall, color = Muted) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Log out", color = Danger, style = MaterialTheme.typography.labelLarge) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Ink, style = MaterialTheme.typography.labelLarge) } },
    )
}

/** "+2348031234567" → "803 123 4567", as on the design. */
fun localPhone(phone: String?): String {
    val digits = phone.orEmpty().filter { it.isDigit() }.removePrefix("234").removePrefix("0")
    if (digits.length != 10) return phone.orEmpty()
    return "${digits.substring(0, 3)} ${digits.substring(3, 6)} ${digits.substring(6)}"
}
