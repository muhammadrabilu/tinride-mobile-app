package com.tinride.core.util

import com.liftric.kvault.KVault

/** Encrypted key-value storage: the Android Keystore, the iOS Keychain. Tokens and the user live here. */
interface AppVault {
    fun vault(): KVault
}
