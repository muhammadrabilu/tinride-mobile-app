package com.tinride.shared.ui.theme

import androidx.compose.ui.graphics.Color

// The Tin Ride palette, from docs/details/Tin-Ride-Design-Spec.pdf (page 1) and the screen designs in
// docs/design/screens/*.svg, which are the source of truth for each screen (the extra colours below come from them).
// Screens read colours from here or from MaterialTheme, never as hex literals, so a brand change stays in this file.
// Summary: docs/design/design-spec.md.

/** Main buttons, active states, highlights. Text on it is [Ink]. */
val Yellow = Color(0xFFFFC400)

/** Text, dark buttons, bottom navigation, dark headers. */
val Ink = Color(0xFF111111)

/** Secondary text. */
val Muted = Color(0xFF6B6A68)

/** Secondary text on card-fill and white sheets over the map (Book, Live Trip). */
val MutedStrong = Color(0xFF5E5E58)

/** Input placeholders ("Where are you going?"). */
val Placeholder = Color(0xFF757575)

/** Map background and its labels, until a real map is used. */
val MapFill = Color(0xFFEFEDE3)
val MapLabel = Color(0xFF55554F)
val MapPark = Color(0xFFDDE8D0)

/** The camera window on Scan Driver ID: a radial gradient from the centre to the edge. */
val ScanWindowCenter = Color(0xFF2C2C2A)
val ScanWindowEdge = Color(0xFF0B0B0A)

/** Light yellow fill: the selected code-channel card (04 Verify), the Demand Radar card (12 Park). */
val YellowTint = Color(0xFFFFF8DB)

/** Light green fill behind "Accepting bookings" while on, and its edge (12 Park). */
val SuccessTint = Color(0xFFF1FBF5)
val SuccessTintEdge = Color(0xFF9BDDB9)

/** The Demand Radar card's edge (12 Park); its fill is [YellowTint]. */
val YellowTintEdge = Color(0xFFEBD27A)

/** Alert card (licence expiring, 12 Park): pink fill and edge. */
val DangerTint = Color(0xFFFDECEC)
val DangerTintEdge = Color(0xFFF1B5B5)

/** On the ink next-departure card: the seats bar's track, and the dark "Scan ticket" button. */
val InkTrack = Color(0xFF333333)
val InkButton = Color(0xFF222222)

/** Other brands' colours, only for their own marks: WhatsApp (04 Verify) and the Google "G" (05 Login). */
val WhatsAppGreen = Color(0xFF25D366)
val GoogleBlue = Color(0xFF4285F4)
val GoogleRed = Color(0xFFEA4335)
val GoogleYellow = Color(0xFFFBBC05)
val GoogleGreen = Color(0xFF34A853)

/** The raised Travel button's radial gradient: light centre, Yellow, darker edge (bottom navigation). */
val TravelButtonLight = Color(0xFFFFE98F)
val TravelButtonEdge = Color(0xFFE5A300)

/** The green dot in the driver's Online pill (35 Driver Home). */
val OnlineDot = Color(0xFF3DDC84)

/** Raised dark surfaces inside ink cards (fare box on a ride request, 35 Driver Home). */
val InkRaised = Color(0xFF1E1E1D)

/** The outline of the Skip button on a ride request (35 Driver Home). */
val SkipEdge = Color(0xFF444444)

/** Buddy avatar backgrounds (29 Profile): bear is Yellow; then rabbit, fox, panda, cat. */
val BuddyRabbit = Color(0xFFFFE48A)
val BuddyFox = Color(0xFF2A2A28)
val BuddyPanda = Color(0xFFE4E0D2)
val BuddyCat = Color(0xFFFFD65C)

/** The security-check panel on 04 Verify: panel, its edge, the checkbox edge, the small print. */
val CheckPanel = Color(0xFFF9F9F9)
val CheckPanelEdge = Color(0xFFD3D3D3)
val CheckBoxEdge = Color(0xFFC1C1C1)
val CheckText = Color(0xFF555555)

/** The green toggle's track when off (21 Settings). */
val ToggleOff = Color(0xFFD6D3C8)

/** The ride-hours note on 22 Schedule: pale yellow with a yellow edge. */
val YellowNote = Color(0xFFFFF3C4)

/** Seat map (08 Park detail): a taken seat, and a free seat's edge. */
val SeatTaken = Color(0xFFE4E1D6)
val SeatEdge = Color(0xFFCFCBBD)

/** A hairline on ink cards (09 ticket). */
val InkDivider = Color(0xFF2D2D2B)

/** The green trust note (23 Errand, 24 Choose your Aika): fill, edge and text. */
val TrustFill = Color(0xFFF0F7F2)
val TrustEdge = Color(0xFFCFE8D8)
val TrustText = Color(0xFF1C4A31)

/** "Choose delivery address" before one is chosen (23 Errand). */
val AddressHint = Color(0xFF8A8570)

/** The done tick on 25 Aika tracking. */
val DoneGreen = Color(0xFF1B9E4B)

/** "Unavailable" badge (24 Choose your Aika). */
val UnavailableFill = Color(0xFFFDE1E1)
val UnavailableText = Color(0xFFB3262B)
val UnavailableEdge = Color(0xFFF5B7B7)

/** Driver screens on ink: the segmented track (39), the commission bar's track (40). */
val InkSegment = Color(0xFF232321)
val InkBarTrack = Color(0xFF2A2A28)

/** Registration steps not done yet (34). */
val InkStepOff = Color(0xFF3A3A37)

/** Driver tools heat map (33): the map, and the heat from quiet to very busy. */
val HeatMapFill = Color(0xFFEDEBE4)
val HeatQuiet = Color(0xFFFFD60A)
val HeatBusy = Color(0xFFFF9500)
val HeatVeryBusy = Color(0xFFFF3B30)

/** Driver navigation (36): the driver's dot and route, the instruction bar, SOS. */
val NavBlue = Color(0xFF2D7CFF)
val NavBar = Color(0xFF1B1B1B)
val NavButton = Color(0xFF2D2D2D)
val NavSubtext = Color(0xFFCFCFCA)
val SosRed = Color(0xFFD93025)
val NavMapFill = Color(0xFFECEAE3)
val NavMapPark = Color(0xFFD9E6CC)

/** The dashed edge of "Own a motor park?" (02 Sign up). */
val YellowDashEdge = Color(0xFFE0B400)

/** Inactive pager dots (01 Welcome). */
val PagerDot = Color(0xFFDAD7CC)

/** Borders and dividers. */
val Line = Color(0xFFE7E5DE)

/** Card, input and chip-group fill. */
val CardFill = Color(0xFFF6F5F0)

/** Screen background. */
val White = Color(0xFFFFFFFF)

/** Toggles on, online status. */
val Success = Color(0xFF1FB66B)

/** Errors, alerts. */
val Danger = Color(0xFFE5484D)

val Warning = Color(0xFFF59E0B)

/** Disabled buttons, neutral badges. */
val DisabledFill = Color(0xFFEFEDE6)

/** Disabled text and inactive bottom-navigation items. */
val DisabledText = Color(0xFFA7A7A0)

/** Accent text and vehicle outlines. */
val BrownAccent = Color(0xFF8A6200)

// Badges: a light fill with darker text of the same hue
val SuccessBadgeFill = Color(0xFFDDF5E8)
val SuccessBadgeText = Color(0xFF12794A)
val WarningBadgeFill = Color(0xFFFFF1CC)
val WarningBadgeText = Color(0xFF8A5A00)
val DangerBadgeFill = Color(0xFFFDE1E1)
val DangerBadgeText = Color(0xFFB3262B)
