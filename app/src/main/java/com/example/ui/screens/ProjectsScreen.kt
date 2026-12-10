package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.NoteItem
import com.example.model.PlannerState
import com.example.model.ProjectItem
import com.example.model.TaskItem
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RuznegarCard
import com.example.ui.components.RuznegarProgressBar
import com.example.ui.components.SoftButton
import com.example.ui.components.Surface2Box
import com.example.ui.theme.LocalRuznegarPalette
import com.example.ui.theme.parseHexColor
import com.example.util.JalaliCalendar
import com.example.util.JalaliCalendar.toFa
import com.example.util.TaskLabelUtils

@Composable
fun ProjectsScreen(
    planner: PlannerState,
    noteSearch: String,
    onSetSubTab: (String) -> Unit,
    onOpenProjectDetail: (String?) -> Unit,
    onOpenProjectModal: (String?) -> Unit,
    onRequestDeleteProject: (ProjectItem) -> Unit,
    onOpenTaskModal: (String?, TaskItem?) -> Unit,
    onToggleTaskDone: (String) -> Unit,
    onAddCategory: (String, String, String) -> Unit,
    onUpdateNoteSearch: (String) -> Unit,
    onAddNote: (String, String, String, String) -> Unit,
    onConvertNoteToTask: (NoteItem) -> Unit,
    onDeleteNote: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: (String?) -> Unit
) {
    val sub = planner.projectSubTab.ifBlank { "projects" }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("projects_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RuznegarCard(padding = 8.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SoftButton("📁 پروژه‌ها", onClick = { onSetSubTab("projects") }, selected = sub == "projects")
                SoftButton("🏷️ حوزه‌های زندگی", onClick = { onSetSubTab("categories") }, selected = sub == "categories")
                SoftButton("📝 یادداشت‌ها و ایده‌ها", onClick = { onSetSubTab("notes") }, selected = sub == "notes")
                SoftButton("📊 گزارش‌ها و خروجی", onClick = { onSetSubTab("reports") }, selected = sub == "reports")
            }
        }

        when (sub) {
            "categories" -> CategoriesContent(planner = planner, onAddCategory = onAddCategory)
            "notes" -> NotesContent(
                planner = planner,
                noteSearch = noteSearch,
                onSearchChange = onUpdateNoteSearch,
                onAddNote = onAddNote,
                onConvertToTask = onConvertNoteToTask,
                onDeleteNote = onDeleteNote
            )
            "reports" -> ReportsContent(
                planner = planner,
                onExportCsv = onExportCsv,
                onExportPdf = { onExportPdf(null) }
            )
            else -> ProjectsListOrDetailContent(
                planner = planner,
                onOpenDetail = onOpenProjectDetail,
                onOpenModal = onOpenProjectModal,
                onDeleteProject = onRequestDeleteProject,
                onOpenTaskModal = onOpenTaskModal,
                onToggleTaskDone = onToggleTaskDone,
                onExportProjectPdf = { pid -> onExportPdf(pid) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectsListOrDetailContent(
    planner: PlannerState,
    onOpenDetail: (String?) -> Unit,
    onOpenModal: (String?) -> Unit,
    onDeleteProject: (ProjectItem) -> Unit,
    onOpenTaskModal: (String?, TaskItem?) -> Unit,
    onToggleTaskDone: (String) -> Unit,
    onExportProjectPdf: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val selected = planner.selectedProjectId?.let { id -> planner.projects.find { it.id == id } }

    if (selected != null) {
        BackHandler { onOpenDetail(null) }
        val pTasks = planner.tasks.filter { it.projectId == selected.id && !it.archived }
        val done = pTasks.count { it.status == "done" }
        val pct = if (pTasks.isNotEmpty()) (done * 100) / pTasks.size else 0

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                RuznegarCard {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SoftButton("بازگشت به پروژه‌ها", onClick = { onOpenDetail(null) })
                        PrimaryButton(
                            "+ وظیفه برای این پروژه",
                            onClick = {
                                val today = JalaliCalendar.todayIso()
                                onOpenTaskModal(
                                    null,
                                    TaskItem(id = "", title = "", projectId = selected.id, startDate = today, dueDate = today)
                                )
                            }
                        )
                        SoftButton("📄 PDF پروژه", onClick = { onExportProjectPdf(selected.id) })
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFEF2F2))
                                .clickable { onDeleteProject(selected) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("حذف پروژه", style = MaterialTheme.typography.labelMedium, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(selected.name, style = MaterialTheme.typography.titleMedium, color = palette.text)
                    if (selected.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(selected.description, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    }
                    Spacer(Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface2Box(modifier = Modifier.weight(1f)) {
                            Text("مدیر: ${selected.manager}", style = MaterialTheme.typography.labelSmall, color = palette.text)
                        }
                        Surface2Box(modifier = Modifier.weight(1f)) {
                            Text("پیشرفت: ${pct.toFa()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.primary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface2Box(modifier = Modifier.weight(1f)) {
                            val start = JalaliCalendar.formatDisplayDate(selected.startDate, planner.settings.calendarType)
                            val end = JalaliCalendar.formatDisplayDate(selected.endDate, planner.settings.calendarType)
                            Text("بازه: $start تا $end", style = MaterialTheme.typography.labelSmall, color = palette.text)
                        }
                        Surface2Box(modifier = Modifier.weight(1f)) {
                            Text("بودجه: ${selected.budget.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = palette.text)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "اعضا: ${selected.members.joinToString("، ").ifBlank { "—" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.text
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("وظایف پروژه (${pTasks.size.toFa()})", style = MaterialTheme.typography.titleSmall, color = palette.text)
                    Spacer(Modifier.height(6.dp))
                    if (pTasks.isEmpty()) {
                        Text("وظیفه‌ای ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            pTasks.forEach { t ->
                                Surface2Box(padding = 6.dp, onClick = { onToggleTaskDone(t.id) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Checkbox(
                                                checked = t.status == "done",
                                                onCheckedChange = { onToggleTaskDone(t.id) },
                                                colors = CheckboxDefaults.colors(checkedColor = palette.primary)
                                            )
                                            Text(t.title, style = MaterialTheme.typography.bodySmall, color = palette.text)
                                        }
                                        Text(TaskLabelUtils.statusLabel(t.status), style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                PrimaryButton("+ پروژه جدید", onClick = { onOpenModal(null) }, modifier = Modifier.testTag("new_project_button"))
            }
        }
        items(planner.projects, key = { it.id }) { p ->
            val pTasks = planner.tasks.filter { it.projectId == p.id && !it.archived }
            val done = pTasks.count { it.status == "done" }
            val pct = if (pTasks.isNotEmpty()) (done * 100) / pTasks.size else 0
            RuznegarCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f).clickable { onOpenDetail(p.id) }) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall, color = palette.text)
                        if (p.description.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(p.description, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                    }
                    Text("${pct.toFa()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.primary)
                }
                Spacer(Modifier.height(8.dp))
                RuznegarProgressBar(progressPercent = pct)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("مدیر: ${p.manager}", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    Text("${pTasks.size.toFa()} وظیفه", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = palette.border)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrimaryButton("صفحه پروژه", onClick = { onOpenDetail(p.id) })
                    SoftButton("ویرایش", onClick = { onOpenModal(p.id) })
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFEF2F2))
                            .clickable { onDeleteProject(p) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("حذف", style = MaterialTheme.typography.labelMedium, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriesContent(
    planner: PlannerState,
    onAddCategory: (String, String, String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    var catName by remember { mutableStateOf("") }
    var catIcon by remember { mutableStateOf("🎯") }
    var catColor by remember { mutableStateOf("#ec4899") }
    val presetColors = listOf("#ec4899", "#3b82f6", "#10b981", "#f59e0b", "#8b5cf6", "#ef4444")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            RuznegarCard {
                Text("افزودن حوزه زندگی / دسته‌بندی جدید", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        placeholder = { Text("نام دسته‌بندی (مثلاً: ورزش)", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = catIcon,
                        onValueChange = { catIcon = it },
                        singleLine = true,
                        modifier = Modifier.width(68.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presetColors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(
                                        width = if (catColor == hex) 2.5.dp else 0.dp,
                                        color = palette.text,
                                        shape = CircleShape
                                    )
                                    .clickable { catColor = hex }
                            )
                        }
                    }
                    PrimaryButton("افزودن", onClick = {
                        if (catName.isNotBlank()) {
                            onAddCategory(catName, catIcon, catColor)
                            catName = ""
                        }
                    })
                }
            }
        }

        items(planner.categories.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { cat ->
                    val count = planner.tasks.count { !it.archived && it.categoryId == cat.id }
                    RuznegarCard(
                        modifier = Modifier.weight(1f),
                        accentStartColor = parseHexColor(cat.color)
                    ) {
                        Text("${cat.icon} ${cat.name}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = palette.text)
                        Spacer(Modifier.height(4.dp))
                        Text("${count.toFa()} وظیفه", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NotesContent(
    planner: PlannerState,
    noteSearch: String,
    onSearchChange: (String) -> Unit,
    onAddNote: (String, String, String, String) -> Unit,
    onConvertToTask: (NoteItem) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("note") }
    var linkedProjId by remember { mutableStateOf("") }
    var typeMenu by remember { mutableStateOf(false) }
    var projMenu by remember { mutableStateOf(false) }

    val filtered = remember(planner.notes, noteSearch) {
        planner.notes.filter {
            noteSearch.isBlank() ||
                it.title.contains(noteSearch, ignoreCase = true) ||
                it.content.contains(noteSearch, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            RuznegarCard {
                Text("ثبت یادداشت یا ایده جدید", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("عنوان یادداشت یا ایده...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("متن یادداشت...", style = MaterialTheme.typography.bodySmall) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        SoftButton(
                            text = if (type == "idea") "ایده" else "یادداشت",
                            onClick = { typeMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                            DropdownMenuItem(text = { Text("یادداشت") }, onClick = { type = "note"; typeMenu = false })
                            DropdownMenuItem(text = { Text("ایده") }, onClick = { type = "idea"; typeMenu = false })
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        val pLabel = planner.projects.find { it.id == linkedProjId }?.name ?: "اتصال به پروژه"
                        SoftButton(text = pLabel, onClick = { projMenu = true }, modifier = Modifier.fillMaxWidth())
                        DropdownMenu(expanded = projMenu, onDismissRequest = { projMenu = false }) {
                            DropdownMenuItem(text = { Text("بدون پروژه") }, onClick = { linkedProjId = ""; projMenu = false })
                            planner.projects.forEach { p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = { linkedProjId = p.id; projMenu = false })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                PrimaryButton(
                    text = "ذخیره یادداشت",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddNote(title, content, type, linkedProjId)
                            title = ""
                            content = ""
                        }
                    }
                )
            }
        }

        item {
            OutlinedTextField(
                value = noteSearch,
                onValueChange = onSearchChange,
                placeholder = { Text("جستجو در یادداشت‌ها و ایده‌ها...", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primary,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text
                )
            )
        }

        items(filtered, key = { it.id }) { note ->
            RuznegarCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${if (note.type == "idea") "💡" else "📝"} ${note.title}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.text,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = JalaliCalendar.formatDisplayDate(note.createdAt, planner.settings.calendarType),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted
                    )
                }
                if (note.content.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(note.content, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = palette.border)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton("تبدیل به وظیفه", onClick = { onConvertToTask(note) })
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFEF2F2))
                            .clickable { onDeleteNote(note.id) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("حذف", style = MaterialTheme.typography.labelMedium, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportsContent(
    planner: PlannerState,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val today = remember { JalaliCalendar.todayIso() }
    val active = remember(planner.tasks) { planner.tasks.filter { !it.archived } }
    val doneCount = remember(active) { active.count { it.status == "done" } }
    val delayedCount = remember(active, today) {
        active.count { (it.status != "done" && it.dueDate < today) || (it.completedAt.isNotBlank() && it.completedAt > it.dueDate) }
    }
    val rate = if (active.isNotEmpty()) (doneCount * 100) / active.size else 0

    val projectMins = remember(planner.projects, active) {
        planner.projects.map { p ->
            p.name to active.filter { it.projectId == p.id }.sumOf { it.durationMin }
        }
    }
    val hourBuckets = remember(active) {
        val counts = IntArray(4)
        active.forEach { t ->
            val h = t.dueTime.split(":").firstOrNull()?.toIntOrNull() ?: 12
            when {
                h < 12 -> counts[0]++
                h < 16 -> counts[1]++
                h < 20 -> counts[2]++
                else -> counts[3]++
            }
        }
        listOf(
            "صبح (۶-۱۲)" to counts[0],
            "ظهر (۱۲-۱۶)" to counts[1],
            "عصر (۱۶-۲۰)" to counts[2],
            "شب (۲۰-۲۴)" to counts[3]
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            RuznegarCard {
                Text(
                    text = "درباره سازنده روزنگار",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.text,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "طراحی و توسعه: ابراهیم غلامزاده جفره • Ebrahim Gholamzadeh Jofreh",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }

        item {
            RuznegarCard {
                Text("تحلیل عملکرد و بهره‌وری", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "نرخ تحقق: ${rate.toFa()}% • تکمیل‌شده: ${doneCount.toFa()} • دارای تأخیر: ${delayedCount.toFa()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrimaryButton("خروجی Excel (.csv)", onClick = onExportCsv)
                    PrimaryButton("📄 دانلود فایل PDF", onClick = onExportPdf)
                }
            }
        }

        // Donut chart: Time spent per project
        item {
            val donutColors = listOf(Color(0xFF2563EB), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEC4899))
            val totalMin = projectMins.sumOf { it.second }.coerceAtLeast(1)
            RuznegarCard {
                Text("زمان صرف‌شده برای هر پروژه (دقیقه)", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Canvas(modifier = Modifier.size(130.dp)) {
                        var startAngle = -90f
                        val strokeW = 24.dp.toPx()
                        if (projectMins.all { it.second == 0 }) {
                            drawArc(
                                color = Color(0xFFE2E8F0),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW)
                            )
                        } else {
                            projectMins.forEachIndexed { idx, (_, mins) ->
                                val sweep = (mins.toFloat() / totalMin) * 360f
                                if (sweep > 0f) {
                                    drawArc(
                                        color = donutColors[idx % donutColors.size],
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        projectMins.forEachIndexed { idx, (name, mins) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(donutColors[idx % donutColors.size])
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "$name (${mins.toFa()} دقیقه)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Line chart: Productive hours
        item {
            val maxHourCount = (hourBuckets.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
            RuznegarCard {
                Text("ساعات پربازده شبانه‌روز", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Spacer(Modifier.height(12.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val pts = hourBuckets.mapIndexed { idx, (_, count) ->
                        val x = if (hourBuckets.size <= 1) size.width / 2f
                        else 16.dp.toPx() + idx * ((size.width - 32.dp.toPx()) / (hourBuckets.size - 1))
                        val y = size.height - 16.dp.toPx() - (count.toFloat() / maxHourCount) * (size.height - 32.dp.toPx())
                        Offset(x, y)
                    }
                    if (pts.size >= 2) {
                        val areaPath = Path().apply {
                            moveTo(pts.first().x, size.height - 16.dp.toPx())
                            pts.forEach { lineTo(it.x, it.y) }
                            lineTo(pts.last().x, size.height - 16.dp.toPx())
                            close()
                        }
                        drawPath(path = areaPath, color = palette.primary.copy(alpha = 0.16f))

                        val linePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            pts.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(path = linePath, color = palette.primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                    }
                    pts.forEach { pt ->
                        drawCircle(color = palette.primary, radius = 5.dp.toPx(), center = pt)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    hourBuckets.forEach { (lbl, cnt) ->
                        Text(
                            text = "$lbl (${cnt.toFa()})",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
