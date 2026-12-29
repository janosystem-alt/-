package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ScheduleEntity
import com.example.data.model.ScheduleMode
import com.example.scheduler.AlarmScheduler
import com.example.util.PersianFormat
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleEditorSheet(
    editingSchedule: ScheduleEntity?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        label: String,
        mode: ScheduleMode,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        daysCsv: String,
        isEnabled: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var label by remember(editingSchedule) {
        mutableStateOf(editingSchedule?.label ?: "")
    }
    var mode by remember(editingSchedule) {
        mutableStateOf(editingSchedule?.scheduleMode ?: ScheduleMode.ON_AND_OFF)
    }
    var startHour by remember(editingSchedule) {
        mutableIntStateOf(editingSchedule?.startHour ?: 23)
    }
    var startMinute by remember(editingSchedule) {
        mutableIntStateOf(editingSchedule?.startMinute ?: 0)
    }
    var endHour by remember(editingSchedule) {
        mutableIntStateOf(editingSchedule?.endHour ?: 7)
    }
    var endMinute by remember(editingSchedule) {
        mutableIntStateOf(editingSchedule?.endMinute ?: 0)
    }
    var selectedDays by remember(editingSchedule) {
        mutableStateOf(
            if (editingSchedule != null) {
                PersianFormat.parseDays(editingSchedule.daysCsv)
            } else {
                PersianFormat.parseDays(PersianFormat.allDaysCsv)
            }
        )
    }

    var activePickerTarget by remember { mutableStateOf<String?>(null) } // "start" or "end"

    val nextPreviewText = remember(mode, startHour, startMinute, endHour, endMinute, selectedDays) {
        val (h, m, actionLabel) = when (mode) {
            ScheduleMode.ON_AND_OFF -> Triple(startHour, startMinute, "روشن شدن")
            ScheduleMode.TURN_ON_ONLY -> Triple(startHour, startMinute, "روشن شدن")
            ScheduleMode.TURN_OFF_ONLY -> Triple(endHour, endMinute, "خاموش شدن")
        }
        val next = AlarmScheduler.computeNextTriggerMillis(h, m, selectedDays)
        "اجرای بعدی ($actionLabel): ${PersianFormat.relativeRemaining(next)} دیگر"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (editingSchedule == null) {
                    stringResource(R.string.add_schedule)
                } else {
                    stringResource(R.string.edit_schedule)
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("عنوان برنامه (اختیاری)") },
                placeholder = { Text("مثلاً: خواب شبانه یا جلسه") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_label_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "نوع زمان‌بندی",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = ScheduleMode.entries
                    modes.forEachIndexed { index, item ->
                        val shortLabel = when (item) {
                            ScheduleMode.ON_AND_OFF -> "روشن و خاموش"
                            ScheduleMode.TURN_ON_ONLY -> "فقط روشن"
                            ScheduleMode.TURN_OFF_ONLY -> "فقط خاموش"
                        }
                        SegmentedButton(
                            selected = mode == item,
                            onClick = { mode = item },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            modifier = Modifier.testTag("schedule_mode_${item.name.lowercase()}")
                        ) {
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Interactive time selectors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (mode == ScheduleMode.ON_AND_OFF || mode == ScheduleMode.TURN_ON_ONLY) {
                    TimeSelectorCard(
                        title = if (mode == ScheduleMode.ON_AND_OFF) "شروع (روشن)" else "ساعت روشن شدن",
                        timeText = PersianFormat.time(startHour, startMinute),
                        icon = Icons.Rounded.AirplanemodeActive,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = { activePickerTarget = "start" },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_time_picker_card")
                    )
                }
                if (mode == ScheduleMode.ON_AND_OFF || mode == ScheduleMode.TURN_OFF_ONLY) {
                    TimeSelectorCard(
                        title = if (mode == ScheduleMode.ON_AND_OFF) "پایان (خاموش)" else "ساعت خاموش شدن",
                        timeText = PersianFormat.time(endHour, endMinute),
                        icon = Icons.Rounded.AirplanemodeInactive,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = { activePickerTarget = "end" },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("end_time_picker_card")
                    )
                }
            }

            // Iranian week days selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "روزهای تکرار",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allDays = PersianFormat.weekDays.map { it.calendarDay }.toSet()
                    val workWeek = setOf(
                        Calendar.SATURDAY,
                        Calendar.SUNDAY,
                        Calendar.MONDAY,
                        Calendar.TUESDAY,
                        Calendar.WEDNESDAY
                    )
                    val weekend = setOf(Calendar.THURSDAY, Calendar.FRIDAY)

                    PresetChip("هر روز", selectedDays == allDays) { selectedDays = allDays }
                    PresetChip("کاری (ش تا چ)", selectedDays == workWeek) { selectedDays = workWeek }
                    PresetChip("آخر هفته", selectedDays == weekend) { selectedDays = weekend }
                    PresetChip("یک‌بار", selectedDays.isEmpty()) { selectedDays = emptySet() }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PersianFormat.weekDays.forEach { day ->
                        val isSelected = day.calendarDay in selectedDays
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable {
                                    selectedDays = if (isSelected) {
                                        selectedDays - day.calendarDay
                                    } else {
                                        selectedDays + day.calendarDay
                                    }
                                }
                                .semantics {
                                    contentDescription = day.fullLabel
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Next trigger preview strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = nextPreviewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("cancel_schedule_button")
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        val daysCsv = selectedDays.joinToString(",")
                        onSave(
                            editingSchedule?.id ?: 0L,
                            label,
                            mode,
                            startHour,
                            startMinute,
                            endHour,
                            endMinute,
                            daysCsv,
                            editingSchedule?.isEnabled ?: true
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("save_schedule_button")
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }

    AnimatedVisibility(visible = activePickerTarget != null) {
        val isStart = activePickerTarget == "start"
        val timeState = rememberTimePickerState(
            initialHour = if (isStart) startHour else endHour,
            initialMinute = if (isStart) startMinute else endMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { activePickerTarget = null },
            title = {
                Text(
                    text = if (isStart) "انتخاب ساعت روشن شدن" else "انتخاب ساعت خاموش شدن",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isStart) {
                            startHour = timeState.hour
                            startMinute = timeState.minute
                        } else {
                            endHour = timeState.hour
                            endMinute = timeState.minute
                        }
                        activePickerTarget = null
                    },
                    modifier = Modifier.testTag("confirm_time_picker_button")
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { activePickerTarget = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun TimeSelectorCard(
    title: String,
    timeText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "برای تغییر لمس کنید",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    )
}
