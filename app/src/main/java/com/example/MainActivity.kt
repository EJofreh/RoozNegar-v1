package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.dialogs.AuthDialog
import com.example.ui.dialogs.ConfirmDeleteProjectDialog
import com.example.ui.dialogs.NotificationsCenterDialog
import com.example.ui.dialogs.PinOverlayDialog
import com.example.ui.dialogs.ProjectEditDialog
import com.example.ui.dialogs.TaskEditDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.LocalRuznegarPalette
import com.example.ui.theme.RuznegarTheme
import com.example.util.JalaliCalendar.toFa
import com.example.viewmodel.RuznegarUiState
import com.example.viewmodel.RuznegarViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: RuznegarViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            RuznegarTheme(settings = uiState.planner.settings) {
                RuznegarAppShell(uiState = uiState, vm = vm)
            }
        }
    }
}

private data class NavTabItem(
    val key: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavTabItem("home", "خانه", Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem("tasks", "وظایف", Icons.Filled.CheckBox, Icons.Outlined.CheckBox),
    NavTabItem("calendar", "تقویم", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavTabItem("projects", "پروژه‌ها", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy),
    NavTabItem("profile", "پروفایل", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
private fun RuznegarAppShell(
    uiState: RuznegarUiState,
    vm: RuznegarViewModel
) {
    val palette = LocalRuznegarPalette.current
    val activeTab = uiState.planner.activeTab.ifBlank { "home" }

    // Back handler on secondary tabs returns to home
    if (activeTab != "home") {
        BackHandler {
            vm.switchTab("home")
        }
    }

    // Auto-dismiss toast after 2.8s
    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(2800)
            vm.clearToast()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            containerColor = palette.bg,
            contentWindowInsets = WindowInsets.navigationBars,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { vm.openTaskModal(null, null) },
                    containerColor = palette.primary,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.testTag("fab_add_task")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "ثبت سریع وظیفه")
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = palette.surface,
                        tonalElevation = 2.dp
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = activeTab == item.key
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.switchTab(item.key) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.primary,
                                    selectedTextColor = palette.primary,
                                    indicatorColor = palette.primarySoft,
                                    unselectedIconColor = palette.muted,
                                    unselectedTextColor = palette.muted
                                ),
                                modifier = Modifier.testTag("nav_tab_${item.key}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = palette.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(16.dp))
                        NAV_ITEMS.forEach { item ->
                            val selected = activeTab == item.key
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.switchTab(item.key) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, fontSize = 11.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.primary,
                                    selectedTextColor = palette.primary,
                                    indicatorColor = palette.primarySoft,
                                    unselectedIconColor = palette.muted,
                                    unselectedTextColor = palette.muted
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 1080.dp)
                            .fillMaxSize()
                    ) {
                        // Top Header
                        TopHeaderBar(
                            liveClock = uiState.liveClock,
                            headerDateLine = uiState.headerDateLine,
                            isOnline = uiState.isOnline,
                            notifCount = uiState.notifications.size,
                            onNotifClick = { vm.openNotifModal() }
                        )

                        // Active Screen Content
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (activeTab) {
                                "tasks" -> TasksScreen(
                                    planner = uiState.planner,
                                    filters = uiState.taskFilters,
                                    aiOutput = uiState.aiOutput,
                                    isAiLoading = uiState.isAiLoading,
                                    onSetSubTab = vm::setTaskSubTab,
                                    onUpdateFilters = vm::updateTaskFilters,
                                    onToggleTaskDone = vm::toggleTaskDone,
                                    onToggleSubtask = vm::toggleSubtask,
                                    onOpenTaskModal = { id -> vm.openTaskModal(id, null) },
                                    onDuplicateTask = vm::duplicateTask,
                                    onMoveTaskTomorrow = vm::moveTaskTomorrow,
                                    onArchiveTask = vm::archiveTask,
                                    onDeleteTask = vm::deleteTask,
                                    onMoveKanbanCol = vm::moveTaskToKanbanColumn,
                                    onRunAiAction = vm::runAiAction,
                                    onOpenProfileTab = { vm.switchTab("profile") }
                                )

                                "calendar" -> CalendarScreen(
                                    planner = uiState.planner,
                                    conflicts = vm.findScheduleConflicts(
                                        uiState.planner.tasks,
                                        uiState.planner.settings.calendarType
                                    ),
                                    onSetCalendarView = vm::setCalendarView,
                                    onSelectDate = vm::selectCalendarDate,
                                    onShiftMonth = vm::shiftCalendarMonth,
                                    onMoveAllOverdue = vm::moveAllOverdueToTomorrow,
                                    onExportIcs = vm::exportIcs,
                                    onOpenTaskModal = vm::openTaskModal
                                )

                                "projects" -> ProjectsScreen(
                                    planner = uiState.planner,
                                    noteSearch = uiState.noteSearch,
                                    onSetSubTab = vm::setProjectSubTab,
                                    onOpenProjectDetail = vm::openProjectDetail,
                                    onOpenProjectModal = vm::openProjectModal,
                                    onRequestDeleteProject = vm::requestDeleteProject,
                                    onOpenTaskModal = vm::openTaskModal,
                                    onToggleTaskDone = vm::toggleTaskDone,
                                    onAddCategory = vm::addCategory,
                                    onUpdateNoteSearch = vm::updateNoteSearch,
                                    onAddNote = vm::addNote,
                                    onConvertNoteToTask = vm::convertNoteToTask,
                                    onDeleteNote = vm::deleteNote,
                                    onExportCsv = vm::exportCsv,
                                    onExportPdf = vm::exportPdf
                                )

                                "profile" -> ProfileScreen(
                                    settings = uiState.planner.settings,
                                    session = uiState.session,
                                    onOpenAuthRegister = { vm.openAuthDialog("register") },
                                    onLogout = vm::logout,
                                    onSaveSettings = vm::saveSettings,
                                    onBackupJson = vm::backupJson,
                                    onRestoreJsonUri = vm::restoreJsonFromUri,
                                    onShowToast = vm::showToast
                                )

                                else -> HomeScreen(
                                    planner = uiState.planner,
                                    onToggleTaskDone = vm::toggleTaskDone,
                                    onQuickAddTask = vm::quickAddTask,
                                    onMoveTaskTomorrow = vm::moveTaskTomorrow,
                                    onSwitchTab = vm::switchTab,
                                    onOpenProjectDetail = { pid -> vm.openProjectDetail(pid) },
                                    onSelectCalendarDate = vm::selectCalendarDate
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Alarm Banner
        AnimatedVisibility(
            visible = uiState.activeAlarm != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            uiState.activeAlarm?.let { (alarmTitle, alarmSub) ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("⏰", fontSize = 20.sp)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(alarmTitle, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF451A03))
                                Text(alarmSub, fontSize = 11.sp, color = Color(0xFF78350F))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFD97706))
                                .clickable { vm.dismissAlarm() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("باشه", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Toast Banner
        AnimatedVisibility(
            visible = uiState.toastMessage != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            uiState.toastMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0F172A),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    // Dialogs & Modals
    if (uiState.showAuthDialog) {
        AuthDialog(
            initialTab = uiState.authInitialTab,
            authError = uiState.authError,
            canDismiss = uiState.session != null,
            onDismiss = vm::closeAuthDialogIfLoggedIn,
            onLogin = vm::login,
            onDemoLogin = vm::loginDemo,
            onRegister = vm::register
        )
    }

    if (uiState.isPinLocked && !uiState.showAuthDialog) {
        PinOverlayDialog(
            pinError = uiState.pinError,
            onUnlock = vm::unlockPin
        )
    }

    if (uiState.showTaskModal) {
        TaskEditDialog(
            planner = uiState.planner,
            editingTask = uiState.editingTask,
            preset = uiState.taskPreset,
            onCopyAttachment = vm::copyPickedAttachment,
            onDismiss = vm::closeTaskModal,
            onSave = vm::saveTask
        )
    }

    if (uiState.showProjectModal) {
        ProjectEditDialog(
            editingProject = uiState.editingProject,
            calendarType = uiState.planner.settings.calendarType,
            onDismiss = vm::closeProjectModal,
            onSave = vm::saveProject
        )
    }

    if (uiState.showNotifModal) {
        NotificationsCenterDialog(
            notifications = uiState.notifications,
            onDismiss = vm::closeNotifModal
        )
    }

    uiState.deleteProjectConfirm?.let { proj ->
        ConfirmDeleteProjectDialog(
            project = proj,
            onCancel = vm::dismissDeleteProject,
            onConfirm = vm::confirmDeleteProject
        )
    }
}

@Composable
private fun TopHeaderBar(
    liveClock: String,
    headerDateLine: String,
    isOnline: Boolean,
    notifCount: Int,
    onNotifClick: () -> Unit
) {
    val palette = LocalRuznegarPalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ruznegar_logo),
                        contentDescription = "روزنگار",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "روزنگار",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.text
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isOnline) Color(0xFFD1FAE5) else Color(0xFFFEF3C7))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isOnline) "آنلاین • ذخیره خودکار" else "آفلاین • ذخیره محلی فعال",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isOnline) Color(0xFF047857) else Color(0xFF92400E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surface2)
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = liveClock,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.text
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .clickable(onClick = onNotifClick)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("notif_bell_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "اعلان‌ها",
                            tint = palette.text,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = notifCount.toFa(),
                                fontSize = 10.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (headerDateLine.isNotBlank()) {
                Text(
                    text = headerDateLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
