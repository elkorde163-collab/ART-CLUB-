package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AuthRepository
import com.example.localization.LocalAppStrings
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DarkViolet
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MutedLilac
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PearlCard
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.luxury
import kotlinx.coroutines.delay

@Composable
fun LuxurySplashScreen(onFinished: () -> Unit) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.78f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "splash_scale"
    )
    val pulse = rememberInfiniteTransition(label = "gold_aura")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "glow_alpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(1700)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (lux.isDark) {
                    Brush.radialGradient(colors = listOf(RoyalPurple.copy(alpha = 0.45f), DarkViolet, ObsidianBlack))
                } else {
                    Brush.radialGradient(colors = listOf(lux.cardHighlightEnd, lux.surface, lux.background))
                }
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(28.dp)
                .scale(scale),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .clip(CircleShape)
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(listOf(lux.goldAccent, ChampagneGold, AntiqueGold)),
                        shape = CircleShape
                    )
                    .alpha(glowAlpha.coerceAtLeast(0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_club_logo),
                    contentDescription = "ART CLUB Official Logo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = "ART CLUB",
                style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 5.sp),
                color = lux.goldAccent
            )

            Spacer(Modifier.height(10.dp))

            AnimatedVisibility(visible = visible, enter = fadeIn(tween(900))) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "MORE THAN A CLUB — A COMMUNITY OF CREATIVITY AND EXCELLENCE.",
                        style = MaterialTheme.typography.labelMedium,
                        color = lux.headlineGold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.brandSlogan,
                        style = MaterialTheme.typography.bodyMedium,
                        color = lux.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun AuthLoginScreen(
    authRepository: AuthRepository,
    sessionExpiredNotice: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        authRepository.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(lux.background)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_community_cover),
            contentDescription = "ART CLUB Luxury Backdrop",
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .alpha(if (lux.isDark) 0.55f else 0.25f),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (lux.isDark) {
                            listOf(ObsidianBlack.copy(alpha = 0.25f), DarkViolet.copy(alpha = 0.90f), ObsidianBlack)
                        } else {
                            listOf(lux.background.copy(alpha = 0.35f), lux.surface.copy(alpha = 0.92f), lux.background)
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                OutlinedButton(
                    onClick = onToggleTheme,
                    border = BorderStroke(1.dp, lux.goldAccent.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("login_theme_button")
                ) {
                    Icon(
                        if (lux.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = strings.themeModeLabel,
                        tint = lux.goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                OutlinedButton(
                    onClick = onToggleLanguage,
                    border = BorderStroke(1.dp, lux.goldAccent.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("login_language_button")
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = lux.goldAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.switchLanguage, color = lux.headlineGold)
                }
            }

            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, lux.goldAccent, CircleShape)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_club_logo),
                        contentDescription = "ART CLUB Crest",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = strings.brandName,
                    style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 4.sp),
                    color = lux.goldAccent
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.signInTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = lux.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.signInSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = lux.textSecondary,
                    textAlign = TextAlign.Center
                )

                if (sessionExpiredNotice) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = StatusCrimson.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(strings.sessionExpiredTitle, color = StatusCrimson, fontWeight = FontWeight.Bold)
                            Text(strings.sessionExpiredMsg, color = lux.textPrimary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = StatusCrimson.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = lux.textPrimary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Surface(
                    color = lux.cardStart.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, lux.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = {
                                isLoading = true
                                errorMessage = null
                                authRepository.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = lux.goldAccent,
                                contentColor = if (lux.isDark) ObsidianBlack else PearlCard
                            )
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = if (lux.isDark) ObsidianBlack else PearlCard,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(strings.signingIn, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = strings.signInWithGoogle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = lux.goldAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.securityBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = lux.textSecondary
                            )
                        }
                    }
                }
            }

            Text(
                text = strings.brandSlogan,
                style = MaterialTheme.typography.labelSmall,
                color = lux.headlineGold.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}
