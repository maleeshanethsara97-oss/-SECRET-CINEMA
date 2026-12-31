package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.CinemaTitle
import com.example.data.model.LicenseType
import com.example.ui.theme.CinemaBrightGold
import com.example.ui.theme.CinemaCardBorder
import com.example.ui.theme.CinemaCharcoal
import com.example.ui.theme.CinemaDeepGold
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaGoldTint
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSecondaryText
import com.example.ui.theme.CinemaShimmerBase
import com.example.ui.theme.CinemaShimmerHighlight
import com.example.ui.theme.CinemaWhite
import com.example.ui.theme.CinzelFontFamily
import java.util.Locale

data class BottomNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

object CinemaNavItems {
    const val ROUTE_SPLASH = "splash"
    const val ROUTE_ONBOARDING = "onboarding"
    const val ROUTE_HOME = "home"
    const val ROUTE_MOVIES = "movies"
    const val ROUTE_SERIES = "series"
    const val ROUTE_SEARCH = "search"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_ADMIN = "admin"
    const val ROUTE_DETAILS = "details/{mediaType}/{titleId}"
    const val ROUTE_PLAYER = "player/{titleId}"

    fun detailsRoute(mediaType: String, titleId: String) = "details/$mediaType/$titleId"
    fun playerRoute(titleId: String) = "player/$titleId"

    val bottomTabs = listOf(
        BottomNavDestination(ROUTE_HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        BottomNavDestination(ROUTE_MOVIES, R.string.nav_movies, Icons.Filled.Movie, Icons.Outlined.Movie, "nav_movies"),
        BottomNavDestination(ROUTE_SERIES, R.string.nav_series, Icons.Filled.LiveTv, Icons.Outlined.LiveTv, "nav_series"),
        BottomNavDestination(ROUTE_SEARCH, R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
        BottomNavDestination(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
    )
}

@Composable
fun SecretCinemaEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.44f
        val goldBrush = Brush.linearGradient(
            colors = listOf(CinemaBrightGold, CinemaGold, CinemaDeepGold),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        // Outer vault ring
        drawCircle(
            brush = goldBrush,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.06f)
        )
        // Inner hairline aperture ring
        drawCircle(
            color = CinemaGold.copy(alpha = 0.45f),
            radius = r * 0.78f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.025f)
        )
        // Geometric play/keyhole prism
        val triPath = Path().apply {
            moveTo(cx - r * 0.28f, cy - r * 0.36f)
            lineTo(cx + r * 0.42f, cy)
            lineTo(cx - r * 0.28f, cy + r * 0.36f)
            close()
        }
        drawPath(path = triPath, brush = goldBrush)
        // Subtle keyhole dot highlight
        drawCircle(
            color = CinemaObsidian,
            radius = r * 0.11f,
            center = Offset(cx - r * 0.04f, cy)
        )
    }
}

@Composable
fun SecretCinemaWordmark(
    modifier: Modifier = Modifier,
    showTagline: Boolean = false,
    compact: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        SecretCinemaEmblem(size = if (compact) 30.dp else 40.dp)
        Column {
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 16.sp else 20.sp,
                letterSpacing = if (compact) 2.sp else 3.sp,
                color = CinemaBrightGold,
                maxLines = 1
            )
            if (showTagline) {
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaSecondaryText,
                    letterSpacing = 2.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CinemaGold,
            contentColor = CinemaObsidian,
            disabledContainerColor = CinemaCharcoal,
            disabledContentColor = CinemaSecondaryText
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun GoldOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (enabled) CinemaGold.copy(alpha = 0.7f) else CinemaCardBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CinemaBrightGold),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(CinemaShimmerBase, CinemaShimmerHighlight, CinemaShimmerBase),
                start = Offset(shift - 300f, 0f),
                end = Offset(shift, 300f)
            )
        )
    )
}

@Composable
fun AsyncCinemaImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackRes: Int = R.drawable.img_poster_placeholder
) {
    if (url.isBlank() || !url.startsWith("https://", ignoreCase = true)) {
        Image(
            painter = painterResource(fallbackRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
            loading = { ShimmerBox(Modifier.fillMaxSize()) },
            error = {
                Image(
                    painter = painterResource(fallbackRes),
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize()
                )
            }
        )
    }
}

@Composable
fun LicenseBadge(
    licenseType: LicenseType,
    modifier: Modifier = Modifier
) {
    val isPlayable = licenseType == LicenseType.PUBLIC_DOMAIN ||
        licenseType == LicenseType.CREATIVE_COMMONS ||
        licenseType == LicenseType.AUTHORIZED_UPLOAD
    val bgColor = if (isPlayable) CinemaGoldTint else CinemaCharcoal
    val borderColor = if (isPlayable) CinemaGold.copy(alpha = 0.7f) else CinemaCardBorder
    val textColor = if (isPlayable) CinemaBrightGold else CinemaSecondaryText
    val label = when (licenseType) {
        LicenseType.PUBLIC_DOMAIN -> "PUBLIC DOMAIN"
        LicenseType.CREATIVE_COMMONS -> "OPEN CINEMA"
        LicenseType.AUTHORIZED_UPLOAD -> "LICENSED"
        LicenseType.OFFICIAL_PROVIDER -> "OFFICIAL LINK"
        LicenseType.UNAVAILABLE -> "METADATA"
    }
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.75.dp, borderColor)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(CinemaGold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = CinemaWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CinemaSecondaryText,
                    modifier = Modifier.padding(start = 11.dp, top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = CinemaGold
                )
            }
        }
    }
}

@Composable
fun CinemaPosterCard(
    item: CinemaTitle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 136.dp,
    showProgress: Boolean = false
) {
    Column(
        modifier = modifier
            .width(width)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("poster_card_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .border(0.75.dp, CinemaCardBorder, RoundedCornerShape(12.dp))
                .background(CinemaCharcoal)
        ) {
            AsyncCinemaImage(
                url = item.posterUrl.ifBlank { item.backdropUrl },
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize()
            )
            // Bottom subtle vignette
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, CinemaObsidian.copy(alpha = 0.85f))
                        )
                    )
            )
            if (item.hasLegalStream) {
                Surface(
                    color = CinemaObsidian.copy(alpha = 0.78f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CinemaGold),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Stream available",
                            tint = CinemaBrightGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            if (item.rating > 0.0) {
                Surface(
                    color = CinemaObsidian.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f", item.rating),
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaWhite
                        )
                    }
                }
            }
            if (showProgress && item.progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter),
                    color = CinemaGold,
                    trackColor = CinemaCharcoal
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = CinemaWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                if (item.releaseYear.isNotBlank()) append(item.releaseYear)
                if (item.hasLegalStream) {
                    if (isNotEmpty()) append(" • ")
                    append("Stream")
                }
            }.ifBlank { item.mediaType.name },
            style = MaterialTheme.typography.labelSmall,
            color = CinemaSecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ShimmerPosterCard(width: Dp = 136.dp) {
    Column(modifier = Modifier.width(width)) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
        )
        Spacer(modifier = Modifier.height(6.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun EmptyStateView(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        SecretCinemaEmblem(size = 54.dp)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = CinemaWhite,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = CinemaSecondaryText,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            GoldPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun TmdbAttributionFooter(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = CinemaCharcoal,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.75.dp, CinemaCardBorder)
        ) {
            Text(
                text = "TMDB",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                color = CinemaGold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.tmdb_attribution),
            style = MaterialTheme.typography.bodySmall,
            color = CinemaSecondaryText,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Only public-domain, Creative Commons, authorized uploads, and official provider links are streamed.",
            style = MaterialTheme.typography.labelSmall,
            color = CinemaSecondaryText.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun CinemaBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        containerColor = CinemaCharcoal,
        contentColor = CinemaWhite,
        tonalElevation = 0.dp,
        modifier = Modifier.border(width = 0.5.dp, color = CinemaCardBorder)
    ) {
        CinemaNavItems.bottomTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(tab.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = stringResource(tab.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CinemaObsidian,
                    selectedTextColor = CinemaBrightGold,
                    indicatorColor = CinemaGold,
                    unselectedIconColor = CinemaSecondaryText,
                    unselectedTextColor = CinemaSecondaryText
                ),
                modifier = Modifier.testTag(tab.testTag)
            )
        }
    }
}

@Composable
fun CinemaNavigationRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    NavigationRail(
        containerColor = CinemaCharcoal,
        contentColor = CinemaWhite,
        header = {
            Box(modifier = Modifier.padding(vertical = 12.dp)) {
                SecretCinemaEmblem(size = 34.dp)
            }
        }
    ) {
        CinemaNavItems.bottomTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(tab.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = stringResource(tab.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = CinemaObsidian,
                    selectedTextColor = CinemaBrightGold,
                    indicatorColor = CinemaGold,
                    unselectedIconColor = CinemaSecondaryText,
                    unselectedTextColor = CinemaSecondaryText
                ),
                modifier = Modifier.testTag("rail_${tab.testTag}")
            )
        }
    }
}
