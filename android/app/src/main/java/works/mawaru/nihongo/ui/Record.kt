package works.mawaru.nihongo.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * マイクの許可。ask(then) で、許可があればすぐ then、なければ許可を聞いてから then。
 * 断られたら denied が true になる（画面で一言出す）。
 */
class MicPermission internal constructor(
    private val has: () -> Boolean,
    private val request: (() -> Unit) -> Unit,
) {
    var denied by mutableStateOf(false)
        internal set

    val granted: Boolean get() = has()

    /** 許可を聞くだけ（押している間だけ録る、のように、あとで続きをしないとき） */
    fun requestOnly() = request {}

    fun ask(then: () -> Unit) {
        if (has()) then() else request(then)
    }
}

@Composable
fun rememberMicPermission(): MicPermission {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    var holder: MicPermission? = null
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        holder?.denied = !granted
        if (granted) pending?.invoke()
        pending = null
    }
    val perm = remember {
        MicPermission(
            has = { ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED },
            request = { then ->
                pending = then
                launcher.launch(Manifest.permission.RECORD_AUDIO)
            },
        )
    }
    holder = perm
    return perm
}
