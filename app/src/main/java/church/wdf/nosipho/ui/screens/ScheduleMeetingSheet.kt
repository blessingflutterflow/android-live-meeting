package church.wdf.nosipho.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import church.wdf.nosipho.data.network.dto.CreateMeetingRequest
import church.wdf.nosipho.ui.components.AlertBanner
import church.wdf.nosipho.ui.components.WdfButton
import church.wdf.nosipho.ui.components.WdfButtonVariant
import church.wdf.nosipho.ui.components.WdfTextField
import church.wdf.nosipho.ui.theme.WdfColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val HARARE = ZoneId.of("Africa/Harare")

/**
 * "Schedule a meeting" — admin only, mirrors web/src/pages/Admin.tsx's create
 * form field-for-field: title, optional description, start date/time (always
 * interpreted as Harare time, matching the web's explicit label, regardless of
 * the device's own timezone), duration, auto-open, and audience-visible.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleMeetingSheet(
    busy: Boolean,
    error: String?,
    onSchedule: (CreateMeetingRequest) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("120") }
    var autoOpen by remember { mutableStateOf(true) }
    var audienceVisible by remember { mutableStateOf(false) }
    var requireAdmission by remember { mutableStateOf(false) }

    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var selectedTime by remember { mutableStateOf<LocalTime?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val dateLabel = selectedDate?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.ENGLISH))
        ?: "Choose a date"
    val timeLabel = selectedTime?.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
        ?: "Choose a time"

    fun submit() {
        val date = selectedDate
        val time = selectedTime
        val duration = durationText.toIntOrNull()
        validationError = when {
            title.trim().length < 2 -> "Give it a title (at least 2 characters)."
            date == null || time == null -> "Pick when it starts."
            duration == null || duration < 5 || duration > 720 -> "Duration must be between 5 and 720 minutes."
            else -> null
        }
        if (validationError != null || date == null || time == null || duration == null) return

        val startsAtIso = java.time.ZonedDateTime.of(date, time, HARARE).toInstant().toString()
        onSchedule(
            CreateMeetingRequest(
                title = title.trim(),
                description = description.trim().takeIf { it.isNotEmpty() },
                startsAt = startsAtIso,
                durationMins = duration,
                autoOpen = autoOpen,
                audienceVisible = audienceVisible,
                requireAdmission = requireAdmission,
            ),
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = WdfColors.Canvas) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text("Schedule a meeting", style = MaterialTheme.typography.headlineSmall, color = WdfColors.Ink)
            Spacer(Modifier.height(16.dp))

            if (error != null) {
                AlertBanner(message = error)
                Spacer(Modifier.height(16.dp))
            }
            if (validationError != null) {
                AlertBanner(message = validationError!!)
                Spacer(Modifier.height(16.dp))
            }

            WdfTextField(label = "Title", value = title, onValueChange = { title = it }, placeholder = "Midweek leaders meeting")
            Spacer(Modifier.height(16.dp))
            WdfTextField(
                label = "Description (optional)",
                value = description,
                onValueChange = { description = it },
                singleLine = false,
            )
            Spacer(Modifier.height(16.dp))

            Text("Starts at (Harare time)", style = MaterialTheme.typography.labelMedium, color = WdfColors.Muted)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WdfButton(text = dateLabel, onClick = { showDatePicker = true }, variant = WdfButtonVariant.Outline, modifier = Modifier.weight(1f))
                WdfButton(text = timeLabel, onClick = { showTimePicker = true }, variant = WdfButtonVariant.Outline, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))

            WdfTextField(
                label = "Duration (minutes)",
                value = durationText,
                onValueChange = { durationText = it.filter(Char::isDigit) },
                keyboardType = KeyboardType.Number,
                helpText = "A hint for the schedule only. Meetings never end on their own — you end them.",
            )
            Spacer(Modifier.height(16.dp))

            ScheduleToggleRow(
                title = "Open automatically at the start time",
                subtitle = "Leave this off to keep it shut until you press Start.",
                checked = autoOpen,
                onCheckedChange = { autoOpen = it },
            )
            Spacer(Modifier.height(14.dp))
            ScheduleToggleRow(
                title = "Small meeting — everyone can see everyone",
                subtitle = "Tick this for a leadership call. Leave it off for large gatherings, so the audience stays hidden from each other.",
                checked = audienceVisible,
                onCheckedChange = { audienceVisible = it },
            )
            Spacer(Modifier.height(14.dp))
            ScheduleToggleRow(
                title = "Waiting room — let people in one by one",
                subtitle = "Members who join wait until you let them in, with an Admit-everyone option inside the meeting. Leave it off for open gatherings.",
                checked = requireAdmission,
                onCheckedChange = { requireAdmission = it },
            )

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WdfButton(
                    text = if (busy) "Scheduling…" else "Schedule",
                    onClick = ::submit,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                )
                WdfButton(text = "Cancel", onClick = onDismiss, variant = WdfButtonVariant.Outline, enabled = !busy, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        selectedDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val now = selectedTime ?: LocalTime.now()
        val state = rememberTimePickerState(initialHour = now.hour, initialMinute = now.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Choose a time", color = WdfColors.Ink) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    selectedTime = LocalTime.of(state.hour, state.minute)
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            containerColor = WdfColors.Canvas,
        )
    }
}

@Composable
private fun ScheduleToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = WdfColors.Ink)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = WdfColors.Muted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = WdfColors.Primary),
        )
    }
}
