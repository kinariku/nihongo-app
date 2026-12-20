package works.mawaru.nihongo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import works.mawaru.nihongo.data.AppState
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.containers.MawaruTextField
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.ui.BarIcon
import works.mawaru.uikit.containers.BarTitle
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(app: AppState, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var key by remember { mutableStateOf(app.creatorKey) }
    var keyMessage by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    MawaruFrame(
        topBar = {
            BarIcon(MawaruIcons.ArrowBack, "Back", onClick = onBack)
            BarTitle("Settings")
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WhiteCard {
                IconLine(AppIcons.Cloud) {
                    Text("Cards", style = MaterialTheme.typography.titleMedium, color = Mw.colors.ink)
                    if (!app.serverConfigured) {
                        Text(
                            "Saved on this phone only. (サーバーにつなぐと、作った人の端末から学ぶ人の端末に届きます)",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.SubText,
                        )
                    } else {
                        val last = app.store.lastSync
                        Text(
                            when {
                                app.syncing -> "Syncing…"
                                app.syncMessage != null -> "Couldn't sync: ${app.syncMessage}"
                                last > 0 -> "Synced " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(last))
                                else -> "Not synced yet"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.SubText,
                        )
                    }
                }
                if (app.serverConfigured) {
                    Spacer(Modifier.height(12.dp))
                    MawaruButton(
                        "Sync now",
                        onClick = { scope.launch { app.sync() } },
                        kind = ButtonKind.Secondary,
                        icon = MawaruIcons.Refresh,
                        loading = app.syncing,
                    )
                }
            }

            if (app.serverConfigured) {
                WhiteCard {
                    Text("作る人の鍵", style = MaterialTheme.typography.titleMedium, color = Mw.colors.ink)
                    Text(
                        "カードを作る端末だけに入れます。学ぶ人の端末には入れません。",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.SubText,
                    )
                    Spacer(Modifier.height(10.dp))
                    MawaruTextField(value = key, onValueChange = { key = it; keyMessage = null }, label = "鍵", placeholder = "サーバーに入れた鍵")
                    Spacer(Modifier.height(10.dp))
                    MawaruButton(
                        if (key.isBlank()) "鍵を外す" else "確かめて入れる",
                        onClick = {
                            if (key.isBlank()) {
                                app.updateCreatorKey("")
                                keyMessage = "外しました。この端末は学ぶ人の画面だけになります。"
                            } else {
                                checking = true
                                scope.launch {
                                    val ok = app.checkCreatorKey(key)
                                    checking = false
                                    if (ok) {
                                        app.updateCreatorKey(key)
                                        keyMessage = "入れました。カードを作れます。"
                                        app.sync()
                                    } else {
                                        keyMessage = "サーバーで通りませんでした。鍵か電波を確かめてください。"
                                    }
                                }
                            }
                        },
                        kind = ButtonKind.Secondary,
                        loading = checking,
                    )
                    keyMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                    }
                }
            }

            WhiteCard {
                FieldLabel("This phone")
                Text(app.store.deviceId.take(8), style = MaterialTheme.typography.bodyMedium, color = Mw.colors.ink)
                Spacer(Modifier.height(6.dp))
                FieldLabel("No sign-in. Progress is kept per phone.")
            }
        }
    }
}
