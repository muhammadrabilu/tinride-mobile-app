package com.tinride.core.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The server ended this device's session. App signs out when [ended] is set and the login screen
 * says why, once:
 *  - [signalReplaced]: the user logged in on another device (docs/session-replaced-api.md). The
 *    socket frame, close code 4001 and an HTTP 401 with x-session-replaced can all arrive for the
 *    same takeover, so it's safe to call more than once.
 *  - [signal]: any other refusal (suspended, logged out elsewhere, token no longer valid). A
 *    suspended user then sees "This account is suspended." when they try to log in.
 */
object SessionEnd {
    private val _ended = MutableStateFlow(false)
    val ended: StateFlow<Boolean> = _ended.asStateFlow()

    private var reason: Reason? = null

    fun signal() {
        // The more specific reason wins: a plain 401 often follows the takeover signals
        if (reason != Reason.REPLACED) reason = Reason.SIGNED_OUT
        _ended.value = true
    }

    fun signalReplaced() {
        reason = Reason.REPLACED
        _ended.value = true
    }

    /** App has signed out; the login screen can now show why. */
    fun handled() {
        _ended.value = false
    }

    /** A late signal after the user was already signed out: nothing to tell them. */
    fun discard() {
        reason = null
        _ended.value = false
    }

    /** Why the user was signed out, for the login screen, once. */
    fun takeReason(): Reason? = reason.also { reason = null }

    enum class Reason(val message: String) {
        SIGNED_OUT("You've been signed out. Log in again to continue."),
        REPLACED(
            "Your Tinride account is now active on another phone. Log in again to use it here, " +
                "which will log out the other device."
        )
    }

    const val REPLACED_TITLE = "You logged in on another device"
}

/** Set by the server on a 401 for a token whose session was replaced by a login elsewhere. */
const val SESSION_REPLACED_HEADER = "x-session-replaced"

/** The socket close code the server uses when this session was replaced. */
const val SESSION_REPLACED_CLOSE_CODE: Short = 4001
