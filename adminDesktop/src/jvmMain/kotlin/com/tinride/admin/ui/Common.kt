package com.tinride.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tinride.admin.api.ApiResult
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.BrownAccent
import com.tinride.shared.ui.theme.Muted
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateTime = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm").withZone(ZoneId.systemDefault())
private val time = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
private val naira = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 2 }

fun formatTime(epochMs: Long?): String = epochMs?.let { dateTime.format(Instant.ofEpochMilli(it)) } ?: "–"

fun formatClock(instant: Instant): String = time.format(instant)

fun formatNaira(amount: Double?): String = amount?.let { "₦" + naira.format(it) } ?: "–"

/** ₦5,200; −₦300 for a reversal. */
fun naira(amount: Long?): String = amount?.let { (if (it < 0) "−₦" else "₦") + naira.format(kotlin.math.abs(it)) } ?: "–"

/** An ISO time from the API as "4 Jan 2027, 10:30". */
fun formatIso(iso: String?): String = iso?.let { runCatching { dateTime.format(Instant.parse(it)) }.getOrNull() } ?: "–"

/** Opens a link (a receipt PDF, a payment proof) in the computer's browser or viewer. */
fun openLink(url: String?) {
    url ?: return
    runCatching { java.awt.Desktop.getDesktop().browse(java.net.URI(url)) }
}

// "3 h ago", "2 d ago"
fun age(epochMs: Long?): String {
    epochMs ?: return "–"
    val minutes = (System.currentTimeMillis() - epochMs) / 60_000
    return when {
        minutes < 60 -> "${minutes.coerceAtLeast(0)} min ago"
        minutes < 48 * 60 -> "${minutes / 60} h ago"
        else -> "${minutes / (24 * 60)} d ago"
    }
}

// "SPAM_OR_SCAM" -> "Spam or scam"
fun humanize(value: String?): String =
    value?.lowercase()?.replace('_', ' ')?.replaceFirstChar { it.uppercase() } ?: "–"

fun copyToClipboard(text: String) {
    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
}

fun <T> ApiResult<T>.errorOrNull(): String? = (this as? ApiResult.Failed)?.message

@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(Modifier.padding(bottom = 12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
    }
}

@Composable
fun StatusFilter(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        options.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(humanize(option)) })
        }
    }
}

@Composable
fun Pager(page: Int, size: Int, total: Long, onPage: (Int) -> Unit) {
    val pages = ((total + size - 1) / size).coerceAtLeast(1)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text("$total in total", style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.weight(1f))
        TextButton(onClick = { onPage(page - 1) }, enabled = page > 0) { Text("Previous") }
        Text("Page ${page + 1} of $pages", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { onPage(page + 1) }, enabled = page + 1 < pages) { Text("Next") }
    }
}

@Composable
fun ErrorText(message: String?) {
    message ?: return
    Text(message, color = Danger, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun EmptyState(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Badge(text: String, color: Color = BrownAccent) {
    Surface(color = color.copy(alpha = 0.15f), shape = MaterialTheme.shapes.small) {
        Text(text, color = color, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
    }
}

// A label/value line in a detail panel; values can be selected, and copied when [copyable]
@Composable
fun Field(label: String, value: String?, copyable: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.width(160.dp))
        SelectionContainer(Modifier.weight(1f)) {
            Text(value?.ifBlank { null } ?: "–", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        if (copyable && !value.isNullOrBlank()) {
            IconButton(onClick = { copyToClipboard(value) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $label", modifier = Modifier.size(16.dp))
            }
        }
    }
}

class DialogField(val label: String, val required: Boolean = false, val singleLine: Boolean = true, val initial: String = "")

/**
 * A dialog asking for one or more text fields (a reason, a note, a transfer reference). [onConfirm] gets the values
 * in the same order, trimmed; it's only enabled once every required field has text.
 */
@Composable
fun FieldsDialog(
    title: String,
    text: String? = null,
    fields: List<DialogField>,
    confirmText: String,
    busy: Boolean,
    error: String?,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val values = remember { mutableStateListOf(*fields.map { it.initial }.toTypedArray()) }
    val ready = fields.indices.all { !fields[it].required || values[it].isNotBlank() }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                text?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                fields.forEachIndexed { i, field ->
                    OutlinedTextField(
                        value = values[i],
                        onValueChange = { values[i] = it },
                        label = { Text(if (field.required) field.label else "${field.label} (optional)") },
                        singleLine = field.singleLine,
                        minLines = if (field.singleLine) 1 else 3,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(values.map { it.trim() }) }, enabled = ready && !busy) {
                Text(if (busy) "Working…" else confirmText)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirmText: String, busy: Boolean, error: String?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    FieldsDialog(title, text, emptyList(), confirmText, busy, error, { onConfirm() }, onDismiss)
}

/** One dialog at a time per screen, with its own busy and error state. */
class DialogState<T> {
    var open by mutableStateOf<T?>(null)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun show(value: T) {
        open = value
        busy = false
        error = null
    }

    fun close() {
        open = null
        busy = false
        error = null
    }
}
