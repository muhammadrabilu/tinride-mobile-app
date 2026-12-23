package com.tinride.ui.screens.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tinride.shared.data.local.model.User
import com.tinride.shared.ui.component.InitialsAvatar
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Yellow

/**
 * The user's uploaded photo (User.profileImage) when there is one, their initials otherwise. Phone-only: it loads the
 * photo with Coil, which the shared module doesn't have.
 */
@Composable
fun UserAvatar(
    user: User,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    corner: Dp = size * 0.3f,
    fill: Color = Ink,
    textColor: Color = Yellow,
) {
    val photo = user.profileImage
    if (photo == null) {
        InitialsAvatar(user.name, modifier, size = size, fill = fill, textColor = textColor, corner = corner)
    } else {
        // The initials' fill shows while the photo loads
        AsyncImage(
            photo,
            contentDescription = user.name,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(RoundedCornerShape(corner)).background(fill),
        )
    }
}
