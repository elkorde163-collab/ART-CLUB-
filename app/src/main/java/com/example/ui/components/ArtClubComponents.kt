package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.localization.LocalAppStrings
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PearlCard
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.luxury

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtClubTopBar(
    title: String,
    canNavigateBack: Boolean = false,
    onBack: () -> Unit = {},
    unreadNotifications: Int = 0,
    onNotificationsClick: (() -> Unit)? = null,
    onLanguageToggle: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = lux.headlineGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (canNavigateBack) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("top_bar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = lux.goldAccent
                    )
                }
            }
        },
        actions = {
            actions()
            if (onLanguageToggle != null) {
                IconButton(
                    onClick = onLanguageToggle,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("language_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = strings.switchLanguage,
                        tint = lux.headlineGold
                    )
                }
            }
            if (onNotificationsClick != null) {
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("notifications_bell_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge(
                                    containerColor = lux.goldAccent,
                                    contentColor = if (lux.isDark) ObsidianBlack else PearlCard
                                ) {
                                    Text(if (unreadNotifications > 99) "99+" else unreadNotifications.toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = strings.notificationsCenter,
                            tint = lux.goldAccent
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = lux.topBarBg,
            titleContentColor = lux.headlineGold
        )
    )
}

@Composable
fun LuxuryCard(
    modifier: Modifier = Modifier,
    highlightGold: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val lux = MaterialTheme.luxury
    val border = if (highlightGold) {
        BorderStroke(
            1.dp,
            Brush.linearGradient(
                if (lux.isDark) listOf(MetallicGold, AntiqueGold, ChampagneGold)
                else listOf(lux.goldAccent, AntiqueGold, lux.goldAccent)
            )
        )
    } else {
        BorderStroke(1.dp, lux.borderHairline)
    }
    val containerBrush = Brush.verticalGradient(
        listOf(
            if (highlightGold) lux.cardHighlightStart else lux.cardStart,
            if (highlightGold) lux.cardHighlightEnd else lux.cardEnd
        )
    )
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        border = border,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerBrush)
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val lux = MaterialTheme.luxury
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = lux.goldAccent,
            contentColor = if (lux.isDark) ObsidianBlack else PearlCard,
            disabledContainerColor = lux.borderHairline,
            disabledContentColor = lux.textSecondary
        )
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MemberAvatar(
    photoUrl: String?,
    size: Dp = 48.dp,
    goldRing: Boolean = true
) {
    val lux = MaterialTheme.luxury
    val borderColor = if (goldRing) lux.goldAccent else lux.borderHairline
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, borderColor, CircleShape)
            .background(lux.cardStart),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "Avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                error = painterResource(id = R.drawable.img_default_avatar),
                placeholder = painterResource(id = R.drawable.img_default_avatar)
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_default_avatar),
                contentDescription = "Default Avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
fun StatusPill(status: String) {
    val lux = MaterialTheme.luxury
    val (bg, fg) = when (status.uppercase()) {
        "ACTIVE", "APPROVED", "REGISTERED", "PUBLISHED", "COMPLETED", "SUCCESS", "PRESENT" ->
            StatusEmerald.copy(alpha = 0.18f) to StatusEmerald
        "PENDING", "NEW", "UNDER_REVIEW", "PENDING_APPROVAL", "WAITLIST", "NEEDS_INFO", "UPCOMING", "ONGOING", "EXCUSED" ->
            StatusAmber.copy(alpha = 0.20f) to StatusAmber
        "SUSPENDED", "REJECTED", "CANCELLED", "FAILURE", "DENIED", "EXPIRED", "ABSENT" ->
            StatusCrimson.copy(alpha = 0.20f) to StatusCrimson
        else -> RoyalPurple.copy(alpha = if (lux.isDark) 0.28f else 0.12f) to lux.headlineGold
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.8.dp, fg.copy(alpha = 0.55f))
    ) {
        Text(
            text = status,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun KpiStatTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color = MetallicGold,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val lux = MaterialTheme.luxury
    LuxuryCard(
        modifier = modifier,
        highlightGold = accent == MetallicGold || accent == lux.goldAccent,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = lux.headlineGold,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = lux.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LuxuryGrowthChart(
    data: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val lux = MaterialTheme.luxury
    val safeData = if (data.isEmpty()) listOf("—" to 0) else data
    val maxVal = (safeData.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(top = 8.dp, bottom = 6.dp)
        ) {
            val count = safeData.size
            val slotWidth = size.width / count.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.44f).coerceIn(14f, 44f)
            val chartHeight = size.height - 16f

            for (step in 0..3) {
                val y = chartHeight * (step / 3f) + 8f
                drawLine(
                    color = lux.borderHairline.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.2f
                )
            }

            val linePath = Path()
            safeData.forEachIndexed { idx, (_, value) ->
                val ratio = value.toFloat() / maxVal.toFloat()
                val barH = (chartHeight * ratio).coerceAtLeast(6f)
                val cx = slotWidth * idx + slotWidth / 2f
                val topY = chartHeight - barH + 8f

                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(lux.goldAccent, RoyalPurple)),
                    topLeft = Offset(cx - barWidth / 2f, topY),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                if (idx == 0) linePath.moveTo(cx, topY) else linePath.lineTo(cx, topY)
            }

            if (safeData.size > 1) {
                drawPath(
                    path = linePath,
                    color = lux.headlineGold,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            safeData.forEach { (label, value) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = value.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = lux.headlineGold
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = lux.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val lux = MaterialTheme.luxury
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = lux.headlineGold,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = lux.goldAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier
) {
    val lux = MaterialTheme.luxury
    LuxuryCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = message,
                tint = lux.goldAccent.copy(alpha = 0.75f),
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = lux.textSecondary
            )
        }
    }
}
