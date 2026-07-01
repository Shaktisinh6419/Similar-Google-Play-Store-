package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarHalf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Color helper to parse hex string to Compose Color
fun String.toColor(): Color {
    return try {
        Color(android.graphics.Color.parseColor(this))
    } catch (e: Exception) {
        Color(0xFF1A73E8) // Default Blue
    }
}

@Composable
fun ProceduralAppIcon(
    miniAppType: String,
    accentColorHex: String,
    secondaryColorHex: String,
    modifier: Modifier = Modifier
) {
    val accent = accentColorHex.toColor()
    val secondary = secondaryColorHex.toColor()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22f)) // Authentic Play Store rounded squircle
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(accent, secondary)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Draw matching logo glyph on top
        Icon(
            imageVector = when (miniAppType) {
                "RUNNER" -> Icons.Default.DirectionsRun
                "SYNTH" -> Icons.Default.MusicNote
                "KANBAN" -> Icons.Default.Dashboard
                "VAULT" -> Icons.Default.Https
                "ART" -> Icons.Default.Palette
                else -> Icons.Default.Apps
            },
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.fillMaxSize(0.55f)
        )
    }
}

@Composable
fun AppRatingBar(
    rating: Float,
    modifier: Modifier = Modifier,
    starSize: Dp = 14.dp,
    color: Color = Color(0xFFFFB300)
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val filledStars = rating.toInt()
        val hasHalf = (rating - filledStars) >= 0.4f

        for (i in 1..5) {
            when {
                i <= filledStars -> {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Star $i",
                        tint = color,
                        modifier = Modifier.size(starSize)
                    )
                }
                i == filledStars + 1 && hasHalf -> {
                    Icon(
                        imageVector = Icons.Rounded.StarHalf,
                        contentDescription = "Half Star",
                        tint = color,
                        modifier = Modifier.size(starSize)
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Outlined.StarBorder,
                        contentDescription = "Empty Star $i",
                        tint = Color.LightGray,
                        modifier = Modifier.size(starSize)
                    )
                }
            }
        }
    }
}

@Composable
fun DownloadButton(
    isInstalled: Boolean,
    progress: Float, // 0.0 to 1.0. If 0.0 but not installed, means Idle.
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDownloading = progress > 0f && progress < 1.0f

    val transition = rememberInfiniteTransition()
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = when {
                isInstalled -> Color(0xFFE8F0FE) // Light Google Blue background for Open
                isDownloading -> Color.LightGray.copy(alpha = 0.3f)
                else -> Color(0xFF01875F) // Authentic Play Store Green
            },
            contentColor = when {
                isInstalled -> Color(0xFF1A73E8) // Google Blue text
                isDownloading -> Color.DarkGray
                else -> Color.White
            }
        ),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .height(44.dp)
            .testTag("download_button"),
        enabled = !isDownloading
    ) {
        if (isDownloading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    progress = progress,
                    modifier = Modifier.size(18.dp),
                    color = accentColor,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(progress * 100).toInt()}% Installing...",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray
                )
            }
        } else {
            Icon(
                imageVector = when {
                    isInstalled -> Icons.Default.Launch
                    else -> Icons.Default.Download
                },
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isInstalled) "Open App" else "Install",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun ProceduralAppBanner(
    miniAppType: String,
    accentColorHex: String,
    secondaryColorHex: String,
    modifier: Modifier = Modifier
) {
    val accent = accentColorHex.toColor()
    val secondary = secondaryColorHex.toColor()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(accent, secondary.copy(alpha = 0.8f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Draw abstract retro digital elements on Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Neon glowing grid lines on background
            val gridSpacing = 40f
            for (x in 0..(w / gridSpacing).toInt()) {
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(x * gridSpacing, 0f),
                    end = Offset(x * gridSpacing, h),
                    strokeWidth = 1f
                )
            }
            for (y in 0..(h / gridSpacing).toInt()) {
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, y * gridSpacing),
                    end = Offset(w, y * gridSpacing),
                    strokeWidth = 1f
                )
            }

            // Central geometric designs depending on app type
            when (miniAppType) {
                "RUNNER" -> {
                    // Draw neon jump obstacles and movement speed lines
                    drawCircle(
                        color = Color.White.copy(alpha = 0.15f),
                        center = Offset(w * 0.7f, h * 0.4f),
                        radius = 60f
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.3f),
                        topLeft = Offset(w * 0.2f, h * 0.6f),
                        size = Size(35f, 35f)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.2f),
                        topLeft = Offset(w * 0.5f, h * 0.7f),
                        size = Size(20f, 20f)
                    )
                }
                "SYNTH" -> {
                    // Draw organic pulsing soundwaves
                    val wavePath = Path()
                    wavePath.moveTo(0f, h * 0.5f)
                    for (x in 0..w.toInt() step 20) {
                        val y = h * 0.5f + Math.sin(x * 0.03) * 45f
                        wavePath.lineTo(x.toFloat(), y.toFloat())
                    }
                    drawPath(
                        path = wavePath,
                        color = Color.White.copy(alpha = 0.3f),
                        style = Stroke(width = 3f)
                    )
                }
                "KANBAN" -> {
                    // Draw clean task list dividers
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.15f),
                        topLeft = Offset(w * 0.15f, h * 0.25f),
                        size = Size(w * 0.22f, h * 0.5f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.15f),
                        topLeft = Offset(w * 0.42f, h * 0.25f),
                        size = Size(w * 0.22f, h * 0.5f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
                "VAULT" -> {
                    // Draw cyber shield/security ring
                    drawCircle(
                        color = Color.White.copy(alpha = 0.2f),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = 50f,
                        style = Stroke(width = 4f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.1f),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = 35f
                    )
                }
                else -> {
                    // Creativity/Art palette circles
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f),
                        center = Offset(w * 0.3f, h * 0.4f),
                        radius = 45f
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.18f),
                        center = Offset(w * 0.65f, h * 0.55f),
                        radius = 55f
                    )
                }
            }
        }

        // Logo representation in central banner
        Icon(
            imageVector = when (miniAppType) {
                "RUNNER" -> Icons.Default.DirectionsRun
                "SYNTH" -> Icons.Default.MusicNote
                "KANBAN" -> Icons.Default.Dashboard
                "VAULT" -> Icons.Default.Https
                "ART" -> Icons.Default.Palette
                else -> Icons.Default.Apps
            },
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.75f),
            modifier = Modifier.size(64.dp)
        )
    }
}
