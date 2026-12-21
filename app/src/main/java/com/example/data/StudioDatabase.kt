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
import com.example.model.AppLanguage
import com.example.model.AspectRatioPreset
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.HandStyle
import com.example.model.StudioJsonCodec
import com.example.model.StudioProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "studio_projects")
data class StudioProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val languageCode: String,
    val aspectRatioId: String,
    val boardThemeId: String,
    val fontStyleId: String,
    val handStyleId: String,
    val enableVoice: Boolean,
    val musicPath: String,
    val musicVolume: Float,
    val scenesJson: String,
    val updatedAtMillis: Long,
)

fun StudioProjectEntity.toDomain(): StudioProject = StudioProject(
    id = id,
    title = title,
    description = description,
    language = AppLanguage.fromCode(languageCode),
    aspectRatio = AspectRatioPreset.fromId(aspectRatioId),
    boardTheme = BoardTheme.fromId(boardThemeId),
    fontStyle = BoardFontStyle.fromId(fontStyleId),
    handStyle = HandStyle.fromId(handStyleId),
    enableVoice = enableVoice,
    musicPath = musicPath,
    musicVolume = musicVolume,
    scenes = StudioJsonCodec.decodeScenes(scenesJson),
    updatedAtMillis = updatedAtMillis,
)

fun StudioProject.toEntity(): StudioProjectEntity = StudioProjectEntity(
    id = id,
    title = title,
    description = description,
    languageCode = language.code,
    aspectRatioId = aspectRatio.id,
    boardThemeId = boardTheme.id,
    fontStyleId = fontStyle.id,
    handStyleId = handStyle.id,
    enableVoice = enableVoice,
    musicPath = musicPath,
    musicVolume = musicVolume,
    scenesJson = StudioJsonCodec.encodeScenes(scenes),
    updatedAtMillis = updatedAtMillis,
)

@Dao
interface StudioProjectDao {
    @Query("SELECT * FROM studio_projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<StudioProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StudioProjectEntity)

    @Query("DELETE FROM studio_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [StudioProjectEntity::class], version = 1, exportSchema = false)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun studioProjectDao(): StudioProjectDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "academiyat_studio.db",
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class StudioRepository(context: Context) {
    private val dao = StudioDatabase.getInstance(context).studioProjectDao()

    val projects: Flow<List<StudioProject>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun save(project: StudioProject) {
        dao.upsert(project.copy(updatedAtMillis = System.currentTimeMillis()).toEntity())
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }
}
