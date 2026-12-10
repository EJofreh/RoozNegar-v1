package com.example.data

import com.example.model.AppSettings
import com.example.model.CategoryItem
import com.example.model.NoteItem
import com.example.model.PlannerState
import com.example.model.ProjectItem
import com.example.model.SubTask
import com.example.model.TaskItem
import com.example.util.JalaliCalendar

object SeedData {
    val DEFAULT_CATEGORIES = listOf(
        CategoryItem(id = "personal", name = "امور شخصی", color = "#3b82f6", icon = "👤"),
        CategoryItem(id = "work", name = "امور کاری", color = "#6366f1", icon = "💼"),
        CategoryItem(id = "industrial", name = "پروژه‌های صنعتی", color = "#f59e0b", icon = "🏭"),
        CategoryItem(id = "meetings", name = "جلسات و قرارها", color = "#ec4899", icon = "🤝"),
        CategoryItem(id = "study", name = "مطالعات و یادگیری", color = "#10b981", icon = "📚"),
        CategoryItem(id = "finance", name = "امور مالی", color = "#14b8a6", icon = "💰"),
        CategoryItem(id = "family", name = "خانواده", color = "#f43f5e", icon = "🏡"),
        CategoryItem(id = "shopping", name = "خرید و امور روزمره", color = "#8b5cf6", icon = "🛒"),
        CategoryItem(id = "ideas", name = "ایده‌ها و برنامه‌های آینده", color = "#eab308", icon = "💡")
    )

    fun buildInitialState(todayIso: String = JalaliCalendar.todayIso()): PlannerState {
        return PlannerState(
            activeTab = "home",
            taskSubTab = "list",
            projectSubTab = "projects",
            selectedProjectId = null,
            calendarView = "month",
            calendarCursorIso = todayIso,
            settings = AppSettings(),
            categories = DEFAULT_CATEGORIES,
            projects = listOf(
                ProjectItem(
                    id = "proj_1",
                    name = "راه‌اندازی پلتفرم روزنگار",
                    description = "طراحی و پیاده‌سازی نسخه موبایل و وب برنامه‌ریزی حرفه‌ای",
                    startDate = JalaliCalendar.addDaysIso(todayIso, -7),
                    endDate = JalaliCalendar.addDaysIso(todayIso, 14),
                    manager = "خودم",
                    members = listOf("سارا محمدی", "امیرحسین رضایی"),
                    priority = "high",
                    status = "active",
                    budget = "۴۵ میلیون تومان"
                ),
                ProjectItem(
                    id = "proj_2",
                    name = "اتوماسیون خط تولید شماره ۲",
                    description = "به‌روزرسانی سنسورها و کنترل کیفیت صنعتی",
                    startDate = JalaliCalendar.addDaysIso(todayIso, -3),
                    endDate = JalaliCalendar.addDaysIso(todayIso, 20),
                    manager = "مهندس کریمی",
                    members = listOf("علی نوری", "مریم صادقی"),
                    priority = "urgent",
                    status = "active",
                    budget = "۱۲۰ میلیون تومان"
                )
            ),
            tasks = listOf(
                TaskItem(
                    id = "t_1",
                    title = "مرور اهداف روزانه و زمان‌بندی جلسات",
                    description = "بررسی اولویت‌های صبح و هماهنگی با تیم فنی",
                    categoryId = "work",
                    projectId = "proj_1",
                    startDate = todayIso,
                    dueDate = todayIso,
                    dueTime = "09:30",
                    durationMin = 30,
                    priority = "urgent",
                    status = "done",
                    kanbanCol = "completed",
                    progress = 100,
                    assignee = "خودم",
                    notes = "لیست اولویت‌ها تایید شد",
                    subtasks = listOf(
                        SubTask("s1", "چک ایمیل‌ها", true),
                        SubTask("s2", "تایید برنامه تیم", true)
                    ),
                    repeat = "daily",
                    reminderMin = 15,
                    reminded = true,
                    completedAt = todayIso
                ),
                TaskItem(
                    id = "t_2",
                    title = "جلسه هماهنگی پروژه صنعتی",
                    description = "بررسی گزارش پیشرفت سنسورهای خط تولید",
                    categoryId = "meetings",
                    projectId = "proj_2",
                    startDate = todayIso,
                    dueDate = todayIso,
                    dueTime = "14:00",
                    durationMin = 60,
                    priority = "high",
                    status = "in_progress",
                    kanbanCol = "in_progress",
                    progress = 60,
                    assignee = "مهندس کریمی",
                    notes = "فایل گزارش ضمیمه شود",
                    subtasks = listOf(
                        SubTask("s3", "آماده‌سازی اسلایدها", true),
                        SubTask("s4", "ارسال دعوت‌نامه", false)
                    ),
                    repeat = "weekly",
                    reminderMin = 15,
                    reminded = false
                ),
                TaskItem(
                    id = "t_3",
                    title = "مطالعه فصل ۴ کتاب مدیریت زمان",
                    description = "خلاصه‌برداری از تکنیک‌های تمرکز عمیق",
                    categoryId = "study",
                    projectId = "",
                    startDate = todayIso,
                    dueDate = todayIso,
                    dueTime = "20:30",
                    durationMin = 45,
                    priority = "medium",
                    status = "todo",
                    kanbanCol = "todo",
                    progress = 0,
                    assignee = "خودم"
                ),
                TaskItem(
                    id = "t_4",
                    title = "ارسال فاکتورهای ماه گذشته",
                    description = "پیگیری پرداخت و ثبت در سیستم مالی",
                    categoryId = "finance",
                    projectId = "proj_1",
                    startDate = JalaliCalendar.addDaysIso(todayIso, -2),
                    dueDate = JalaliCalendar.addDaysIso(todayIso, -1),
                    dueTime = "11:00",
                    durationMin = 40,
                    priority = "urgent",
                    status = "todo",
                    kanbanCol = "pending",
                    progress = 20,
                    assignee = "خودم",
                    notes = "وظیفه عقب‌افتاده نیاز به اقدام فوری",
                    repeat = "monthly",
                    reminderMin = 30
                ),
                TaskItem(
                    id = "t_5",
                    title = "طراحی نسخه آزمایشی داشبورد گزارش‌ها",
                    description = "پیاده‌سازی نمودار بهره‌وری هفتگی",
                    categoryId = "work",
                    projectId = "proj_1",
                    startDate = todayIso,
                    dueDate = JalaliCalendar.addDaysIso(todayIso, 2),
                    dueTime = "16:00",
                    durationMin = 90,
                    priority = "high",
                    status = "in_progress",
                    kanbanCol = "review",
                    progress = 80,
                    assignee = "سارا محمدی",
                    dependencyId = "t_1"
                )
            ),
            notes = listOf(
                NoteItem(
                    id = "n_1",
                    title = "ایده بهبود بهره‌وری صبحگاهی",
                    content = "شروع روز با ۹۰ دقیقه کار عمیق بدون چک کردن شبکه‌های اجتماعی",
                    type = "idea",
                    linkedTaskId = "t_3",
                    linkedProjectId = "proj_1",
                    createdAt = todayIso
                ),
                NoteItem(
                    id = "n_2",
                    title = "نکات جلسه خط تولید",
                    content = "نیاز به سفارش ۲ سنسور حرارتی جدید و کالیبراسیون هفتگی",
                    type = "note",
                    linkedTaskId = "t_2",
                    linkedProjectId = "proj_2",
                    createdAt = todayIso
                )
            )
        )
    }

    fun fnv1aHash(str: String): String {
        var h = 2166136261u
        for (ch in str) {
            h = h xor ch.code.toUInt()
            h += (h shl 1) + (h shl 4) + (h shl 7) + (h shl 8) + (h shl 24)
        }
        return h.toString(16)
    }
}
