package works.mawaru.nihongo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import works.mawaru.nihongo.audio.rememberPlayer
import works.mawaru.nihongo.data.AppState
import works.mawaru.uikit.containers.MawaruEmptyState
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.ui.BarIcon
import works.mawaru.uikit.ui.BarIconGroup
import works.mawaru.uikit.ui.groupIconShape

/** My 100 の箱（学ぶ側のいちばん上）。ためた枚数、練習の入口、カードの一覧 */
@Composable
fun BoxScreen(
    app: AppState,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onPractice: () -> Unit,
    onSettings: () -> Unit,
    dock: (@Composable () -> Unit)? = null,
) {
    val player = rememberPlayer()
    val cards = app.box
    MawaruFrame(
        title = "My 100",
        bottomDock = dock,
        topBar = {
            Spacer(Modifier.weight(1f))
            if (app.isCreator) {
                BarIconGroup {
                    BarIcon(MawaruIcons.Settings, "Settings", shape = groupIconShape(0, 2), onClick = onSettings)
                    BarIcon(MawaruIcons.Add, "カードを作る", shape = groupIconShape(1, 2), onClick = onAdd)
                }
            } else {
                BarIcon(MawaruIcons.Settings, "Settings", onClick = onSettings)
            }
        },
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                WhiteCard {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${cards.size}",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = Mw.colors.ink,
                        )
                        Text(
                            " / 100 cards",
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppColors.SubText,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    CoralProgress(cards.size / 100f)
                    Spacer(Modifier.height(16.dp))
                    CoralButton(
                        "Practice · 2 min",
                        onClick = onPractice,
                        icon = AppIcons.Play,
                        enabled = cards.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    app.syncMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text("Offline: showing cards on this phone", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            if (cards.isEmpty()) {
                item {
                    WhiteCard {
                        MawaruEmptyState(
                            icon = AppIcons.Cards,
                            title = if (app.isCreator) "まだカードがありません" else "No cards yet",
                            body = if (app.isCreator) "右上の ＋ から1枚目を作りましょう。" else "New phrases will show up here.",
                            actionLabel = if (app.isCreator) "カードを作る" else null,
                            onAction = if (app.isCreator) onAdd else null,
                        )
                    }
                }
            }
            itemsIndexed(cards, key = { _, c -> c.id }) { i, card ->
                val shape = when {
                    cards.size == 1 -> RoundedCornerShape(20.dp)
                    i == 0 -> RoundedCornerShape(20.dp, 20.dp, 4.dp, 4.dp)
                    i == cards.lastIndex -> RoundedCornerShape(4.dp, 4.dp, 20.dp, 20.dp)
                    else -> RoundedCornerShape(4.dp)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Mw.colors.card)
                        .clickable { onOpen(card.id) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                card.phrase,
                                style = MaterialTheme.typography.titleMedium,
                                color = Mw.colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (app.isNew(card)) {
                                Spacer(Modifier.width(8.dp))
                                Tag("New")
                            }
                        }
                        Text(
                            card.meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.SubText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    PlayButton(app.audioFile(card.audioFile), player, label = "Play ${card.meaning}")
                }
            }
            item { Box(Modifier.navigationBarsPadding()) }
        }
    }
}
