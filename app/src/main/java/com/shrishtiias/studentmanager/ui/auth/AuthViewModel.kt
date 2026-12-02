package com.shrishtiias.studentmanager.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthState>(AuthState.Idle)
    val uiState: StateFlow<AuthState> = _uiState.asStateFlow()

    val currentUser = authRepository.currentUser

    private fun getFriendlyErrorMessage(exception: Throwable?): String {
        val msg = exception?.message ?: return "An unexpected error occurred."
        return when {
            msg.contains("badly formatted", ignoreCase = true) -> "The email address you entered is invalid."
            msg.contains("no user record", ignoreCase = true) || msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) -> "Incorrect email or password. Please try again."
            msg.contains("email address is already in use", ignoreCase = true) -> "An account already exists with this email address."
            msg.contains("network error", ignoreCase = true) || msg.contains("offline", ignoreCase = true) -> "Network error. Please check your internet connection."
            msg.contains("weak password", ignoreCase = true) -> "Your password is too weak. Please use at least 6 characters."
            msg.contains("blocked", ignoreCase = true) -> "Too many failed attempts. Please try again later."
            else -> "Authentication failed. Please check your credentials."
        }
    }

    fun login(email: String, pass: String, selectedRole: String = "") {
        viewModelScope.launch {
            _uiState.value = AuthState.Loading
            val result = authRepository.login(email, pass, selectedRole)
            if (result.isSuccess) {
                _uiState.value = AuthState.Success
            } else {
                _uiState.value = AuthState.Error(getFriendlyErrorMessage(result.exceptionOrNull()))
            }
        }
    }

    fun signUp(email: String, password: String, name: String, role: String = "Faculty") {
        viewModelScope.launch {
            _uiState.value = AuthState.Loading
            val result = authRepository.signUp(email, password, name, role)
            if (result.isSuccess) {
                _uiState.value = AuthState.Success
            } else {
                _uiState.value = AuthState.Error(getFriendlyErrorMessage(result.exceptionOrNull()))
            }
        }
    }

    fun syncBatchAllocation(onResult: (Result<Pair<String, String>>) -> Unit = {}) {
        viewModelScope.launch {
            val result = authRepository.syncBatchAllocationByEmail()
            onResult(result)
        }
    }

    fun updateUserRole(role: String) {
        viewModelScope.launch {
            authRepository.updateUserRole(role)
        }
    }

    fun googleSignIn(idToken: String, preferredRole: String = "") {
        viewModelScope.launch {
            _uiState.value = AuthState.Loading
            val result = authRepository.googleSignIn(idToken, preferredRole)
            if (result.isSuccess) {
                _uiState.value = AuthState.Success
            } else {
                _uiState.value = AuthState.Error(getFriendlyErrorMessage(result.exceptionOrNull()))
            }
        }
    }

    fun showError(message: String) {
        _uiState.value = AuthState.Error(message)
    }

    fun resetState() {
        if (_uiState.value is AuthState.Error) {
            _uiState.value = AuthState.Idle
        }
    }

    fun setLoading() {
        _uiState.value = AuthState.Loading
    }

    fun logout() {
        authRepository.logout()
    }
}

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Success : AuthState()
    data class Error(val message: String) : AuthState()
}
