package com.tinride.shared.ui.component

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.tinride.shared.data.local.model.Vehicle
import com.tinride.shared.resources.Res
import com.tinride.shared.resources.vehicle_car_black
import com.tinride.shared.resources.vehicle_car_yellow
import com.tinride.shared.resources.vehicle_keke_black
import com.tinride.shared.resources.vehicle_keke_yellow
import com.tinride.shared.resources.vehicle_motorcycle
import org.jetbrains.compose.resources.painterResource

/**
 * The vehicle illustrations from the screen designs (docs/design/screens: 20 Book, 32 Driver KYC), drawn at
 * 64 × 37 there. [dark] picks the black car / keke (Book uses the black car on its yellow selected card); there is
 * one motorcycle.
 */
@Composable
fun VehicleImage(vehicle: Vehicle, modifier: Modifier = Modifier, dark: Boolean = vehicle == Vehicle.CAR) {
    val image = when (vehicle) {
        Vehicle.CAR -> if (dark) Res.drawable.vehicle_car_black else Res.drawable.vehicle_car_yellow
        Vehicle.KEKE -> if (dark) Res.drawable.vehicle_keke_black else Res.drawable.vehicle_keke_yellow
        Vehicle.MOTORCYCLE -> Res.drawable.vehicle_motorcycle
    }
    Image(painterResource(image), contentDescription = vehicle.label, modifier = modifier, contentScale = ContentScale.Fit)
}
