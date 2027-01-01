package com.example.ui.components

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.core.media.LocalMediaHelper
import com.example.core.model.MionsGeography
import com.example.core.model.ServiceListing
import com.example.ui.theme.StarGold
import com.example.ui.theme.VerifiedBlue

fun resolveMediaModel(mediaRef: String): Any? {
    if (mediaRef.isBlank()) return null
    return when (mediaRef) {
        "drawable:img_mions_logo" -> R.drawable.img_mions_logo
        "drawable:img_mions_hero" -> R.drawable.img_mions_hero
        "drawable:img_community_garden" -> R.drawable.img_community_garden
        "drawable:img_local_market" -> R.drawable.img_local_market
        "drawable:img_help_moving" -> R.drawable.img_help_moving
        else -> mediaRef
    }
}

@Composable
fun MionsLogoBadge(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        MionsImage(
            mediaRef = "drawable:img_mions_logo",
            contentDescription = "Logo Mions Entraide",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
fun MionsImage(
    mediaRef: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val model = resolveMediaModel(mediaRef) ?: return
    val previewRes = when (mediaRef) {
        "drawable:img_mions_logo" -> R.drawable.img_mions_logo
        "drawable:img_mions_hero" -> R.drawable.img_mions_hero
        "drawable:img_community_garden" -> R.drawable.img_community_garden
        "drawable:img_local_market" -> R.drawable.img_local_market
        "drawable:img_help_moving" -> R.drawable.img_help_moving
        else -> null
    }
    val previewPainter = if (LocalInspectionMode.current && previewRes != null) {
        painterResource(previewRes)
    } else null

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

/**
 * Renders either an image or a clickable video card with an embedded Android VideoView player dialog.
 */
@Composable
fun MionsMediaBlock(
    mediaRef: String,
    mediaType: String = "",
    contentDescription: String,
    subtitle: String = "Vidéo locale",
    modifier: Modifier = Modifier
) {
    if (mediaRef.isBlank() && !mediaType.equals("VIDEO", ignoreCase = true)) return
    val isVideo = LocalMediaHelper.isVideoRef(mediaRef, mediaType)
    var showVideoDialog by remember { mutableStateOf(false) }

    if (isVideo) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = modifier
                .fillMaxWidth()
                .clickable(enabled = mediaRef.isNotBlank()) { showVideoDialog = true }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = "Lire la vidéo",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (mediaRef.isNotBlank()) "Lire la vidéo" else "Vidéo locale",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        MionsImage(
            mediaRef = mediaRef,
            contentDescription = contentDescription,
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(16.dp))
        )
    }

    if (showVideoDialog && mediaRef.isNotBlank()) {
        VideoPlayerDialog(
            videoUri = Uri.parse(mediaRef),
            onDismiss = { showVideoDialog = false }
        )
    }
}

@Composable
fun VideoPlayerDialog(
    videoUri: Uri,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Black,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(videoUri)
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fermer",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun NeighborAvatar(
    name: String,
    size: Dp = 44.dp,
    verified: Boolean = false,
    photoUrl: String = ""
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "M" }

    val palette = listOf(
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    )
    val index = kotlin.math.abs(name.hashCode()) % palette.size
    val (bg, fg) = palette[index]

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
            if (photoUrl.isNotBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
        }
        if (verified) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Voisin vérifié",
                tint = VerifiedBlue,
                modifier = Modifier
                    .size(16.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
            )
        }
    }
}

@Composable
fun PillBadge(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    icon: ImageVector? = null
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StarRatingDisplay(
    rating: Double,
    modifier: Modifier = Modifier,
    starSize: Dp = 16.dp
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= kotlin.math.round(rating).toInt()) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = null,
                tint = StarGold,
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Interactive stylized map centered on Mions, France (69780) and neighboring towns.
 * Shows only approximate neighborhood zones — never exact residential street addresses.
 */
@Composable
fun MionsInteractiveMap(
    services: List<ServiceListing>,
    maxDistanceKm: Int,
    selectedServiceId: String?,
    onSelectService: (ServiceListing) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceBg = Color(0xFFE7F0EA)
    val roadColor = Color(0xFFFFFFFF)
    val parkColor = Color(0xFFCFE6D4)

    val minLat = 45.615
    val maxLat = 45.708
    val minLng = 4.890
    val maxLng = 5.075

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(290.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(surfaceBg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawCircle(parkColor, radius = w * 0.14f, center = Offset(w * 0.36f, h * 0.44f))
            drawCircle(parkColor, radius = w * 0.10f, center = Offset(w * 0.72f, h * 0.65f))

            val roadPath = Path().apply {
                moveTo(0f, h * 0.46f)
                cubicTo(w * 0.3f, h * 0.42f, w * 0.55f, h * 0.52f, w, h * 0.58f)
            }
            drawPath(roadPath, color = roadColor, style = Stroke(width = 14f))

            val nsPath = Path().apply {
                moveTo(w * 0.34f, 0f)
                cubicTo(w * 0.37f, h * 0.38f, w * 0.30f, h * 0.72f, w * 0.28f, h)
            }
            drawPath(nsPath, color = roadColor, style = Stroke(width = 12f))

            val mx = ((4.9539 - minLng) / (maxLng - minLng)).toFloat() * w
            val my = ((maxLat - 45.6644) / (maxLat - minLat)).toFloat() * h
            val ringRadius = (maxDistanceKm / 12f).coerceIn(0.16f, 0.85f) * (w * 0.65f)
            drawCircle(
                color = primaryColor.copy(alpha = 0.10f),
                radius = ringRadius,
                center = Offset(mx, my)
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.55f),
                radius = ringRadius,
                center = Offset(mx, my),
                style = Stroke(width = 3f)
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val bw = maxWidth
            val bh = maxHeight
            MionsGeography.towns.forEach { town ->
                val xFrac = ((town.approxLng - minLng) / (maxLng - minLng)).toFloat().coerceIn(0.08f, 0.88f)
                val yFrac = ((maxLat - town.approxLat) / (maxLat - minLat)).toFloat().coerceIn(0.08f, 0.88f)
                Surface(
                    color = if (town.name == "Mions") primaryColor else MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    contentColor = if (town.name == "Mions") Color.White else MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .offset(x = bw * xFrac - 28.dp, y = bh * yFrac - 12.dp)
                ) {
                    Text(
                        text = town.name,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            services.forEachIndexed { idx, srv ->
                val jitterX = ((idx % 3) - 1) * 0.03f
                val jitterY = ((idx / 3) - 0.5f) * 0.04f
                val xFrac = (((srv.approxLng - minLng) / (maxLng - minLng)).toFloat() + jitterX).coerceIn(0.08f, 0.90f)
                val yFrac = (((maxLat - srv.approxLat) / (maxLat - minLat)).toFloat() + jitterY).coerceIn(0.12f, 0.86f)
                val isSelected = srv.id == selectedServiceId
                val pinColor = if (srv.listingType == "NEED_HELP") secondaryColor else primaryColor

                Box(
                    modifier = Modifier
                        .offset(x = bw * xFrac - 22.dp, y = bh * yFrac - 22.dp)
                        .size(48.dp)
                        .clickable { onSelectService(srv) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 34.dp else 26.dp)
                            .clip(CircleShape)
                            .background(pinColor)
                            .border(2.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = srv.title,
                            tint = Color.White,
                            modifier = Modifier.size(if (isSelected) 20.dp else 16.dp)
                        )
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Mions · Rayon $maxDistanceKm km",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
