package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.domain.PlatformType
import com.example.ui.theme.LocalPlatformColors

/**
 * Renders the crisp official vector logo for Twitch, Kick, or YouTube.
 * When [tint] is provided, renders as a single-color glyph (ideal for subtle UI tabs/buttons).
 */
@Composable
fun PlatformLogo(
    platform: PlatformType,
    modifier: Modifier = Modifier,
    contentDescription: String? = platform.displayName,
    tint: Color? = null,
) {
    val resId = when (platform) {
        PlatformType.TWITCH -> R.drawable.ic_logo_twitch
        PlatformType.KICK -> R.drawable.ic_logo_kick
        PlatformType.YOUTUBE -> R.drawable.ic_logo_youtube
        PlatformType.INSTAGRAM -> R.drawable.ic_logo_instagram
    }
    if (tint != null) {
        Icon(
            painter = painterResource(resId),
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(resId),
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}

@Composable
fun YouTubeStudioLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(R.drawable.ic_logo_youtube_studio),
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

@Composable
fun GoogleBrandLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(R.drawable.ic_logo_google),
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

@Composable
fun StreamPulseLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(R.drawable.ic_logo_streampulse),
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

/**
 * Official brand color container used for crisp logo legibility in both dark & light themes.
 */
@Composable
fun platformLogoBadgeColor(platform: PlatformType): Color {
    val colors = LocalPlatformColors.current
    return when (platform) {
        PlatformType.TWITCH -> colors.twitch
        PlatformType.KICK -> Color(0xFF0C120A)
        PlatformType.YOUTUBE -> Color(0xFF1A070B)
        PlatformType.INSTAGRAM -> Color(0xFF1A0B14)
    }
}

@Composable
fun platformAccentColor(platform: PlatformType): Color {
    val colors = LocalPlatformColors.current
    return when (platform) {
        PlatformType.TWITCH -> colors.twitch
        PlatformType.KICK -> colors.kick
        PlatformType.YOUTUBE -> colors.youtube
        PlatformType.INSTAGRAM -> colors.instagram
    }
}

/**
 * Compact square/circular brand pill containing the official logo mark.
 */
@Composable
fun PlatformBrandChip(
    platform: PlatformType,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    val accent = platformAccentColor(platform)
    val bg = platformLogoBadgeColor(platform)
    val shape = RoundedCornerShape(size * 0.30f)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (platform == PlatformType.TWITCH) 0.35f else 0.55f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        PlatformLogo(
            platform = platform,
            contentDescription = platform.displayName,
            modifier = Modifier.size(size * 0.60f),
        )
    }
}

/**
 * Elegant channel avatar with an overlaid corner official platform brand badge when an avatar
 * image is loaded, or a centered official logo emblem on a subtle tinted radial backdrop when empty.
 */
@Composable
fun PlatformAvatarBadge(
    platform: PlatformType,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    showCornerBadge: Boolean = true,
) {
    val context = LocalContext.current
    val accent = platformAccentColor(platform)
    val badgeBg = platformLogoBadgeColor(platform)
    val borderColor = accent.copy(alpha = 0.6f)
    val hasAvatar = !avatarUrl.isNullOrBlank()
    val cornerSize = (size * 0.40f).coerceIn(16.dp, 22.dp)

    val imageRequest = remember(context, avatarUrl) {
        if (hasAvatar) {
            ImageRequest.Builder(context)
                .data(avatarUrl)
                .crossfade(220)
                .build()
        } else {
            null
        }
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.28f),
                            badgeBg.copy(alpha = 0.92f),
                        ),
                    ),
                )
                .border(1.5.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = platform.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape),
                )
            } else {
                PlatformLogo(
                    platform = platform,
                    contentDescription = platform.displayName,
                    modifier = Modifier.size(size * 0.50f),
                )
            }
        }

        if (hasAvatar && showCornerBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(cornerSize)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                PlatformLogo(
                    platform = platform,
                    contentDescription = null,
                    modifier = Modifier.size(cornerSize * 0.58f),
                )
            }
        }
    }
}

/**
 * Glass pill showcasing all three official supported platform logos (Twitch, Kick, YouTube).
 */
@Composable
fun PlatformLogoStrip(
    modifier: Modifier = Modifier,
    itemSize: Dp = 28.dp,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = Color(0x99101622),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlatformBrandChip(platform = PlatformType.TWITCH, size = itemSize)
            PlatformBrandChip(platform = PlatformType.KICK, size = itemSize)
            PlatformBrandChip(platform = PlatformType.YOUTUBE, size = itemSize)
            PlatformBrandChip(platform = PlatformType.INSTAGRAM, size = itemSize)
        }
    }
}
