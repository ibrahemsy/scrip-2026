package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.ProjectJsonCodec
import com.example.model.WhiteboardProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "whiteboard_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceText: String,
    val summary: String,
    val boardThemeId: String,
    val fontStyleId: String,
    val showHand: Boolean,
    val enableVoice: Boolean,
    val scenesJson: String,
    val updatedAtMillis: Long,
)

fun ProjectEntity.toDomain(): WhiteboardProject = WhiteboardProject(
    id = id,
    title = title,
    sourceText = sourceText,
    summary = summary,
    boardTheme = BoardTheme.fromId(boardThemeId),
    fontStyle = BoardFontStyle.fromId(fontStyleId),
    showHand = showHand,
    enableVoice = enableVoice,
    scenes = ProjectJsonCodec.decodeScenes(scenesJson),
    updatedAtMillis = updatedAtMillis,
)

fun WhiteboardProject.toEntity(): ProjectEntity = ProjectEntity(
    id = id,
    title = title,
    sourceText = sourceText,
    summary = summary,
    boardThemeId = boardTheme.id,
    fontStyleId = fontStyle.id,
    showHand = showHand,
    enableVoice = enableVoice,
    scenesJson = ProjectJsonCodec.encodeScenes(scenes),
    updatedAtMillis = updatedAtMillis,
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM whiteboard_projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM whiteboard_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [ProjectEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "qalam_scribe.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class ProjectRepository(context: Context) {
    private val dao = AppDatabase.getInstance(context).projectDao()

    val projects: Flow<List<WhiteboardProject>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun saveProject(project: WhiteboardProject) {
        dao.upsert(project.copy(updatedAtMillis = System.currentTimeMillis()).toEntity())
    }

    suspend fun deleteProject(id: String) {
        dao.deleteById(id)
    }
}
