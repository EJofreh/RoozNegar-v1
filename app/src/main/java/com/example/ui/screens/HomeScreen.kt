package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlannerState
import com.example.model.TaskItem
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RuznegarCard
import com.example.ui.components.RuznegarProgressBar
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.Surface2Box
import com.example.ui.components.TagPill
import com.example.ui.components.priorityStyle
import com.example.ui.theme.LocalRuznegarPalette
import com.example.util.JalaliCalendar
import com.example.util.JalaliCalendar.toFa

@Composable
fun HomeScreen(
    planner: PlannerState,
    onToggleTaskDone: (String) -> Unit,
    onQuickAddTask: (String) -> Unit,
    onMoveTaskTomorrow: (String) -> Unit,
    onSwitchTab: (String) -> Unit,
    onOpenProjectDetail: (String) -> Unit,
    onSelectCalendarDate: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val today = remember { JalaliCalendar.todayIso() }
    val active = remember(planner.tasks) { planner.tasks.filter { !it.archived } }
    val todayTasks = remember(active, today) { active.filter { it.dueDate == today } }
    val doneToday = remember(todayTasks) { todayTasks.count { it.status == "done" } }
    val inProg = remember(active) { active.count { it.status == "in_progress" } }
    val remainingToday = remember(todayTasks) { todayTasks.count { it.status != "done" } }
    val overdue = remember(active, today) {
        active.filter { it.status != "done" && it.dueDate.isNotBlank() && it.dueDate < today }
    }
    val dailyPct = if (todayTasks.isNotEmpty()) (doneToday * 100) / todayTasks.size else 0

    val weekStart = remember(today) { JalaliCalendar.addDaysIso(today, -6) }
    val weekTasks = remember(active, weekStart, today) {
        active.filter { it.dueDate >= weekStart && it.dueDate <= today }
    }
    val weekDone = remember(weekTasks) { weekTasks.count { it.status == "done" } }
    val weeklyPct = if (weekTasks.isNotEmpty()) (weekDone * 100) / weekTasks.size else 0

    var quickInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. KPIs Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        title = "وظایف امروز",
                        value = todayTasks.size.toFa(),
                        valueColor = palette.text,
                        subtitle = "${doneToday.toFa()} انجام‌شده • ${remainingToday.toFa()} مانده",
                        subtitleColor = Color(0xFF059669)
                    )
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        title = "در حال انجام",
                        value = inProg.toFa(),
                        valueColor = Color(0xFF2563EB),
                        subtitle = "پیشرفت روزانه: ${dailyPct.toFa()}%",
                        subtitleColor = palette.muted
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        title = "عقب‌افتاده",
                        value = overdue.size.toFa(),
                        valueColor = Color(0xFFEF4444),
                        subtitle = "نیازمند اقدام فوری",
                        subtitleColor = palette.muted
                    )
                    RuznegarCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "پیشرفت هفتگی",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${weeklyPct.toFa()}%",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color(0xFF9333EA),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        RuznegarProgressBar(progressPercent = weeklyPct)
                    }
                }
            }
        }

        // 2. Today's Priorities
        item {
            val openTasks = active.filter { it.status != "done" }.take(4)
            RuznegarCard {
                SectionHeaderRow(
                    title = "اولویت‌های مهم امروز و مهلت‌های نزدیک",
                    actionLabel = "همه وظایف",
                    onAction = { onSwitchTab("tasks") }
                )
                Spacer(Modifier.height(10.dp))
                if (openTasks.isEmpty()) {
                    Text(
                        text = "همه کارها انجام شده‌اند!",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        openTasks.forEach { task ->
                            val ps = priorityStyle(task.priority)
                            Surface2Box(
                                padding = 8.dp,
                                accentStartColor = ps.borderColor,
                                onClick = { onToggleTaskDone(task.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = task.status == "done",
                                            onCheckedChange = { onToggleTaskDone(task.id) },
                                            colors = CheckboxDefaults.colors(checkedColor = palette.primary)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${JalaliCalendar.formatDisplayDate(task.dueDate, planner.settings.calendarType)} • ${task.dueTime}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.muted
                                            )
                                        }
                                    }
                                    TagPill(
                                        text = ps.label,
                                        bgColor = ps.bgColor,
                                        textColor = ps.textColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Quick Add & Overdue Alert
        item {
            RuznegarCard {
                Text(
                    text = "ثبت سریع وظیفه با یک کلیک",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.text
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = quickInput,
                        onValueChange = { quickInput = it },
                        placeholder = {
                            Text("عنوان وظیفه فوری امروز...", style = MaterialTheme.typography.bodySmall)
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_task_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.surface2,
                            unfocusedContainerColor = palette.surface2,
                            focusedTextColor = palette.text,
                            unfocusedTextColor = palette.text
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (quickInput.isNotBlank()) {
                                onQuickAddTask(quickInput)
                                quickInput = ""
                            }
                        })
                    )
                    PrimaryButton(
                        text = "ثبت فوری",
                        modifier = Modifier.testTag("quick_add_button"),
                        onClick = {
                            if (quickInput.isNotBlank()) {
                                onQuickAddTask(quickInput)
                                quickInput = ""
                            }
                        }
                    )
                }

                if (overdue.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFEF2F2))
                            .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "هشدار کارهای عقب‌افتاده (${overdue.size.toFa()} مورد):",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF991B1B),
                                fontWeight = FontWeight.Bold
                            )
                            overdue.take(2).forEach { o ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "• ${o.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF991B1B),
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "انتقال به فردا",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFB91C1C),
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier
                                            .clickable { onMoveTaskTomorrow(o.id) }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. 7-Day Productivity Chart
        item {
            WeeklyProductivityChartCard(
                tasks = active,
                todayIso = today,
                calendarType = planner.settings.calendarType,
                primaryColor = palette.primary
            )
        }

        // 5. Active Projects
        item {
            val activeProjects = planner.projects.filter { it.status == "active" }
            RuznegarCard {
                SectionHeaderRow(
                    title = "پروژه‌های فعال",
                    actionLabel = "مدیریت پروژه‌ها",
                    onAction = { onSwitchTab("projects") }
                )
                Spacer(Modifier.height(10.dp))
                if (activeProjects.isEmpty()) {
                    Text(
                        text = "پروژه فعالی تعریف نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeProjects.forEach { proj ->
                            val pTasks = active.filter { it.projectId == proj.id }
                            val pDone = pTasks.count { it.status == "done" }
                            val pct = if (pTasks.isNotEmpty()) (pDone * 100) / pTasks.size else 0
                            Surface2Box(onClick = { onOpenProjectDetail(proj.id) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = proj.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.text
                                    )
                                    Text(
                                        text = "${pct.toFa()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                RuznegarProgressBar(progressPercent = pct)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "مدیر: ${proj.manager} • ${pTasks.size.toFa()} وظیفه",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Mini Monthly Shamsi Calendar
        item {
            val jToday = JalaliCalendar.toJalaliFromIso(today)
            val monthName = jToday?.let { JalaliCalendar.JALALI_MONTHS.getOrElse(it.month - 1) { "" } } ?: ""
            RuznegarCard {
                SectionHeaderRow(
                    title = "تقویم کوچک ماهانه ($monthName)",
                    actionLabel = "تقویم کامل",
                    onAction = { onSwitchTab("calendar") }
                )
                Spacer(Modifier.height(10.dp))
                MiniShamsiCalendarGrid(
                    cursorIso = today,
                    tasks = active,
                    onSelectDate = { iso ->
                        onSelectCalendarDate(iso)
                        onSwitchTab("calendar")
                    }
                )
            }
        }

        // Footer credit
        item {
            Text(
                text = "طراحی و توسعه: ابراهیم غلامزاده جفره | Ebrahim Gholamzadeh Jofreh",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(72.dp))
        }
    }
}

@Composable
private fun KpiCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    valueColor: Color,
    subtitle: String,
    subtitleColor: Color
) {
    val palette = LocalRuznegarPalette.current
    RuznegarCard(modifier = modifier) {
        Text(text = title, style = MaterialTheme.typography.bodySmall, color = palette.muted)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WeeklyProductivityChartCard(
    tasks: List<TaskItem>,
    todayIso: String,
    calendarType: String,
    primaryColor: Color
) {
    val palette = LocalRuznegarPalette.current
    val dayBuckets = remember(tasks, todayIso, calendarType) {
        (6 downTo 0).map { offset ->
            val iso = JalaliCalendar.addDaysIso(todayIso, -offset)
            val dayTasks = tasks.filter { it.dueDate == iso }
            val shortDate = JalaliCalendar.formatDisplayDate(iso, calendarType)
                .split(" ").take(2).joinToString(" ")
            Triple(shortDate, dayTasks.size, dayTasks.count { it.status == "done" })
        }
    }
    val maxVal = (dayBuckets.maxOfOrNull { maxOf(it.second, it.third) } ?: 1).coerceAtLeast(1)

    RuznegarCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "نمودار عملکرد و بهره‌وری ۷ روز اخیر",
                style = MaterialTheme.typography.titleSmall,
                color = palette.text
            )
            Text(
                text = "تکمیل‌شده در برابر برنامه‌ریزی‌شده",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted
            )
        }
        Spacer(Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val count = dayBuckets.size
            val groupWidth = size.width / count
            val barWidth = (groupWidth * 0.28f).coerceAtMost(24.dp.toPx())
            val gap = 4.dp.toPx()
            val chartHeight = size.height - 8.dp.toPx()

            dayBuckets.forEachIndexed { index, (_, planned, done) ->
                val centerX = index * groupWidth + groupWidth / 2f
                val plannedH = (planned.toFloat() / maxVal) * chartHeight
                val doneH = (done.toFloat() / maxVal) * chartHeight

                if (plannedH > 0f) {
                    drawRoundRect(
                        color = Color(0xFF94A3B8),
                        topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - plannedH),
                        size = Size(barWidth, plannedH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (doneH > 0f) {
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(centerX + gap / 2f, chartHeight - doneH),
                        size = Size(barWidth, doneH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            dayBuckets.forEach { (label, _, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF94A3B8))
            )
            Spacer(Modifier.width(4.dp))
            Text("برنامه‌ریزی‌شده", style = MaterialTheme.typography.labelSmall, color = palette.muted)
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(primaryColor)
            )
            Spacer(Modifier.width(4.dp))
            Text("تکمیل‌شده", style = MaterialTheme.typography.labelSmall, color = palette.muted)
        }
    }
}

@Composable
fun MiniShamsiCalendarGrid(
    cursorIso: String,
    tasks: List<TaskItem>,
    onSelectDate: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val today = remember { JalaliCalendar.todayIso() }
    val jCursor = remember(cursorIso) {
        JalaliCalendar.toJalaliFromIso(cursorIso) ?: JalaliCalendar.toJalaliFromIso(today)!!
    }
    val monthLen = remember(jCursor) { JalaliCalendar.monthLength(jCursor.year, jCursor.month) }
    val firstWeekday = remember(jCursor) {
        JalaliCalendar.firstWeekdayOfShamsiMonth(jCursor.year, jCursor.month)
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            JalaliCalendar.JALALI_DAYS.forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.muted,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }

        val totalCells = firstWeekday + monthLen
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (c in 0 until 7) {
                    val cellIndex = r * 7 + c
                    val dayNum = cellIndex - firstWeekday + 1
                    if (dayNum in 1..monthLen) {
                        val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(jCursor.year, jCursor.month, dayNum)
                        val iso = String.format(java.util.Locale.US, "%04d-%02d-%02d", gy, gm, gd)
                        val holiday = JalaliCalendar.getHolidayForIso(iso)
                        val dayCount = tasks.count { !it.archived && it.dueDate == iso }
                        val isToday = iso == today

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surface2)
                                .border(
                                    width = if (isToday) 2.dp else 1.dp,
                                    color = if (isToday) Color(0xFF3B82F6) else palette.border,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectDate(iso) }
                                .padding(4.dp)
                        ) {
                            Text(
                                text = dayNum.toFa(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (holiday != null) Color(0xFFEF4444) else palette.text,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                            if (dayCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFDBEAFE))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = dayCount.toFa(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1D4ED8)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
