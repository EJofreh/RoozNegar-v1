package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KANBAN_COLUMNS
import com.example.model.PlannerState
import com.example.model.TaskItem
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RuznegarCard
import com.example.ui.components.SoftButton
import com.example.ui.components.Surface2Box
import com.example.ui.components.TagPill
import com.example.ui.components.priorityStyle
import com.example.ui.theme.LocalRuznegarPalette
import com.example.util.JalaliCalendar
import com.example.util.TaskLabelUtils
import com.example.viewmodel.TaskFilterState

@Composable
fun TasksScreen(
    planner: PlannerState,
    filters: TaskFilterState,
    aiOutput: String,
    isAiLoading: Boolean,
    onSetSubTab: (String) -> Unit,
    onUpdateFilters: ((TaskFilterState) -> TaskFilterState) -> Unit,
    onToggleTaskDone: (String) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onOpenTaskModal: (String?) -> Unit,
    onDuplicateTask: (String) -> Unit,
    onMoveTaskTomorrow: (String) -> Unit,
    onArchiveTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onMoveKanbanCol: (String, String) -> Unit,
    onRunAiAction: (String, String) -> Unit,
    onOpenProfileTab: () -> Unit
) {
    val sub = planner.taskSubTab.ifBlank { planner.settings.defaultTaskView }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("tasks_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sub-tabs bar
        RuznegarCard(padding = 8.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftButton(
                    text = "لیست وظایف",
                    selected = sub == "list",
                    onClick = { onSetSubTab("list") },
                    modifier = Modifier.weight(1f).testTag("subtab_tasks_list")
                )
                SoftButton(
                    text = "بورد کانبان",
                    selected = sub == "kanban",
                    onClick = { onSetSubTab("kanban") },
                    modifier = Modifier.weight(1f).testTag("subtab_tasks_kanban")
                )
                SoftButton(
                    text = "✨ دستیار هوشمند",
                    selected = sub == "ai",
                    onClick = { onSetSubTab("ai") },
                    modifier = Modifier.weight(1f).testTag("subtab_tasks_ai")
                )
            }
        }

        when (sub) {
            "kanban" -> KanbanBoardContent(
                planner = planner,
                filters = filters,
                onUpdateFilters = onUpdateFilters,
                onOpenTaskModal = onOpenTaskModal,
                onMoveKanbanCol = onMoveKanbanCol
            )
            "ai" -> AiAssistantContent(
                planner = planner,
                aiOutput = aiOutput,
                isAiLoading = isAiLoading,
                onRunAiAction = onRunAiAction,
                onOpenProfileTab = onOpenProfileTab
            )
            else -> TasksListContent(
                planner = planner,
                filters = filters,
                onUpdateFilters = onUpdateFilters,
                onToggleTaskDone = onToggleTaskDone,
                onToggleSubtask = onToggleSubtask,
                onOpenTaskModal = onOpenTaskModal,
                onDuplicateTask = onDuplicateTask,
                onMoveTaskTomorrow = onMoveTaskTomorrow,
                onArchiveTask = onArchiveTask,
                onDeleteTask = onDeleteTask
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TasksListContent(
    planner: PlannerState,
    filters: TaskFilterState,
    onUpdateFilters: ((TaskFilterState) -> TaskFilterState) -> Unit,
    onToggleTaskDone: (String) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onOpenTaskModal: (String?) -> Unit,
    onDuplicateTask: (String) -> Unit,
    onMoveTaskTomorrow: (String) -> Unit,
    onArchiveTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val filtered = remember(planner.tasks, filters) {
        planner.tasks.filter { t ->
            if (t.archived != filters.showArchived) return@filter false
            if (filters.priority != "all" && t.priority != filters.priority) return@filter false
            if (filters.category != "all" && t.categoryId != filters.category) return@filter false
            if (filters.search.isNotBlank() &&
                !t.title.contains(filters.search, ignoreCase = true) &&
                !t.description.contains(filters.search, ignoreCase = true)
            ) return@filter false
            true
        }
    }

    var prioMenuExpanded by remember { mutableStateOf(false) }
    var catMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        // Filter Card
        item {
            RuznegarCard(padding = 12.dp) {
                OutlinedTextField(
                    value = filters.search,
                    onValueChange = { q -> onUpdateFilters { it.copy(search = q) } },
                    placeholder = { Text("جستجو در وظایف...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_search_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface2,
                        unfocusedContainerColor = palette.surface2,
                        focusedTextColor = palette.text,
                        unfocusedTextColor = palette.text
                    )
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        val prioText = if (filters.priority == "all") "همه اولویت‌ها"
                        else TaskLabelUtils.priorityLabel(filters.priority)
                        SoftButton(
                            text = prioText,
                            onClick = { prioMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = prioMenuExpanded, onDismissRequest = { prioMenuExpanded = false }) {
                            listOf("all" to "همه اولویت‌ها", "urgent" to "فوری", "high" to "زیاد", "medium" to "متوسط", "low" to "کم").forEach { (k, lbl) ->
                                DropdownMenuItem(
                                    text = { Text(lbl) },
                                    onClick = {
                                        onUpdateFilters { it.copy(priority = k) }
                                        prioMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        val catObj = planner.categories.find { it.id == filters.category }
                        val catText = catObj?.let { "${it.icon} ${it.name}" } ?: "همه دسته‌بندی‌ها"
                        SoftButton(
                            text = catText,
                            onClick = { catMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = catMenuExpanded, onDismissRequest = { catMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("همه دسته‌بندی‌ها") },
                                onClick = {
                                    onUpdateFilters { it.copy(category = "all") }
                                    catMenuExpanded = false
                                }
                            )
                            planner.categories.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.icon} ${c.name}") },
                                    onClick = {
                                        onUpdateFilters { it.copy(category = c.id) }
                                        catMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    SoftButton(
                        text = if (filters.showArchived) "فعال‌ها" else "آرشیو",
                        selected = filters.showArchived,
                        onClick = { onUpdateFilters { it.copy(showArchived = !it.showArchived) } }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                RuznegarCard {
                    Text(
                        text = "وظیفه‌ای با این فیلتر یافت نشد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                TaskCardItem(
                    task = task,
                    planner = planner,
                    onToggleDone = { onToggleTaskDone(task.id) },
                    onToggleSubtask = { subId -> onToggleSubtask(task.id, subId) },
                    onEdit = { onOpenTaskModal(task.id) },
                    onDuplicate = { onDuplicateTask(task.id) },
                    onMoveTomorrow = { onMoveTaskTomorrow(task.id) },
                    onArchive = { onArchiveTask(task.id) },
                    onDelete = { onDeleteTask(task.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCardItem(
    task: TaskItem,
    planner: PlannerState,
    onToggleDone: () -> Unit,
    onToggleSubtask: (String) -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveTomorrow: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val ps = priorityStyle(task.priority)
    val cat = planner.categories.find { it.id == task.categoryId }
    val proj = planner.projects.find { it.id == task.projectId }

    RuznegarCard(accentStartColor = ps.borderColor) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = task.status == "done",
                    onCheckedChange = { onToggleDone() },
                    colors = CheckboxDefaults.colors(checkedColor = palette.primary)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (task.status == "done") palette.muted else palette.text,
                        textDecoration = if (task.status == "done") TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (task.description.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TagPill(ps.label, ps.bgColor, ps.textColor)
                        TagPill(TaskLabelUtils.statusLabel(task.status), palette.surface2, palette.text)
                        if (cat != null) {
                            TagPill("${cat.icon} ${cat.name}", palette.surface2, palette.text)
                        }
                        if (proj != null) {
                            TagPill("📁 ${proj.name}", Color(0xFFE0E7FF), Color(0xFF4338CA))
                        }
                        TagPill(
                            "⏰ ${JalaliCalendar.formatDisplayDate(task.dueDate, planner.settings.calendarType)} (${task.dueTime})",
                            palette.surface2,
                            palette.text
                        )
                        TagPill("👤 ${task.assignee}", palette.surface2, palette.text)
                        if (task.repeat != "none") {
                            TagPill("🔁 ${TaskLabelUtils.repeatLabel(task.repeat)}", Color(0xFFF3E8FF), Color(0xFF7E22CE))
                        }
                    }
                }
            }
            Text(
                text = "${task.progress}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.primary,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp)
            )
        }

        if (task.subtasks.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier.padding(start = 28.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                task.subtasks.forEach { sub ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onToggleSubtask(sub.id) }
                    ) {
                        Checkbox(
                            checked = sub.done,
                            onCheckedChange = { onToggleSubtask(sub.id) },
                            colors = CheckboxDefaults.colors(checkedColor = palette.primary)
                        )
                        Text(
                            text = sub.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (sub.done) palette.muted else palette.text,
                            textDecoration = if (sub.done) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = palette.border)
        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SoftButton(text = "ویرایش", onClick = onEdit)
            SoftButton(text = "کپی", onClick = onDuplicate)
            SoftButton(text = "انتقال به فردا", onClick = onMoveTomorrow)
            SoftButton(
                text = if (task.archived) "خروج از آرشیو" else "آرشیو",
                onClick = onArchive
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFEF2F2))
                    .clickable(onClick = onDelete)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "حذف",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFDC2626),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun KanbanBoardContent(
    planner: PlannerState,
    filters: TaskFilterState,
    onUpdateFilters: ((TaskFilterState) -> TaskFilterState) -> Unit,
    onOpenTaskModal: (String?) -> Unit,
    onMoveKanbanCol: (String, String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val active = remember(planner.tasks, filters.kanbanProject, filters.kanbanPriority) {
        planner.tasks.filter { t ->
            !t.archived &&
                (filters.kanbanProject == "all" || t.projectId == filters.kanbanProject) &&
                (filters.kanbanPriority == "all" || t.priority == filters.kanbanPriority)
        }
    }
    var projExpanded by remember { mutableStateOf(false) }
    var prioExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RuznegarCard(padding = 10.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    val projName = if (filters.kanbanProject == "all") "همه پروژه‌ها"
                    else planner.projects.find { it.id == filters.kanbanProject }?.name ?: "پروژه"
                    SoftButton(text = projName, onClick = { projExpanded = true }, modifier = Modifier.fillMaxWidth())
                    DropdownMenu(expanded = projExpanded, onDismissRequest = { projExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("همه پروژه‌ها") },
                            onClick = {
                                onUpdateFilters { it.copy(kanbanProject = "all") }
                                projExpanded = false
                            }
                        )
                        planner.projects.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.name) },
                                onClick = {
                                    onUpdateFilters { it.copy(kanbanProject = p.id) }
                                    projExpanded = false
                                }
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    val prioLabel = if (filters.kanbanPriority == "all") "همه اولویت‌ها"
                    else TaskLabelUtils.priorityLabel(filters.kanbanPriority)
                    SoftButton(text = prioLabel, onClick = { prioExpanded = true }, modifier = Modifier.fillMaxWidth())
                    DropdownMenu(expanded = prioExpanded, onDismissRequest = { prioExpanded = false }) {
                        listOf("all" to "همه اولویت‌ها", "urgent" to "فوری", "high" to "زیاد", "medium" to "متوسط", "low" to "کم").forEach { (k, lbl) ->
                            DropdownMenuItem(
                                text = { Text(lbl) },
                                onClick = {
                                    onUpdateFilters { it.copy(kanbanPriority = k) }
                                    prioExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 76.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(KANBAN_COLUMNS, key = { it.id }) { col ->
                val colTasks = active.filter { (it.kanbanCol.ifBlank { "todo" }) == col.id }
                Column(
                    modifier = Modifier
                        .width(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = col.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.text
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.surface)
                                .border(1.dp, palette.border, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = colTasks.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.text
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(colTasks, key = { it.id }) { task ->
                            val ps = priorityStyle(task.priority)
                            var moveMenu by remember { mutableStateOf(false) }
                            RuznegarCard(
                                padding = 10.dp,
                                accentStartColor = ps.borderColor,
                                onClick = { onOpenTaskModal(task.id) }
                            ) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.text
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = JalaliCalendar.formatDisplayDate(task.dueDate, planner.settings.calendarType),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                    TagPill(ps.label, ps.bgColor, ps.textColor)
                                }
                                Spacer(Modifier.height(6.dp))
                                Box {
                                    Text(
                                        text = "انتقال به ستون دیگر ▾",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clickable { moveMenu = true }
                                            .padding(vertical = 2.dp)
                                    )
                                    DropdownMenu(expanded = moveMenu, onDismissRequest = { moveMenu = false }) {
                                        KANBAN_COLUMNS.filter { it.id != col.id }.forEach { target ->
                                            DropdownMenuItem(
                                                text = { Text(target.title) },
                                                onClick = {
                                                    onMoveKanbanCol(task.id, target.id)
                                                    moveMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAssistantContent(
    planner: PlannerState,
    aiOutput: String,
    isAiLoading: Boolean,
    onRunAiAction: (String, String) -> Unit,
    onOpenProfileTab: () -> Unit
) {
    val palette = LocalRuznegarPalette.current
    var promptText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        item {
            RuznegarCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "دستیار هوشمند برنامه‌ریزی (OpenRouter + موتور تحلیلی)",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.text
                        )
                        Spacer(Modifier.height(2.dp))
                        val modeStr = if (planner.settings.openRouterKey.isNotBlank()) {
                            "(متصل به OpenRouter)"
                        } else {
                            "(حالت هوشمند آفلاین)"
                        }
                        Text(
                            text = "مدل فعال: ${planner.settings.openRouterModel} $modeStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    SoftButton(text = "تنظیمات مدل AI", onClick = onOpenProfileTab)
                }

                Spacer(Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoftButton(text = "📅 تنظیم برنامه امروز", onClick = { onRunAiAction("daily_plan", "") })
                    SoftButton(text = "🧩 تقسیم وظیفه بزرگ", onClick = { onRunAiAction("breakdown", "") })
                    SoftButton(text = "⚠️ تحلیل عقب‌افتاده‌ها", onClick = { onRunAiAction("overdue", "") })
                    SoftButton(text = "⚡ شناسایی تداخل‌ها", onClick = { onRunAiAction("conflicts", "") })
                    SoftButton(text = "🗓️ پیشنهاد برنامه هفتگی", onClick = { onRunAiAction("weekly_plan", "") })
                    SoftButton(text = "📊 گزارش هوشمند", onClick = { onRunAiAction("report", "") })
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = {
                            Text(
                                "مثلاً: فردا ساعت ۱۰ جلسه با تیم فنی بذار ۱ ساعته و فوری...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.surface2,
                            unfocusedContainerColor = palette.surface2,
                            focusedTextColor = palette.text,
                            unfocusedTextColor = palette.text
                        )
                    )
                    PrimaryButton(
                        text = if (isAiLoading) "..." else "اجرای دستور",
                        enabled = !isAiLoading && promptText.isNotBlank(),
                        modifier = Modifier.testTag("ai_send_button"),
                        onClick = {
                            val txt = promptText.trim()
                            if (txt.isNotEmpty()) {
                                onRunAiAction("custom", txt)
                            }
                        }
                    )
                }

                Spacer(Modifier.height(12.dp))

                Surface2Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 130.dp)
                ) {
                    Text(
                        text = aiOutput.ifBlank {
                            "یک عملیات هوشمند انتخاب کنید یا به زبان ساده بنویسید چه وظیفه‌ای ثبت شود."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.text,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}
