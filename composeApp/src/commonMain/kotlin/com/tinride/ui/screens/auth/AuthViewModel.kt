package com.tinride.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tinride.data.repositories.AuthRepository
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

/** View models only launch repository calls and pass their StateFlows on; the logic lives in the repository. */
@KoinViewModel
class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    val sendCode = authRepository.sendCode
    val verify = authRepository.verify

    fun sendCode(phoneNumber: String, channel: String = "SMS", role: String? = null) {
        viewModelScope.launch { authRepository.sendCode(phoneNumber.replace(" ", ""), channel, role) }
    }

    fun verifyCode(phoneNumber: String, otp: String) {
        viewModelScope.launch { authRepository.verifyCode(phoneNumber, otp) }
    }

    fun resetSendCode() = authRepository.resetSendCode()

    fun logout(done: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            done()
        }
    }
}
