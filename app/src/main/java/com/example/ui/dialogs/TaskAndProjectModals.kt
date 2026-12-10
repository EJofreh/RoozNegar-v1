package com.example.ui.dialogs

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.model.KANBAN_COLUMNS
import com.example.model.PlannerState
import com.example.model.ProjectItem
import com.example.model.SmartNotification
import com.example.model.TaskAttachment
import com.example.model.TaskItem
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SoftButton
import com.example.ui.components.Surface2Box
import com.example.ui.theme.LocalRuznegarPalette
import com.example.util.JalaliCalendar
import com.example.util.TaskLabelUtils
import java.io.File
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditDialog(
    planner: PlannerState,
    editingTask: TaskItem?,
    preset: TaskItem?,
    onCopyAttachment: (Uri) -> TaskAttachment?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        description: String,
        categoryId: String,
        projectId: String,
        startDate: String,
        dueDate: String,
        dueTime: String,
        durationMin: Int,
        priority: String,
        status: String,
        kanbanCol: String,
        progress: Int,
        assignee: String,
        repeat: String,
        reminderMin: Int,
        dependencyId: String,
        notes: String,
        subtasksLines: String,
        attachments: List<TaskAttachment>
    ) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val context = LocalContext.current
    val today = remember { JalaliCalendar.todayIso() }
    val seed = editingTask ?: preset

    var title by remember(seed) { mutableStateOf(seed?.title ?: "") }
    var description by remember(seed) { mutableStateOf(seed?.description ?: "") }
    var categoryId by remember(seed) { mutableStateOf(seed?.categoryId?.ifBlank { null } ?: planner.categories.firstOrNull()?.id ?: "personal") }
    var projectId by remember(seed) { mutableStateOf(seed?.projectId ?: "") }
    var startDate by remember(seed) { mutableStateOf(seed?.startDate?.ifBlank { today } ?: today) }
    var dueDate by remember(seed) { mutableStateOf(seed?.dueDate?.ifBlank { today } ?: today) }
    var dueTime by remember(seed) { mutableStateOf(seed?.dueTime?.ifBlank { "18:00" } ?: "18:00") }
    var durationStr by remember(seed) { mutableStateOf((seed?.durationMin ?: 45).toString()) }
    var priority by remember(seed) { mutableStateOf(seed?.priority?.ifBlank { "medium" } ?: "medium") }
    var status by remember(seed) { mutableStateOf(seed?.status?.ifBlank { "todo" } ?: "todo") }
    var kanbanCol by remember(seed) { mutableStateOf(seed?.kanbanCol?.ifBlank { "todo" } ?: "todo") }
    var progress by remember(seed) { mutableFloatStateOf((seed?.progress ?: 0).toFloat()) }
    var assignee by remember(seed) { mutableStateOf(seed?.assignee?.ifBlank { "خودم" } ?: "خودم") }
    var repeat by remember(seed) { mutableStateOf(seed?.repeat?.ifBlank { "none" } ?: "none") }
    var reminderMin by remember(seed) { mutableStateOf(seed?.reminderMin ?: 15) }
    var dependencyId by remember(seed) { mutableStateOf(seed?.dependencyId ?: "") }
    var notes by remember(seed) { mutableStateOf(seed?.notes ?: "") }
    var subtasksLines by remember(seed) { mutableStateOf(seed?.subtasks?.joinToString("\n") { it.text } ?: "") }
    val attachments = remember(seed) { mutableStateListOf<TaskAttachment>().apply { addAll(seed?.attachments ?: emptyList()) } }

    var catMenu by remember { mutableStateOf(false) }
    var projMenu by remember { mutableStateOf(false) }
    var prioMenu by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }
    var kanbanMenu by remember { mutableStateOf(false) }
    var repeatMenu by remember { mutableStateOf(false) }
    var reminderMenu by remember { mutableStateOf(false) }
    var depMenu by remember { mutableStateOf(false) }

    val attachLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onCopyAttachment(uri)?.let { attachments.add(it) }
        }
    }

    fun showIsoDatePicker(currentIso: String, onPicked: (String) -> Unit) {
        val parts = currentIso.split("-").mapNotNull { it.toIntOrNull() }
        val cal = Calendar.getInstance()
        val y = parts.getOrNull(0) ?: cal.get(Calendar.YEAR)
        val m = (parts.getOrNull(1) ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val d = parts.getOrNull(2) ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, py, pm, pd ->
            onPicked(String.format(Locale.US, "%04d-%02d-%02d", py, pm + 1, pd))
        }, y, m, d).show()
    }

    fun showTimePicker(current: String, onPicked: (String) -> Unit) {
        val parts = current.split(":").mapNotNull { it.toIntOrNull() }
        val h = parts.getOrNull(0) ?: 18
        val m = parts.getOrNull(1) ?: 0
        TimePickerDialog(context, { _, ph, pm ->
            onPicked(String.format(Locale.US, "%02d:%02d", ph, pm))
        }, h, m, true).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .testTag("task_edit_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingTask != null) "ویرایش وظیفه" else "ثبت وظیفه جدید",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text
                    )
                    SoftButton("بستن", onClick = onDismiss)
                }
                HorizontalDivider(color = palette.border)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان وظیفه *") },
                    placeholder = { Text("مثلاً: طراحی رابط کاربری داشبورد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("شرح و جزئیات") },
                    placeholder = { Text("توضیحات کامل...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        val cObj = planner.categories.find { it.id == categoryId }
                        SoftButton(
                            text = cObj?.let { "${it.icon} ${it.name}" } ?: "دسته‌بندی",
                            onClick = { catMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                            planner.categories.forEach { c ->
                                DropdownMenuItem(text = { Text("${c.icon} ${c.name}") }, onClick = { categoryId = c.id; catMenu = false })
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        val pObj = planner.projects.find { it.id == projectId }
                        SoftButton(
                            text = pObj?.name ?: "بدون پروژه",
                            onClick = { projMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = projMenu, onDismissRequest = { projMenu = false }) {
                            DropdownMenuItem(text = { Text("بدون پروژه") }, onClick = { projectId = ""; projMenu = false })
                            planner.projects.forEach { p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = { projectId = p.id; projMenu = false })
                            }
                        }
                    }
                }

                // Start Date & Due Date
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton(
                        text = "شروع: ${JalaliCalendar.formatDisplayDate(startDate, planner.settings.calendarType)}",
                        onClick = { showIsoDatePicker(startDate) { startDate = it } },
                        modifier = Modifier.weight(1f)
                    )
                    SoftButton(
                        text = "پایان: ${JalaliCalendar.formatDisplayDate(dueDate, planner.settings.calendarType)}",
                        onClick = { showIsoDatePicker(dueDate) { dueDate = it } },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Time & Duration
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SoftButton(
                        text = "ساعت: $dueTime",
                        onClick = { showTimePicker(dueTime) { dueTime = it } },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("مدت (دقیقه)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Priority, Status, Kanban
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        SoftButton(
                            text = "اولویت: ${TaskLabelUtils.priorityLabel(priority)}",
                            onClick = { prioMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = prioMenu, onDismissRequest = { prioMenu = false }) {
                            listOf("urgent" to "فوری", "high" to "زیاد", "medium" to "متوسط", "low" to "کم").forEach { (k, lbl) ->
                                DropdownMenuItem(text = { Text(lbl) }, onClick = { priority = k; prioMenu = false })
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SoftButton(
                            text = "وضعیت: ${TaskLabelUtils.statusLabel(status)}",
                            onClick = { statusMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                            listOf("todo" to "انجام‌نشده", "in_progress" to "در حال انجام", "paused" to "متوقف‌شده", "done" to "تکمیل‌شده").forEach { (k, lbl) ->
                                DropdownMenuItem(text = { Text(lbl) }, onClick = { status = k; statusMenu = false })
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    val kLbl = KANBAN_COLUMNS.find { it.id == kanbanCol }?.title ?: kanbanCol
                    SoftButton(text = "ستون کانبان: $kLbl", onClick = { kanbanMenu = true }, modifier = Modifier.fillMaxWidth())
                    DropdownMenu(expanded = kanbanMenu, onDismissRequest = { kanbanMenu = false }) {
                        KANBAN_COLUMNS.forEach { col ->
                            DropdownMenuItem(text = { Text(col.title) }, onClick = { kanbanCol = col.id; kanbanMenu = false })
                        }
                    }
                }

                Text("درصد پیشرفت (${progress.toInt()}%)", style = MaterialTheme.typography.labelMedium, color = palette.text)
                Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)

                OutlinedTextField(
                    value = assignee,
                    onValueChange = { assignee = it },
                    label = { Text("مسئول انجام") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        SoftButton(
                            text = "تکرار: ${TaskLabelUtils.repeatLabel(repeat)}",
                            onClick = { repeatMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = repeatMenu, onDismissRequest = { repeatMenu = false }) {
                            listOf("none", "daily", "weekly", "monthly", "custom").forEach { k ->
                                DropdownMenuItem(
                                    text = { Text(TaskLabelUtils.repeatLabel(k)) },
                                    onClick = { repeat = k; repeatMenu = false }
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        val remOptions = listOf(0 to "در لحظه موعد", 5 to "۵ دقیقه قبل", 15 to "۱۵ دقیقه قبل", 30 to "۳۰ دقیقه قبل", 60 to "۱ ساعت قبل")
                        val rLbl = remOptions.find { it.first == reminderMin }?.second ?: "$reminderMin دقیقه قبل"
                        SoftButton(text = "یادآور: $rLbl", onClick = { reminderMenu = true }, modifier = Modifier.fillMaxWidth())
                        DropdownMenu(expanded = reminderMenu, onDismissRequest = { reminderMenu = false }) {
                            remOptions.forEach { (min, lbl) ->
                                DropdownMenuItem(text = { Text(lbl) }, onClick = { reminderMin = min; reminderMenu = false })
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    val depTitle = planner.tasks.find { it.id == dependencyId }?.title ?: "بدون وابستگی"
                    SoftButton(text = "وابسته به: $depTitle", onClick = { depMenu = true }, modifier = Modifier.fillMaxWidth())
                    DropdownMenu(expanded = depMenu, onDismissRequest = { depMenu = false }) {
                        DropdownMenuItem(text = { Text("بدون وابستگی") }, onClick = { dependencyId = ""; depMenu = false })
                        planner.tasks.filter { it.id != editingTask?.id && !it.archived }.forEach { other ->
                            DropdownMenuItem(text = { Text(other.title) }, onClick = { dependencyId = other.id; depMenu = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت مرتبط") },
                    placeholder = { Text("نکات کلیدی...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = subtasksLines,
                    onValueChange = { subtasksLines = it },
                    label = { Text("چک‌لیست زیرمجموعه (هر خط یک مورد)") },
                    placeholder = { Text("بررسی نیازمندی‌ها\nتست نهایی") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                SoftButton(
                    text = "📎 پیوست فایل یا تصویر",
                    onClick = { attachLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (attachments.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        attachments.forEachIndexed { idx, att ->
                            Surface2Box(padding = 6.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (att.type.startsWith("image/") && att.dataUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = File(att.dataUrl),
                                            contentDescription = att.name,
                                            modifier = Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text("📎")
                                    }
                                    Text(att.name, style = MaterialTheme.typography.labelSmall, color = palette.text)
                                    Text(
                                        text = "×",
                                        color = Color(0xFFEF4444),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable { attachments.removeAt(idx) }.padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = palette.border)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PrimaryButton(
                        text = "ذخیره وظیفه",
                        modifier = Modifier.testTag("save_task_button"),
                        onClick = {
                            onSave(
                                editingTask?.id,
                                title,
                                description,
                                categoryId,
                                projectId,
                                startDate,
                                dueDate,
                                dueTime,
                                durationStr.toIntOrNull() ?: 30,
                                priority,
                                status,
                                kanbanCol,
                                progress.toInt(),
                                assignee,
                                repeat,
                                reminderMin,
                                dependencyId,
                                notes,
                                subtasksLines,
                                attachments.toList()
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectEditDialog(
    editingProject: ProjectItem?,
    calendarType: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        description: String,
        startDate: String,
        endDate: String,
        manager: String,
        membersRaw: String,
        priority: String,
        status: String,
        budget: String
    ) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val context = LocalContext.current
    val today = remember { JalaliCalendar.todayIso() }
    val defaultEnd = remember { JalaliCalendar.addDaysIso(today, 14) }

    var name by remember(editingProject) { mutableStateOf(editingProject?.name ?: "") }
    var description by remember(editingProject) { mutableStateOf(editingProject?.description ?: "") }
    var startDate by remember(editingProject) { mutableStateOf(editingProject?.startDate ?: today) }
    var endDate by remember(editingProject) { mutableStateOf(editingProject?.endDate ?: defaultEnd) }
    var manager by remember(editingProject) { mutableStateOf(editingProject?.manager ?: "خودم") }
    var membersRaw by remember(editingProject) { mutableStateOf(editingProject?.members?.joinToString("، ") ?: "") }
    var priority by remember(editingProject) { mutableStateOf(editingProject?.priority ?: "medium") }
    var status by remember(editingProject) { mutableStateOf(editingProject?.status ?: "active") }
    var budget by remember(editingProject) { mutableStateOf(editingProject?.budget ?: "") }

    var prioMenu by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }

    fun showIsoDatePicker(currentIso: String, onPicked: (String) -> Unit) {
        val parts = currentIso.split("-").mapNotNull { it.toIntOrNull() }
        val cal = Calendar.getInstance()
        val y = parts.getOrNull(0) ?: cal.get(Calendar.YEAR)
        val m = (parts.getOrNull(1) ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val d = parts.getOrNull(2) ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, py, pm, pd ->
            onPicked(String.format(Locale.US, "%04d-%02d-%02d", py, pm + 1, pd))
        }, y, m, d).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("project_edit_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تعریف / ویرایش پروژه", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    SoftButton("بستن", onClick = onDismiss)
                }
                HorizontalDivider(color = palette.border)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام پروژه *") },
                    placeholder = { Text("مثلاً: راه‌اندازی فروشگاه آنلاین") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton(
                        text = "شروع: ${JalaliCalendar.formatDisplayDate(startDate, calendarType)}",
                        onClick = { showIsoDatePicker(startDate) { startDate = it } },
                        modifier = Modifier.weight(1f)
                    )
                    SoftButton(
                        text = "پایان: ${JalaliCalendar.formatDisplayDate(endDate, calendarType)}",
                        onClick = { showIsoDatePicker(endDate) { endDate = it } },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = manager,
                    onValueChange = { manager = it },
                    label = { Text("مدیر پروژه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = membersRaw,
                    onValueChange = { membersRaw = it },
                    label = { Text("اعضا (با ویرگول جدا کنید)") },
                    placeholder = { Text("سارا، رضا، مریم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        SoftButton(
                            text = "اولویت: ${TaskLabelUtils.priorityLabel(priority)}",
                            onClick = { prioMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = prioMenu, onDismissRequest = { prioMenu = false }) {
                            listOf("urgent" to "فوری", "high" to "زیاد", "medium" to "متوسط", "low" to "کم").forEach { (k, lbl) ->
                                DropdownMenuItem(text = { Text(lbl) }, onClick = { priority = k; prioMenu = false })
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        val sLbl = when (status) {
                            "paused" -> "متوقف"
                            "completed" -> "تکمیل‌شده"
                            else -> "فعال"
                        }
                        SoftButton(text = "وضعیت: $sLbl", onClick = { statusMenu = true }, modifier = Modifier.fillMaxWidth())
                        DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                            listOf("active" to "فعال", "paused" to "متوقف", "completed" to "تکمیل‌شده").forEach { (k, lbl) ->
                                DropdownMenuItem(text = { Text(lbl) }, onClick = { status = k; statusMenu = false })
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it },
                    label = { Text("بودجه و منابع (اختیاری)") },
                    placeholder = { Text("مثلاً: ۵۰ میلیون تومان / ۲ سرور") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PrimaryButton(
                        text = "ذخیره پروژه",
                        onClick = {
                            onSave(editingProject?.id, name, description, startDate, endDate, manager, membersRaw, priority, status, budget)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationsCenterDialog(
    notifications: List<SmartNotification>,
    onDismiss: () -> Unit
) {
    val palette = LocalRuznegarPalette.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("notifications_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("مرکز اعلان‌ها و گزارش‌های هوشمند", style = MaterialTheme.typography.titleSmall, color = palette.text)
                    SoftButton("بستن", onClick = onDismiss)
                }
                HorizontalDivider(color = palette.border)
                notifications.forEach { n ->
                    Surface2Box {
                        Text(n.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.text)
                        Spacer(Modifier.height(2.dp))
                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteProjectDialog(
    project: ProjectItem,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalRuznegarPalette.current
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("حذف پروژه", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Text(
                    text = "آیا از حذف پروژه «${project.name}» مطمئن هستید؟ وظایف مرتبط بدون پروژه باقی می‌مانند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton("انصراف", onClick = onCancel, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFDC2626))
                            .clickable(onClick = onConfirm)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("حذف", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
