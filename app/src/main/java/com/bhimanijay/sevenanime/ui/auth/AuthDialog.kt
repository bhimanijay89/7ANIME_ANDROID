package com.bhimanijay.sevenanime.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bhimanijay.sevenanime.R
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.ui.components.QrCodeImage
import com.bhimanijay.sevenanime.ui.components.glass.LocalSevenAnimeGlassBackdrop
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassIconButton
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeMobileBottomSheet
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonBlue
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSuccess
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurface
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary

private enum class AuthMode {
    SIGN_IN,
    REGISTER,
    VERIFY_OTP,
    FORGOT_PASSWORD
}

@Composable
fun AuthDialog(
    authViewModel: AuthViewModel = viewModel(),
    onDismiss: () -> Unit = {},
    onSuccess: () -> Unit = {}
) {
    val context = LocalContext.current
    val isTv = rememberIsTvDevice()
    val uiState by authViewModel.uiState.collectAsState()
    val liveUser by SessionStore.currentUser.collectAsState()

    var authMode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        authViewModel.initialize(context)
    }

    LaunchedEffect(liveUser) {
        if (liveUser != null) {
            onSuccess()
            onDismiss()
        }
    }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AuthUiState.Authenticated -> {
                onSuccess()
                onDismiss()
            }
            is AuthUiState.OtpVerificationPending -> {
                email = state.email
                authMode = AuthMode.VERIFY_OTP
            }
            else -> {}
        }
    }

    if (!isTv) {
        AuthMobileBottomSheet(
            authViewModel = authViewModel,
            uiState = uiState,
            authMode = authMode,
            onModeChange = { next ->
                authMode = next
                authViewModel.clearFeedback()
            },
            email = email,
            onEmailChange = { email = it; authViewModel.clearFeedback() },
            username = username,
            onUsernameChange = { username = it; authViewModel.clearFeedback() },
            password = password,
            onPasswordChange = { password = it; authViewModel.clearFeedback() },
            confirmPassword = confirmPassword,
            onConfirmPasswordChange = { confirmPassword = it; authViewModel.clearFeedback() },
            otpCode = otpCode,
            onOtpChange = { otpCode = it; authViewModel.clearFeedback() },
            passwordVisible = passwordVisible,
            onTogglePassword = { passwordVisible = !passwordVisible },
            onDismiss = onDismiss,
        )
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalSevenAnimeGlassBackdrop provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.74f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .shadow(
                            elevation = 28.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = Color.Black,
                            spotColor = SevenAnimeNeonPurple,
                        )
                        .sevenAnimeGlass(
                            shape = RoundedCornerShape(22.dp),
                            variant = SevenAnimeGlassVariant.MODAL,
                            useBackdropRefraction = false,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (authMode == AuthMode.VERIFY_OTP || authMode == AuthMode.FORGOT_PASSWORD) {
                            IconButton(
                                onClick = {
                                    authMode = AuthMode.SIGN_IN
                                    authViewModel.clearFeedback()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = SevenAnimeTextPrimary
                                )
                            }
                        }
                        Text(
                            text = "7ANIME",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = SevenAnimePrimaryLight
                        )
                    }

                    Text(
                        text = when (authMode) {
                            AuthMode.SIGN_IN -> "Sign In"
                            AuthMode.REGISTER -> "Create Account"
                            AuthMode.VERIFY_OTP -> "Verify Email"
                            AuthMode.FORGOT_PASSWORD -> "Reset Password"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SevenAnimeTextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (authMode == AuthMode.SIGN_IN || authMode == AuthMode.REGISTER) {
                    // Google OAuth via Chrome Custom Tabs (Phone & TV with browser) + QR fallback on TV
                    if (isTv) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QrCodeImage(content = "https://www.7anime.qd.je", size = 92.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TV Quick Sign In",
                                    color = SevenAnimeTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Sign in below with Email & Password, or scan to manage your account on phone.",
                                    color = SevenAnimeTextSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    val googleInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .tvFocusableClickable(
                                shape = RoundedCornerShape(12.dp),
                                interactionSource = googleInteraction,
                                onClick = { authViewModel.launchGoogleSignIn(context) }
                            )
                            .sevenAnimeGlass(
                                shape = RoundedCornerShape(12.dp),
                                variant = SevenAnimeGlassVariant.CHIP,
                                interactive = true,
                                interactionSource = googleInteraction,
                                useBackdropRefraction = false,
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_google_logo),
                            contentDescription = "Google",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Continue with Google",
                            color = SevenAnimeTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val discordInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .tvFocusableClickable(
                                shape = RoundedCornerShape(12.dp),
                                interactionSource = discordInteraction,
                                onClick = { authViewModel.launchDiscordSignIn(context) }
                            )
                            .sevenAnimeGlass(
                                shape = RoundedCornerShape(12.dp),
                                variant = SevenAnimeGlassVariant.REGULAR,
                                tintColor = Color(0xD45865F2),
                                interactive = true,
                                interactionSource = discordInteraction,
                                useBackdropRefraction = false,
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_discord_logo),
                            contentDescription = "Discord",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Continue with Discord",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = SevenAnimeGlassBorder)
                        Text(
                            text = "  OR  ",
                            color = SevenAnimeTextSecondary,
                            fontSize = 11.sp
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = SevenAnimeGlassBorder)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Mode Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                    ) {
                        listOf(
                            AuthMode.SIGN_IN to "SIGN IN",
                            AuthMode.REGISTER to "CREATE ACCOUNT"
                        ).forEach { (mode, label) ->
                            val selected = authMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .tvFocusableClickable(
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = {
                                            authMode = mode
                                            authViewModel.clearFeedback()
                                        }
                                    )
                                    .background(
                                        if (selected) SevenAnimePrimary else Color.Transparent,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.Black else SevenAnimeTextPrimary,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }

                when (authMode) {
                    AuthMode.SIGN_IN -> {
                        AuthField(
                            value = email,
                            onValueChange = { email = it; authViewModel.clearFeedback() },
                            label = "Email Address",
                            icon = Icons.Default.Email
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthPasswordField(
                            value = password,
                            onValueChange = { password = it; authViewModel.clearFeedback() },
                            label = "Password",
                            visible = passwordVisible,
                            onToggle = { passwordVisible = !passwordVisible }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            Text(
                                text = "Forgot password?",
                                color = SevenAnimePrimaryLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .tvFocusableClickable(
                                        shape = RoundedCornerShape(6.dp),
                                        onClick = {
                                            authMode = AuthMode.FORGOT_PASSWORD
                                            authViewModel.clearFeedback()
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AuthMode.REGISTER -> {
                        AuthField(
                            value = username,
                            onValueChange = { username = it; authViewModel.clearFeedback() },
                            label = "Username",
                            icon = Icons.Default.Person
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthField(
                            value = email,
                            onValueChange = { email = it; authViewModel.clearFeedback() },
                            label = "Email Address",
                            icon = Icons.Default.Email
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthPasswordField(
                            value = password,
                            onValueChange = { password = it; authViewModel.clearFeedback() },
                            label = "Password (min 8 chars)",
                            visible = passwordVisible,
                            onToggle = { passwordVisible = !passwordVisible }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthPasswordField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; authViewModel.clearFeedback() },
                            label = "Confirm Password",
                            visible = passwordVisible,
                            onToggle = { passwordVisible = !passwordVisible }
                        )
                    }

                    AuthMode.VERIFY_OTP -> {
                        Text(
                            text = "Enter the 6-digit verification code sent to $email",
                            color = SevenAnimeTextSecondary,
                            fontSize = 12.5.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthField(
                            value = otpCode,
                            onValueChange = { otpCode = it },
                            label = "6-Digit Verification Code",
                            icon = Icons.Default.Key
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            Text(
                                text = "Resend Code",
                                color = SevenAnimePrimaryLight,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { authViewModel.resendOtp(context, email) }
                            )
                        }
                    }

                    AuthMode.FORGOT_PASSWORD -> {
                        Text(
                            text = "Enter your account email and we'll send password reset instructions.",
                            color = SevenAnimeTextSecondary,
                            fontSize = 12.5.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthField(
                            value = email,
                            onValueChange = { email = it; authViewModel.clearFeedback() },
                            label = "Email Address",
                            icon = Icons.Default.Email
                        )
                    }
                }

                when (val state = uiState) {
                    is AuthUiState.Error -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = state.message,
                            color = SevenAnimeError,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    is AuthUiState.OtpVerificationPending -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = state.message,
                            color = SevenAnimePrimaryLight,
                            fontSize = 12.sp
                        )
                    }
                    is AuthUiState.RecoverySent -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = state.message,
                            color = SevenAnimeSuccess,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    else -> {}
                }

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .tvFocusableClickable(
                            enabled = uiState !is AuthUiState.Loading,
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                when (authMode) {
                                    AuthMode.SIGN_IN -> authViewModel.login(context, email, password)
                                    AuthMode.REGISTER -> authViewModel.register(context, email, username, password, confirmPassword)
                                    AuthMode.VERIFY_OTP -> authViewModel.verifyOtp(context, email, otpCode)
                                    AuthMode.FORGOT_PASSWORD -> authViewModel.sendRecovery(context, email)
                                }
                            }
                        )
                        .background(
                            Brush.horizontalGradient(listOf(SevenAnimeNeonPurple, SevenAnimeNeonBlue)),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState is AuthUiState.Loading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            text = when (authMode) {
                                AuthMode.SIGN_IN -> "SIGN IN"
                                AuthMode.REGISTER -> "CREATE ACCOUNT"
                                AuthMode.VERIFY_OTP -> "VERIFY & SIGN IN"
                                AuthMode.FORGOT_PASSWORD -> "SEND RESET LINK"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = SevenAnimeTextSecondary) },
        leadingIcon = { Icon(imageVector = icon, contentDescription = null, tint = SevenAnimePrimaryLight) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = SevenAnimeTextPrimary,
            unfocusedTextColor = SevenAnimeTextPrimary,
            focusedBorderColor = SevenAnimePrimary,
            unfocusedBorderColor = SevenAnimeGlassBorder,
            focusedContainerColor = Color.White.copy(alpha = 0.04f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
        )
    )
}

@Composable
private fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggle: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = SevenAnimeTextSecondary) },
        leadingIcon = { Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = SevenAnimePrimaryLight) },
        trailingIcon = {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = "Toggle password",
                    tint = SevenAnimeTextSecondary
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = SevenAnimeTextPrimary,
            unfocusedTextColor = SevenAnimeTextPrimary,
            focusedBorderColor = SevenAnimePrimary,
            unfocusedBorderColor = SevenAnimeGlassBorder,
            focusedContainerColor = Color.White.copy(alpha = 0.04f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
        )
    )
}

@Composable
private fun AuthMobileBottomSheet(
    authViewModel: AuthViewModel,
    uiState: AuthUiState,
    authMode: AuthMode,
    onModeChange: (AuthMode) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    otpCode: String,
    onOtpChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val isLoading = uiState is AuthUiState.Loading

    SevenAnimeMobileBottomSheet(
        onDismissRequest = onDismiss,
        dismissEnabled = !isLoading,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (authMode == AuthMode.VERIFY_OTP || authMode == AuthMode.FORGOT_PASSWORD) {
                SevenAnimeGlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to sign in",
                    size = 34.dp,
                    enabled = !isLoading,
                    onClick = { onModeChange(AuthMode.SIGN_IN) },
                    modifier = Modifier.align(Alignment.TopStart),
                )
            }
            SevenAnimeGlassIconButton(
                icon = Icons.Default.Close,
                contentDescription = "Close authentication",
                size = 34.dp,
                enabled = !isLoading,
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "7Anime",
                    modifier = Modifier
                        .height(30.dp)
                        .width(108.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = when (authMode) {
                        AuthMode.SIGN_IN -> "Sign in to 7Anime"
                        AuthMode.REGISTER -> "Create your 7Anime Account"
                        AuthMode.VERIFY_OTP -> "Verify your Email"
                        AuthMode.FORGOT_PASSWORD -> "Reset your Password"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (authMode) {
                        AuthMode.SIGN_IN -> "Sync your anime watchlists, history, and custom bookmarks."
                        AuthMode.REGISTER -> "Join anime fans. Free forever with zero ads."
                        AuthMode.VERIFY_OTP -> "Enter the 6-digit verification code sent to $email"
                        AuthMode.FORGOT_PASSWORD -> "Enter your email to receive recovery instructions."
                    },
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = Color.White.copy(alpha = 0.60f),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (uiState) {
            is AuthUiState.Error -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x1FEF4444), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFFCA5A5),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = uiState.message,
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
            is AuthUiState.OtpVerificationPending -> {
                AuthInfoBanner(message = uiState.message)
                Spacer(modifier = Modifier.height(14.dp))
            }
            is AuthUiState.RecoverySent -> {
                AuthInfoBanner(message = uiState.message)
                Spacer(modifier = Modifier.height(14.dp))
            }
            else -> {}
        }

        if (authMode == AuthMode.SIGN_IN || authMode == AuthMode.REGISTER) {
            // Pill Google OAuth
            val googleInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .tvFocusableClickable(
                        enabled = !isLoading,
                        shape = CircleShape,
                        interactionSource = googleInteraction,
                        onClick = { authViewModel.launchGoogleSignIn(context) },
                    )
                    .sevenAnimeGlass(
                        shape = CircleShape,
                        variant = SevenAnimeGlassVariant.CHIP,
                        interactive = !isLoading,
                        interactionSource = googleInteraction,
                        useBackdropRefraction = false,
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_google_logo),
                        contentDescription = "Google",
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Continue with Google",
                        color = SevenAnimeTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(15.dp),
                )
            }

            Spacer(modifier = Modifier.height(9.dp))

            // Pill Discord OAuth
            val discordInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .tvFocusableClickable(
                        enabled = !isLoading,
                        shape = CircleShape,
                        interactionSource = discordInteraction,
                        onClick = { authViewModel.launchDiscordSignIn(context) },
                    )
                    .sevenAnimeGlass(
                        shape = CircleShape,
                        variant = SevenAnimeGlassVariant.REGULAR,
                        tintColor = Color(0xD45865F2),
                        interactive = !isLoading,
                        interactionSource = discordInteraction,
                        useBackdropRefraction = false,
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_discord_logo),
                        contentDescription = "Discord",
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Continue with Discord",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.80f),
                    modifier = Modifier.size(15.dp),
                )
            }

            Row(
                modifier = Modifier.padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.10f))
                Text(
                    text = "  OR WITH EMAIL  ",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.10f))
            }
        }

        when (authMode) {
            AuthMode.SIGN_IN -> {
                AuthField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = "Email Address",
                    icon = Icons.Default.Email,
                )
                Spacer(modifier = Modifier.height(10.dp))
                AuthPasswordField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = "Password",
                    visible = passwordVisible,
                    onToggle = onTogglePassword,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        text = "Forgot password?",
                        color = Color(0xFF60A5FA),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isLoading) { onModeChange(AuthMode.FORGOT_PASSWORD) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            AuthMode.REGISTER -> {
                AuthField(
                    value = username,
                    onValueChange = onUsernameChange,
                    label = "Username",
                    icon = Icons.Default.Person,
                )
                Spacer(modifier = Modifier.height(10.dp))
                AuthField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = "Email Address",
                    icon = Icons.Default.Email,
                )
                Spacer(modifier = Modifier.height(10.dp))
                AuthPasswordField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = "Password (min 8 chars)",
                    visible = passwordVisible,
                    onToggle = onTogglePassword,
                )
                Spacer(modifier = Modifier.height(10.dp))
                AuthPasswordField(
                    value = confirmPassword,
                    onValueChange = onConfirmPasswordChange,
                    label = "Confirm Password",
                    visible = passwordVisible,
                    onToggle = onTogglePassword,
                )
            }

            AuthMode.VERIFY_OTP -> {
                AuthField(
                    value = otpCode,
                    onValueChange = onOtpChange,
                    label = "6-Digit Verification Code",
                    icon = Icons.Default.Key,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        text = "Resend Code",
                        color = SevenAnimePrimaryLight,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isLoading) { authViewModel.resendOtp(context, email) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            AuthMode.FORGOT_PASSWORD -> {
                AuthField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = "Email Address",
                    icon = Icons.Default.Email,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .tvFocusableClickable(
                    enabled = !isLoading,
                    shape = CircleShape,
                    onClick = {
                        when (authMode) {
                            AuthMode.SIGN_IN -> authViewModel.login(context, email, password)
                            AuthMode.REGISTER -> authViewModel.register(context, email, username, password, confirmPassword)
                            AuthMode.VERIFY_OTP -> authViewModel.verifyOtp(context, email, otpCode)
                            AuthMode.FORGOT_PASSWORD -> authViewModel.sendRecovery(context, email)
                        }
                    },
                )
                .background(
                    Brush.horizontalGradient(listOf(SevenAnimeNeonPurple, SevenAnimeNeonBlue)),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    text = when (authMode) {
                        AuthMode.SIGN_IN -> "Sign In"
                        AuthMode.REGISTER -> "Create Account"
                        AuthMode.VERIFY_OTP -> "Verify & Sign In"
                        AuthMode.FORGOT_PASSWORD -> "Send Reset Link"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }

        if (authMode == AuthMode.SIGN_IN || authMode == AuthMode.REGISTER) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (authMode == AuthMode.SIGN_IN) "Don't have an account? " else "Already have an account? ",
                    color = Color.White.copy(alpha = 0.60f),
                    fontSize = 12.5.sp,
                )
                Text(
                    text = if (authMode == AuthMode.SIGN_IN) "Create one" else "Sign in",
                    color = SevenAnimePrimaryLight,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = !isLoading) {
                            onModeChange(
                                if (authMode == AuthMode.SIGN_IN) AuthMode.REGISTER else AuthMode.SIGN_IN
                            )
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun AuthInfoBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x1F3B82F6), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF93C5FD),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = message,
            color = Color(0xFF93C5FD),
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
        )
    }
}
