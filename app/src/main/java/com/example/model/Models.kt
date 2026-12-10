package com.example.model

import kotlinx.serialization.Serializable

@Serializable
data class SubTask(
    val id: String,
    val text: String,
    val done: Boolean = false
)

@Serializable
data class TaskAttachment(
    val name: String,
    val type: String = "",
    val dataUrl: String = ""
)

@Serializable
data class TaskItem(
    val id: String,
    val title: String,
    val description: String = "",
    val categoryId: String = "personal",
    val projectId: String = "",
    val startDate: String = "",
    val dueDate: String = "",
    val dueTime: String = "12:00",
    val durationMin: Int = 45,
    val priority: String = "medium", // urgent, high, medium, low
    val status: String = "todo", // todo, in_progress, paused, done
    val kanbanCol: String = "todo", // backlog, todo, in_progress, pending, review, completed
    val progress: Int = 0,
    val assignee: String = "خودم",
    val attachments: List<TaskAttachment> = emptyList(),
    val notes: String = "",
    val subtasks: List<SubTask> = emptyList(),
    val dependencyId: String = "",
    val repeat: String = "none", // none, daily, weekly, monthly, custom
    val reminderMin: Int = 15,
    val reminded: Boolean = false,
    val completedAt: String = "",
    val archived: Boolean = false
)

@Serializable
data class ProjectItem(
    val id: String,
    val name: String,
    val description: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val manager: String = "خودم",
    val members: List<String> = emptyList(),
    val priority: String = "medium",
    val status: String = "active", // active, paused, completed
    val budget: String = ""
)

@Serializable
data class CategoryItem(
    val id: String,
    val name: String,
    val color: String = "#3b82f6",
    val icon: String = "📌"
)

@Serializable
data class NoteItem(
    val id: String,
    val title: String,
    val content: String = "",
    val type: String = "note", // note, idea
    val linkedTaskId: String = "",
    val linkedProjectId: String = "",
    val attachment: String? = null,
    val createdAt: String = ""
)

@Serializable
data class AppSettings(
    val theme: String = "light", // light, dark, ocean, emerald, midnight
    val primaryColor: String = "#2563eb",
    val font: String = "Vazirmatn", // Vazirmatn, Tahoma, System
    val fontSize: Int = 14,
    val uiScale: Float = 1.0f,
    val language: String = "fa", // fa, en
    val calendarType: String = "shamsi", // shamsi, gregorian
    val defaultTaskView: String = "list", // list, kanban, ai
    val dashboardOrder: List<String> = listOf("kpis", "priorities", "chart", "projects", "calendar"),
    val notifEnabled: Boolean = true,
    val notifLeadMin: Int = 15,
    val notifRepeat: Boolean = false,
    val soundEnabled: Boolean = true,
    val openRouterKey: String = "",
    val openRouterModel: String = "openai/gpt-4o-mini",
    val pinEnabled: Boolean = false,
    val pinCode: String = "1234",
    val userName: String = "کاربر حرفه‌ای",
    val userRole: String = "مدیر پروژه و برنامه‌ریز",
    val privacyMode: Boolean = false
)

@Serializable
data class PlannerState(
    val activeTab: String = "home",
    val taskSubTab: String = "list",
    val projectSubTab: String = "projects",
    val selectedProjectId: String? = null,
    val calendarView: String = "month",
    val calendarCursorIso: String = "",
    val settings: AppSettings = AppSettings(),
    val categories: List<CategoryItem> = emptyList(),
    val projects: List<ProjectItem> = emptyList(),
    val tasks: List<TaskItem> = emptyList(),
    val notes: List<NoteItem> = emptyList()
)

@Serializable
data class UserAccount(
    val id: String,
    val name: String,
    val username: String,
    val role: String,
    val passwordHash: String,
    val createdAt: String
)

@Serializable
data class UserSession(
    val username: String,
    val name: String,
    val role: String
)

data class SmartNotification(
    val type: String, // danger, warn, info, success
    val title: String,
    val body: String
)

enum class MainTab(val key: String) {
    HOME("home"),
    TASKS("tasks"),
    CALENDAR("calendar"),
    PROJECTS("projects"),
    PROFILE("profile")
}

enum class TaskSubTab(val key: String) {
    LIST("list"),
    KANBAN("kanban"),
    AI("ai")
}

enum class ProjectSubTab(val key: String) {
    PROJECTS("projects"),
    CATEGORIES("categories"),
    NOTES("notes"),
    REPORTS("reports")
}

enum class CalendarViewMode(val key: String, val labelFa: String, val labelEn: String) {
    DAY("day", "روزانه", "Daily"),
    WEEK("week", "هفتگی", "Weekly"),
    MONTH("month", "ماهانه", "Monthly"),
    YEAR("year", "سالانه", "Yearly"),
    HOURLY("hourly", "ساعتی", "Hourly")
}

data class KanbanColumn(val id: String, val title: String)

val KANBAN_COLUMNS = listOf(
    KanbanColumn("backlog", "Backlog"),
    KanbanColumn("todo", "To Do"),
    KanbanColumn("in_progress", "In Progress"),
    KanbanColumn("pending", "Pending"),
    KanbanColumn("review", "Review"),
    KanbanColumn("completed", "Completed")
)
