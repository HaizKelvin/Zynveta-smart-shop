package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.ResetPasswordUiState
import com.example.ui.components.StorefrontBackground
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VerifiedContainer
import com.example.ui.theme.VerifiedTeal

private const val RESET_AUTH_BACKGROUND_URL =
    "https://images.unsplash.com/photo-1786914956843-a0176cbdd166?fm=jpg&q=60&w=3000&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D"

@Composable
fun ResetPasswordScreen(
    state: ResetPasswordUiState,
    initialEmail: String,
    isLoading: Boolean,
    errorMessage: String?,
    useAuthBackground: Boolean,
    isSignedInFlow: Boolean,
    onVerifyEmail: (String) -> Unit,
    onChangeEmail: () -> Unit,
    onSubmitNewPassword: (email: String, newPassword: String, confirmPassword: String) -> Unit,
    onClearError: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val fallbackBg = painterResource(R.drawable.img_business_duka_shop_1798101547359)
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.img_zynveta_logo) else null

    var emailInput by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var newPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }

    val handleBack = {
        when {
            state is ResetPasswordUiState.CreateNewPassword && !isSignedInFlow -> onChangeEmail()
            else -> onBack()
        }
    }
    BackHandler(onBack = handleBack)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldDeep,
        focusedLabelColor = EmeraldDeep,
        focusedLeadingIconColor = EmeraldDeep,
        cursorColor = EmeraldDeep,
        unfocusedContainerColor = Color.White,
        focusedContainerColor = Color.White,
        focusedTextColor = Color(0xFF13201B),
        unfocusedTextColor = Color(0xFF13201B),
        unfocusedLabelColor = Color(0xFF53635D),
        unfocusedLeadingIconColor = Color(0xFF53635D),
        unfocusedBorderColor = Color(0xFFCFD8D3)
    )

    val currentStepIndex = when (state) {
        ResetPasswordUiState.EnterEmail -> 0
        is ResetPasswordUiState.CreateNewPassword -> 1
        is ResetPasswordUiState.Success -> 2
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (useAuthBackground) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(RESET_AUTH_BACKGROUND_URL)
                    .crossfade(true)
                    .build(),
                contentDescription = "Retail store background",
                placeholder = fallbackBg,
                error = fallbackBg,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x99061A14),
                                Color(0x88061A14),
                                Color(0xD9061A14)
                            )
                        )
                    )
            )
        } else {
            StorefrontBackground()
        }

        val headerTextColor = if (useAuthBackground) Color.White else MaterialTheme.colorScheme.onBackground
        val headerSubColor = if (useAuthBackground) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Brand Header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 5.dp
                    ) {
                        AsyncImage(
                            model = R.drawable.img_zynveta_logo,
                            contentDescription = "Zynveta logo",
                            placeholder = previewLogo,
                            error = previewLogo,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(40.dp)
                        )
                    }
                    Text(
                        text = if (isSignedInFlow) "Change Password" else "Reset Password",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = headerTextColor
                    )
                    Text(
                        text = when (state) {
                            ResetPasswordUiState.EnterEmail -> "Enter your account email to continue."
                            is ResetPasswordUiState.CreateNewPassword -> "Choose a new password for your account."
                            is ResetPasswordUiState.Success -> "Your account is ready to use."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = headerSubColor,
                        textAlign = TextAlign.Center
                    )
                }

                // Main Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Subtle 3-step indicator
                        if (!isSignedInFlow) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                repeat(3) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .background(
                                                color = if (idx <= currentStepIndex) EmeraldDeep else Color(0xFFD9E1DC),
                                                shape = RoundedCornerShape(50)
                                            )
                                    )
                                }
                            }
                        }

                        when (state) {
                            ResetPasswordUiState.EnterEmail -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(Color(0xFFE7F2EE), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.LockReset,
                                            contentDescription = null,
                                            tint = EmeraldDeep,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Find your account",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color(0xFF13201B)
                                        )
                                        Text(
                                            text = "Step 1 of 2",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF53635D)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = {
                                        emailInput = it
                                        if (!errorMessage.isNullOrBlank()) onClearError()
                                    },
                                    label = { Text("Email") },
                                    placeholder = { Text("you@example.com") },
                                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            onVerifyEmail(emailInput)
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reset_email_input")
                                )

                                ResetErrorBanner(errorMessage)

                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onVerifyEmail(emailInput)
                                    },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldDeep,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("reset_continue_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Checking…")
                                    } else {
                                        Text(
                                            text = "Continue",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("reset_back_to_login")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        tint = EmeraldDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Back to Log In", color = EmeraldDeep)
                                }
                            }

                            is ResetPasswordUiState.CreateNewPassword -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFEDF5F2),
                                    border = BorderStroke(1.dp, Color(0xFFC5DDD4)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Email,
                                            contentDescription = null,
                                            tint = EmeraldDeep,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = state.email,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = Color(0xFF13201B),
                                            maxLines = 1
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = newPassword,
                                    onValueChange = {
                                        newPassword = it
                                        if (!errorMessage.isNullOrBlank()) onClearError()
                                    },
                                    label = { Text("New password") },
                                    placeholder = { Text("At least 4 characters") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { newPasswordVisible = !newPasswordVisible },
                                            modifier = Modifier.testTag("reset_new_password_toggle")
                                        ) {
                                            Icon(
                                                imageVector = if (newPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (newPasswordVisible) "Hide password" else "Show password",
                                                tint = Color(0xFF53635D)
                                            )
                                        }
                                    },
                                    visualTransformation = if (newPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reset_new_password_input")
                                )

                                OutlinedTextField(
                                    value = confirmPassword,
                                    onValueChange = {
                                        confirmPassword = it
                                        if (!errorMessage.isNullOrBlank()) onClearError()
                                    },
                                    label = { Text("Confirm new password") },
                                    placeholder = { Text("Re-enter new password") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                                            modifier = Modifier.testTag("reset_confirm_password_toggle")
                                        ) {
                                            Icon(
                                                imageVector = if (confirmPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password",
                                                tint = Color(0xFF53635D)
                                            )
                                        }
                                    },
                                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            onSubmitNewPassword(state.email, newPassword, confirmPassword)
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reset_confirm_password_input")
                                )

                                ResetErrorBanner(errorMessage)

                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSubmitNewPassword(state.email, newPassword, confirmPassword)
                                    },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldDeep,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("reset_update_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Updating…")
                                    } else {
                                        Text(
                                            text = "Update Password",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = if (isSignedInFlow) onBack else onChangeEmail,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("reset_secondary_back")
                                ) {
                                    Text(
                                        text = if (isSignedInFlow) "Cancel" else "Use a different email",
                                        color = EmeraldDeep
                                    )
                                }
                            }

                            is ResetPasswordUiState.Success -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .background(VerifiedContainer, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Password updated",
                                            tint = VerifiedTeal,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                    Text(
                                        text = "Password updated",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFF13201B)
                                    )
                                    Text(
                                        text = if (isSignedInFlow) {
                                            "Your new password is saved for ${state.email}."
                                        } else {
                                            "You can now log in to ${state.email} with your new password."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF53635D),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = onDone,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldDeep,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("reset_done_button")
                                    ) {
                                        Text(
                                            text = if (isSignedInFlow) "Back to App" else "Back to Log In",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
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

@Composable
private fun ResetErrorBanner(errorMessage: String?) {
    if (!errorMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFFDECE8),
            border = BorderStroke(1.dp, Color(0xFFE7B3A4)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF8B2B14),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}
