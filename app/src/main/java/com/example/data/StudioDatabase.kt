package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.AppLanguage
import com.example.model.AspectRatioPreset
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.HandStyle
import com.example.model.StudioJsonCodec
import com.example.model.StudioProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

@Entity(tableName = "studio_projects")
data class StudioProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val domainId: String = "general",
    val languageCode: String,
    val aspectRatioId: String,
    val boardThemeId: String,
    val fontStyleId: String,
    val handStyleId: String,
    val enableVoice: Boolean,
    val geminiVoiceName: String = "Kore",
    val musicPath: String,
    val musicVolume: Float,
    val scenesJson: String,
    val referencesJson: String = "[]",
    val quizJson: String = "[]",
    @ColumnInfo(defaultValue = "'{}'") val contentProfileJson: String = "{}",
    val updatedAtMillis: Long,
)

fun StudioProjectEntity.toDomain(): StudioProject = StudioProject(
    id = id,
    title = title,
    description = description,
    domain = com.example.model.StudioDomain.fromId(domainId),
    language = AppLanguage.fromCode(languageCode),
    aspectRatio = AspectRatioPreset.fromId(aspectRatioId),
    boardTheme = BoardTheme.fromId(boardThemeId),
    fontStyle = BoardFontStyle.fromId(fontStyleId),
    handStyle = HandStyle.fromId(handStyleId),
    enableVoice = enableVoice,
    geminiVoiceName = geminiVoiceName,
    musicPath = musicPath,
    musicVolume = musicVolume,
    scenes = StudioJsonCodec.decodeScenes(scenesJson),
    references = StudioJsonCodec.decodeReferences(referencesJson),
    quizQuestions = StudioJsonCodec.decodeQuiz(quizJson),
    contentProfile = StudioJsonCodec.decodeContentProfile(contentProfileJson),
    updatedAtMillis = updatedAtMillis,
)

fun StudioProject.toEntity(): StudioProjectEntity = StudioProjectEntity(
    id = id,
    title = title,
    description = description,
    domainId = domain.id,
    languageCode = language.code,
    aspectRatioId = aspectRatio.id,
    boardThemeId = boardTheme.id,
    fontStyleId = fontStyle.id,
    handStyleId = handStyle.id,
    enableVoice = enableVoice,
    geminiVoiceName = geminiVoiceName,
    musicPath = musicPath,
    musicVolume = musicVolume,
    scenesJson = StudioJsonCodec.encodeScenes(scenes),
    referencesJson = StudioJsonCodec.encodeReferences(references),
    quizJson = StudioJsonCodec.encodeQuiz(quizQuestions),
    contentProfileJson = StudioJsonCodec.encodeContentProfile(contentProfile),
    updatedAtMillis = updatedAtMillis,
)

@Dao
interface StudioProjectDao {
    @Query("SELECT * FROM studio_projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<StudioProjectEntity>>

    @Query("SELECT * FROM studio_projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StudioProjectEntity?

    @Query("SELECT COUNT(*) FROM studio_projects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StudioProjectEntity)

    @Query("DELETE FROM studio_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [StudioProjectEntity::class, MediaAssetEntity::class], version = 4, exportSchema = false)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun studioProjectDao(): StudioProjectDao
    abstract fun mediaAssetDao(): MediaAssetDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        /**
         * Adds multi-disciplinary domain, scientific references, and quiz columns safely
         * without dropping existing user projects.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "studio_projects", "domainId", "TEXT NOT NULL DEFAULT 'general'")
                addColumnIfMissing(db, "studio_projects", "referencesJson", "TEXT NOT NULL DEFAULT '[]'")
                addColumnIfMissing(db, "studio_projects", "quizJson", "TEXT NOT NULL DEFAULT '[]'")
            }
        }

        /**
         * Adds selected Gemini HD voice preset column safely without dropping existing data.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "studio_projects", "geminiVoiceName", "TEXT NOT NULL DEFAULT 'Kore'")
            }
        }

        /** Adds the offline-first media library without changing existing project rows. */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(
                    db,
                    "studio_projects",
                    "contentProfileJson",
                    "TEXT NOT NULL DEFAULT '{}'",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_assets` (
                        `id` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `storedFileName` TEXT NOT NULL,
                        `localPath` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `typeId` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `durationMs` INTEGER,
                        `width` INTEGER,
                        `height` INTEGER,
                        `tags` TEXT NOT NULL,
                        `collectionName` TEXT NOT NULL,
                        `licenseNote` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

        private fun addColumnIfMissing(
            db: SupportSQLiteDatabase,
            table: String,
            column: String,
            definition: String,
        ) {
            val exists = db.query("PRAGMA table_info(`$table`)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                var found = false
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && cursor.getString(nameIdx) == column) {
                        found = true
                        break
                    }
                }
                found
            }
            if (!exists) {
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $definition")
            }
        }

        fun getInstance(context: Context): StudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "academiyat_studio.db",
                ).addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class StudioRepository(private val context: Context) {
    private val dao = StudioDatabase.getInstance(context).studioProjectDao()

    val projects: Flow<List<StudioProject>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun save(project: StudioProject) {
        val stamped = project.copy(updatedAtMillis = System.currentTimeMillis())
        dao.upsert(stamped.toEntity())
        writeSafetySnapshot(stamped)
    }

    suspend fun getById(id: String): StudioProject? = dao.getById(id)?.toDomain()

    suspend fun projectCount(): Int = dao.count()

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }

    /**
     * Maintains a lightweight local JSON snapshot of the latest saved project so a project
     * can still be inspected or recovered if an external storage operation fails.
     */
    private suspend fun writeSafetySnapshot(project: StudioProject) {
        withContext(Dispatchers.IO) {
            try {
                val backupDir = File(context.applicationContext.filesDir, "backups").apply { mkdirs() }
                val safeId = project.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48).ifBlank { "project" }
                val file = File(backupDir, "$safeId.json")
                file.writeText(StudioJsonCodec.encodeProject(project), Charsets.UTF_8)
            } catch (_: Exception) {
                // Non-fatal: primary Room persistence already succeeded
            }
        }
    }
}
