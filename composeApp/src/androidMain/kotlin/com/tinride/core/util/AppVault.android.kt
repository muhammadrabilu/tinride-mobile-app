package com.tinride.core.util

import android.content.Context
import com.liftric.kvault.KVault

class AndroidAppVault(private val context: Context) : AppVault {
    private var kvault: KVault? = null

    override fun vault(): KVault {
        kvault?.let { return it }
        return try {
            KVault(context, VAULT_NAME)
        } catch (_: Exception) {
            // Keystore corrupted or verification failed (restored backup, OS update): clear and start again
            context.deleteSharedPreferences(VAULT_NAME)
            KVault(context, VAULT_NAME)
        }.also { kvault = it }
    }

    private companion object {
        const val VAULT_NAME = "com.tinride"
    }
}
