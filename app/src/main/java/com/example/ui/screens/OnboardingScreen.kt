package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SecretCinemaWordmark
import com.example.ui.theme.CinemaBrightGold
import com.example.ui.theme.CinemaCardBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSecondaryText
import com.example.ui.theme.CinemaWhite
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val eyebrow: String,
    val title: String,
    val body: String,
    val imageRes: Int
)

private val onboardingPages = listOf(
    OnboardingPage(
        eyebrow = "CURATED DISCOVERY",
        title = "Enter the World of Cinema",
        body = "Explore trending films, global cinema from Sinhala to Korean and Anime, cast biographies, trailers, and top-rated series.",
        imageRes = R.drawable.img_onboarding_vault
    ),
    OnboardingPage(
        eyebrow = "100% LEGAL STREAMING",
        title = "Verified Open & Licensed Vault",
        body = "Stream public-domain classics, Creative Commons films, and authorized uploads directly — or jump to official providers.",
        imageRes = R.drawable.img_cinema_hero
    ),
    OnboardingPage(
        eyebrow = "PERSONAL SANCTUARY",
        title = "Guest Mode or Cloud Sync",
        body = "Browse immediately in Guest Mode, or sign in with Google to sync your Watchlist, Favorites, History, and Continue Watching.",
        imageRes = R.drawable.img_splash_backdrop
    )
)

@Composable
fun OnboardingScreen(
    onContinueAsGuest: () -> Unit,
    onSignInWithGoogle: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaObsidian)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIdx ->
            val page = onboardingPages[pageIdx]
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(page.imageRes),
                    contentDescription = page.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CinemaObsidian.copy(alpha = 0.65f),
                                    Color.Transparent,
                                    CinemaObsidian.copy(alpha = 0.88f),
                                    CinemaObsidian
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 178.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = page.eyebrow,
                        style = MaterialTheme.typography.labelLarge,
                        color = CinemaBrightGold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = CinemaWhite,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = page.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = CinemaSecondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecretCinemaWordmark(compact = true)
            TextButton(
                onClick = onContinueAsGuest,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text("Skip", color = CinemaBrightGold)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(onboardingPages.size) { idx ->
                    val active = pagerState.currentPage == idx
                    val dotColor by animateColorAsState(
                        targetValue = if (active) CinemaGold else CinemaCardBorder,
                        label = "dotColor"
                    )
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            if (pagerState.currentPage < onboardingPages.lastIndex) {
                GoldPrimaryButton(
                    text = "Continue",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_next_button")
                )
            } else {
                GoldPrimaryButton(
                    text = "Sign in with Google",
                    onClick = onSignInWithGoogle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_google_button")
                )
                Spacer(modifier = Modifier.height(10.dp))
                GoldOutlinedButton(
                    text = "Enter in Guest Mode",
                    onClick = onContinueAsGuest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_guest_button")
                )
            }
        }
    }
}
