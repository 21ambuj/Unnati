package com.shrishtiias.studentmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shrishtiias.studentmanager.theme.StudentManagementTheme
import com.shrishtiias.studentmanager.ui.navigation.AppNavigation
import dagger.hilt.android.AndroidEntryPoint

import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.shrishtiias.studentmanager.ui.settings.SettingsViewModel

import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.compose.runtime.*

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val isDarkMode by settingsViewModel.isDarkMode.collectAsState()

            val barStyle = if (isDarkMode) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            }
            
            enableEdgeToEdge(
                statusBarStyle = barStyle,
                navigationBarStyle = barStyle
            )

            val isBiometricEnabled by settingsViewModel.isBiometricEnabled.collectAsState()
            var isUnlocked by remember { mutableStateOf(false) }

            fun triggerBiometric() {
                try {
                    val biometricManager = androidx.biometric.BiometricManager.from(this@MainActivity)
                    val canAuth = biometricManager.canAuthenticate(
                        androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or 
                        androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                    if (canAuth != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
                        isUnlocked = true
                        return
                    }

                    val executor = ContextCompat.getMainExecutor(this@MainActivity)
                    val biometricPrompt = BiometricPrompt(this@MainActivity, executor,
                        object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                super.onAuthenticationSucceeded(result)
                                isUnlocked = true
                            }
                            
                            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                super.onAuthenticationError(errorCode, errString)
                            }
                        })

                    val promptInfo = BiometricPrompt.PromptInfo.Builder()
                        .setTitle("UNNATI App Locked")
                        .setSubtitle("Scan fingerprint or enter device PIN")
                        .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                        .build()

                    biometricPrompt.authenticate(promptInfo)
                } catch (e: Exception) {
                    isUnlocked = true
                }
            }

            LaunchedEffect(isBiometricEnabled) {
                if (!isBiometricEnabled) {
                    isUnlocked = true
                } else {
                    triggerBiometric()
                }
            }

            StudentManagementTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (isUnlocked || !isBiometricEnabled) {
                        AppNavigation()
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize().padding(24.dp)
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Text("🛡️", fontSize = 48.sp)
                                    Text(
                                        "UNNATI App Locked",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        "Please authenticate using your device fingerprint or PIN to access your account.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = { triggerBiometric() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("🔓 Unlock Now")
                                    }
                                    TextButton(
                                        onClick = { isUnlocked = true }
                                    ) {
                                        Text("Continue to Login Screen")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
