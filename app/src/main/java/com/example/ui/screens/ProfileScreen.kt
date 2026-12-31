package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CinemaTitle
import com.example.ui.components.AsyncCinemaImage
import com.example.ui.components.CinemaPosterCard
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.TmdbAttributionFooter
import com.example.ui.theme.CinemaBrightGold
import com.example.ui.theme.CinemaCardBorder
import com.example.ui.theme.CinemaCharcoal
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaGoldTint
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSecondaryText
import com.example.ui.theme.CinemaWhite
import com.example.ui.viewmodel.MainUiState

@Composable
fun ProfileScreen(
    state: MainUiState,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenAdmin: () -> Unit,
    onTitleClick: (CinemaTitle) -> Unit,
    onQualityChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onSubtitlesToggle: (Boolean) -> Unit,
    onAutoplayToggle: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaObsidian)
            .statusBarsPadding()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineLarge,
                    color = CinemaBrightGold
                )
                Text(
                    text = if (state.isSignedIn) "Synced with Cloud Vault" else "Browsing in Guest Mode",
                    style = MaterialTheme.typography.bodySmall,
                    color = CinemaSecondaryText
                )
            }
        }

        item(key = "account_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                color = CinemaCharcoal,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val photo = state.currentUser?.photoUrl?.toString().orEmpty()
                        if (state.isSignedIn && photo.startsWith("https://")) {
                            AsyncCinemaImage(
                                url = photo,
                                contentDescription = "User avatar",
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, CinemaGold, CircleShape)
                            )
                        } else {
                            Surface(
                                color = CinemaGoldTint,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CinemaGold),
                                modifier = Modifier.size(58.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = CinemaBrightGold,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.isSignedIn) {
                                    state.userProfile?.displayName
                                        ?: state.currentUser?.displayName
                                        ?: "Cinema Member"
                                } else {
                                    stringResource(R.string.guest_mode_label)
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = CinemaWhite
                            )
                            Text(
                                text = if (state.isSignedIn) {
                                    state.currentUser?.email.orEmpty()
                                } else {
                                    "Sign in with Google to save Watchlist, Favorites & History across devices."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaSecondaryText
                            )
                            if (state.isAdmin) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    color = CinemaGoldTint,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(0.75.dp, CinemaGold)
                                ) {
                                    Text(
                                        text = "ADMINISTRATOR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CinemaBrightGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (state.authLoading) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CinemaGold, modifier = Modifier.size(28.dp))
                        }
                    } else if (!state.isSignedIn) {
                        GoldPrimaryButton(
                            text = stringResource(R.string.sign_in_google),
                            onClick = onSignInClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_google_signin_button")
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (state.isAdmin) {
                                GoldPrimaryButton(
                                    text = stringResource(R.string.admin_dashboard),
                                    icon = Icons.Filled.AdminPanelSettings,
                                    onClick = onOpenAdmin,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_admin_button")
                                )
                            }
                            GoldOutlinedButton(
                                text = stringResource(R.string.sign_out),
                                icon = Icons.Filled.Logout,
                                onClick = onSignOutClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_signout_button")
                            )
                        }
                    }
                }
            }
        }

        if (state.isSignedIn) {
            item(key = "stats") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile("Watchlist", state.watchlist.size.toString(), Modifier.weight(1f))
                    StatTile("Favorites", state.favorites.size.toString(), Modifier.weight(1f))
                    StatTile("History", state.watchHistory.size.toString(), Modifier.weight(1f))
                }
            }
        }

        if (state.continueWatching.isNotEmpty()) {
            item(key = "profile_cw") {
                SectionHeader(title = "Continue Watching")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.continueWatching, key = { "pcw_${it.id}" }) { item ->
                        CinemaPosterCard(item = item, onClick = { onTitleClick(item) }, showProgress = true)
                    }
                }
            }
        }

        if (state.watchlist.isNotEmpty()) {
            item(key = "profile_wl") {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(title = "My Watchlist")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.watchlist, key = { "pwl_${it.id}" }) { item ->
                        CinemaPosterCard(item = item, onClick = { onTitleClick(item) })
                    }
                }
            }
        }

        if (state.favorites.isNotEmpty()) {
            item(key = "profile_fav") {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(title = "Favorites")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.favorites, key = { "pfav_${it.id}" }) { item ->
                        CinemaPosterCard(item = item, onClick = { onTitleClick(item) })
                    }
                }
            }
        }

        if (state.watchHistory.isNotEmpty()) {
            item(key = "profile_hist") {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(title = "Watch History")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.watchHistory, key = { "ph_${it.id}" }) { item ->
                        CinemaPosterCard(item = item, onClick = { onTitleClick(item) }, showProgress = true)
                    }
                }
            }
        }

        // Settings section
        item(key = "settings") {
            Spacer(modifier = Modifier.height(14.dp))
            SectionHeader(title = "Playback & Account Settings")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                color = CinemaCharcoal,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.75.dp, CinemaCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Preferred Stream Quality", style = MaterialTheme.typography.titleSmall, color = CinemaWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("auto", "1080p", "720p", "480p").forEach { q ->
                            val selected = state.settings.preferredQuality.equals(q, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onQualityChange(q) },
                                label = { Text(q.uppercase(), style = MaterialTheme.typography.labelSmall) },
                                border = BorderStroke(1.dp, if (selected) CinemaGold else CinemaCardBorder),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CinemaObsidian,
                                    labelColor = CinemaSecondaryText,
                                    selectedContainerColor = CinemaGoldTint,
                                    selectedLabelColor = CinemaBrightGold
                                )
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = CinemaCardBorder)

                    Text("Preferred Language", style = MaterialTheme.typography.titleSmall, color = CinemaWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("en" to "EN", "si" to "SI", "ko" to "KO", "hi" to "HI", "ja" to "JA", "zh" to "ZH")) { (code, label) ->
                            val selected = state.settings.preferredLanguage == code
                            FilterChip(
                                selected = selected,
                                onClick = { onLanguageChange(code) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                border = BorderStroke(1.dp, if (selected) CinemaGold else CinemaCardBorder),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CinemaObsidian,
                                    labelColor = CinemaSecondaryText,
                                    selectedContainerColor = CinemaGoldTint,
                                    selectedLabelColor = CinemaBrightGold
                                )
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = CinemaCardBorder)

                    SettingToggleRow(
                        title = "Enable Subtitles by Default",
                        checked = state.settings.subtitlesEnabled,
                        onCheckedChange = onSubtitlesToggle
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingToggleRow(
                        title = "Autoplay Previews",
                        checked = state.settings.autoplayTrailers,
                        onCheckedChange = onAutoplayToggle
                    )
                }
            }
        }

        item(key = "attribution") {
            TmdbAttributionFooter()
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = CinemaCharcoal,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.75.dp, CinemaCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = CinemaBrightGold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = CinemaSecondaryText)
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = CinemaWhite, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CinemaObsidian,
                checkedTrackColor = CinemaGold,
                uncheckedThumbColor = CinemaSecondaryText,
                uncheckedTrackColor = CinemaObsidian
            )
        )
    }
}
