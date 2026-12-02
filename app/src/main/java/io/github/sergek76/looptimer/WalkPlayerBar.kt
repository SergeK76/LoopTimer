package io.github.sergek76.looptimer

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color

private val PLAYER_BUTTON_WIDTH = 56.dp   // одинаковый шаг кнопок в портрете и горизонтали
private val PLAYER_HEIGHT = 64.dp         // высота как у кнопок «Завершить» и «Стоп»

private fun sendWalk(context: Context, action: String) {
    context.startService(Intent(context, TimerService::class.java).setAction(action))
}

/** Перемотка на 15 с: круговая стрелка с цифрой «15»; вперёд — та же стрелка, отражённая. */
@Composable
private fun Seek15Icon(forward: Boolean, label: String, tint: Color) {
    Box(contentAlignment = Alignment.Center) {
        Icon(
            Icons.Default.Replay,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(30.dp).graphicsLayer { scaleX = if (forward) -1f else 1f }
        )
        Text("15", color = tint, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun PlayerButtons(ui: WalkPlayerUi, strings: AppStrings) {
    val context = LocalContext.current
    val tint = MaterialTheme.colorScheme.onSurface
    Row(verticalAlignment = Alignment.CenterVertically) {
        // иконок «15» в material-icons-extended нет (есть 5/10/30) — рисуем стрелку и цифру сами
        val items: List<Pair<String, @Composable () -> Unit>> = listOf(
            TimerService.ACTION_WALK_PREV to { Icon(Icons.Default.SkipPrevious, strings.playerPrevious, tint = tint) },
            TimerService.ACTION_WALK_BACK to { Seek15Icon(forward = false, label = strings.playerBack15, tint = tint) },
            TimerService.ACTION_WALK_TOGGLE to {
                Icon(
                    if (ui.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    strings.playerPlayPause,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            TimerService.ACTION_WALK_FORWARD to { Seek15Icon(forward = true, label = strings.playerForward15, tint = tint) },
            TimerService.ACTION_WALK_NEXT to { Icon(Icons.Default.SkipNext, strings.playerNext, tint = tint) }
        )
        items.forEach { (action, icon) ->
            IconButton(onClick = { sendWalk(context, action) }, modifier = Modifier.width(PLAYER_BUTTON_WIDTH)) {
                icon()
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
