package io.github.sergek76.looptimer

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val PLAYER_BUTTON_WIDTH = 56.dp   // одинаковый шаг кнопок в портрете и горизонтали
private val PLAYER_HEIGHT = 64.dp         // высота как у кнопок «Завершить» и «Стоп»

private fun sendWalk(context: Context, action: String) {
    context.startService(Intent(context, TimerService::class.java).setAction(action))
}

@Composable
private fun PlayerButtons(ui: WalkPlayerUi, strings: AppStrings) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        val items: List<Triple<ImageVector, String, String>> = listOf(
            Triple(Icons.Default.SkipPrevious, strings.playerPrevious, TimerService.ACTION_WALK_PREV),
            // иконок «15» в material-icons-extended нет (есть 5/10/30) — без цифры, «15» есть в подписи для озвучки
            Triple(Icons.Default.Replay, strings.playerBack15, TimerService.ACTION_WALK_BACK),
            Triple(if (ui.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, strings.playerPlayPause, TimerService.ACTION_WALK_TOGGLE),
            Triple(Icons.AutoMirrored.Filled.Forward, strings.playerForward15, TimerService.ACTION_WALK_FORWARD),
            Triple(Icons.Default.SkipNext, strings.playerNext, TimerService.ACTION_WALK_NEXT)
        )
        items.forEach { (icon, label, action) ->
            IconButton(onClick = { sendWalk(context, action) }, modifier = Modifier.width(PLAYER_BUTTON_WIDTH)) {
                Icon(icon, contentDescription = label, tint = if (action == TimerService.ACTION_WALK_TOGGLE)
                    MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarqueeTitle(text: String, modifier: Modifier = Modifier) {
    // бегущая строка только если не влезает — basicMarquee так и работает
    Text(text, maxLines = 1, modifier = modifier.basicMarquee(), style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun WalkPlayerBar(ui: WalkPlayerUi, strings: AppStrings, wide: Boolean, modifier: Modifier = Modifier) {
    val time = "${formatDuration(ui.positionMs)} / ${if (ui.durationMs > 0) formatDuration(ui.durationMs) else "--:--"}"
    val progress = if (ui.durationMs > 0) (ui.positionMs.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f
    val counter = trackCounter(ui.index, ui.count)

    if (!wide) {
        Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            MarqueeTitle(ui.title)
            Text("$counter · $time", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(PLAYER_HEIGHT).clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(Modifier.align(Alignment.Center)) { PlayerButtons(ui, strings) }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.BottomStart))
            }
        }
    } else {
        Box(modifier.fillMaxWidth().height(PLAYER_HEIGHT).clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MarqueeTitle(ui.title)
                    Text(counter, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                PlayerButtons(ui, strings)
                Text(time, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(96.dp),
                    maxLines = 1, overflow = TextOverflow.Clip)
            }
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.BottomStart))
        }
    }
}
