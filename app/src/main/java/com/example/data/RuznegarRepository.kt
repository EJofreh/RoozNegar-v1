package com.example.data

import com.example.data.local.CategoryEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.RuznegarDao
import com.example.data.local.SessionEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserEntity
import com.example.data.local.WorkspaceSettingsEntity
import com.example.model.AppSettings
import com.example.model.CategoryItem
import com.example.model.NoteItem
import com.example.model.PlannerState
import com.example.model.ProjectItem
import com.example.model.SubTask
import com.example.model.TaskAttachment
import com.example.model.TaskItem
import com.example.model.UserAccount
import com.example.model.UserSession
import com.example.util.JalaliCalendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RuznegarRepository(private val dao: RuznegarDao) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    val sessionFlow: Flow<UserSession?> = dao.observeSession().map { entity ->
        entity?.let { UserSession(it.username, it.name, it.role) }
    }

    fun observeWorkspace(ownerUsername: String): Flow<PlannerState> {
        return combine(
            dao.observeSettings(ownerUsername),
            dao.observeCategories(ownerUsername),
            dao.observeProjects(ownerUsername),
            dao.observeTasks(ownerUsername),
            dao.observeNotes(ownerUsername)
        ) { settingsEntity, categories, projects, tasks, notes ->
            val settings = settingsEntity?.let {
                runCatching { json.decodeFromString<AppSettings>(it.settingsJson) }.getOrNull()
            } ?: AppSettings()

            PlannerState(
                activeTab = settingsEntity?.activeTab ?: "home",
                taskSubTab = settingsEntity?.taskSubTab ?: "list",
                projectSubTab = settingsEntity?.projectSubTab ?: "projects",
                selectedProjectId = settingsEntity?.selectedProjectId,
                calendarView = settingsEntity?.calendarView ?: "month",
                calendarCursorIso = settingsEntity?.calendarCursorIso ?: JalaliCalendar.todayIso(),
                settings = settings,
                categories = categories.map { it.toModel() },
                projects = projects.map { it.toModel() },
                tasks = tasks.map { it.toModel() },
                notes = notes.map { it.toModel() }
            )
        }
    }

    suspend fun ensureWorkspaceInitialized(ownerUsername: String, displayName: String, role: String) {
        val existing = dao.getSettingsOnce(ownerUsername)
        if (existing == null) {
            val init = SeedData.buildInitialState()
            val updated = init.copy(
                settings = init.settings.copy(
                    userName = displayName,
                    userRole = role.ifBlank { "کاربر روزنگار" }
                )
            )
            replaceWorkspace(ownerUsername, updated)
        }
    }

    suspend fun replaceWorkspace(ownerUsername: String, state: PlannerState) {
        dao.saveSettings(
            WorkspaceSettingsEntity(
                ownerUsername = ownerUsername,
                settingsJson = json.encodeToString(state.settings),
                activeTab = state.activeTab,
                taskSubTab = state.taskSubTab,
                projectSubTab = state.projectSubTab,
                selectedProjectId = state.selectedProjectId,
                calendarView = state.calendarView,
                calendarCursorIso = state.calendarCursorIso.ifBlank { JalaliCalendar.todayIso() }
            )
        )
        dao.deleteCategoriesForOwner(ownerUsername)
        dao.upsertCategories(state.categories.mapIndexed { idx, c -> c.toEntity(ownerUsername, idx) })

        dao.deleteProjectsForOwner(ownerUsername)
        dao.upsertProjects(state.projects.mapIndexed { idx, p -> p.toEntity(ownerUsername, idx) })

        dao.deleteTasksForOwner(ownerUsername)
        val baseSort = System.currentTimeMillis()
        dao.upsertTasks(state.tasks.mapIndexed { idx, t ->
            t.toEntity(ownerUsername, baseSort + (state.tasks.size - idx))
        })

        dao.deleteNotesForOwner(ownerUsername)
        dao.upsertNotes(state.notes.mapIndexed { idx, n ->
            n.toEntity(ownerUsername, baseSort + (state.notes.size - idx))
        })
    }

    suspend fun login(username: String, password: String): Result<UserSession> {
        val uname = username.trim().lowercase()
        val user = dao.getUser(uname)
            ?: return Result.failure(IllegalArgumentException("نام کاربری یا رمز عبور اشتباه است"))
        if (user.passwordHash != SeedData.fnv1aHash(password)) {
            return Result.failure(IllegalArgumentException("نام کاربری یا رمز عبور اشتباه است"))
        }
        val session = UserSession(user.username, user.name, user.role)
        ensureWorkspaceInitialized(session.username, session.name, session.role)
        dao.saveSession(SessionEntity(1, session.username, session.name, session.role))
        return Result.success(session)
    }

    suspend fun loginDemo(): UserSession {
        val session = UserSession("demo", "کاربر دمو", "مدیر پروژه و برنامه‌ریز")
        ensureWorkspaceInitialized(session.username, session.name, session.role)
        dao.saveSession(SessionEntity(1, session.username, session.name, session.role))
        return session
    }

    suspend fun register(name: String, username: String, role: String, password: String): Result<UserSession> {
        val cleanName = name.trim()
        val uname = username.trim().lowercase()
        val cleanRole = role.trim().ifBlank { "کاربر روزنگار" }
        if (cleanName.isBlank() || uname.isBlank() || password.length < 4) {
            return Result.failure(IllegalArgumentException("لطفاً نام، نام کاربری و رمز عبور (حداقل ۴ کاراکتر) را وارد کنید"))
        }
        if (uname == "demo" || dao.getUser(uname) != null) {
            return Result.failure(IllegalArgumentException("این نام کاربری قبلاً ثبت شده است"))
        }
        val account = UserAccount(
            id = "u_${System.currentTimeMillis()}",
            name = cleanName,
            username = uname,
            role = cleanRole,
            passwordHash = SeedData.fnv1aHash(password),
            createdAt = JalaliCalendar.todayIso()
        )
        dao.insertUser(
            UserEntity(
                username = account.username,
                id = account.id,
                name = account.name,
                role = account.role,
                passwordHash = account.passwordHash,
                createdAt = account.createdAt
            )
        )
        val session = UserSession(account.username, account.name, account.role)
        ensureWorkspaceInitialized(session.username, session.name, session.role)
        dao.saveSession(SessionEntity(1, session.username, session.name, session.role))
        return Result.success(session)
    }

    suspend fun logout() {
        dao.clearSession()
    }

    suspend fun updateWorkspaceMeta(
        ownerUsername: String,
        activeTab: String? = null,
        taskSubTab: String? = null,
        projectSubTab: String? = null,
        selectedProjectId: String? = null,
        clearSelectedProject: Boolean = false,
        calendarView: String? = null,
        calendarCursorIso: String? = null,
        settings: AppSettings? = null
    ) {
        val current = dao.getSettingsOnce(ownerUsername) ?: return
        dao.saveSettings(
            current.copy(
                activeTab = activeTab ?: current.activeTab,
                taskSubTab = taskSubTab ?: current.taskSubTab,
                projectSubTab = projectSubTab ?: current.projectSubTab,
                selectedProjectId = if (clearSelectedProject) null else (selectedProjectId ?: current.selectedProjectId),
                calendarView = calendarView ?: current.calendarView,
                calendarCursorIso = calendarCursorIso ?: current.calendarCursorIso,
                settingsJson = settings?.let { json.encodeToString(it) } ?: current.settingsJson
            )
        )
    }

    suspend fun upsertTask(ownerUsername: String, task: TaskItem, prepend: Boolean = true) {
        val existing = dao.getTasksOnce(ownerUsername).find { it.id == task.id }
        val sortOrder = existing?.sortOrder ?: if (prepend) System.currentTimeMillis() else 0L
        dao.upsertTask(task.toEntity(ownerUsername, sortOrder))
    }

    suspend fun upsertTasks(ownerUsername: String, tasks: List<TaskItem>) {
        val existingMap = dao.getTasksOnce(ownerUsername).associateBy { it.id }
        val now = System.currentTimeMillis()
        dao.upsertTasks(tasks.mapIndexed { idx, t ->
            val sort = existingMap[t.id]?.sortOrder ?: (now + idx)
            t.toEntity(ownerUsername, sort)
        })
    }

    suspend fun deleteTask(ownerUsername: String, taskId: String) {
        dao.deleteTask(ownerUsername, taskId)
    }

    suspend fun upsertProject(ownerUsername: String, project: ProjectItem) {
        val existing = dao.getProjectsOnce(ownerUsername)
        val sort = existing.find { it.id == project.id }?.sortOrder ?: existing.size
        dao.upsertProject(project.toEntity(ownerUsername, sort))
    }

    suspend fun deleteProject(ownerUsername: String, projectId: String) {
        dao.deleteProject(ownerUsername, projectId)
        val tasks = dao.getTasksOnce(ownerUsername).filter { it.projectId == projectId }
        if (tasks.isNotEmpty()) {
            dao.upsertTasks(tasks.map { it.copy(projectId = "") })
        }
        val notes = dao.getNotesOnce(ownerUsername).filter { it.linkedProjectId == projectId }
        if (notes.isNotEmpty()) {
            dao.upsertNotes(notes.map { it.copy(linkedProjectId = "") })
        }
    }

    suspend fun upsertCategory(ownerUsername: String, category: CategoryItem) {
        val existing = dao.getCategoriesOnce(ownerUsername)
        val sort = existing.find { it.id == category.id }?.sortOrder ?: existing.size
        dao.upsertCategory(category.toEntity(ownerUsername, sort))
    }

    suspend fun upsertNote(ownerUsername: String, note: NoteItem) {
        val existing = dao.getNotesOnce(ownerUsername).find { it.id == note.id }
        val sort = existing?.sortOrder ?: System.currentTimeMillis()
        dao.upsertNote(note.toEntity(ownerUsername, sort))
    }

    suspend fun deleteNote(ownerUsername: String, noteId: String) {
        dao.deleteNote(ownerUsername, noteId)
    }

    fun exportBackupJson(state: PlannerState): String = json.encodeToString(state)

    fun parseBackupJson(rawJson: String): Result<PlannerState> {
        return runCatching {
            json.decodeFromString<PlannerState>(rawJson)
        }
    }

    private fun CategoryEntity.toModel() = CategoryItem(id = id, name = name, color = color, icon = icon)
    private fun CategoryItem.toEntity(owner: String, order: Int) = CategoryEntity(owner, id, name, color, icon, order)

    private fun ProjectEntity.toModel(): ProjectItem {
        val members = runCatching { json.decodeFromString<List<String>>(membersJson) }.getOrDefault(emptyList())
        return ProjectItem(id, name, description, startDate, endDate, manager, members, priority, status, budget)
    }

    private fun ProjectItem.toEntity(owner: String, order: Int) = ProjectEntity(
        ownerUsername = owner,
        id = id,
        name = name,
        description = description,
        startDate = startDate,
        endDate = endDate,
        manager = manager,
        membersJson = json.encodeToString(members),
        priority = priority,
        status = status,
        budget = budget,
        sortOrder = order
    )

    private fun TaskEntity.toModel(): TaskItem {
        val attachments = runCatching { json.decodeFromString<List<TaskAttachment>>(attachmentsJson) }.getOrDefault(emptyList())
        val subtasks = runCatching { json.decodeFromString<List<SubTask>>(subtasksJson) }.getOrDefault(emptyList())
        return TaskItem(
            id = id,
            title = title,
            description = description,
            categoryId = categoryId,
            projectId = projectId,
            startDate = startDate,
            dueDate = dueDate,
            dueTime = dueTime,
            durationMin = durationMin,
            priority = priority,
            status = status,
            kanbanCol = kanbanCol,
            progress = progress,
            assignee = assignee,
            attachments = attachments,
            notes = notes,
            subtasks = subtasks,
            dependencyId = dependencyId,
            repeat = repeat,
            reminderMin = reminderMin,
            reminded = reminded,
            completedAt = completedAt,
            archived = archived
        )
    }

    private fun TaskItem.toEntity(owner: String, sortOrder: Long) = TaskEntity(
        ownerUsername = owner,
        id = id,
        title = title,
        description = description,
        categoryId = categoryId,
        projectId = projectId,
        startDate = startDate,
        dueDate = dueDate,
        dueTime = dueTime,
        durationMin = durationMin,
        priority = priority,
        status = status,
        kanbanCol = kanbanCol,
        progress = progress,
        assignee = assignee,
        attachmentsJson = json.encodeToString(attachments),
        notes = notes,
        subtasksJson = json.encodeToString(subtasks),
        dependencyId = dependencyId,
        repeat = repeat,
        reminderMin = reminderMin,
        reminded = reminded,
        completedAt = completedAt,
        archived = archived,
        sortOrder = sortOrder
    )

    private fun NoteEntity.toModel() = NoteItem(
        id = id,
        title = title,
        content = content,
        type = type,
        linkedTaskId = linkedTaskId,
        linkedProjectId = linkedProjectId,
        attachment = null,
        createdAt = createdAt
    )

    private fun NoteItem.toEntity(owner: String, sortOrder: Long) = NoteEntity(
        ownerUsername = owner,
        id = id,
        title = title,
        content = content,
        type = type,
        linkedTaskId = linkedTaskId,
        linkedProjectId = linkedProjectId,
        createdAt = createdAt,
        sortOrder = sortOrder
    )
}
