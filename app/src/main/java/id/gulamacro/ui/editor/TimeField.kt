package id.gulamacro.ui.editor

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import id.gulamacro.R
import java.time.LocalTime

/** Shows the chosen "HH:mm" time and opens Android's own time picker. */
@Composable
fun TimeField(label: String, time: LocalTime?, onChange: (String) -> Unit) {
    val context = LocalContext.current
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        OutlinedButton(
            onClick = {
                val start = time ?: LocalTime.now()
                TimePickerDialog(
                    context,
                    { _, hour, minute -> onChange(LocalTime.of(hour, minute).toString()) },
                    start.hour,
                    start.minute,
                    DateFormat.is24HourFormat(context),
                ).show()
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(time?.toString() ?: stringResource(R.string.choose_time)) }
    }
}
