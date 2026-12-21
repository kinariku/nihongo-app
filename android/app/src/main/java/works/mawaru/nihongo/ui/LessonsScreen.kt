package works.mawaru.nihongo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import works.mawaru.nihongo.data.LessonBook
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.ui.BarIcon

/** レッスンの一覧（学ぶ側。英語の画面）。いちばん上に「次の回」、下に全部の回 */
@Composable
fun LessonsScreen(
    book: LessonBook,
    onOpen: (String) -> Unit,
    onSettings: () -> Unit,
    dock: (@Composable () -> Unit)? = null,
) {
    val lessons = book.lessons
    val next = book.upNext
    MawaruFrame(
        title = "Lessons",
        topBar = {
            Spacer(Modifier.weight(1f))
            BarIcon(MawaruIcons.Settings, "Settings", onClick = onSettings)
        },
        bottomDock = dock,
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                WhiteCard {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${book.done.count { id -> lessons.any { it.id == id } }}",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = Mw.colors.ink,
                        )
                        Text(
                            " / ${lessons.size} lessons",
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppColors.SubText,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    CoralProgress(if (lessons.isEmpty()) 0f else book.done.size.toFloat() / lessons.size)
                    if (next != null) {
                        Spacer(Modifier.height(16.dp))
                        FieldLabel("Up next")
                        Text(next.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                        Text(next.goal, style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText)
                        Spacer(Modifier.height(12.dp))
                        CoralButton(
                            "Start · ${next.minutes} min",
                            onClick = { onOpen(next.id) },
                            icon = AppIcons.Play,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (lessons.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("All done. Replay any lesson below.", style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            // まとまり（Start from zero など）ごとに見出しをつけて並べる。まとまりがなければ全部を1つに
            val groups = if (book.units.isEmpty()) listOf(null to lessons)
            else book.units.map { u -> u to lessons.filter { it.unit == u.id } }.filter { it.second.isNotEmpty() }
            var lastPart: String? = null
            groups.forEach { (unit, list) ->
                val partId = unit?.part.orEmpty()
                val part = book.parts.firstOrNull { it.id == partId }
                if (part != null && partId != lastPart) {
                    item(key = "part-" + part.id) {
                        Text(
                            part.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Mw.colors.ink,
                            modifier = Modifier.padding(start = 4.dp, top = 20.dp),
                        )
                    }
                }
                lastPart = partId
                if (unit != null) {
                    item(key = "unit-" + unit.id) {
                        Column(Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp)) {
                            Text(unit.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.CoralDark)
                            Text(unit.goal, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                        }
                    }
                }
                lessonRows(list, book, next?.id, onOpen)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.lessonRows(
    lessons: List<works.mawaru.nihongo.data.Lesson>,
    book: LessonBook,
    nextId: String?,
    onOpen: (String) -> Unit,
) {
    itemsIndexed(lessons, key = { _, l -> l.id }) { i, lesson ->
        val done = lesson.id in book.done
        WhiteCard(onClick = { onOpen(lesson.id) }, padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(
                        when {
                            done -> AppColors.Mint
                            lesson.id == nextId -> AppColors.Peach
                            else -> AppColors.Inside
                        },
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        Icon(MawaruIcons.Check, contentDescription = "Done", tint = AppColors.MintDark, modifier = Modifier.size(18.dp))
                    } else {
                        Text(
                            "${i + 1}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (lesson.id == nextId) AppColors.CoralDark else AppColors.SubText,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(lesson.title, style = MaterialTheme.typography.titleMedium, color = Mw.colors.ink)
                    Text(lesson.goal, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                }
                Spacer(Modifier.width(8.dp))
                Text("${lesson.minutes} min", style = MaterialTheme.typography.labelMedium, color = AppColors.SubText)
            }
        }
    }
}
