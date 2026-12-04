package com.shrishtiias.studentmanager.ui.settings

import androidx.lifecycle.ViewModel
import com.shrishtiias.studentmanager.domain.repository.AuthRepository
import com.shrishtiias.studentmanager.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val isDarkMode: StateFlow<Boolean> = repository.isDarkMode
    val isBiometricEnabled: StateFlow<Boolean> = repository.isBiometricEnabled
    val geminiApiKey: StateFlow<String> = repository.geminiApiKey

    fun toggleDarkMode(isDark: Boolean) {
        repository.setDarkMode(isDark)
    }

    fun toggleBiometric(isEnabled: Boolean) {
        repository.setBiometricEnabled(isEnabled)
    }

    fun saveGeminiApiKey(key: String) {
        repository.setGeminiApiKey(key)
    }

    suspend fun testGeminiApiKey(key: String): Result<String> {
        return repository.testGeminiKey(key)
    }

    suspend fun deleteAccount(): Result<Unit> {
        return authRepository.deleteAccount()
    }
}
