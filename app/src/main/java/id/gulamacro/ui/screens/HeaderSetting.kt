package id.gulamacro.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import id.gulamacro.R
import id.gulamacro.data.HeaderChoice
import id.gulamacro.data.HeaderPicture
import id.gulamacro.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun HeaderSetting(store: SettingsStore, selected: HeaderChoice, picture: HeaderPicture, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val unreadable = stringResource(R.string.header_picture_failed)
    var choosing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                picture.save(context.contentResolver, uri).also { if (it) store.setHeader(HeaderChoice.PICTURE) }
            }
            if (!saved) snackbar.showSnackbar(unreadable)
        }
    }

    SettingCard(stringResource(R.string.setting_header), stringResource(selected.label)) { choosing = true }
    if (choosing) {
        ChoiceDialog(
            title = R.string.setting_header,
            options = HeaderChoice.entries.filter { it != HeaderChoice.PICTURE || Build.VERSION.SDK_INT >= Build.VERSION_CODES.P },
            selected = selected,
            label = { stringResource(it.label) },
            onPick = { choice ->
                if (choice == HeaderChoice.PICTURE) {
                    picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                } else {
                    scope.launch(Dispatchers.IO) {
                        store.setHeader(choice)
                        picture.delete()
                    }
                }
            },
            onDismiss = { choosing = false },
        )
    }
}

private val HeaderChoice.label: Int
    get() = when (this) {
        HeaderChoice.PLAIN -> R.string.header_plain
        HeaderChoice.PICTURE -> R.string.header_picture
        HeaderChoice.HIDDEN -> R.string.header_hidden
    }
