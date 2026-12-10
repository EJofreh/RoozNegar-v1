package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RuznegarRepository
import com.example.data.local.RuznegarDatabase
import com.example.model.AppSettings
import com.example.model.CategoryItem
import com.example.model.NoteItem
import com.example.model.PlannerState
import com.example.model.ProjectItem
import com.example.model.SmartNotification
import com.example.model.SubTask
import com.example.model.TaskAttachment
import com.example.model.TaskItem
import com.example.model.UserSession
import com.example.network.OpenRouterClient
import com.example.util.AlarmHelper
import com.example.util.ExportUtils
import com.example.util.JalaliCalendar
import com.example.util.JalaliCalendar.toFa
import com.example.util.TaskLabelUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TaskFilterState(
    val search: String = "",
    val priority: String = "all",
    val category: String = "all",
    val showArchived: Boolean = false,
    val kanbanProject: String = "all",
    val kanbanPriority: String = "all"
)

data class RuznegarUiState(
    val isReady: Boolean = false,
    val session: UserSession? = null,
    val planner: PlannerState = PlannerState(),
    val showAuthDialog: Boolean = false,
    val authInitialTab: String = "login",
    val authError: String? = null,
    val isPinLocked: Boolean = false,
    val pinError: Boolean = false,
    val liveClock: String = "00:00:00",
    val headerDateLine: String = "",
    val isOnline: Boolean = true,
    val notifications: List<SmartNotification> = emptyList(),
    val activeAlarm: Pair<String, String>? = null,
    val toastMessage: String? = null,
    val taskFilters: TaskFilterState = TaskFilterState(),
    val noteSearch: String = "",
    val aiOutput: String = "",
    val isAiLoading: Boolean = false,
    val editingTask: TaskItem? = null,
    val taskPreset: TaskItem? = null,
    val showTaskModal: Boolean = false,
    val editingProject: ProjectItem? = null,
    val showProjectModal: Boolean = false,
    val showNotifModal: Boolean = false,
    val deleteProjectConfirm: ProjectItem? = null
)

class RuznegarViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = RuznegarRepository(RuznegarDatabase.getInstance(application).dao())

    private val _uiState = MutableStateFlow(RuznegarUiState())
    val uiState: StateFlow<RuznegarUiState> = _uiState.asStateFlow()

    private var workspaceJob: Job? = null
    private var pinCheckedOnce = false

    init {
        observeSession()
        startClockLoop()
        observeNetwork()
    }

    private fun observeSession() {
        viewModelScope.launch {
            repo.sessionFlow.collectLatest { session ->
                workspaceJob?.cancel()
                if (session == null) {
                    _uiState.update {
                        it.copy(
                            isReady = true,
                            session = null,
                            showAuthDialog = true,
                            isPinLocked = false
                        )
                    }
                } else {
                    repo.ensureWorkspaceInitialized(session.username, session.name, session.role)
                    workspaceJob = viewModelScope.launch {
                        repo.observeWorkspace(session.username).collectLatest { planner ->
                            val shouldLock = !pinCheckedOnce && planner.settings.pinEnabled
                            pinCheckedOnce = true
                            val notifs = computeSmartNotifications(planner)
                            val header = buildHeaderDateLine(planner.settings.userName)
                            _uiState.update {
                                it.copy(
                                    isReady = true,
                                    session = session,
                                    planner = planner,
                                    showAuthDialog = false,
                                    isPinLocked = if (shouldLock) true else it.isPinLocked,
                                    notifications = notifs,
                                    headerDateLine = header
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun observeNetwork() {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return
        val activeCaps = cm.getNetworkCapabilities(cm.activeNetwork)
        val initialOnline = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        _uiState.update { it.copy(isOnline = initialOnline) }

        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _uiState.update { it.copy(isOnline = true) }
                }

                override fun onLost(network: Network) {
                    _uiState.update { it.copy(isOnline = false) }
                }
            })
        }
    }

    private fun startClockLoop() {
        viewModelScope.launch {
            val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)
            while (true) {
                val now = Date()
                val clockText = timeFmt.format(now)
                val state = _uiState.value
                val header = buildHeaderDateLine(state.planner.settings.userName)
                val notifs = computeSmartNotifications(state.planner)
                _uiState.update {
                    it.copy(
                        liveClock = clockText,
                        headerDateLine = header,
                        notifications = notifs
                    )
                }
                checkDueTaskAlarms()
                delay(1000)
            }
        }
    }

    private fun buildHeaderDateLine(userName: String): String {
        val cal = java.util.Calendar.getInstance()
        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val greet = when {
            hour < 12 -> "صبح بخیر"
            hour < 17 -> "ظهر بخیر"
            else -> "عصر بخیر"
        }
        val today = JalaliCalendar.todayIso()
        val shamsi = JalaliCalendar.formatShamsiFromIso(today)
        val greg = JalaliCalendar.formatGregorianFromIso(today)
        return "$greet، $userName • $shamsi ($greg)"
    }

    private fun checkDueTaskAlarms() {
        val state = _uiState.value
        val owner = state.session?.username ?: return
        val settings = state.planner.settings
        if (!settings.notifEnabled) return
        val today = JalaliCalendar.todayIso()
        val cal = java.util.Calendar.getInstance()
        val currentMinTotal = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)

        val toTrigger = state.planner.tasks.filter { t ->
            if (t.archived || t.status == "done" || t.reminded || t.dueDate != today || t.dueTime.isBlank()) {
                false
            } else {
                val parts = t.dueTime.split(":").mapNotNull { it.toIntOrNull() }
                if (parts.size < 2) false
                else {
                    val dueTotal = parts[0] * 60 + parts[1]
                    val lead = t.reminderMin.coerceAtLeast(0)
                    val targetMin = dueTotal - lead
                    currentMinTotal in targetMin..(dueTotal + 1)
                }
            }
        }
        if (toTrigger.isNotEmpty()) {
            val first = toTrigger.first()
            _uiState.update {
                it.copy(activeAlarm = "یادآوری: ${first.title}" to "ساعت موعد: ${first.dueTime}")
            }
            if (settings.soundEnabled) {
                AlarmHelper.playAlarmBeep()
            }
            AlarmHelper.postReminderNotification(getApplication(), first.title, first.dueTime)
            viewModelScope.launch {
                toTrigger.forEach { t ->
                    repo.upsertTask(owner, t.copy(reminded = true), prepend = false)
                }
            }
        }
    }

    fun dismissAlarm() {
        _uiState.update { it.copy(activeAlarm = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    // ---------- AUTH & PIN ----------
    fun openAuthDialog(tab: String = "login") {
        _uiState.update { it.copy(showAuthDialog = true, authInitialTab = tab, authError = null) }
    }

    fun closeAuthDialogIfLoggedIn() {
        if (_uiState.value.session != null) {
            _uiState.update { it.copy(showAuthDialog = false, authError = null) }
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            val res = repo.login(username, password)
            res.onSuccess { session ->
                pinCheckedOnce = false
                _uiState.update { it.copy(authError = null, showAuthDialog = false) }
                showToast("خوش آمدید، ${session.name}")
            }.onFailure { err ->
                _uiState.update { it.copy(authError = err.message ?: "خطا در ورود") }
            }
        }
    }

    fun loginDemo() {
        viewModelScope.launch {
            val session = repo.loginDemo()
            pinCheckedOnce = false
            _uiState.update { it.copy(authError = null, showAuthDialog = false) }
            showToast("خوش آمدید، ${session.name}")
        }
    }

    fun register(name: String, username: String, role: String, password: String, confirm: String) {
        if (password != confirm) {
            _uiState.update { it.copy(authError = "رمز عبور و تکرار آن یکسان نیستند") }
            return
        }
        viewModelScope.launch {
            val res = repo.register(name, username, role, password)
            res.onSuccess { session ->
                pinCheckedOnce = false
                _uiState.update { it.copy(authError = null, showAuthDialog = false) }
                showToast("خوش آمدید، ${session.name}")
            }.onFailure { err ->
                _uiState.update { it.copy(authError = err.message ?: "خطا در ثبت‌نام") }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            pinCheckedOnce = false
            showToast("از حساب کاربری خارج شدید")
        }
    }

    fun unlockPin(code: String) {
        if (code == _uiState.value.planner.settings.pinCode) {
            _uiState.update { it.copy(isPinLocked = false, pinError = false) }
        } else {
            _uiState.update { it.copy(pinError = true) }
        }
    }

    // ---------- NAVIGATION ----------
    fun switchTab(tab: String) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch { repo.updateWorkspaceMeta(owner, activeTab = tab) }
    }

    fun setTaskSubTab(sub: String) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch { repo.updateWorkspaceMeta(owner, taskSubTab = sub) }
    }

    fun setProjectSubTab(sub: String) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch {
            repo.updateWorkspaceMeta(owner, projectSubTab = sub, clearSelectedProject = true)
        }
    }

    fun openProjectDetail(projectId: String?) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch {
            if (projectId == null) {
                repo.updateWorkspaceMeta(owner, clearSelectedProject = true)
            } else {
                repo.updateWorkspaceMeta(
                    owner,
                    activeTab = "projects",
                    projectSubTab = "projects",
                    selectedProjectId = projectId
                )
            }
        }
    }

    fun setCalendarView(mode: String) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch { repo.updateWorkspaceMeta(owner, calendarView = mode) }
    }

    fun selectCalendarDate(iso: String) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch { repo.updateWorkspaceMeta(owner, calendarCursorIso = iso) }
    }

    fun shiftCalendarMonth(direction: Int) {
        val cursor = _uiState.value.planner.calendarCursorIso.ifBlank { JalaliCalendar.todayIso() }
        val next = JalaliCalendar.addDaysIso(cursor, direction * 30)
        selectCalendarDate(next)
    }

    // ---------- TASKS CRUD ----------
    fun quickAddTask(title: String) {
        val clean = title.trim()
        val owner = _uiState.value.session?.username ?: return
        if (clean.isBlank()) return
        val today = JalaliCalendar.todayIso()
        val task = TaskItem(
            id = "t_${System.currentTimeMillis()}",
            title = clean,
            categoryId = "personal",
            startDate = today,
            dueDate = today,
            dueTime = "18:00",
            durationMin = 30,
            priority = "high",
            status = "todo",
            kanbanCol = "todo"
        )
        viewModelScope.launch {
            repo.upsertTask(owner, task, prepend = true)
            showToast("وظیفه سریع ثبت شد")
        }
    }

    fun openTaskModal(taskId: String? = null, preset: TaskItem? = null) {
        val existing = taskId?.let { id -> _uiState.value.planner.tasks.find { it.id == id } }
        _uiState.update {
            it.copy(
                editingTask = existing,
                taskPreset = preset,
                showTaskModal = true
            )
        }
    }

    fun closeTaskModal() {
        _uiState.update { it.copy(showTaskModal = false, editingTask = null, taskPreset = null) }
    }

    fun saveTask(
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
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            showToast("لطفاً عنوان وظیفه را وارد کنید")
            return
        }
        val owner = _uiState.value.session?.username ?: return
        val existing = existingId?.let { id -> _uiState.value.planner.tasks.find { it.id == id } }
        val today = JalaliCalendar.todayIso()
        val subs = subtasksLines.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { idx, txt ->
            val oldDone = existing?.subtasks?.find { it.text == txt }?.done ?: false
            SubTask(id = "sub_${idx}_${System.currentTimeMillis()}", text = txt, done = oldDone)
        }
        val payload = TaskItem(
            id = existingId ?: "t_${System.currentTimeMillis()}",
            title = cleanTitle,
            description = description.trim(),
            categoryId = categoryId,
            projectId = projectId,
            startDate = startDate.ifBlank { today },
            dueDate = dueDate.ifBlank { today },
            dueTime = dueTime.ifBlank { "12:00" },
            durationMin = durationMin.coerceAtLeast(5),
            priority = priority,
            status = status,
            kanbanCol = if (status == "done") "completed" else kanbanCol,
            progress = if (status == "done") 100 else progress.coerceIn(0, 100),
            assignee = assignee.trim().ifBlank { "خودم" },
            attachments = attachments,
            notes = notes.trim(),
            subtasks = subs,
            dependencyId = dependencyId,
            repeat = repeat,
            reminderMin = reminderMin,
            reminded = if (existing != null && existing.dueTime == dueTime) existing.reminded else false,
            completedAt = if (status == "done") (existing?.completedAt?.ifBlank { today } ?: today) else "",
            archived = existing?.archived ?: false
        )
        viewModelScope.launch {
            repo.upsertTask(owner, payload, prepend = existing == null)
            closeTaskModal()
            showToast(if (existing != null) "وظیفه به‌روزرسانی شد" else "وظیفه جدید ثبت شد")
        }
    }

    fun toggleTaskDone(taskId: String) {
        val owner = _uiState.value.session?.username ?: return
        val task = _uiState.value.planner.tasks.find { it.id == taskId } ?: return
        val today = JalaliCalendar.todayIso()
        viewModelScope.launch {
            if (task.status == "done") {
                repo.upsertTask(
                    owner,
                    task.copy(status = "todo", kanbanCol = "todo", progress = 0, completedAt = ""),
                    prepend = false
                )
            } else {
                repo.upsertTask(
                    owner,
                    task.copy(status = "done", kanbanCol = "completed", progress = 100, completedAt = today),
                    prepend = false
                )
                if (task.repeat != "none") {
                    val nextDays = when (task.repeat) {
                        "daily" -> 1
                        "weekly" -> 7
                        "monthly" -> 30
                        else -> 3
                    }
                    val nextIso = JalaliCalendar.addDaysIso(task.dueDate.ifBlank { today }, nextDays)
                    repo.upsertTask(
                        owner,
                        task.copy(
                            id = "t_${System.currentTimeMillis() + 1}",
                            status = "todo",
                            kanbanCol = "todo",
                            progress = 0,
                            dueDate = nextIso,
                            startDate = nextIso,
                            reminded = false,
                            completedAt = ""
                        ),
                        prepend = false
                    )
                    showToast("تکرار بعدی این وظیفه ساخته شد")
                }
            }
        }
    }

    fun toggleSubtask(taskId: String, subId: String) {
        val owner = _uiState.value.session?.username ?: return
        val task = _uiState.value.planner.tasks.find { it.id == taskId } ?: return
        val updatedSubs = task.subtasks.map { if (it.id == subId) it.copy(done = !it.done) else it }
        val newProgress = if (updatedSubs.isNotEmpty()) {
            (updatedSubs.count { it.done } * 100) / updatedSubs.size
        } else task.progress
        viewModelScope.launch {
            repo.upsertTask(owner, task.copy(subtasks = updatedSubs, progress = newProgress), prepend = false)
        }
    }

    fun duplicateTask(taskId: String) {
        val owner = _uiState.value.session?.username ?: return
        val task = _uiState.value.planner.tasks.find { it.id == taskId } ?: return
        viewModelScope.launch {
            repo.upsertTask(
                owner,
                task.copy(
                    id = "t_${System.currentTimeMillis()}",
                    title = "${task.title} (کپی)",
                    status = "todo",
                    kanbanCol = "todo",
                    progress = 0,
                    completedAt = ""
                ),
                prepend = true
            )
            showToast("کپی وظیفه ایجاد شد")
        }
    }

    fun archiveTask(taskId: String) {
        val owner = _uiState.value.session?.username ?: return
        val task = _uiState.value.planner.tasks.find { it.id == taskId } ?: return
        val nextArchived = !task.archived
        viewModelScope.launch {
            repo.upsertTask(owner, task.copy(archived = nextArchived), prepend = false)
            showToast(if (nextArchived) "به آرشیو منتقل شد" else "از آرشیو خارج شد")
        }
    }

    fun deleteTask(taskId: String) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch {
            repo.deleteTask(owner, taskId)
            showToast("وظیفه حذف شد")
        }
    }

    fun moveTaskTomorrow(taskId: String) {
        val owner = _uiState.value.session?.username ?: return
        val task = _uiState.value.planner.tasks.find { it.id == taskId } ?: return
        val nextIso = JalaliCalendar.addDaysIso(task.dueDate.ifBlank { JalaliCalendar.todayIso() }, 1)
        viewModelScope.launch {
            repo.upsertTask(owner, task.copy(dueDate = nextIso, reminded = false), prepend = false)
            showToast("وظیفه به فردا منتقل شد")
        }
    }

    fun moveAllOverdueToTomorrow() {
        val owner = _uiState.value.session?.username ?: return
        val today = JalaliCalendar.todayIso()
        val tomorrow = JalaliCalendar.addDaysIso(today, 1)
        val overdue = _uiState.value.planner.tasks.filter { !it.archived && it.status != "done" && it.dueDate < today }
        if (overdue.isEmpty()) {
            showToast("وظیفه عقب‌افتاده‌ای وجود نداشت")
            return
        }
        viewModelScope.launch {
            repo.upsertTasks(owner, overdue.map { it.copy(dueDate = tomorrow, reminded = false) })
            showToast("${overdue.size.toFa()} وظیفه به فردا منتقل شد")
        }
    }

    fun moveTaskToKanbanColumn(taskId: String, colId: String) {
        val owner = _uiState.value.session?.username ?: return
        val task = _uiState.value.planner.tasks.find { it.id == taskId } ?: return
        val today = JalaliCalendar.todayIso()
        val updated = when (colId) {
            "completed" -> task.copy(kanbanCol = colId, status = "done", progress = 100, completedAt = today)
            "in_progress" -> task.copy(kanbanCol = colId, status = "in_progress")
            "pending" -> task.copy(kanbanCol = colId, status = "paused")
            else -> task.copy(kanbanCol = colId, status = "todo")
        }
        viewModelScope.launch {
            repo.upsertTask(owner, updated, prepend = false)
            showToast("کارت به ستون $colId منتقل شد")
        }
    }

    fun moveTaskDate(taskId: String, isoDate: String, timeStr: String? = null) {
        val owner = _uiState.value.session?.username ?: return
        val task = _uiState.value.planner.tasks.find { it.id == taskId } ?: return
        viewModelScope.launch {
            repo.upsertTask(
                owner,
                task.copy(dueDate = isoDate, dueTime = timeStr ?: task.dueTime, reminded = false),
                prepend = false
            )
            val display = if (timeStr != null) "ساعت $timeStr" else JalaliCalendar.formatDisplayDate(
                isoDate,
                _uiState.value.planner.settings.calendarType
            )
            showToast("زمان وظیفه به $display تغییر یافت")
        }
    }

    fun updateTaskFilters(transform: (TaskFilterState) -> TaskFilterState) {
        _uiState.update { it.copy(taskFilters = transform(it.taskFilters)) }
    }

    // ---------- PROJECTS, CATEGORIES, NOTES ----------
    fun openProjectModal(projectId: String? = null) {
        val proj = projectId?.let { id -> _uiState.value.planner.projects.find { it.id == id } }
        _uiState.update { it.copy(editingProject = proj, showProjectModal = true) }
    }

    fun closeProjectModal() {
        _uiState.update { it.copy(showProjectModal = false, editingProject = null) }
    }

    fun saveProject(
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
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            showToast("نام پروژه را وارد کنید")
            return
        }
        val owner = _uiState.value.session?.username ?: return
        val members = membersRaw.split('،', ',').map { it.trim() }.filter { it.isNotEmpty() }
        val payload = ProjectItem(
            id = existingId ?: "proj_${System.currentTimeMillis()}",
            name = cleanName,
            description = description.trim(),
            startDate = startDate.ifBlank { JalaliCalendar.todayIso() },
            endDate = endDate.ifBlank { JalaliCalendar.addDaysIso(JalaliCalendar.todayIso(), 14) },
            manager = manager.trim().ifBlank { "خودم" },
            members = members,
            priority = priority,
            status = status,
            budget = budget.trim()
        )
        viewModelScope.launch {
            repo.upsertProject(owner, payload)
            closeProjectModal()
            showToast("پروژه ذخیره شد")
        }
    }

    fun requestDeleteProject(project: ProjectItem) {
        _uiState.update { it.copy(deleteProjectConfirm = project) }
    }

    fun dismissDeleteProject() {
        _uiState.update { it.copy(deleteProjectConfirm = null) }
    }

    fun confirmDeleteProject() {
        val owner = _uiState.value.session?.username ?: return
        val proj = _uiState.value.deleteProjectConfirm ?: return
        viewModelScope.launch {
            repo.deleteProject(owner, proj.id)
            if (_uiState.value.planner.selectedProjectId == proj.id) {
                repo.updateWorkspaceMeta(owner, clearSelectedProject = true)
            }
            _uiState.update { it.copy(deleteProjectConfirm = null) }
            showToast("پروژه حذف شد")
        }
    }

    fun addCategory(name: String, icon: String, colorHex: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch {
            repo.upsertCategory(
                owner,
                CategoryItem(
                    id = "cat_${System.currentTimeMillis()}",
                    name = clean,
                    icon = icon.trim().ifBlank { "📌" },
                    color = colorHex
                )
            )
            showToast("دسته‌بندی اضافه شد")
        }
    }

    fun updateNoteSearch(q: String) {
        _uiState.update { it.copy(noteSearch = q) }
    }

    fun addNote(title: String, content: String, type: String, projectId: String) {
        val clean = title.trim()
        if (clean.isBlank()) return
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch {
            repo.upsertNote(
                owner,
                NoteItem(
                    id = "n_${System.currentTimeMillis()}",
                    title = clean,
                    content = content.trim(),
                    type = type,
                    linkedProjectId = projectId,
                    createdAt = JalaliCalendar.todayIso()
                )
            )
            showToast("یادداشت ذخیره شد")
        }
    }

    fun convertNoteToTask(note: NoteItem) {
        val today = JalaliCalendar.todayIso()
        openTaskModal(
            taskId = null,
            preset = TaskItem(
                id = "",
                title = note.title,
                description = note.content,
                projectId = note.linkedProjectId,
                startDate = today,
                dueDate = today,
                dueTime = "18:00"
            )
        )
    }

    fun deleteNote(noteId: String) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch { repo.deleteNote(owner, noteId) }
    }

    // ---------- NOTIFICATIONS & CONFLICTS ----------
    fun openNotifModal() {
        _uiState.update { it.copy(showNotifModal = true) }
    }

    fun closeNotifModal() {
        _uiState.update { it.copy(showNotifModal = false) }
    }

    fun computeSmartNotifications(planner: PlannerState): List<SmartNotification> {
        val today = JalaliCalendar.todayIso()
        val tomorrow = JalaliCalendar.addDaysIso(today, 1)
        val active = planner.tasks.filter { !it.archived }
        val overdue = active.filter { it.status != "done" && it.dueDate.isNotBlank() && it.dueDate < today }
        val urgent = active.filter { it.status != "done" && it.priority == "urgent" }
        val todayTasks = active.filter { it.dueDate == today }
        val tomorrowTasks = active.filter { it.dueDate == tomorrow }
        val doneCount = active.count { it.status == "done" }
        val pct = if (active.isNotEmpty()) (doneCount * 100) / active.size else 0

        val list = mutableListOf<SmartNotification>()
        if (overdue.isNotEmpty()) {
            list.add(
                SmartNotification(
                    "danger",
                    "هشدار ${overdue.size} وظیفه عقب‌افتاده",
                    overdue.joinToString("، ") { it.title }
                )
            )
        }
        if (urgent.isNotEmpty()) {
            list.add(
                SmartNotification(
                    "warn",
                    "${urgent.size} وظیفه فوری در انتظار اقدام",
                    urgent.joinToString("، ") { it.title }
                )
            )
        }
        list.add(
            SmartNotification(
                "info",
                "خلاصه ابتدای روز",
                "امروز ${todayTasks.size} وظیفه دارید (${todayTasks.count { it.status == "done" }} تکمیل‌شده)."
            )
        )
        list.add(
            SmartNotification(
                "info",
                "گزارش برنامه فردا",
                if (tomorrowTasks.isNotEmpty()) "فردا ${tomorrowTasks.size} وظیفه برنامه‌ریزی شده است."
                else "برای فردا هنوز وظیفه‌ای ثبت نشده است."
            )
        )
        list.add(
            SmartNotification(
                "success",
                "گزارش عملکرد پایان روز",
                "کل پیشرفت شما: $pct% ($doneCount از ${active.size})."
            )
        )
        return list
    }

    fun findScheduleConflicts(tasks: List<TaskItem>, calendarType: String): List<String> {
        val conflicts = mutableListOf<String>()
        val active = tasks.filter { !it.archived && it.status != "done" && it.dueDate.isNotBlank() && it.dueTime.isNotBlank() }
        for (i in active.indices) {
            for (j in i + 1 until active.size) {
                if (active[i].dueDate == active[j].dueDate) {
                    val p1 = active[i].dueTime.split(":").mapNotNull { it.toIntOrNull() }
                    val p2 = active[j].dueTime.split(":").mapNotNull { it.toIntOrNull() }
                    if (p1.size >= 2 && p2.size >= 2) {
                        val s1 = p1[0] * 60 + p1[1]
                        val e1 = s1 + active[i].durationMin.coerceAtLeast(30)
                        val s2 = p2[0] * 60 + p2[1]
                        val e2 = s2 + active[j].durationMin.coerceAtLeast(30)
                        if (s1 < e2 && s2 < e1) {
                            val d = JalaliCalendar.formatDisplayDate(active[i].dueDate, calendarType)
                            conflicts.add("$d: تداخل «${active[i].title}» (${active[i].dueTime}) با «${active[j].title}» (${active[j].dueTime})")
                        }
                    }
                }
            }
        }
        return conflicts
    }

    // ---------- AI ASSISTANT (OPENROUTER + LOCAL ENGINE) ----------
    fun runAiAction(mode: String, customText: String = "") {
        val state = _uiState.value
        val owner = state.session?.username ?: return
        val planner = state.planner
        val today = JalaliCalendar.todayIso()
        val active = planner.tasks.filter { !it.archived }

        // 1. Natural language task creation detection
        if (mode == "custom" && (
                customText.contains("ثبت") || customText.contains("اضافه") ||
                    customText.contains("جلسه") || customText.contains("بذار") ||
                    customText.contains("یادآور")
                )
        ) {
            val match = Regex("(\\d{1,2})[:.]?(\\d{2})?").find(customText)
            val isTomorrow = customText.contains("فردا")
            val isUrgent = customText.contains("فوری") || customText.contains("مهم")
            val hh = match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceAtMost(23)?.let {
                String.format(Locale.US, "%02d", it)
            } ?: "10"
            val mm = match?.groupValues?.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "00"
            val targetDate = if (isTomorrow) JalaliCalendar.addDaysIso(today, 1) else today
            val newTask = TaskItem(
                id = "t_${System.currentTimeMillis()}",
                title = customText.take(60),
                description = "ایجادشده توسط دستیار هوشمند از متن کاربر",
                categoryId = if (customText.contains("جلسه")) "meetings" else "work",
                startDate = targetDate,
                dueDate = targetDate,
                dueTime = "$hh:$mm",
                durationMin = if (customText.contains("ساعت")) 60 else 45,
                priority = if (isUrgent) "urgent" else "high",
                status = "todo",
                kanbanCol = "todo",
                subtasks = listOf(SubTask("s_ai_1", "آماده‌سازی پیش‌نیازها", false))
            )
            viewModelScope.launch {
                repo.upsertTask(owner, newTask, prepend = true)
                val out = "✅ وظیفه ساختاریافته با موفقیت ثبت شد:\n" +
                    "• عنوان: ${newTask.title}\n" +
                    "• تاریخ: ${JalaliCalendar.formatDisplayDate(newTask.dueDate, planner.settings.calendarType)} ساعت ${newTask.dueTime}\n" +
                    "• اولویت: ${TaskLabelUtils.priorityLabel(newTask.priority)}\n" +
                    "• زمان تخمینی: ${newTask.durationMin} دقیقه"
                _uiState.update { it.copy(aiOutput = out, isAiLoading = false) }
                showToast("وظیفه توسط دستیار ثبت شد")
            }
            return
        }

        _uiState.update { it.copy(isAiLoading = true, aiOutput = "در حال تحلیل هوشمند...") }

        viewModelScope.launch {
            val orKey = planner.settings.openRouterKey.trim()
            if (orKey.isNotEmpty()) {
                val summary = active.take(15).joinToString("\n") {
                    "${it.title} | ${it.dueDate} ${it.dueTime} | ${it.priority} | ${it.status}"
                }
                val prompt = when (mode) {
                    "daily_plan" -> "بر اساس این وظایف برنامه بهینه امروز را بچین:\n$summary"
                    "breakdown" -> "بزرگ‌ترین وظیفه را به ۴ زیرکار کوچک با زمان تخمینی تقسیم کن:\n$summary"
                    "overdue" -> "وظایف عقب‌افتاده را تحلیل کن و پیشنهاد بده کدام به روز دیگری منتقل شود:\n$summary"
                    "conflicts" -> "تداخل‌های زمانی را پیدا کن:\n$summary"
                    "weekly_plan" -> "یک برنامه هفتگی متعادل پیشنهاد بده:\n$summary"
                    "report" -> "گزارش عملکرد روزانه و هفتگی خلاصه بنویس:\n$summary"
                    else -> "$customText\nوظایف فعلی:\n$summary"
                }
                val liveRes = OpenRouterClient.complete(orKey, planner.settings.openRouterModel, prompt)
                if (liveRes.isSuccess) {
                    _uiState.update { it.copy(aiOutput = liveRes.getOrDefault(""), isAiLoading = false) }
                    return@launch
                }
            }

            // Smart Local AI Fallback
            val pending = active.filter { it.status != "done" }
            val overdue = pending.filter { it.dueDate.isNotBlank() && it.dueDate < today }
            val urgent = pending.filter { it.priority == "urgent" || it.priority == "high" }
            val conflicts = findScheduleConflicts(planner.tasks, planner.settings.calendarType)
            val prefix = if (orKey.isNotEmpty()) "خطا در اتصال به OpenRouter؛ نمایش تحلیل هوشمند محلی:\n\n" else ""

            val result = when (mode) {
                "daily_plan" -> {
                    val rank = mapOf("urgent" to 0, "high" to 1, "medium" to 2, "low" to 3)
                    val sorted = pending.sortedBy { rank[it.priority] ?: 2 }
                    "📅 برنامه پیشنهادی امروز بر اساس ماتریس اولویت:\n" +
                        sorted.take(5).mapIndexed { i, t ->
                            "${i + 1}. ${t.title} — ساعت ${t.dueTime} (${t.durationMin} دقیقه | ${TaskLabelUtils.priorityLabel(t.priority)})"
                        }.joinToString("\n")
                }

                "breakdown" -> {
                    val big = pending.maxByOrNull { it.durationMin }
                    if (big != null) {
                        val newSubs = listOf(
                            SubTask("ai1", "تعریف دقیق خروجی و جمع‌آوری منابع", false),
                            SubTask("ai2", "اجرای بخش اصلی (۵۰% اول)", false),
                            SubTask("ai3", "بازبینی کیفیت و رفع اشکالات", false)
                        )
                        repo.upsertTask(owner, big.copy(subtasks = newSubs), prepend = false)
                        "🧩 وظیفه «${big.title}» به ۳ زیرکار تقسیم و در پرونده وظیفه ذخیره شد:\n" +
                            "• تعریف خروجی (۱۵ دقیقه)\n" +
                            "• اجرای بخش اصلی (${(big.durationMin * 0.6f).toInt()} دقیقه)\n" +
                            "• بازبینی نهایی (۱۵ دقیقه)"
                    } else {
                        "وظیفه بازی برای تقسیم وجود ندارد."
                    }
                }

                "overdue" -> {
                    if (overdue.isNotEmpty()) {
                        "⚠️ ${overdue.size} وظیفه عقب‌افتاده شناسایی شد:\n" +
                            overdue.joinToString("\n") { t ->
                                val d = JalaliCalendar.formatDisplayDate(t.dueDate, planner.settings.calendarType)
                                val sug = if (t.priority == "urgent") "انجام فوری امروز" else "انتقال به فردا ساعت ۱۰:۰۰"
                                "• ${t.title} (موعد: $d) ← پیشنهاد: $sug"
                            }
                    } else {
                        "✅ هیچ وظیفه عقب‌افتاده‌ای ندارید!"
                    }
                }

                "conflicts" -> {
                    if (conflicts.isNotEmpty()) {
                        "⚡ تداخل‌های زمانی شناسایی‌شده:\n" + conflicts.joinToString("\n") { "• $it" }
                    } else {
                        "✅ هیچ تداخل زمانی بین برنامه‌های شما وجود ندارد."
                    }
                }

                "weekly_plan" -> {
                    "🗓️ پیشنهاد برنامه هفتگی:\n" +
                        "• شنبه تا دوشنبه: تمرکز روی پروژه‌های فوری و صنعتی (${urgent.size} مورد)\n" +
                        "• سه‌شنبه و چهارشنبه: پیگیری جلسات و تکمیل وظایف متوسط\n" +
                        "• پنج‌شنبه: مرور گزارش عملکرد و پاک‌سازی کارهای باقی‌مانده"
                }

                else -> {
                    val doneCount = active.count { it.status == "done" }
                    val topTitle = urgent.firstOrNull()?.let { "«${it.title}»" } ?: "کارهای با اولویت بالا"
                    "📊 گزارش تحلیل هوشمند:\n" +
                        "• کل وظایف فعال: ${active.size}\n" +
                        "• تکمیل‌شده: $doneCount\n" +
                        "• مهم و فوری: ${urgent.size}\n" +
                        "• توصیه: ابتدا $topTitle را تکمیل کنید."
                }
            }
            _uiState.update { it.copy(aiOutput = prefix + result, isAiLoading = false) }
        }
    }

    // ---------- SETTINGS, EXPORTS & BACKUP ----------
    fun saveSettings(updated: AppSettings) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch {
            repo.updateWorkspaceMeta(owner, settings = updated)
            showToast("تنظیمات با موفقیت ذخیره و اعمال شد")
        }
    }

    fun exportIcs() {
        ExportUtils.exportGoogleCalIcs(getApplication(), _uiState.value.planner.tasks)
        showToast("فایل تقویم برای ایمپورت در Google Calendar آماده شد")
    }

    fun exportCsv() {
        ExportUtils.exportExcelCsv(getApplication(), _uiState.value.planner.tasks)
        showToast("فایل اکسل (CSV فارسی) آماده شد")
    }

    fun exportPdf(projectId: String? = null) {
        val planner = _uiState.value.planner
        val proj = projectId?.let { id -> planner.projects.find { it.id == id } }
        ExportUtils.exportReportPdf(
            context = getApplication(),
            project = proj,
            tasks = planner.tasks,
            userName = planner.settings.userName,
            calendarType = planner.settings.calendarType
        )
        showToast("فایل PDF گزارش آماده شد")
    }

    fun backupJson() {
        val jsonStr = repo.exportBackupJson(_uiState.value.planner)
        ExportUtils.exportBackupJson(getApplication(), jsonStr)
        showToast("فایل پشتیبان آماده شد")
    }

    fun restoreJsonFromUri(uri: Uri) {
        val owner = _uiState.value.session?.username ?: return
        viewModelScope.launch {
            val content = runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                }
            }.getOrNull()
            if (content.isNullOrBlank()) {
                showToast("فایل پشتیبان معتبر نیست")
                return@launch
            }
            val parsed = repo.parseBackupJson(content)
            parsed.onSuccess { restored ->
                repo.replaceWorkspace(owner, restored)
                showToast("اطلاعات با موفقیت بازیابی شد")
            }.onFailure {
                showToast("فایل پشتیبان معتبر نیست")
            }
        }
    }

    fun copyPickedAttachment(uri: Uri): TaskAttachment? {
        return ExportUtils.copyPickedAttachment(getApplication(), uri)
    }
}
