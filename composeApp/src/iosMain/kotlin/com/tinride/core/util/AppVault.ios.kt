package com.tinride.core.util

import com.liftric.kvault.KVault

class IOSAppVault : AppVault {
    // AfterFirstUnlock: background work (a push arriving while the phone is locked) can still read the token
    override fun vault(): KVault = KVault(serviceName = "com.tinride", accessibility = KVault.Accessible.AfterFirstUnlock)
}
