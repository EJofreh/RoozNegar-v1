package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val username: String,
    val id: String,
    val name: String,
    val role: String,
    val passwordHash: String,
    val createdAt: String
)

@Entity(tableName = "session")
data class SessionEntity(
    @PrimaryKey val key: Int = 1,
    val username: String,
    val name: String,
    val role: String
)

@Entity(tableName = "workspace_settings")
data class WorkspaceSettingsEntity(
    @PrimaryKey val ownerUsername: String,
    val settingsJson: String,
    val activeTab: String,
    val taskSubTab: String,
    val projectSubTab: String,
    val selectedProjectId: String?,
    val calendarView: String,
    val calendarCursorIso: String
)

@Entity(tableName = "categories", primaryKeys = ["ownerUsername", "id"])
data class CategoryEntity(
    val ownerUsername: String,
    val id: String,
    val name: String,
    val color: String,
    val icon: String,
    val sortOrder: Int
)

@Entity(tableName = "projects", primaryKeys = ["ownerUsername", "id"])
data class ProjectEntity(
    val ownerUsername: String,
    val id: String,
    val name: String,
    val description: String,
    val startDate: String,
    val endDate: String,
    val manager: String,
    val membersJson: String,
    val priority: String,
    val status: String,
    val budget: String,
    val sortOrder: Int
)

@Entity(tableName = "tasks", primaryKeys = ["ownerUsername", "id"])
data class TaskEntity(
    val ownerUsername: String,
    val id: String,
    val title: String,
    val description: String,
    val categoryId: String,
    val projectId: String,
    val startDate: String,
    val dueDate: String,
    val dueTime: String,
    val durationMin: Int,
    val priority: String,
    val status: String,
    val kanbanCol: String,
    val progress: Int,
    val assignee: String,
    val attachmentsJson: String,
    val notes: String,
    val subtasksJson: String,
    val dependencyId: String,
    val repeat: String,
    val reminderMin: Int,
    val reminded: Boolean,
    val completedAt: String,
    val archived: Boolean,
    val sortOrder: Long
)

@Entity(tableName = "notes", primaryKeys = ["ownerUsername", "id"])
data class NoteEntity(
    val ownerUsername: String,
    val id: String,
    val title: String,
    val content: String,
    val type: String,
    val linkedTaskId: String,
    val linkedProjectId: String,
    val createdAt: String,
    val sortOrder: Long
)
