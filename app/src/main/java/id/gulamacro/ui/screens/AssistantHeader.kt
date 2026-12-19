package id.gulamacro.ui.screens

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.data.AssistantFailure
import id.gulamacro.data.AssistantState
import id.gulamacro.data.HeaderChoice
import id.gulamacro.data.HeaderPicture
import id.gulamacro.data.MacroPrompt
import id.gulamacro.ui.catalog.firstToShareWith
import id.gulamacro.ui.components.GoldButton
import id.gulamacro.ui.components.GulaTextField
import id.gulamacro.ui.editor.problemInText
import id.gulamacro.ui.theme.PictureShade
import id.gulamacro.ui.theme.headerColors
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One line that opens into the whole form, so that the macros stay the main thing on the screen. */
@Composable
internal fun AssistantHeader(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    choice: HeaderChoice,
    picture: HeaderPicture,
    request: String,
    onRequestChange: (String) -> Unit,
    state: AssistantState,
    onAsk: ((String) -> Unit)?,
    onReset: () -> Unit,
    onAnswer: (String) -> Unit,
) {
    // Only right after the tap: the keyboard must not come back by itself when the header scrolls into view again.
    var justOpened by remember { mutableStateOf(false) }
    // A request outlives the screen, and its result must not stay hidden.
    if (!open && state == AssistantState.Idle) {
        ClosedHeader {
            justOpened = true
            onOpenChange(true)
        }
        return
    }
    val field = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (justOpened) field.requestFocus()
        justOpened = false
    }
    val close = {
        onReset()
        onOpenChange(false)
    }
    // Closing would throw away an answer that may already be paid for.
    val canClose = state != AssistantState.Working
    BackHandler(enabled = canClose, onBack = close)
    OpenHeader(choice, picture, request, onRequestChange, field, state, onAsk, onReset, onAnswer, onClose = close.takeIf { canClose })
}

@Composable
private fun ClosedHeader(onOpen: () -> Unit) {
    val dark = isSystemInDarkTheme()
    val (background, text) = MaterialTheme.colorScheme.headerColors(dark)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ButtonDefaults.shape)
            .background(background)
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.sparkles),
            contentDescription = null,
            // In the light theme the header itself has the primary color.
            tint = if (dark) MaterialTheme.colorScheme.primary else text,
        )
        Text(stringResource(R.string.assistant_title), style = MaterialTheme.typography.bodyMedium, color = text)
    }
}

/**
 * Asks for a macro in plain words. The prompt goes to [onAsk], or without it to a chat app; then [onAnswer] receives
 * the copied answer.
 */
@Composable
private fun OpenHeader(
    choice: HeaderChoice,
    picture: HeaderPicture,
    request: String,
    onRequestChange: (String) -> Unit,
    field: FocusRequester,
    state: AssistantState,
    onAsk: ((String) -> Unit)?,
    onReset: () -> Unit,
    onAnswer: (String) -> Unit,
    onClose: (() -> Unit)?,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val clipboard = LocalClipboardManager.current
    var asked by rememberSaveable { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val look = headerLook(choice, picture)

    fun prompt() = macroPrompt(resources).ask(request, languageOf(resources))

    fun useChatApp() {
        onReset()
        sharePrompt(context, prompt())
        asked = true
    }

    fun ask() {
        problem = if (request.isBlank()) resources.getString(R.string.assistant_empty) else null
        when {
            problem != null -> return
            onAsk == null -> useChatApp()
            else -> {
                asked = false
                onAsk(prompt())
            }
        }
    }

    fun paste() {
        val answer = clipboard.getText()?.text.orEmpty()
        problem = problemInText(answer, resources)
        if (problem != null) return
        asked = false
        onAnswer(answer)
    }

    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(look.background)) {
        look.picture?.let { PictureBackground(it, Modifier.matchParentSize()) }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Next to the text, the lighter part of a picture stays free.
            Column(if (look.picture == null) Modifier.padding(end = 32.dp) else Modifier.fillMaxWidth(TEXT_WIDTH).heightIn(min = 80.dp)) {
                Text(stringResource(R.string.assistant_title), style = MaterialTheme.typography.titleLarge, color = look.text)
                Text(stringResource(R.string.assistant_hint), style = MaterialTheme.typography.bodySmall, color = look.text)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GulaTextField(
                    value = request,
                    onValueChange = onRequestChange,
                    label = stringResource(R.string.assistant_field),
                    singleLine = false,
                    modifier = Modifier.weight(1f).focusRequester(field),
                )
                GoldButton(stringResource(R.string.assistant_create), onClick = ::ask, enabled = state != AssistantState.Working)
            }
            problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = look.text) }
            when {
                state == AssistantState.Working -> Step(stringResource(R.string.assistant_working), look.text) {
                    QuietButton(stringResource(R.string.cancel), look.text, onReset)
                }
                state is AssistantState.Failed -> Step(stringResource(state.failure.message), look.text) {
                    QuietButton(stringResource(R.string.assistant_use_chat_app), look.text, ::useChatApp)
                }
                asked -> Step(stringResource(R.string.assistant_answer_hint), look.text) {
                    GoldButton(stringResource(R.string.assistant_paste), onClick = ::paste)
                    QuietButton(stringResource(R.string.cancel), look.text) {
                        asked = false
                        problem = null
                    }
                }
                request.isEmpty() -> Ideas(look.text, onRequestChange)
            }
        }
        if (onClose != null) {
            IconButton(onClose, Modifier.align(Alignment.TopEnd)) {
                Icon(Icons.Filled.Close, stringResource(R.string.close), tint = look.text)
            }
        }
    }
}

/** What happens now, with the buttons to go on. Screen readers announce it, because it appears by itself. */
@Composable
private fun Step(text: String, color: Color, buttons: @Composable RowScope.() -> Unit) = Column {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), content = buttons)
}

@Composable
private fun QuietButton(text: String, color: Color, onClick: () -> Unit) =
    TextButton(onClick = onClick, colors = ButtonDefaults.textButtonColors(contentColor = color)) { Text(text) }

internal val AssistantFailure.message: Int
    get() = when (this) {
        AssistantFailure.OFFLINE -> R.string.assistant_offline
        AssistantFailure.TIMEOUT -> R.string.assistant_timeout
        AssistantFailure.WRONG_KEY -> R.string.assistant_wrong_key
        AssistantFailure.WRONG_MODEL -> R.string.assistant_wrong_model
        AssistantFailure.NO_CREDIT -> R.string.assistant_no_credit
        AssistantFailure.BUSY -> R.string.assistant_busy
        AssistantFailure.REFUSED -> R.string.assistant_refused
        AssistantFailure.NO_MACRO -> R.string.assistant_no_macro
        AssistantFailure.OTHER -> R.string.assistant_other
    }

@Composable
private fun Ideas(color: Color, onPick: (String) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    val ideas = listOf(
        R.string.assistant_idea_battery to R.string.assistant_idea_battery_text,
        R.string.assistant_idea_night to R.string.assistant_idea_night_text,
    )
    ideas.forEach { (label, text) ->
        val request = stringResource(text)
        SuggestionChip(
            onClick = { onPick(request) },
            label = { Text(stringResource(label), style = MaterialTheme.typography.labelMedium) },
            shape = ButtonDefaults.shape,
            colors = SuggestionChipDefaults.suggestionChipColors(labelColor = color),
            border = SuggestionChipDefaults.suggestionChipBorder(enabled = true, borderColor = color),
        )
    }
}

/** Tall pictures show their upper part, where faces usually are. */
@Composable
private fun PictureBackground(bitmap: Bitmap, modifier: Modifier) = Box(modifier) {
    Image(
        bitmap = remember(bitmap) { bitmap.asImageBitmap() },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = BiasAlignment(0f, -0.7f),
        modifier = Modifier.matchParentSize(),
    )
    Box(
        Modifier
            .matchParentSize()
            .background(Brush.horizontalGradient(TEXT_WIDTH + 0.05f to PictureShade, 1f to PictureShade.copy(alpha = 0.2f))),
    )
}

private class HeaderLook(val background: Color, val text: Color, val picture: Bitmap?)

@Composable
private fun headerLook(choice: HeaderChoice, picture: HeaderPicture): HeaderLook {
    val bitmap by produceState<Bitmap?>(null, choice) {
        value = if (choice == HeaderChoice.PICTURE) withContext(Dispatchers.IO) { picture.load() } else null
    }
    val (background, text) = MaterialTheme.colorScheme.headerColors(isSystemInDarkTheme())
    return HeaderLook(background, if (bitmap == null) text else Color.White, bitmap)
}

internal fun macroPrompt(resources: Resources) =
    MacroPrompt(resources.openRawResource(R.raw.macro_prompt).bufferedReader().use { it.readText() })

/** In English, like the rest of the prompt. */
internal fun languageOf(resources: Resources): String = resources.configuration.locales[0].getDisplayLanguage(Locale.ENGLISH)

internal fun sharePrompt(context: Context, prompt: String) {
    val share = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, prompt)
    // Otherwise they are hard to find among dozens of apps that take text.
    val first = firstToShareWith { Intent(share).setPackage(it).resolveActivity(context.packageManager) != null }
        .map { Intent(share).setPackage(it) }
    context.startActivity(
        Intent.createChooser(share, context.getString(R.string.assistant_send))
            .putExtra(Intent.EXTRA_INITIAL_INTENTS, first.toTypedArray()),
    )
}

/** Share of the width that text may use; the shade on a picture is at its darkest there. */
private const val TEXT_WIDTH = 0.66f
