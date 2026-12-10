package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalendarViewMode
import com.example.model.PlannerState
import com.example.model.TaskItem
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RuznegarCard
import com.example.ui.components.SoftButton
import com.example.ui.components.Surface2Box
import com.example.ui.theme.LocalRuznegarPalette
import com.example.util.JalaliCalendar
import com.example.util.JalaliCalendar.toFa

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    planner: PlannerState,
    conflicts: List<String>,
    onSetCalendarView: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onMoveAllOverdue: () -> Unit,
    onExportIcs: () -> Unit,
    onOpenTaskModal: (String?, TaskItem?) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val today = remember { JalaliCalendar.todayIso() }
    val cursor = planner.calendarCursorIso.ifBlank { today }
    val viewMode = planner.calendarView.ifBlank { "month" }
    val active = remember(planner.tasks) { planner.tasks.filter { !it.archived } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Controls card
        item {
            RuznegarCard(padding = 12.dp) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CalendarViewMode.entries.forEach { mode ->
                        SoftButton(
                            text = mode.labelFa,
                            selected = viewMode == mode.key,
                            onClick = { onSetCalendarView(mode.key) },
                            modifier = Modifier.testTag("cal_mode_${mode.key}")
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoftButton(
                        text = "انتقال عقب‌افتاده‌ها به فردا",
                        onClick = onMoveAllOverdue
                    )
                    PrimaryButton(
                        text = "همگام‌سازی Google Calendar (.ics)",
                        onClick = onExportIcs
                    )
                }
            }
        }

        // Conflicts warning banner
        if (conflicts.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFFBEB))
                        .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "⚡ تداخل برنامه شناسایی شد:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF78350F)
                        )
                        conflicts.forEach { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF78350F)
                            )
                        }
                    }
                }
            }
        }

        // Main Calendar Body
        item {
            RuznegarCard {
                when (viewMode) {
                    "month" -> MonthViewBody(
                        cursorIso = cursor,
                        todayIso = today,
                        tasks = active,
                        onShiftMonth = onShiftMonth,
                        onSelectDate = onSelectDate,
                        onOpenTask = { id -> onOpenTaskModal(id, null) }
                    )

                    "week" -> WeekViewBody(
                        cursorIso = cursor,
                        todayIso = today,
                        calendarType = planner.settings.calendarType,
                        tasks = active,
                        onSelectDate = onSelectDate,
                        onOpenTask = { id -> onOpenTaskModal(id, null) }
                    )

                    "day", "hourly" -> HourlyViewBody(
                        cursorIso = cursor,
                        calendarType = planner.settings.calendarType,
                        tasks = active,
                        onOpenTask = { id -> onOpenTaskModal(id, null) },
                        onQuickSlotAdd = { hourStr ->
                            onOpenTaskModal(
                                null,
                                TaskItem(
                                    id = "",
                                    title = "",
                                    startDate = cursor,
                                    dueDate = cursor,
                                    dueTime = hourStr
                                )
                            )
                        }
                    )

                    else -> YearViewBody()
                }
            }
        }
    }
}

@Composable
private fun MonthViewBody(
    cursorIso: String,
    todayIso: String,
    tasks: List<TaskItem>,
    onShiftMonth: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onOpenTask: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val jCursor = remember(cursorIso) {
        JalaliCalendar.toJalaliFromIso(cursorIso) ?: JalaliCalendar.toJalaliFromIso(todayIso)!!
    }
    val monthName = JalaliCalendar.JALALI_MONTHS.getOrElse(jCursor.month - 1) { "" }
    val monthLen = remember(jCursor) { JalaliCalendar.monthLength(jCursor.year, jCursor.month) }
    val firstWeekday = remember(jCursor) {
        JalaliCalendar.firstWeekdayOfShamsiMonth(jCursor.year, jCursor.month)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftButton(text = "ماه قبل", onClick = { onShiftMonth(-1) })
        Text(
            text = "$monthName ${jCursor.year.toFa()}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.text
        )
        SoftButton(text = "ماه بعد", onClick = { onShiftMonth(1) })
    }

    Spacer(Modifier.height(10.dp))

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

    Spacer(Modifier.height(6.dp))

    val totalCells = firstWeekday + monthLen
    val rows = (totalCells + 6) / 7
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (c in 0 until 7) {
                    val dayNum = (r * 7 + c) - firstWeekday + 1
                    if (dayNum in 1..monthLen) {
                        val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(jCursor.year, jCursor.month, dayNum)
                        val iso = String.format(java.util.Locale.US, "%04d-%02d-%02d", gy, gm, gd)
                        val holiday = JalaliCalendar.getHolidayForIso(iso)
                        val dayTasks = tasks.filter { it.dueDate == iso }
                        val isToday = iso == todayIso
                        val isSelected = iso == cursorIso

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 66.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surface2)
                                .border(
                                    width = if (isToday || isSelected) 2.dp else 1.dp,
                                    color = when {
                                        isToday -> Color(0xFF3B82F6)
                                        isSelected -> palette.primary.copy(alpha = 0.6f)
                                        else -> palette.border
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectDate(iso) }
                                .padding(4.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dayNum.toFa(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (holiday != null) Color(0xFFEF4444) else palette.text
                                )
                                if (dayTasks.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFFDBEAFE))
                                            .padding(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = dayTasks.size.toFa(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1D4ED8)
                                        )
                                    }
                                }
                            }
                            if (holiday != null) {
                                Text(
                                    text = holiday,
                                    fontSize = 8.sp,
                                    color = Color(0xFFEF4444),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            dayTasks.take(2).forEach { t ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFEFF6FF))
                                        .clickable { onOpenTask(t.id) }
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = t.title,
                                        fontSize = 8.sp,
                                        color = Color(0xFF1E40AF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

    // Selected Day Quick Summary
    val selectedTasks = tasks.filter { it.dueDate == cursorIso }
    val selectedHoliday = JalaliCalendar.getHolidayForIso(cursorIso)
    Spacer(Modifier.height(12.dp))
    Surface2Box {
        Text(
            text = "برنامه روز ${JalaliCalendar.formatShamsiFromIso(cursorIso)}" +
                (selectedHoliday?.let { " • 🎉 $it" } ?: ""),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = palette.text
        )
        Spacer(Modifier.height(6.dp))
        if (selectedTasks.isEmpty()) {
            Text("وظیفه‌ای برای این روز ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
        } else {
            selectedTasks.forEach { t ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTask(t.id) }
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("• ${t.title}", style = MaterialTheme.typography.bodySmall, color = palette.text, modifier = Modifier.weight(1f))
                    Text(t.dueTime, style = MaterialTheme.typography.labelSmall, color = palette.primary)
                }
            }
        }
    }
}

@Composable
private fun WeekViewBody(
    cursorIso: String,
    todayIso: String,
    calendarType: String,
    tasks: List<TaskItem>,
    onSelectDate: (String) -> Unit,
    onOpenTask: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val days = remember(cursorIso) { (-3..3).map { JalaliCalendar.addDaysIso(cursorIso, it) } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        days.forEach { iso ->
            val list = tasks.filter { it.dueDate == iso }
            Surface2Box(onClick = { onSelectDate(iso) }) {
                Text(
                    text = JalaliCalendar.formatDisplayDate(iso, calendarType),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (iso == todayIso) palette.primary else palette.text
                )
                Spacer(Modifier.height(6.dp))
                if (list.isEmpty()) {
                    Text("آزاد", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        list.forEach { t ->
                            RuznegarCard(padding = 8.dp, onClick = { onOpenTask(t.id) }) {
                                Text(t.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = palette.text)
                                Text(t.dueTime, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyViewBody(
    cursorIso: String,
    calendarType: String,
    tasks: List<TaskItem>,
    onOpenTask: (String) -> Unit,
    onQuickSlotAdd: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    val dayTasks = remember(tasks, cursorIso) {
        tasks.filter { it.dueDate == cursorIso }.sortedBy { it.dueTime }
    }
    val holiday = JalaliCalendar.getHolidayForIso(cursorIso)

    Text(
        text = "برنامه ساعتی ${JalaliCalendar.formatDisplayDate(cursorIso, calendarType)}" +
            (holiday?.let { " ($it)" } ?: ""),
        style = MaterialTheme.typography.titleSmall,
        color = palette.text
    )
    Spacer(Modifier.height(10.dp))

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (h in 7..21) {
            val hr = String.format(java.util.Locale.US, "%02d", h)
            val hrTasks = dayTasks.filter { it.dueTime.startsWith(hr) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface2Box(
                    modifier = Modifier.width(62.dp),
                    padding = 8.dp,
                    onClick = { onQuickSlotAdd("$hr:00") }
                ) {
                    Text(
                        text = "$hr:00",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.text
                    )
                }
                Surface2Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    padding = 8.dp,
                    onClick = { if (hrTasks.isEmpty()) onQuickSlotAdd("$hr:00") }
                ) {
                    if (hrTasks.isEmpty()) {
                        Text(
                            text = "برای افزودن ضربه بزنید...",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted.copy(alpha = 0.6f)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            hrTasks.forEach { t ->
                                RuznegarCard(padding = 8.dp, onClick = { onOpenTask(t.id) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(t.title, style = MaterialTheme.typography.bodySmall, color = palette.text, modifier = Modifier.weight(1f))
                                        Text("${t.dueTime} (${t.durationMin}د)", style = MaterialTheme.typography.labelSmall, color = palette.muted)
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

@Composable
private fun YearViewBody() {
    val palette = LocalRuznegarPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        JalaliCalendar.JALALI_MONTHS.forEachIndexed { idx, monthName ->
            val mKey = String.format(java.util.Locale.US, "1405-%02d", idx + 1)
            val hols = JalaliCalendar.HOLIDAYS_1405.entries.filter { it.key.startsWith(mKey) }
            Surface2Box {
                Text(
                    text = "$monthName ۱۴۰۵",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.text
                )
                Spacer(Modifier.height(4.dp))
                if (hols.isEmpty()) {
                    Text("بدون تعطیلی رسمی", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                } else {
                    hols.forEach { (k, title) ->
                        val dayNum = k.split("-").getOrNull(2)?.toIntOrNull()?.toFa() ?: ""
                        Text(
                            text = "• $dayNum: $title",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFEF4444)
                        )
                    }
                }
            }
        }
    }
}
