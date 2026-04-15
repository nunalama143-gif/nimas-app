package com.nimasapp.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nimasapp.R
import com.nimasapp.ui.components.PremiumAssetImage
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LoginScreen(
    onUserLoginSuccess: () -> Unit,
    onAdminLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    var enteredUsername by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var showAdminVerificationPopup by remember { mutableStateOf(false) }
    var showWrongAdminPopup by remember { mutableStateOf(false) }
    var showWrongUserPopup by remember { mutableStateOf(false) }
    var adminVerifyEntry by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var heroPulse by remember { mutableStateOf(false) }
    val heroScale by animateFloatAsState(targetValue = if (heroPulse) 1.03f else 1f, label = "heroPulse")

    LaunchedEffect(heroPulse) {
        if (heroPulse) {
            delay(150)
            heroPulse = false
        }
    }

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
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(620.dp)
                        .graphicsLayer {
                            scaleX = heroScale
                            scaleY = heroScale
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .combinedClickable(
                            onClick = { heroPulse = true },
                            onLongClick = {
                                showAdminVerificationPopup = true
                                adminVerifyEntry = ""
                                errorText = null
                            }
                        ),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PremiumAssetImage(
                            resId = R.drawable.admin_user_card,
                            contentDescription = "Login hero artwork",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                            cornerRadiusDp = 28
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0x99000000))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Nima's App",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Restaurant Tracker",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "Built for premium tablet operations",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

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
                            text = "Welcome Back",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Enter Username and PIN",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = enteredUsername,
                            onValueChange = {
                                enteredUsername = it
                                errorText = null
                            },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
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
                                val safeUsername = enteredUsername.trim()
                                val authenticatedUser = findManagedUserByCredentials(
                                    context = context,
                                    username = safeUsername,
                                    pin = enteredPin
                                )
                                // Safe local check to confirm username existence in the stored user list.
                                val usernameExists = hasManagedUsername(context, safeUsername)

                                when {
                                    authenticatedUser != null -> onUserLoginSuccess()
                                    enteredPin == loadAdminMainPin(context) -> {
                                        showAdminVerificationPopup = true
                                        adminVerifyEntry = ""
                                        errorText = null
                                    }
                                    else -> {
                                        errorText = if (usernameExists) "Incorrect PIN" else "Invalid username or PIN"
                                        showWrongUserPopup = true
                                    }
                                }
                            },
                            enabled = enteredUsername.trim().isNotEmpty() && enteredPin.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            colors = ButtonDefaults.buttonColors()
                        ) {
                            Text(text = "Continue")
                        }

                        TextButton(
                            onClick = {
                                showAdminVerificationPopup = true
                                adminVerifyEntry = ""
                                errorText = null
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Admin Verify")
                        }

                        errorText?.let {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = it, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showAdminVerificationPopup) {
        AlertDialog(
            onDismissRequest = {
                showAdminVerificationPopup = false
                adminVerifyEntry = ""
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
                            .height(240.dp),
                        contentScale = ContentScale.Fit,
                        cornerRadiusDp = 20
                    )
                    Text("Admin Verification")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter admin password to open Admin Dashboard.")
                        OutlinedTextField(
                            value = adminVerifyEntry,
                            onValueChange = { adminVerifyEntry = it },
                            label = { Text("Admin Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (adminVerifyEntry == loadAdminPassword(context)) {
                        showAdminVerificationPopup = false
                        adminVerifyEntry = ""
                        onAdminLoginSuccess()
                    } else {
                        showAdminVerificationPopup = false
                        adminVerifyEntry = ""
                        showWrongAdminPopup = true
                    }
                }) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAdminVerificationPopup = false
                    adminVerifyEntry = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showWrongUserPopup) {
        val shakeX = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            repeat(3) {
                shakeX.animateTo(10f, animationSpec = tween(55))
                shakeX.animateTo(-10f, animationSpec = tween(55))
            }
            shakeX.animateTo(0f, animationSpec = tween(55))
        }

        Dialog(onDismissRequest = { showWrongUserPopup = false }) {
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
                            contentDescription = "Wrong login warning artwork",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentScale = ContentScale.Crop,
                            cornerRadiusDp = 16
                        )
                        Text(
                            text = "Invalid Login",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = errorText ?: "Invalid username or PIN",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(onClick = { showWrongUserPopup = false }) {
                                Text("Cancel")
                            }
                            Button(onClick = { showWrongUserPopup = false }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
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
                    Button(
                        onClick = { onDigit(digit) },
                        modifier = Modifier
                            .weight(1f)
                            .height(86.dp),
                        shape = RoundedCornerShape(16.dp)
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
            Button(
                onClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .height(86.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(text = "Clear")
            }
            Button(
                onClick = { onDigit("0") },
                modifier = Modifier
                    .weight(1f)
                    .height(86.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(text = "0", style = MaterialTheme.typography.titleLarge)
            }
            Button(
                onClick = onBackspace,
                modifier = Modifier
                    .weight(1f)
                    .height(86.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(text = "Back")
            }
        }
    }
}
