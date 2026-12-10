package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RuznegarDao {
    // Users & Session
    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUser(username: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Query("SELECT * FROM session WHERE `key` = 1 LIMIT 1")
    fun observeSession(): Flow<SessionEntity?>

    @Query("SELECT * FROM session WHERE `key` = 1 LIMIT 1")
    suspend fun getSessionOnce(): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(session: SessionEntity)

    @Query("DELETE FROM session")
    suspend fun clearSession()

    // Workspace Settings
    @Query("SELECT * FROM workspace_settings WHERE ownerUsername = :owner LIMIT 1")
    fun observeSettings(owner: String): Flow<WorkspaceSettingsEntity?>

    @Query("SELECT * FROM workspace_settings WHERE ownerUsername = :owner LIMIT 1")
    suspend fun getSettingsOnce(owner: String): WorkspaceSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(entity: WorkspaceSettingsEntity)

    // Categories
    @Query("SELECT * FROM categories WHERE ownerUsername = :owner ORDER BY sortOrder ASC")
    fun observeCategories(owner: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE ownerUsername = :owner ORDER BY sortOrder ASC")
    suspend fun getCategoriesOnce(owner: String): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE ownerUsername = :owner")
    suspend fun deleteCategoriesForOwner(owner: String)

    // Projects
    @Query("SELECT * FROM projects WHERE ownerUsername = :owner ORDER BY sortOrder ASC")
    fun observeProjects(owner: String): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE ownerUsername = :owner ORDER BY sortOrder ASC")
    suspend fun getProjectsOnce(owner: String): List<ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjects(projects: List<ProjectEntity>)

    @Query("DELETE FROM projects WHERE ownerUsername = :owner AND id = :id")
    suspend fun deleteProject(owner: String, id: String)

    @Query("DELETE FROM projects WHERE ownerUsername = :owner")
    suspend fun deleteProjectsForOwner(owner: String)

    // Tasks
    @Query("SELECT * FROM tasks WHERE ownerUsername = :owner ORDER BY sortOrder DESC")
    fun observeTasks(owner: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE ownerUsername = :owner ORDER BY sortOrder DESC")
    suspend fun getTasksOnce(owner: String): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE ownerUsername = :owner AND id = :id")
    suspend fun deleteTask(owner: String, id: String)

    @Query("DELETE FROM tasks WHERE ownerUsername = :owner")
    suspend fun deleteTasksForOwner(owner: String)

    // Notes
    @Query("SELECT * FROM notes WHERE ownerUsername = :owner ORDER BY sortOrder DESC")
    fun observeNotes(owner: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE ownerUsername = :owner ORDER BY sortOrder DESC")
    suspend fun getNotesOnce(owner: String): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(notes: List<NoteEntity>)

    @Query("DELETE FROM notes WHERE ownerUsername = :owner AND id = :id")
    suspend fun deleteNote(owner: String, id: String)

    @Query("DELETE FROM notes WHERE ownerUsername = :owner")
    suspend fun deleteNotesForOwner(owner: String)
}
