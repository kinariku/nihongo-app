package works.mawaru.nihongo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import works.mawaru.nihongo.audio.Player
import works.mawaru.nihongo.data.Kana
import works.mawaru.uikit.theme.Mw
import java.io.File

/** 地の上に置く白いカード（枠線なし） */
@Composable
fun WhiteCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Mw.colors.card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** いちばん大事な操作のボタン（コーラルの塗りに黒い文字） */
@Composable
fun CoralButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.Coral,
            contentColor = Mw.colors.ink,
            disabledContainerColor = Mw.colors.fill,
            disabledContentColor = Mw.colors.inkFaint,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
        modifier = modifier.height(52.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

/** 灰色の小さい見出し（カードの中の「英語の意味」など） */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, modifier = modifier)
}

/** ピーチの小さな札（New など） */
@Composable
fun Tag(text: String, done: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = if (done) AppColors.MintDark else AppColors.CoralDark,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (done) AppColors.Mint else AppColors.Peach)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** PT：大文字（高い音）をコーラルで */
@Composable
fun PtText(pt: String, style: TextStyle, modifier: Modifier = Modifier, highColor: Color = AppColors.CoralDark) {
    val text = buildAnnotatedString {
        for ((part, high) in Kana.ptSegments(pt)) {
            withStyle(SpanStyle(color = if (high) highColor else Mw.colors.inkSub, fontWeight = if (high) FontWeight.Bold else FontWeight.Normal)) {
                append(part)
            }
        }
    }
    Text(text, style = style, modifier = modifier)
}

/** 丸い再生ボタン。鳴っている間は止めるボタンになる */
@Composable
fun PlayButton(
    file: File?,
    player: Player,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    filled: Boolean = false,
    label: String = "Play",
) {
    val playing = file != null && player.playing == file.absolutePath
    val enabled = file != null
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(
                when {
                    !enabled -> Mw.colors.fill
                    filled -> AppColors.Coral
                    else -> AppColors.Peach
                },
            )
            .clickable(enabled = enabled, onClickLabel = label) { if (playing) player.stop() else player.play(file) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (playing) AppIcons.Stop else AppIcons.Play,
            contentDescription = label,
            tint = when {
                !enabled -> Mw.colors.inkFaint
                filled -> Mw.colors.ink
                else -> AppColors.CoralDark
            },
            modifier = Modifier.size(size * 0.42f),
        )
    }
}

/** 選べる札（場面のタグなど）。選ぶとコーラルのふち */
@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) AppColors.CoralDark else Mw.colors.ink,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) AppColors.Peach else AppColors.Inside)
            .then(if (selected) Modifier.border(1.5.dp, AppColors.Coral, CircleShape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** カードの中の1行（左にアイコンの丸、右に中身） */
@Composable
fun IconLine(icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(AppColors.Peach),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = AppColors.CoralDark, modifier = Modifier.size(18.dp)) }
        Column(Modifier.weight(1f), content = content)
    }
}

/** 進み具合の帯（コーラル） */
@Composable
fun CoralProgress(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(AppColors.Inside)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(CircleShape)
                .background(AppColors.Coral),
        )
    }
}

fun formatSeconds(ms: Long): String = "%.1f".format(ms / 1000.0)
