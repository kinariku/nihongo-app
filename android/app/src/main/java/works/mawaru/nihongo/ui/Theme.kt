package works.mawaru.nihongo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruFonts
import works.mawaru.uikit.theme.MawaruTheme
import works.mawaru.uikit.theme.MawaruWeights

/**
 * 色の決まり（日本語アプリ 主な画面 の「色のルール」）
 * - 地は薄いグレー、上に置くのは白いカードだけ。色はカードの中（アイコン・ラベル・ボタン・進み具合・選んだ印）
 * - メインはコーラル。ボタン・進み具合・いまの項目・選んだもの
 * - ミントは「できた・正解」だけ
 * - まちがいに赤は使わない（灰色にして、正解をミントで見せる）
 * - コーラルの上の文字は黒（白だと読みにくい）
 */
object AppColors {
    val Coral = Color(0xFFE8836B)
    val CoralDark = Color(0xFFC2563D)
    val Peach = Color(0xFFFBEDEA)
    val Mint = Color(0xFFE4F3EC)
    val MintDark = Color(0xFF356B53)
    val MintLine = Color(0xFF9FD8BD)
    /** 小さい灰色の文字（#8F8F8F だと薄すぎるので） */
    val SubText = Color(0xFF6B6B6B)
    val Inside = Color(0xFFF0F0F0)
}

/** まわるサンズ（まる）を全部の文字に。英語の画面でも日本語の画面でも同じ書体にする */
private fun TextStyle.sans(): TextStyle = copy(fontFamily = MawaruFonts.sans, fontFeatureSettings = MawaruFonts.sansFeatures)

private fun Typography.sans(): Typography = copy(
    displayLarge = displayLarge.sans(), displayMedium = displayMedium.sans(), displaySmall = displaySmall.sans(),
    headlineLarge = headlineLarge.sans(), headlineMedium = headlineMedium.sans(), headlineSmall = headlineSmall.sans(),
    titleLarge = titleLarge.sans(), titleMedium = titleMedium.sans(), titleSmall = titleSmall.sans(),
    bodyLarge = bodyLarge.sans(), bodyMedium = bodyMedium.sans(), bodySmall = bodySmall.sans(),
    labelLarge = labelLarge.sans(), labelMedium = labelMedium.sans(), labelSmall = labelSmall.sans(),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    // デザインはライトだけで決めているので、いまはライトに固定
    MawaruTheme(
        darkTheme = false,
        useAllo = true,
        customize = { copy(accent = AppColors.Coral) },
        // Nook と同じ：押せる・見出しは太字、読むだけはレギュラー
        weights = MawaruWeights(action = FontWeight.Bold, heading = FontWeight.Bold, label = FontWeight.Normal),
    ) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography.sans(),
            content = content,
        )
    }
}

/** キットにないアイコン（Tabler Icons、MIT。キットと同じ線の太さ） */
object AppIcons {
    private fun line(name: String, path: String) = ImageVector.Builder(
        name = "My100.$name", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(path), fill = null, stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    ).build()

    private fun solid(name: String, path: String) = ImageVector.Builder(
        name = "My100.$name", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)).build()

    val Play: ImageVector by lazy { solid("Play", "M6 4v16a1 1 0 0 0 1.524 .852l13 -8a1 1 0 0 0 0 -1.704l-13 -8a1 1 0 0 0 -1.524 .852z") }
    val Stop: ImageVector by lazy { solid("Stop", "M17 4h-10a3 3 0 0 0 -3 3v10a3 3 0 0 0 3 3h10a3 3 0 0 0 3 -3v-10a3 3 0 0 0 -3 -3z") }
    val Mic: ImageVector by lazy { line("Mic", "M9 5a3 3 0 0 1 3 -3a3 3 0 0 1 3 3v5a3 3 0 0 1 -3 3a3 3 0 0 1 -3 -3z M5 10a7 7 0 0 0 14 0 M8 21l8 0 M12 17l0 4") }
    val Volume: ImageVector by lazy { line("Volume", "M15 8a5 5 0 0 1 0 8 M17.7 5a9 9 0 0 1 0 14 M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5") }
    val Cards: ImageVector by lazy { line("Cards", "M3.604 7.197l7.138 -3.109a.96 .96 0 0 1 1.27 .527l4.924 11.902a1 1 0 0 1 -.514 1.304l-7.137 3.109a.96 .96 0 0 1 -1.271 -.527l-4.924 -11.903a1 1 0 0 1 .514 -1.304z M15 4h1a1 1 0 0 1 1 1v3.5 M20 6c.264 .112 .52 .217 .768 .315a1 1 0 0 1 .53 1.311l-2.298 5.374") }
    val Note: ImageVector by lazy { line("Note", "M13 20l7 -7 M13 20v-6a1 1 0 0 1 1 -1h6v-7a2 2 0 0 0 -2 -2h-12a2 2 0 0 0 -2 2v12a2 2 0 0 0 2 2h7") }
    val Bulb: ImageVector by lazy { line("Bulb", "M3 12h1m8 -9v1m8 8h1m-15.4 -6.4l.7 .7m12.1 -.7l-.7 .7 M9 16a5 5 0 1 1 6 0a3.5 3.5 0 0 0 -1 3a2 2 0 0 1 -4 0a3.5 3.5 0 0 0 -1 -3 M9.7 17l4.6 0") }
    val Repeat: ImageVector by lazy { line("Repeat", "M4 12v-3a3 3 0 0 1 3 -3h13m-3 -3l3 3l-3 3 M20 12v3a3 3 0 0 1 -3 3h-13m3 3l-3 -3l3 -3") }
    val Sparkles: ImageVector by lazy { line("Sparkles", "M16 18a2 2 0 0 1 2 2a2 2 0 0 1 2 -2a2 2 0 0 1 -2 -2a2 2 0 0 1 -2 2zm0 -12a2 2 0 0 1 2 2a2 2 0 0 1 2 -2a2 2 0 0 1 -2 -2a2 2 0 0 1 -2 2zm-7 12a6 6 0 0 1 6 -6a6 6 0 0 1 -6 -6a6 6 0 0 1 -6 6a6 6 0 0 1 6 6z") }
    val Book: ImageVector by lazy { line("Book", "M3 19a9 9 0 0 1 9 0a9 9 0 0 1 9 0 M3 6a9 9 0 0 1 9 0a9 9 0 0 1 9 0 M3 6l0 13 M12 6l0 13 M21 6l0 13") }
    /** 小さなスピーカー：本体は塗り、音の波は線 */
    val Speaker: ImageVector by lazy {
        ImageVector.Builder(name = "My100.Speaker", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(pathData = addPathNodes("M4 9.5h3l4.5 -4v13l-4.5 -4H4z"), fill = SolidColor(Color.Black))
            .addPath(
                pathData = addPathNodes("M15.5 9a4 4 0 0 1 0 6M18.5 6.5a7.5 7.5 0 0 1 0 11"), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            ).build()
    }
    val Cloud: ImageVector by lazy { line("Cloud", "M6.657 18c-2.572 0 -4.657 -2.007 -4.657 -4.483c0 -2.475 2.085 -4.482 4.657 -4.482c.393 -1.762 1.794 -3.2 3.675 -3.773c1.88 -.572 3.956 -.193 5.444 1c1.488 1.19 2.162 3.007 1.77 4.769h.99c1.913 0 3.464 1.56 3.464 3.486c0 1.927 -1.551 3.487 -3.465 3.487h-11.878") }
}
