package com.tinride.core.push

import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.AudioToolbox.kSystemSoundID_Vibrate

/** A short alert tone and vibration (iOS system sound 1007, the default notification sound). */
actual fun alertRideRequest() {
    AudioServicesPlaySystemSound(1007u)
    AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
}
