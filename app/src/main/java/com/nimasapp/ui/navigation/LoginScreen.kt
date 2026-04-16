

package com.nimasapp.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nimasapp.R
import com.nimasapp.ui.components.PremiumAssetImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LoginScreen(
    onUserLoginSuccess: (AdminManagedUser) -> Unit,
    onAdminLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    var enteredPin by remember { mutableStateOf("") }
    var showAdminVerificationPopup by remember { mutableStateOf(false) }
    var showAdminPasswordDialog by remember { mutableStateOf(false) }
    var showWrongAdminPopup by remember { mutableStateOf(false) }
    var showWrongUserPopup by remember { mutableStateOf(false) }
    var adminVerifyEntry by remember { mutableStateOf("") }
    var adminPasswordEntry by remember { mutableStateOf("") }
    var adminPasswordConfirmEntry by remember { mutableStateOf("") }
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
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    val releasedBeforeTimeout = withTimeoutOrNull(5_000) {
                                        tryAwaitRelease()
                                    } ?: false

                                    if (releasedBeforeTimeout) {
                                        heroPulse = true
                                    } else {
                                        showAdminVerificationPopup = true
                                        showWrongAdminPopup = false
                                        adminVerifyEntry = ""
                                        errorText = null
                                    }
                                }
                            )
                        },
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
                            text = if (showAdminVerificationPopup) "Enter Admin PIN" else "Enter Login PIN",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        PinPreview(pinLength = if (showAdminVerificationPopup) adminVerifyEntry.length else enteredPin.length)
                        Spacer(modifier = Modifier.height(18.dp))
                        Keypad(
                            onDigit = { digit ->
                                if (showAdminVerificationPopup) {
                                    if (adminVerifyEntry.length < 5) {
                                        adminVerifyEntry += digit
                                    }
                                } else if (enteredPin.length < 5) {
                                    enteredPin += digit
                                }
                                errorText = null
                            },
                            onBackspace = {
                                if (showAdminVerificationPopup) {
                                    if (adminVerifyEntry.isNotEmpty()) {
                                        adminVerifyEntry = adminVerifyEntry.dropLast(1)
                                    }
                                } else if (enteredPin.isNotEmpty()) {
                                    enteredPin = enteredPin.dropLast(1)
                                }
                                errorText = null
                            },
                            onClear = {
                                if (showAdminVerificationPopup) {
                                    adminVerifyEntry = ""
                                } else {
                                    enteredPin = ""
                                }
                                errorText = null
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                if (showAdminVerificationPopup) {
                                    val normalizedEntry = adminVerifyEntry.trim()
                                    val normalizedAdminPin = loadAdminMainPin(context).trim()
                                    if (normalizedEntry.isNotEmpty() && normalizedEntry == normalizedAdminPin) {
                                        // PIN correct, now require password
                                        showAdminVerificationPopup = false
                                        showAdminPasswordDialog = true
                                        adminVerifyEntry = ""
                                        errorText = null
                                    } else {
                                        errorText = "Incorrect admin PIN"
                                        showWrongAdminPopup = true
                                        adminVerifyEntry = ""
                                    }
                                } else {
                                    val adminMainPin = loadAdminMainPin(context)
                                    val authenticatedUser = findManagedUserByPin(
                                        context = context,
                                        pin = enteredPin
                                    )
                                    when {
                                        enteredPin == adminMainPin -> {
                                            enteredPin = ""
                                            // PIN correct, now require password
                                            showAdminPasswordDialog = true
                                            errorText = null
                                        }
                                        authenticatedUser != null -> onUserLoginSuccess(authenticatedUser)
                                        else -> {
                                            errorText = "Invalid PIN"
                                            showWrongUserPopup = true
                                        }
                                    }
                                }
                            },
                            enabled = if (showAdminVerificationPopup) adminVerifyEntry.isNotBlank() else enteredPin.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            colors = ButtonDefaults.buttonColors()
                        ) {
                            Text(text = if (showAdminVerificationPopup) "Verify Admin PIN" else "Continue")
                        }
            // Admin password dialog (second step)
            if (showAdminPasswordDialog) {
                val adminPassword = loadAdminPassword(context)
                val isPasswordSet = hasAdminPassword(context)
                Dialog(onDismissRequest = {
                    showAdminPasswordDialog = false
                    adminPasswordEntry = ""
                    adminPasswordConfirmEntry = ""
                }) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.44f),
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = if (isPasswordSet) "Enter Admin Password" else "Create Admin Password",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isPasswordSet) {
                                    "Second-step security is required before the admin dashboard opens."
                                } else {
                                    "No admin password exists yet. Create one now to finish admin sign-in."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = adminPasswordEntry,
                                onValueChange = { adminPasswordEntry = it.take(32) },
                                label = { Text(if (isPasswordSet) "Password" else "New Password") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                            )
                            if (!isPasswordSet) {
                                OutlinedTextField(
                                    value = adminPasswordConfirmEntry,
                                    onValueChange = { adminPasswordConfirmEntry = it.take(32) },
                                    label = { Text("Confirm Password") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TextButton(onClick = {
                                    showAdminPasswordDialog = false
                                    adminPasswordEntry = ""
                                    adminPasswordConfirmEntry = ""
                                    errorText = null
                                }) { Text("Cancel") }
                                Button(onClick = {
                                    if (isPasswordSet) {
                                        if (adminPasswordEntry == adminPassword) {
                                            showAdminPasswordDialog = false
                                            adminPasswordEntry = ""
                                            adminPasswordConfirmEntry = ""
                                            errorText = null
                                            onAdminLoginSuccess()
                                        } else {
                                            errorText = "Incorrect admin password"
                                            adminPasswordEntry = ""
                                        }
                                    } else {
                                        when {
                                            adminPasswordEntry.length < 4 -> errorText = "Password must be at least 4 characters"
                                            adminPasswordEntry != adminPasswordConfirmEntry -> errorText = "Passwords do not match"
                                            else -> {
                                                saveAdminPassword(context, adminPasswordEntry)
                                                errorText = null
                                                showAdminPasswordDialog = false
                                                adminPasswordEntry = ""
                                                adminPasswordConfirmEntry = ""
                                                onAdminLoginSuccess()
                                            }
                                        }
                                    }
                                }) { Text(if (isPasswordSet) "Login" else "Set Password") }
                            }
                            errorText?.let {
                                Text(text = it, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

                        TextButton(
                            onClick = {
                                if (showAdminVerificationPopup) {
                                    showAdminVerificationPopup = false
                                    adminVerifyEntry = ""
                                } else {
                                    showAdminVerificationPopup = true
                                    showWrongAdminPopup = false
                                    adminVerifyEntry = ""
                                    errorText = null
                                }
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(if (showAdminVerificationPopup) "Cancel Admin Verify" else "Admin Verify")
                        }

                        errorText?.let {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = it, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (showAdminVerificationPopup) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.44f)
                            .height(420.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PremiumAssetImage(
                                resId = R.drawable.admin_verify_nima,
                                contentDescription = "Admin verification artwork",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentScale = ContentScale.Fit,
                                cornerRadiusDp = 18
                            )
                            Text(
                                text = "Admin Verification",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Use the keypad on the right to enter admin PIN.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.44f)
                            .offset(x = shakeX.value.dp),
                        shape = RoundedCornerShape(
                            topStart = 120.dp,
                            topEnd = 120.dp,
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
                                    .height(180.dp),
                                contentScale = ContentScale.Fit,
                                cornerRadiusDp = 16
                            )
                            Text(
                                text = "Wrong Password",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Incorrect admin PIN",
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
                            text = errorText ?: "Invalid PIN",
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
