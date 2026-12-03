package com.tinride.ui.screens.errand

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.naira
import com.tinride.data.repositories.ErrandRepository
import com.tinride.data.repositories.RideRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.ErrandItem
import com.tinride.shared.data.local.model.ErrandNeed
import com.tinride.shared.data.local.model.ErrandRequest
import com.tinride.shared.data.local.model.ErrandSize
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppToggle
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.BackButtonOn
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.AddressHint
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.TrustFill
import com.tinride.shared.ui.theme.TrustEdge
import com.tinride.shared.ui.theme.TrustText
import com.tinride.shared.ui.theme.WarningBadgeFill
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.shared.ui.theme.YellowTint
import com.tinride.ui.screens.booking.PlacesScreenDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@Serializable
object ErrandScreenDestination

@KoinViewModel
class ErrandViewModel(private val errands: ErrandRepository, private val rides: RideRepository) : ViewModel() {
    val draft = errands.draft
    val estimate = errands.estimate
    val aikas = errands.aikas
    val request = errands.request
    val errand = errands.errand
    val route = rides.draft

    fun update(change: (ErrandRequest) -> ErrandRequest) = errands.update(change)
    fun estimate() { viewModelScope.launch { errands.estimate() } }
    fun loadAikas(filter: String) { viewModelScope.launch { errands.loadAikas(filter) } }
    fun send(aikaId: String) { viewModelScope.launch { errands.send(aikaId) } }
    fun resetRequest() = errands.resetRequest()
    fun load(id: String) { viewModelScope.launch { errands.load(id) } }
    fun rate(id: String, stars: Int, onError: (String) -> Unit) {
        viewModelScope.launch { errands.rate(id, stars)?.let(onError) }
    }
    fun reset() = errands.reset()

    /** "Deliver to": Places with the passenger's pickup kept; it comes back here with the address. */
    fun chooseAddress() = rides.startDraft(null, forErrand = true)
}

private val SHOPPING = listOf("Market shopping", "Groceries", "Pharmacy", "Food pick-up")
private val QUICK_ITEMS = listOf("Rice", "Eggs", "Tomatoes", "Bread", "Cooking oil", "Water", "Yam", "Malt")

/**
 * Design 23 Errand: yellow header with Aika Errand / Package; what you need; for Buy for me the kind of shopping,
 * the list and where to buy; the delivery address; budget; size; distance and weight; urgent and photo proof; the
 * fare estimate (from the server); then Choose your Aika. Package is the Delivery job.
 */
@Composable
fun ErrandScreen(navController: NavController, viewModel: ErrandViewModel = koinViewModel()) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val estimate by viewModel.estimate.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()

    // The address chosen in Places comes back as the route's destination
    LaunchedEffect(route.dropoff, route.forErrand) {
        if (route.forErrand && route.dropoff != null && route.dropoff != draft.deliverTo) viewModel.update { it.copy(deliverTo = route.dropoff) }
    }
    // Re-price a moment after the last change
    LaunchedEffect(draft) { delay(400); viewModel.estimate() }

    val buying = draft.need == ErrandNeed.BUY_FOR_ME
    val est = (estimate as? UIResponse.Success)?.data
    val missing = when {
        buying && draft.items.isEmpty() -> "Add at least one item"
        !buying && draft.note.isNullOrBlank() -> "Tell Aika what to do"
        draft.deliverTo == null -> "Choose the delivery address"
        else -> null
    }

    Column(Modifier.fillMaxSize().background(White)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Header(draft.need, onBack = { navController.popBackStack() }) { need -> viewModel.update { it.copy(need = need) } }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Label("What do you need?", top = 27.dp)
                NeedGrid(draft.need) { need -> viewModel.update { it.copy(need = need) } }
                if (buying) {
                    Label("What kind of shopping?", top = 25.dp)
                    Chips(SHOPPING, draft.shopping) { kind -> viewModel.update { it.copy(shopping = kind) } }
                    Divider(top = 18.dp)
                    ShoppingList(draft, viewModel)
                    Label("Where should Aika buy it?", top = 27.dp, bottom = 9.dp)
                    ShopChoice(draft, viewModel)
                } else {
                    Label(if (draft.need == ErrandNeed.DELIVERY) "What to pick up, and from where?" else "What should Aika do?", top = 25.dp, bottom = 9.dp)
                    Field(
                        draft.note.orEmpty(), { text -> viewModel.update { it.copy(note = text) } },
                        when (draft.need) {
                            ErrandNeed.HOME_SERVICE -> "e.g. Help carry boxes to the second floor"
                            ErrandNeed.INSPECTION -> "e.g. Check the TV at Ahmadu Bello Way before I buy it"
                            else -> "e.g. Pick up a parcel from Rayfield and bring it to me"
                        },
                        height = 92.dp, singleLine = false,
                    )
                }
                Label("Deliver to", top = 25.dp, bottom = 9.dp)
                AddressRow(draft.deliverTo?.name) { viewModel.chooseAddress(); navController.navigate(PlacesScreenDestination) }
                if (buying) {
                    Label("Item budget (optional, ₦)", top = 25.dp, bottom = 9.dp)
                    Field(draft.budget?.toString().orEmpty(), { text -> viewModel.update { it.copy(budget = text.filter(Char::isDigit).take(8).toLongOrNull()) } },
                        "e.g. 25000", keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Text(
                        "You give Aika cash for the items. He shows the receipt for every purchase. The errand fee is paid separately.",
                        style = ds(11f, 400, lineHeight = 15.4f), color = Muted, modifier = Modifier.paddingFromBaseline(top = 17.dp),
                    )
                }
                Divider(top = 20.4.dp)
                Label("Size of the errand", top = 26.dp)
                SizeCards(draft.size) { size -> viewModel.update { it.copy(size = size) } }
                DistanceWeight(draft, est?.distanceKm, est?.includedKg ?: 15, est?.maxKg ?: 30) { kg -> viewModel.update { it.copy(weightKg = kg) } }
                OptionCard("Urgent · start within 30 min", "+₦300", TinIcons.Bolt, WarningBadgeFill, draft.urgent, Modifier.padding(top = 10.dp)) { on ->
                    viewModel.update { it.copy(urgent = on) }
                }
                OptionCard("Photo proof & receipt", "Aika sends photos at each step · free", TinIcons.Camera, SuccessBadgeFill, draft.photoProof, Modifier.padding(top = 8.dp)) { on ->
                    viewModel.update { it.copy(photoProof = on) }
                }
                FareCard(estimate, Modifier.padding(top = 12.dp))
                TrustNote("Every Aika is approved, ID-verified and trained by Tin Ride. You choose who helps you next.", Modifier.padding(top = 12.dp))
                Spacer(Modifier.height(24.dp))
            }
        }
        // Footer (design: a line, then the button 11 below it and 22 above the bottom)
        Column(Modifier.fillMaxWidth().background(White)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
            AppButton(
                missing ?: ("Choose your Aika" + (est?.total?.let { " · ${naira(it)}" } ?: "")),
                enabled = missing == null,
                textStyle = ds(15f, 800),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 11.dp, bottom = designBottom(22.dp)).fillMaxWidth(),
            ) {
                if (buying) {
                    val list = draft.items.joinToString(", ") { it.name.lowercase() }
                    viewModel.update { it.copy(note = "Buy $list${draft.shop?.let { shop -> " at $shop" } ?: ""}.".replaceFirstChar(Char::uppercase)) }
                }
                navController.navigate(AikaPickScreenDestination)
            }
        }
    }
}

/** Yellow header, r30, 180.6 tall: back, "SEND SOMETHING", the approved pill, the title, Aika Errand / Package. */
@Composable
private fun Header(need: ErrandNeed, onBack: () -> Unit, onNeed: (ErrandNeed) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)).background(Yellow)) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Box(Modifier.fillMaxWidth().height(180.6.dp).padding(horizontal = 20.dp)) {
            BackButton(onBack, on = BackButtonOn.Yellow, modifier = Modifier.at(y = 22.dp))
            Text("SEND SOMETHING", style = ds(12f, 800, 0.5f), modifier = Modifier.baselineAt(x = 52.dp, baseline = 47.5.dp))
            Row(
                Modifier.align(Alignment.TopEnd).padding(top = 34.dp).height(18.dp).clip(CircleShape).background(Ink).padding(start = 8.dp, end = 9.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(TinIcons.Shield, null, tint = Yellow, modifier = Modifier.size(10.dp))
                Text("Tin Ride approved Aikas", style = ds(10f, 800), color = Yellow)
            }
            Text("Aika: we run it for you", style = ds(26f, 800, -1f), modifier = Modifier.baselineAt(baseline = 100.dp))
            val pkg = need == ErrandNeed.DELIVERY
            Row(Modifier.at(y = 114.6.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(Ink.copy(alpha = 0.12f)).padding(5.dp)) {
                Segment("Aika Errand", !pkg) { if (pkg) onNeed(ErrandNeed.BUY_FOR_ME) }
                Segment("Package", pkg) { onNeed(ErrandNeed.DELIVERY) }
            }
        }
    }
}

@Composable
private fun RowScope.Segment(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(if (selected) Ink else Color.Transparent).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = ds(14f, 800), color = if (selected) Yellow else Ink) }
}

@Composable
internal fun Label(text: String, top: Dp, bottom: Dp = 11.dp, trailing: String? = null) {
    Box(Modifier.fillMaxWidth()) {
        Text(text.uppercase(), style = ds(11f, 800, 0.5f), color = Muted, modifier = Modifier.paddingFromBaseline(top = top, bottom = bottom))
        trailing?.let { Text(it, style = ds(11f, 800), color = Muted, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = top)) }
    }
}

@Composable
private fun Divider(top: Dp) {
    Box(Modifier.padding(top = top).fillMaxWidth().height(1.dp).background(Line))
}

/** Four 170 × 102 cards (r18): selected pale yellow with a 2 px ink edge and a yellow icon tile. */
@Composable
private fun NeedGrid(selected: ErrandNeed, onPick: (ErrandNeed) -> Unit) {
    val icons = mapOf(
        ErrandNeed.BUY_FOR_ME to TinIcons.Bag, ErrandNeed.HOME_SERVICE to TinIcons.Home,
        ErrandNeed.INSPECTION to TinIcons.Search, ErrandNeed.DELIVERY to TinIcons.Send,
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ErrandNeed.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { need ->
                    val on = need == selected
                    val shape = RoundedCornerShape(18.dp)
                    Box(
                        Modifier.weight(1f).height(102.dp).clip(shape).background(if (on) YellowTint else White)
                            .border(2.dp, if (on) Ink else Line, shape).clickable { onPick(need) }.padding(horizontal = 14.dp),
                    ) {
                        Box(Modifier.at(y = 14.dp).size(36.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Yellow else CardFill), contentAlignment = Alignment.Center) {
                            Icon(icons.getValue(need), null, tint = Ink, modifier = Modifier.size(18.dp))
                        }
                        Text(need.label, style = ds(14f, 800), modifier = Modifier.baselineAt(baseline = 71.dp))
                        Text(need.detail, style = ds(11f, 400), color = Muted, maxLines = 1, modifier = Modifier.baselineAt(baseline = 85.dp))
                    }
                }
            }
        }
    }
}

/** A scrolling row of 33-tall pills; the selected one yellow. */
@Composable
private fun Chips(options: List<String>, selected: String?, onPick: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier.height(33.dp).clip(CircleShape).background(if (on) Yellow else White).border(1.dp, if (on) Yellow else Line, CircleShape)
                    .clickable { onPick(option) }.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text(option, style = ds(12f, 800)) }
        }
    }
}

/** Item and quantity, Add item, the added items, and one-tap common items. */
@Composable
private fun ShoppingList(draft: ErrandRequest, viewModel: ErrandViewModel) {
    var item by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableStateOf("") }
    val add = {
        if (item.isNotBlank()) {
            val new = ErrandItem(item.trim(), qty.trim().ifEmpty { null })
            viewModel.update { it.copy(items = it.items + new) }
            item = ""; qty = ""
        }
    }
    val count = draft.items.size
    Label("Shopping list", top = 26.dp, bottom = 9.dp, trailing = "$count item${if (count == 1) "" else "s"}")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Field(item, { item = it }, "Item, e.g. Rice", Modifier.width(216.dp), height = 46.dp,
            keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next))
        Field(qty, { qty = it }, "Qty", Modifier.padding(start = 6.dp).width(84.dp), height = 46.dp,
            keyboard = KeyboardOptions(imeAction = ImeAction.Done), onDone = add)
        Box(Modifier.weight(1f).height(46.dp).clickable { item = ""; qty = "" }, contentAlignment = Alignment.Center) {
            Icon(TinIcons.Close, contentDescription = "Clear", tint = DisabledText, modifier = Modifier.size(16.dp))
        }
    }
    Row(
        Modifier.padding(top = 6.dp).fillMaxWidth().height(42.dp).clip(RoundedCornerShape(12.dp)).background(White)
            .border(1.dp, Line, RoundedCornerShape(12.dp)).clickable(enabled = item.isNotBlank(), onClick = add),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(TinIcons.Plus, null, tint = Ink, modifier = Modifier.size(16.dp))
        Text("Add item", style = ds(13f, 800))
    }
    draft.items.forEachIndexed { index, it ->
        Row(
            Modifier.padding(top = 6.dp).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(CardFill).padding(start = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(listOfNotNull(it.name, it.qty).joinToString(" · "), style = ds(13f, 700), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.size(40.dp).clickable { viewModel.update { d -> d.copy(items = d.items.filterIndexed { i, _ -> i != index }) } }, contentAlignment = Alignment.Center) {
                Icon(TinIcons.Close, contentDescription = "Remove ${it.name}", tint = Muted, modifier = Modifier.size(14.dp))
            }
        }
    }
    Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QUICK_ITEMS.forEach { name ->
            Box(
                Modifier.height(32.dp).clip(CircleShape).background(White).border(1.dp, Line, CircleShape)
                    .clickable { viewModel.update { it.copy(items = it.items + ErrandItem(name)) } }.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("+ $name", style = ds(11f, 800)) }
        }
    }
}

/** "Aika picks best shop" or "I choose the place" (then the shop's name). */
@Composable
private fun ShopChoice(draft: ErrandRequest, viewModel: ErrandViewModel) {
    var choosing by rememberSaveable { mutableStateOf(draft.shop != null) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("Aika picks best shop", TinIcons.Bolt, !choosing, Modifier.weight(1f)) { choosing = false; viewModel.update { it.copy(shop = null) } }
        Pill("I choose the place", TinIcons.Pin, choosing, Modifier.weight(1f)) { choosing = true; viewModel.update { it.copy(shop = it.shop ?: "") } }
    }
    if (choosing) {
        Field(draft.shop.orEmpty(), { text -> viewModel.update { it.copy(shop = text) } }, "Shop or market, e.g. Terminus Market", Modifier.padding(top = 8.dp),
            keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
    }
}

@Composable
private fun Pill(text: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(39.dp).clip(CircleShape).background(if (selected) Yellow else White).border(1.dp, if (selected) Yellow else Line, CircleShape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Ink, modifier = Modifier.size(14.dp))
        Text(text, style = ds(12f, 800))
    }
}

/** The delivery address (design: 350 × 52, r14, white with a yellow edge). */
@Composable
private fun AddressRow(address: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(shape).background(White).border(1.dp, Yellow, shape).clickable(onClick = onClick).padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(TinIcons.Home, null, tint = Ink, modifier = Modifier.size(18.dp))
        Text(address ?: "Choose delivery address", style = ds(14f, 700), color = if (address == null) AddressHint else Ink, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp).weight(1f))
        Icon(TinIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}


/** A card-fill field (design: r14, 15 px Bold, placeholder grey). */
@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    height: Dp = 50.dp,
    singleLine: Boolean = true,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    onDone: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value, onChange, singleLine = singleLine, textStyle = ds(15f, 700), cursorBrush = SolidColor(Ink), keyboardOptions = keyboard,
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        modifier = modifier.height(height).clip(shape).background(CardFill),
        decorationBox = { field ->
            Box(Modifier.fillMaxSize().padding(horizontal = 15.dp, vertical = if (singleLine) 0.dp else 14.dp),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                if (value.isEmpty()) Text(placeholder, style = ds(15f, 700), color = Placeholder, maxLines = if (singleLine) 1 else 3)
                field()
            }
        },
    )
}

/** Small / Medium / Large (design: 111 × 127, r16; a box drawn bigger for each size; selected yellow, ink edge). */
@Composable
private fun SizeCards(selected: ErrandSize, onPick: (ErrandSize) -> Unit) {
    val prices = mapOf(ErrandSize.SMALL to "from ₦500", ErrandSize.MEDIUM to "from ₦800", ErrandSize.LARGE to "from ₦1,300")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ErrandSize.entries.forEachIndexed { i, size ->
            val on = size == selected
            val shape = RoundedCornerShape(16.dp)
            Box(
                Modifier.weight(1f).height(127.dp).clip(shape).background(if (on) Yellow else White).border(2.dp, if (on) Ink else Line, shape)
                    .clickable { onPick(size) },
                contentAlignment = Alignment.TopCenter,
            ) {
                val box = (18 + 8 * i).dp
                Box(Modifier.padding(top = 31.dp - box / 2).size(box).clip(RoundedCornerShape(5.dp)).background(Ink), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(Yellow))
                }
                Text(size.label, style = ds(13f, 800), modifier = Modifier.paddingFromBaseline(top = 65.dp))
                Text(size.examples, style = ds(10f, 700, lineHeight = 12.5f), textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp).paddingFromBaseline(top = 80.dp))
                Text(prices.getValue(size), style = ds(11f, 800), modifier = Modifier.paddingFromBaseline(top = 110.dp))
            }
        }
    }
}

/** Distance (from the estimate) and the weight slider (design: 350 × 151, r18). */
@Composable
private fun DistanceWeight(draft: ErrandRequest, distanceKm: Double?, includedKg: Int, maxKg: Int, onWeight: (Int) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(151.dp).clip(shape).background(White).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        Icon(TinIcons.Route, null, tint = Ink, modifier = Modifier.at(y = 18.dp).size(14.dp))
        Text("Distance", style = ds(12f, 800), modifier = Modifier.baselineAt(x = 18.7.dp, baseline = 31.dp))
        Text(distanceKm?.let { "${oneDecimal(it)} km" } ?: "Add locations", style = ds(14f, 700),
            modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 30.dp))
        Text("Worked out automatically from your locations.", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(baseline = 48.dp))
        DashedLine(Modifier.at(y = 62.dp))
        Icon(TinIcons.Bag, null, tint = Ink, modifier = Modifier.at(y = 79.dp).size(14.dp))
        Text("Weight", style = ds(12f, 800), modifier = Modifier.baselineAt(x = 18.7.dp, baseline = 92.dp))
        Text("${draft.weightKg} kg", style = ds(14f, 700), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 91.dp))
        WeightSlider(draft.weightKg, maxKg, Modifier.at(y = 103.dp), onWeight)
        Text("1 kg", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(baseline = 133.dp))
        Text("$includedKg kg included · max $maxKg kg", style = ds(11f, 400), color = Muted,
            modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 133.dp))
    }
}

/** Track 6 tall (line), ink fill, a 16 ink knob; drag or tap to set 1..[max] kg. */
@Composable
private fun WeightSlider(kg: Int, max: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth().height(16.dp)) {
        val width = constraints.maxWidth.toFloat()
        fun valueAt(x: Float) = (1 + (x / width).coerceIn(0f, 1f) * (max - 1)).roundToInt()
        val fraction = (kg - 1f) / (max - 1f)
        val knobX = maxWidth * fraction - 8.dp
        Box(
            Modifier.fillMaxSize()
                .pointerInput(max, width) { detectTapGestures { onChange(valueAt(it.x)) } }
                .pointerInput(max, width) { detectHorizontalDragGestures { change, _ -> onChange(valueAt(change.position.x)) } },
        ) {
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(6.dp).clip(CircleShape).background(Line))
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(fraction).height(6.dp).clip(CircleShape).background(Ink))
            Box(Modifier.offset(x = knobX).size(16.dp).clip(CircleShape).background(Ink))
        }
    }
}

/** Urgent / photo proof (design: 350 × 66, r18; 36 tinted tile; green toggle). */
@Composable
private fun OptionCard(title: String, subtitle: String, icon: ImageVector, tint: Color, on: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(modifier.fillMaxWidth().height(66.dp).clip(shape).background(White).border(1.dp, Line, shape).clickable { onChange(!on) }.padding(horizontal = 15.dp)) {
        Box(Modifier.align(Alignment.CenterStart).size(36.dp).clip(RoundedCornerShape(12.dp)).background(tint), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Ink, modifier = Modifier.size(16.dp))
        }
        Text(title, style = ds(12f, 800), modifier = Modifier.baselineAt(x = 46.dp, baseline = 30.5.dp))
        Text(subtitle, style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 46.dp, baseline = 44.5.dp))
        AppToggle(on, onChange, modifier = Modifier.align(Alignment.CenterEnd))
    }
}

/** The server's fare lines, 21 apart, and "Pay Aika in cash" (design: r18, white with a line). */
@Composable
private fun FareCard(state: UIResponse<com.tinride.shared.data.local.model.ErrandEstimate>, modifier: Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(White).border(1.dp, Line, shape).padding(start = 15.dp, end = 15.dp, bottom = 19.dp)) {
        Text("FARE ESTIMATE", style = ds(11f, 800, 0.5f), color = Muted, modifier = Modifier.paddingFromBaseline(top = 26.dp))
        when (state) {
            is UIResponse.Error -> Text(state.error, style = ds(12f, 600), color = Danger, modifier = Modifier.paddingFromBaseline(top = 23.dp))
            is UIResponse.Success -> {
                val est = state.data ?: return@Column
                est.lines.forEachIndexed { i, line ->
                    Box(Modifier.fillMaxWidth()) {
                        Text(line.label, style = ds(12f, 400), color = Muted, modifier = Modifier.paddingFromBaseline(top = if (i == 0) 23.dp else 21.dp))
                        Text(naira(line.amount), style = ds(12f, 700), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = if (i == 0) 23.dp else 21.dp))
                    }
                }
                DashedLine(Modifier.padding(top = 13.dp))
                Box(Modifier.fillMaxWidth()) {
                    Text("Pay Aika in cash", style = ds(17f, 700), modifier = Modifier.paddingFromBaseline(top = 28.dp))
                    Text(naira(est.total), style = ds(17f, 700), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 28.dp))
                }
            }
            else -> Text("Working out the fare…", style = ds(12f, 400), color = Muted, modifier = Modifier.paddingFromBaseline(top = 23.dp))
        }
    }
}

/** The green trust note (design: r14, pale green with a green edge, shield, 11 px Bold dark green). */
@Composable
internal fun TrustNote(text: String, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Row(modifier.fillMaxWidth().clip(shape).background(TrustFill).border(1.dp, TrustEdge, shape).padding(start = 15.dp, end = 15.dp, top = 12.dp, bottom = 14.dp)) {
        Icon(TinIcons.Shield, null, tint = TrustText, modifier = Modifier.padding(top = 6.dp).size(16.dp))
        Text(text, style = ds(11f, 700, lineHeight = 15.4f), color = TrustText, modifier = Modifier.padding(start = 12.dp))
    }
}

/** A 1 px dashed line in the line colour. */
@Composable
private fun DashedLine(modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            Line, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(size.width, 0f), strokeWidth = size.height,
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
        )
    }
}

/** 5.24 → "5.2" */
internal fun oneDecimal(v: Double): String {
    val tenths = (v * 10).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}
