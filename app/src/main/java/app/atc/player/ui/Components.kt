package app.atc.player.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.atc.player.data.Station

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelSmall,
        color = Palette.Amber, modifier = modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
fun Badge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(8.dp)).background(Palette.SurfaceHi)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Palette.Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun StationRow(
    s: Station, active: Boolean, favorite: Boolean,
    onPlay: () -> Unit, onFavorite: () -> Unit, onDelete: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onPlay).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape)
                .background(if (active) Palette.Amber else Palette.SurfaceHi),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (active) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow, null,
                tint = if (active) Color(0xFF1A1200) else Palette.Text,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(s.subtitle, style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onDelete != null) IconButton(onDelete) { Icon(Icons.Filled.Delete, "Delete", tint = Palette.Muted) }
        IconButton(onFavorite) {
            Icon(
                if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "Favorite",
                tint = if (favorite) Palette.Amber else Palette.Muted,
            )
        }
    }
}

/** Animated activity bars. Purely decorative: shows that the stream is live and playing. */
@Composable
fun ActivityBars(active: Boolean, modifier: Modifier = Modifier, bars: Int = 24, height: androidx.compose.ui.unit.Dp = 72.dp) {
    val t = rememberInfiniteTransition(label = "bars")
    Row(modifier.height(height), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(bars) { i ->
            val f by t.animateFloat(
                0.12f, 1f,
                infiniteRepeatable(tween(420 + (i * 97) % 520, easing = FastOutSlowInEasing), RepeatMode.Reverse, StartOffset((i * 53) % 400)),
                label = "b$i",
            )
            val level = if (active) f else 0.1f
            Box(
                Modifier.width(5.dp).fillMaxHeight(level).clip(RoundedCornerShape(3.dp))
                    .background(if (active) Palette.Amber.copy(alpha = 0.55f + 0.45f * level) else Palette.SurfaceHi),
            )
        }
    }
}

@Composable
fun EmptyState(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Palette.Muted, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(body, color = Palette.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}
