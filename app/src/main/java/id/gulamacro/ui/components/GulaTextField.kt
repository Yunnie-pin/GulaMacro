package id.gulamacro.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.VisualTransformation

/** Filled input from the design system; its bottom line keeps the pale field visible on white dialogs. */
@Composable
fun GulaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) = TextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    modifier = modifier,
    isError = isError,
    supportingText = supportingText?.let { { Text(it) } },
    singleLine = singleLine,
    keyboardOptions = keyboardOptions,
    visualTransformation = visualTransformation,
    shape = MaterialTheme.shapes.small,
    colors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        errorContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
    ),
)
