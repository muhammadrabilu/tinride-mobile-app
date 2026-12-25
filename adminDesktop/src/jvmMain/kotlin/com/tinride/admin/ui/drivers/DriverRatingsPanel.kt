package com.tinride.admin.ui.drivers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tinride.admin.api.AdminDriver
import com.tinride.admin.api.AdminRating
import com.tinride.admin.api.ApiResult
import com.tinride.admin.ui.ErrorText
import com.tinride.admin.ui.Loading
import com.tinride.admin.ui.ScreenContext
import com.tinride.admin.ui.formatIso
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Muted

/** A driver's last 20 ratings, newest first, so HQ can follow up. Read only: nothing happens on a low one. */
@Composable
internal fun DriverRatingsPanel(ctx: ScreenContext, d: AdminDriver) {
    var result by remember(d.id) { mutableStateOf<ApiResult<List<AdminRating>>?>(null) }
    LaunchedEffect(d.id, d.ratingCount) { result = ctx.api.driverRatings(d.id) }

    Text("RECENT RATINGS", style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 24.dp, bottom = 4.dp))
    when (val r = result) {
        null -> Loading()
        is ApiResult.Failed -> ErrorText(r.message)
        is ApiResult.Ok -> Column {
            r.data.forEachIndexed { i, rating ->
                if (i > 0) HorizontalDivider()
                RatingRow(rating)
            }
        }
    }
}

@Composable
private fun RatingRow(r: AdminRating) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row {
            Text("★".repeat(r.stars) + "☆".repeat(5 - r.stars), style = MaterialTheme.typography.bodyLarge,
                color = if (r.stars <= 2) Danger else androidx.compose.ui.graphics.Color.Unspecified)
            Spacer(Modifier.width(12.dp))
            Text(formatIso(r.at), style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Text(r.rideTitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        if (r.tags.isNotEmpty()) Text(r.tags.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
        r.note?.let { Text("“$it”", style = MaterialTheme.typography.bodyMedium) }
    }
}
