package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.Roles
import com.example.ui.AuthUiState
import com.example.ui.ResQAppState
import com.example.ui.components.ResQPanel
import com.example.ui.components.SectionTitle
import com.example.ui.theme.ResQColors

@Composable
fun RequireCitizenGate(
    auth: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    onClearMessage: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (!auth.ready) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Loading account…", style = MaterialTheme.typography.bodyMedium)
        }
    } else if (auth.session != null) {
        content()
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CitizenLoginCard(
                auth = auth,
                onSignIn = onSignIn,
                onSignUp = onSignUp,
                onClearMessage = onClearMessage,
                modifier = Modifier.widthIn(max = 600.dp),
            )
        }
    }
}

@Composable
fun CitizenLoginCard(
    auth: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf("") }

    ResQPanel(modifier = modifier) {
        Text(
            text = if (isSignUp) "Create a citizen account" else "Sign in to ResQ-Flow",
            style = MaterialTheme.typography.titleLarge,
            color = ResQColors.Foreground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Use email and password for this prototype. Phone OTP will be added later. Reports go to the project command centre; emergency-service dispatch is not connected.",
            style = MaterialTheme.typography.bodySmall,
            color = ResQColors.MutedForeground,
        )
        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; localError = "" },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_email_input"),
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; localError = "" },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_password_input"),
            shape = RoundedCornerShape(12.dp),
        )
        val shownError = localError.ifBlank { auth.message }
        if (shownError.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = shownError,
                style = MaterialTheme.typography.bodySmall,
                color = ResQColors.Emergency,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                val trimmedEmail = email.trim()
                if (trimmedEmail.isBlank() || !trimmedEmail.contains("@")) {
                    localError = "Enter a valid email address."
                    return@Button
                }
                if (isSignUp && password.length < 8) {
                    localError = "Password must be at least 8 characters."
                    return@Button
                }
                if (password.isBlank()) {
                    localError = "Enter your password."
                    return@Button
                }
                if (isSignUp) onSignUp(trimmedEmail, password) else onSignIn(trimmedEmail, password)
            },
            enabled = !auth.busy,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("auth_submit_button"),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(
                text = when {
                    auth.busy -> "Please wait…"
                    isSignUp -> "Create account"
                    else -> "Sign in"
                },
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        TextButton(
            onClick = {
                isSignUp = !isSignUp
                localError = ""
                onClearMessage()
            },
            enabled = !auth.busy,
        ) {
            Text(
                text = if (isSignUp) "Already registered? Sign in" else "New here? Create account",
                color = ResQColors.Primary,
            )
        }
    }
}

@Composable
fun ProfileScreen(
    state: ResQAppState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onClearAuthMessage: () -> Unit,
    onNameChange: (String) -> Unit,
    onRoleChange: (com.example.domain.Role) -> Unit,
    onResetDemo: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp)) {
            if (state.auth.session != null) {
                ResQPanel {
                    Text("Signed in to ResQ-Flow", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.auth.session.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ResQColors.MutedForeground,
                    )
                    if (state.auth.message.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(state.auth.message, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onSignOut,
                        enabled = !state.auth.busy,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Text(if (state.auth.busy) "Signing out…" else "Sign out", color = ResQColors.Primary)
                    }
                }
            } else {
                CitizenLoginCard(
                    auth = state.auth,
                    onSignIn = onSignIn,
                    onSignUp = onSignUp,
                    onClearMessage = onClearAuthMessage,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Settings below apply only to the local demo. Selecting a role does not grant backend permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = ResQColors.MutedForeground,
            )
            Spacer(modifier = Modifier.height(10.dp))

            ResQPanel {
                Text("Display name", style = MaterialTheme.typography.labelMedium, color = ResQColors.Foreground)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.demo.user.name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input"),
                    shape = RoundedCornerShape(12.dp),
                )
            }

            SectionTitle("Role")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Roles.AVAILABLE_ROLES.forEach { role ->
                    val selected = state.demo.user.role == role
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("role_option_${role.wire}")
                            .clickable { onRoleChange(role) },
                        shape = RoundedCornerShape(16.dp),
                        color = ResQColors.Card,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) ResQColors.Primary else ResQColors.Border,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = { onRoleChange(role) })
                            Column(modifier = Modifier.padding(start = 6.dp)) {
                                Text(role.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(role.description, style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Demo roles are switchable for evaluation. Real permissions are managed by the project administrator.",
                style = MaterialTheme.typography.bodySmall,
                color = ResQColors.MutedForeground,
            )

            SectionTitle("Demo data")
            ResQPanel {
                Text(
                    text = "Demo data is stored on this device. Resetting it does not delete your Supabase account or submitted reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ResQColors.Foreground,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onResetDemo()
                        onShowMessage("Demo data reset")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ResQColors.Secondary,
                        contentColor = ResQColors.SecondaryForeground,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("reset_demo_button"),
                ) {
                    Text("Reset demo data", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
