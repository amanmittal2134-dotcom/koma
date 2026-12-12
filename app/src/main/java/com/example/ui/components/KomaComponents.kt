package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.domain.model.SeriesStatus
import com.example.domain.model.SeriesType
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.EmeraldCached
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.VioletAccent
import java.io.File

@Composable
fun KomaAsyncImage(
    pathOrUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    if (pathOrUrl.isBlank()) {
        Box(
            modifier = modifier.background(com.example.ui.theme.ElevatedSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.MenuBook,
                contentDescription = contentDescription,
                tint = MutedSilver
            )
        }
        return
    }
    val model = remember(pathOrUrl) {
        when {
            pathOrUrl.startsWith("http://") ||
                pathOrUrl.startsWith("https://") ||
                pathOrUrl.startsWith("content://") ||
                pathOrUrl.startsWith("android.resource://") -> pathOrUrl
            pathOrUrl.startsWith("/") -> File(pathOrUrl)
            else -> pathOrUrl
        }
    }
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(model)
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale
    )
}

@Composable
fun TypeBadge(
    type: SeriesType,
    modifier: Modifier = Modifier
) {
    val (bg, border, textColor) = when (type) {
        SeriesType.MANGA -> Triple(CrimsonSoft, CrimsonAccent.copy(alpha = 0.65f), Color(0xFFFF859B))
        SeriesType.MANHWA -> Triple(CyanSoft, CyanAccent.copy(alpha = 0.65f), Color(0xFF7BE8FF))
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(0.75.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = type.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
fun StatusPill(
    status: SeriesStatus,
    modifier: Modifier = Modifier
) {
    val (bg, textColor) = when (status) {
        SeriesStatus.READING -> Color(0x268B5CF6) to VioletAccent
        SeriesStatus.COMPLETED -> Color(0x2610B981) to EmeraldCached
        SeriesStatus.PLAN_TO_READ -> Color(0x1F9494A3) to MutedSilver
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(0.75.dp, HairlineBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor
        )
    }
}
