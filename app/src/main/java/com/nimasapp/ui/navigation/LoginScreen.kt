package com.nimasapp.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nimasapp.R
import com.nimasapp.ui.components.PremiumAssetImage

private const val AdminPin = "12345"
private const val AdminSecondPassword = "9090"

@Composable
fun LoginScreen(
    userPin: String,
    onUserLoginSuccess: () -> Unit,
    onAdminLoginSuccess: () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var showAdminVerificationPopup by remember { mutableStateOf(false) }
    var showWrongAdminPopup by remember { mutableStateOf(false) }
    var adminSecondPassword by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                PremiumAssetImage(
                    resId = R.drawable.login_keypad_nima,
                    contentDescription = "Login keypad artwork",
                    modifier = Modifier
                        .weight(1f)
                        .height(620.dp),
                    contentScale = ContentScale.Crop,
                    cornerRadiusDp = 28
                )

                Card(
                    modifier = Modifier
                        .weight(1.2f)
                        .widthIn(max = 720.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Keypad Login",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Enter your PIN. Admin PIN is 12345.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        PinPreview(pinLength = enteredPin.length)
                        Spacer(modifier = Modifier.height(16.dp))
                        Keypad(
                            onDigit = { digit ->
                                if (enteredPin.length < 5) {
                                    enteredPin += digit
                                    errorText = null
                                }
                            },
                            onBackspace = {
                                if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                errorText = null
                            },
                            onClear = {
                                enteredPin = ""
                                errorText = null
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                when {
                                    enteredPin == userPin -> onUserLoginSuccess()
                                    enteredPin == AdminPin -> {
                                        showAdminVerificationPopup = true
                                        adminSecondPassword = ""
                                        errorText = null
                                    }
                                    else -> errorText = "Incorrect PIN"
                                }
                            },
                            enabled = enteredPin.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors()
                        ) {
                            Text(text = "Continue")
                        }

                        errorText?.let {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = it, color = MaterialTheme.colorScheme.error)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        PremiumAssetImage(
                            resId = R.drawable.restaurant_user_female,
                            contentDescription = "Restaurant user visual",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentScale = ContentScale.Crop,
                            cornerRadiusDp = 18
                        )
                    }
                }
            }
        }
    }

    if (showAdminVerificationPopup) {
        AlertDialog(
            onDismissRequest = {
                showAdminVerificationPopup = false
                adminSecondPassword = ""
            },
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PremiumAssetImage(
                        resId = R.drawable.admin_verify_nima,
                        contentDescription = "Admin verification artwork",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentScale = ContentScale.Crop,
                        cornerRadiusDp = 20
                    )
                    Text("Admin Verification")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter second password to open Admin Dashboard.")
                    OutlinedTextField(
                        value = adminSecondPassword,
                        onValueChange = {
                            adminSecondPassword = it.filter { ch -> ch.isDigit() }.take(5)
                        },
                        label = { Text("Second Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (adminSecondPassword == AdminSecondPassword) {
                        showAdminVerificationPopup = false
                        adminSecondPassword = ""
                        onAdminLoginSuccess()
                    } else {
                        showAdminVerificationPopup = false
                        adminSecondPassword = ""
                        showWrongAdminPopup = true
                    }
                }) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAdminVerificationPopup = false
                    adminSecondPassword = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showWrongAdminPopup) {
        val shakeX = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            repeat(3) {
                shakeX.animateTo(10f, animationSpec = tween(55))
                shakeX.animateTo(-10f, animationSpec = tween(55))
            }
            shakeX.animateTo(0f, animationSpec = tween(55))
        }

        Dialog(onDismissRequest = { showWrongAdminPopup = false }) {
            Box(contentAlignment = Alignment.TopCenter) {
                Card(
                    modifier = Modifier
                        .padding(top = 42.dp)
                        .fillMaxWidth(0.9f)
                        .offset(x = shakeX.value.dp),
                    shape = RoundedCornerShape(
                        topStart = 140.dp,
                        topEnd = 140.dp,
                        bottomStart = 26.dp,
                        bottomEnd = 26.dp
                    ),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        PremiumAssetImage(
                            resId = R.drawable.wrong_password_nima,
                            contentDescription = "Wrong password warning artwork",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentScale = ContentScale.Crop,
                            cornerRadiusDp = 16
                        )
                        Text(
                            text = "Wrong Password",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Incorrect admin password",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(onClick = { showWrongAdminPopup = false }) {
                                Text("Cancel")
                            }
                            Button(onClick = { showWrongAdminPopup = false }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinPreview(pinLength: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(5) { index ->
            Text(
                text = if (index < pinLength) "●" else "○",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun Keypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { digit ->
                    OutlinedButton(
                        onClick = { onDigit(digit) },
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                    ) {
                        Text(text = digit, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .height(72.dp)
            ) {
                Text(text = "Clear")
            }
            OutlinedButton(
                onClick = { onDigit("0") },
                modifier = Modifier
                    .weight(1f)
                    .height(72.dp)
            ) {
                Text(text = "0", style = MaterialTheme.typography.titleLarge)
            }
            OutlinedButton(
                onClick = onBackspace,
                modifier = Modifier
                    .weight(1f)
                    .height(72.dp)
            ) {
                Text(text = "Back")
            }
        }
    }
}
