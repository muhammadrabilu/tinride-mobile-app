package com.tinride.shared.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tinride.shared.resources.Res
import com.tinride.shared.resources.jakarta_bold
import com.tinride.shared.resources.jakarta_extrabold
import com.tinride.shared.resources.jakarta_regular
import com.tinride.shared.resources.jakarta_semibold
import org.jetbrains.compose.resources.Font

/** Plus Jakarta Sans, the spec's only typeface (shared/src/commonMain/composeResources/font). */
val jakarta: FontFamily
    @Composable get() = FontFamily(
        Font(Res.font.jakarta_regular, weight = FontWeight.Normal),
        Font(Res.font.jakarta_semibold, weight = FontWeight.SemiBold),
        Font(Res.font.jakarta_bold, weight = FontWeight.Bold),
        Font(Res.font.jakarta_extrabold, weight = FontWeight.ExtraBold),
    )

/**
 * The spec's text styles mapped onto Material roles. The spec is dense (most text is 10–16 px, mostly Bold and
 * ExtraBold); the larger display/headline sizes are the screen titles and hero headings seen on the screens.
 *
 * - displayLarge 34 ExtraBold: big money figures (₦96,300)
 * - headlineLarge 26 ExtraBold: hero headings ("Make money with Tin Ride")
 * - headlineMedium 22 ExtraBold: page header titles
 * - headlineSmall 18 ExtraBold: section heroes ("Where to, Ahmed?")
 * - titleLarge 16 ExtraBold, titleMedium 15 ExtraBold (buttons), titleSmall 14 ExtraBold
 * - bodyLarge 15 Bold (inputs), bodyMedium 13 Bold, bodySmall 12 Regular
 * - labelLarge 13 ExtraBold (small buttons), labelMedium 12 ExtraBold (chips), labelSmall 10.5 ExtraBold (badges)
 */
val typography: Typography
    @Composable get() {
        val f = jakarta
        fun style(size: Double, weight: FontWeight, line: Double = size * 1.3, tracking: Double = 0.0) =
            TextStyle(fontFamily = f, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp)
        return Typography(
            displayLarge = style(34.0, FontWeight.ExtraBold, tracking = -0.8),
            displayMedium = style(30.0, FontWeight.ExtraBold, tracking = -0.6),
            displaySmall = style(28.0, FontWeight.ExtraBold, tracking = -0.5),
            headlineLarge = style(26.0, FontWeight.ExtraBold, tracking = -0.5),
            headlineMedium = style(22.0, FontWeight.ExtraBold, tracking = -0.3),
            headlineSmall = style(18.0, FontWeight.ExtraBold, tracking = -0.2),
            titleLarge = style(16.0, FontWeight.ExtraBold),
            titleMedium = style(15.0, FontWeight.ExtraBold),
            titleSmall = style(14.0, FontWeight.ExtraBold),
            bodyLarge = style(15.0, FontWeight.Bold),
            bodyMedium = style(13.0, FontWeight.Bold),
            bodySmall = style(12.0, FontWeight.Normal, line = 16.0),
            labelLarge = style(13.0, FontWeight.ExtraBold),
            labelMedium = style(12.0, FontWeight.ExtraBold),
            labelSmall = style(10.5, FontWeight.ExtraBold, line = 14.0),
        )
    }
