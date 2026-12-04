package com.shrishtiias.studentmanager.ui.auth

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onNavigateToDashboard: (role: String) -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("Faculty") }
    
    val uiState by viewModel.uiState.collectAsState()
    val user by viewModel.currentUser.collectAsState(initial = null)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var hasAutoNavigated by remember { mutableStateOf(false) }

    LaunchedEffect(user, uiState) {
        if (uiState is AuthState.Success) {
            val actualRole = user?.role ?: ""
            val targetRole = when {
                actualRole == "Student" -> "Student"
                selectedRole == "Student" -> "Student"
                actualRole == "Faculty" -> "Faculty"
                selectedRole.isNotBlank() -> selectedRole
                else -> "Faculty"
            }
            viewModel.resetState()
            android.widget.Toast.makeText(context, "Welcome to UNNATI!", android.widget.Toast.LENGTH_SHORT).show()
            onNavigateToDashboard(targetRole)
        } else if (user != null && uiState is AuthState.Idle && !hasAutoNavigated) {
            val currentAuthUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            if (currentAuthUser != null) {
                hasAutoNavigated = true
                val role = user?.role ?: "Faculty"
                onNavigateToDashboard(role)
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    
    LaunchedEffect(uiState) {
        if (uiState is AuthState.Error) {
            val errorMessage = (uiState as AuthState.Error).message
            snackbarHostState.showSnackbar(
                message = errorMessage,
                duration = SnackbarDuration.Long
            )
            viewModel.resetState()
        }
    }
    

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.shrishtiias.studentmanager.R.drawable.app_logo),
                    contentDescription = "App Logo",
                    modifier = Modifier.size(100.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "UNNATI",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(6f, androidx.compose.ui.unit.TextUnitType.Sp)
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isSignUp) "Create an Account" else "Academic Portal Sign In", 
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                
                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Select Portal:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedRole == "Faculty",
                        onClick = { selectedRole = "Faculty" },
                        label = { Text("👨‍🏫 Faculty Portal", fontWeight = if (selectedRole == "Faculty") FontWeight.Bold else FontWeight.Normal) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedRole == "Student",
                        onClick = { selectedRole = "Student" },
                        label = { Text("👨‍🎓 Student Portal", fontWeight = if (selectedRole == "Student") FontWeight.Bold else FontWeight.Normal) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                if (selectedRole == "Student") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⚡", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Auto-Allocation Active: Sign in with your student email to be automatically enrolled in your assigned batch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (isSignUp) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState !is AuthState.Loading
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState !is AuthState.Loading
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState !is AuthState.Loading
                )
                
                Spacer(modifier = Modifier.height(24.dp))

                if (uiState is AuthState.Loading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                } else {
                    Button(
                        onClick = { 
                            if (email.isBlank() || password.isBlank() || (isSignUp && name.isBlank())) {
                                viewModel.showError("Please fill out all fields.")
                                return@Button
                            }
                            if (isSignUp && password.length < 6) {
                                viewModel.showError("Password must be at least 6 characters.")
                                return@Button
                            }
                            android.widget.Toast.makeText(context, "Please wait...", android.widget.Toast.LENGTH_SHORT).show()
                            if (isSignUp) {
                                viewModel.signUp(email, password, name, selectedRole)
                            } else {
                                viewModel.login(email, password, selectedRole)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (isSignUp) "Sign Up" else "Login", style = MaterialTheme.typography.titleMedium)
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    TextButton(onClick = { isSignUp = !isSignUp }) {
                        Text(if (isSignUp) "Already have an account? Login here" else "Don't have an account? Sign Up here")
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(" OR ", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedButton(
                        onClick = { 
                            viewModel.setLoading() // Block inputs immediately
                            coroutineScope.launch {
                                performGoogleSignIn(context, viewModel, selectedRole)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text("Continue with Google", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
    }
}


suspend fun performGoogleSignIn(context: Context, viewModel: AuthViewModel, selectedRole: String = "") {
    val credentialManager = CredentialManager.create(context)
    
    // We can fetch the Web Client ID dynamically from strings.xml (generated by google-services plugin)
    val webClientId = try {
        context.getString(com.shrishtiias.studentmanager.R.string.default_web_client_id)
    } catch (e: Exception) {
        viewModel.showError("Missing Web Client ID. Please ensure google-services.json is valid.")
        return
    }

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(webClientId)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    try {
        val result = credentialManager.getCredential(context, request)
        val credential = result.credential
        if (credential is androidx.credentials.CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            try {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                viewModel.googleSignIn(googleIdTokenCredential.idToken, selectedRole)
            } catch (e: Exception) {
                viewModel.showError("Failed to parse Google ID token: ${e.message}")
            }
        } else {
            viewModel.showError("Received invalid credential type from Google: ${credential.type}")
        }
    } catch (e: GetCredentialException) {
        viewModel.showError("Google Sign-In canceled or failed: ${e.message}. Did you add your SHA-1 to Firebase?")
        Log.e("LoginScreen", "Google Sign In failed", e)
    } catch (e: Exception) {
        viewModel.showError("An unexpected error occurred: ${e.localizedMessage}")
        Log.e("LoginScreen", "Google Sign In unexpected error", e)
    }
}
