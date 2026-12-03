package com.tinride.ui.screens.passenger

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.RideHours
import com.tinride.core.util.now
import com.tinride.data.repositories.RideRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.Vehicle
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.HeroHeader
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.shared.ui.theme.YellowNote
import com.tinride.ui.screens.booking.RouteMarkers
import com.tinride.ui.screens.home.HomeScreenDestination
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@Serializable
object ScheduleScreenDestination

@KoinViewModel
class ScheduleViewModel(private val rides: RideRepository) : ViewModel() {
    val draft = rides.draft
    val schedule = rides.schedule

    fun schedule(vehicle: Vehicle, at: Long, weekdays: Boolean, goAndCome: Boolean) {
        viewModelScope.launch { rides.schedule(vehicle, at, weekdays, goAndCome) }
    }

    fun reset() = rides.resetSchedule()
}

/**
 * Design 22 Schedule: date and time, the route, Car / Keke / Motorcycle, Once / Weekdays, Go & Come, the hours note,
 * a summary, Confirm schedule (POST /rides/scheduled). Only weekdays between 10:00 AM and 3:30 PM can be picked.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
fun ScheduleScreen(navController: NavController, viewModel: ScheduleViewModel = koinViewModel()) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val state by viewModel.schedule.collectAsStateWithLifecycle()
    var date by rememberSaveable { mutableStateOf(nextWeekday().toString()) }
    var minutes by rememberSaveable { mutableIntStateOf(10 * 60) }
    var vehicle by rememberSaveable { mutableStateOf(draft.vehicle ?: Vehicle.CAR) }
    var weekdays by rememberSaveable { mutableStateOf(false) }
    var goAndCome by rememberSaveable { mutableStateOf(draft.goAndCome) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val day = LocalDate.parse(date)
    val withinHours = minutes in (10 * 60) until (15 * 60 + 30)

    LaunchedEffect(state) {
        when (val s = state) {
            is UIResponse.Success -> {
                AppToast.showMessage("Ride scheduled. We'll remind you before pickup.")
                viewModel.reset()
                navController.navigate(HomeScreenDestination) { popUpTo<HomeScreenDestination> { inclusive = true } }
            }
            is UIResponse.Error -> AppToast.showMessage(s.error, isError = true).also { viewModel.reset() }
            else -> Unit
        }
    }

    Column(Modifier.fillMaxSize().background(White)) {
        HeroHeader(
            eyebrow = "Schedule", title = "Book for later",
            subtitle = "Pick the date and time. We remind you and match a driver before pickup.",
            onBack = { navController.popBackStack() },
        )
        Box(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Box(Modifier.fillMaxWidth().height(500.dp)) {
                // y below is the design's minus the header (180.8)
                Text("Date", style = ds(12f, 700), color = MutedStrong, modifier = Modifier.baselineAt(baseline = 30.dp))
                Text("Time", style = ds(12f, 700), color = MutedStrong, modifier = Modifier.baselineAt(x = 176.dp, baseline = 30.dp))
                PickerBox(formatDate(day), TinIcons.Calendar, Modifier.padding(top = 39.dp)) { pickDate = true }
                PickerBox(formatTime(minutes), TinIcons.Clock, Modifier.padding(start = 176.dp, top = 39.dp), error = !withinHours) { pickTime = true }

                // Route
                Box(Modifier.padding(top = 109.dp).fillMaxWidth().height(72.dp).clip(RoundedCornerShape(16.dp)).background(CardFill)) {
                    RouteMarkers(Modifier.padding(start = 15.dp, top = 19.dp).height(34.dp), book = true)
                    Text(draft.pickup?.name ?: "Choose a pickup", style = ds(14f, 700), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 15.dp).baselineAt(x = 41.dp, baseline = 27.dp))
                    Text(draft.dropoff?.name ?: "Choose a destination", style = ds(14f, 700), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 15.dp).baselineAt(x = 41.dp, baseline = 56.dp))
                }

                Text("RIDE WITH", style = ds(12f, 800, 0.5f), color = MutedStrong, modifier = Modifier.baselineAt(baseline = 205.dp))
                Row(Modifier.padding(top = 220.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Vehicle.entries.forEach { v -> Choice(v.label, v == vehicle, Modifier.weight(1f)) { vehicle = v } }
                }
                Text("REPEAT", style = ds(12f, 800, 0.5f), color = MutedStrong, modifier = Modifier.baselineAt(baseline = 290.dp))
                Row(Modifier.padding(top = 305.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice("Once", !weekdays, Modifier.weight(1f)) { weekdays = false }
                    Choice("Weekdays", weekdays, Modifier.weight(1f)) { weekdays = true }
                }

                // Go & Come
                Box(Modifier.padding(top = 363.dp).fillMaxWidth().height(51.dp).clip(RoundedCornerShape(16.dp)).background(CardFill).clickable { goAndCome = !goAndCome }) {
                    Text("Go & Come (driver brings you back)", style = ds(13f, 700), modifier = Modifier.baselineAt(x = 15.dp, baseline = 30.5.dp))
                    Box(
                        Modifier.align(Alignment.CenterEnd).padding(end = 15.dp).height(25.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (goAndCome) Yellow else White).padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(if (goAndCome) "On" else "Off", style = ds(12f, 700)) }
                }

                // Hours note
                Row(
                    Modifier.padding(top = 426.dp).fillMaxWidth().height(37.dp).clip(RoundedCornerShape(14.dp)).background(YellowNote)
                        .border(1.dp, Yellow, RoundedCornerShape(14.dp)),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(TinIcons.ClockSmall, contentDescription = null, tint = Ink, modifier = Modifier.size(14.dp))
                    Text("Rides run Mon–Fri, 10:00 AM – 3:30 PM only", style = ds(12f, 800), color = if (withinHours) Ink else Danger)
                }
                Text(
                    "${vehicle.label} · ${shortDay(day)} · ${formatTime(minutes)} · ${if (weekdays) "Weekdays" else "Once"}",
                    style = ds(12f, 600), color = MutedStrong, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 487.dp),
                )
            }
        }
        AppButton(
            "Confirm schedule",
            style = ButtonStyle.Dark,
            outline = Yellow,
            height = 60.dp,
            radius = 18.dp,
            textStyle = ds(16f, 800),
            enabled = withinHours && draft.complete,
            loading = (state as? UIResponse.Loading)?.isLoading == true,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = designBottom(28.dp)).fillMaxWidth(),
        ) {
            val at = LocalDateTime(day, LocalTime(minutes / 60, minutes % 60)).toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
            viewModel.schedule(vehicle, at, weekdays, goAndCome)
        }
    }

    if (pickDate) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = Instant.fromEpochMilliseconds(utcTimeMillis).toLocalDateTime(TimeZone.UTC).date
                    return d >= now().date && d.dayOfWeek != DayOfWeek.SATURDAY && d.dayOfWeek != DayOfWeek.SUNDAY
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { date = Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date.toString() }
                    pickDate = false
                }) { Text("OK", style = ds(13f, 800), color = Ink) }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancel", style = ds(13f, 800), color = Ink) } },
        ) { DatePicker(state = picker) }
    }
    if (pickTime) {
        val picker = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = false)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            containerColor = White,
            confirmButton = {
                TextButton(onClick = { minutes = picker.hour * 60 + picker.minute; pickTime = false }) { Text("OK", style = ds(13f, 800), color = Ink) }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text("Cancel", style = ds(13f, 800), color = Ink) } },
            text = { TimePicker(state = picker) },
        )
    }
}

/** A date or time box (design: 166 × 58, r14, card fill, 2 px yellow edge; 15 px ExtraBold; icon on the right). */
@Composable
private fun PickerBox(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, error: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(modifier.size(166.dp, 58.dp).clip(shape).background(CardFill).border(2.dp, if (error) Danger else Yellow, shape).clickable(onClick = onClick)) {
        Text(text, style = ds(15f, 800), modifier = Modifier.baselineAt(x = 14.dp, baseline = 34.5.dp))
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp).size(16.dp))
    }
}

/** A choice (design: 46 tall, r14; selected yellow with a 2 px ink edge, others card fill). */
@Composable
private fun Choice(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.height(46.dp).clip(shape).background(if (selected) Yellow else CardFill)
            .then(if (selected) Modifier.border(2.dp, Ink, shape) else Modifier).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = ds(13f, 800)) }
}

/** The next weekday from today (tomorrow at the earliest). */
private fun nextWeekday(): LocalDate {
    var d = now().date.plus(DatePeriod(days = 1))
    while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) d = d.plus(DatePeriod(days = 1))
    return d
}

/** 2026-11-16 → "11/16/2026", as on the design. */
private fun formatDate(d: LocalDate) = "${d.month.ordinal + 1}/${d.day}/${d.year}"

/** 600 → "10:00 AM". */
private fun formatTime(minutes: Int): String {
    val h = minutes / 60; val m = minutes % 60
    return "${if (h % 12 == 0) 12 else h % 12}:${m.toString().padStart(2, '0')} ${if (h < 12) "AM" else "PM"}"
}

/** "Mon 16 Nov". */
private fun shortDay(d: LocalDate) =
    "${d.dayOfWeek.name.take(1)}${d.dayOfWeek.name.substring(1, 3).lowercase()} ${d.day} ${d.month.name.take(1)}${d.month.name.substring(1, 3).lowercase()}"
