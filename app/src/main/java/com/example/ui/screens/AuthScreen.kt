package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.BrassBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.JadeAccent
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.SpaceGroteskFamily
import com.example.util.attemptAutoGoogleSignIn
import com.example.util.launchGoogleSignIn

@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onGoogleSignInSuccess: (fullName: String, email: String) -> Unit,
    onGoogleSignInError: (String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isGoogleLoading by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!isLoading) {
            attemptAutoGoogleSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onSuccess = { profile ->
                    onGoogleSignInSuccess(profile.displayName, profile.email)
                },
                onNoSession = {}
            )
        }
    }

    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_auth_hero_1798101191287)
    } else null
    val previewLogo = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_zynveta_logo)
    } else null

    val infiniteTransition = rememberInfiniteTransition(label = "auth_aura")
    val auraShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_shift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF061A14)),
        contentAlignment = Alignment.TopCenter
    ) {
        // Subtle animated ambient emerald-gold glow behind hero & card
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(JadeAccent.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(size.width * (0.2f + 0.15f * auraShift), size.height * 0.14f),
                    radius = size.width * 0.85f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(BrassBright.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * (0.85f - 0.12f * auraShift), size.height * 0.82f),
                    radius = size.width * 0.72f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Editorial Hero Banner with generated storefront art
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_auth_hero_1798101191287,
                    contentDescription = "Zynveta storefront and ledger visual",
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x55061A14),
                                    Color(0x99061A14),
                                    Color(0xFF061A14)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            shadowElevation = 4.dp
                        ) {
                            AsyncImage(
                                model = R.drawable.img_zynveta_logo,
                                contentDescription = "Zynveta logo",
                                placeholder = previewLogo,
                                error = previewLogo,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(40.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "ZYNVETA",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "Smart Duka Ledger",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD7F0E6)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Run your shop with\ntrusted AI bookkeeping.",
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = SpaceGroteskFamily),
                            color = Color.White
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FeatureBadge(icon = Icons.Rounded.AutoAwesome, label = "AI Insights")
                            FeatureBadge(icon = Icons.Rounded.Shield, label = "Auto-Protected")
                            FeatureBadge(icon = Icons.Rounded.VerifiedUser, label = "Firebase Auth")
                        }
                    }
                }
            }

            // Firebase Authentication Sign-In Card
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF0C231C).copy(alpha = 0.95f),
                border = BorderStroke(1.dp, Color(0xFF234B3E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sign in or create account",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpaceGroteskFamily),
                            color = Color.White
                        )
                        Text(
                            text = "Continue securely with your Google account, powered by Firebase Authentication.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB3D0C5)
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF4E1D0C),
                            border = BorderStroke(1.dp, Color(0xFFFF8F6B).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFC9B8),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    // Primary Google Sign-In CTA (Firebase Auth + Credential Manager)
                    Surface(
                        onClick = {
                            if (!isGoogleLoading && !isLoading) {
                                onClearError()
                                isGoogleLoading = true
                                launchGoogleSignIn(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSuccess = { profile ->
                                        isGoogleLoading = false
                                        onGoogleSignInSuccess(profile.displayName, profile.email)
                                    },
                                    onError = { msg ->
                                        isGoogleLoading = false
                                        onGoogleSignInError(msg)
                                    },
                                    onCancelled = {
                                        isGoogleLoading = false
                                    }
                                )
                            }
                        },
                        enabled = !isGoogleLoading && !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFDADCE0)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("auth_google_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isGoogleLoading || isLoading) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = EmeraldDeep,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Signing in with Firebase…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF1F1F1F)
                                )
                            } else {
                                GoogleGMark(modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Continue with Google",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF1F1F1F)
                                )
                            }
                        }
                    }

                    // Feature Highlight Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AuthInfoCard(
                            icon = Icons.Rounded.Shield,
                            title = "Auto-Verified",
                            subtitle = "Every sale is checked & protected automatically.",
                            modifier = Modifier.weight(1f)
                        )
                        AuthInfoCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Smart AI Tips",
                            subtitle = "Track profit, stock, and customer credit easily.",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF081B15),
                        border = BorderStroke(1.dp, Color(0xFF1F4237)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MintPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Secured by Firebase Authentication. First time? You'll register your shop right after signing in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9AC0B2)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Google Sign-In is enabled. Additional providers can be added in the Firebase Console.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF6E9486),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 28.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FeatureBadge(
    icon: ImageVector,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BrassBright,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AuthInfoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF102D24),
        border = BorderStroke(1.dp, Color(0xFF235243)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BrassBright,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA2C2B7),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.2f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        val style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        // Blue arc + horizontal crossbar
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.5f, size.height * 0.5f),
            end = Offset(size.width - inset * 0.4f, size.height * 0.5f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 135f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Red top arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
    }
}
