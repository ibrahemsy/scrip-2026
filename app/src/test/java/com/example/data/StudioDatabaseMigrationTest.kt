package com.example.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudioDatabaseMigrationTest {

    @Test
    fun versionThreeProjectsSurviveMigrationAndMediaLibraryIsAvailable() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "studio-migration-test.db"
        context.deleteDatabase(databaseName)
        val databaseFile = context.getDatabasePath(databaseName)
        databaseFile.parentFile?.mkdirs()

        val legacy = SQLiteDatabase.openOrCreateDatabase(databaseFile, null)
        legacy.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `studio_projects` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `domainId` TEXT NOT NULL DEFAULT 'general',
                `languageCode` TEXT NOT NULL,
                `aspectRatioId` TEXT NOT NULL,
                `boardThemeId` TEXT NOT NULL,
                `fontStyleId` TEXT NOT NULL,
                `handStyleId` TEXT NOT NULL,
                `enableVoice` INTEGER NOT NULL,
                `geminiVoiceName` TEXT NOT NULL DEFAULT 'Kore',
                `musicPath` TEXT NOT NULL,
                `musicVolume` REAL NOT NULL,
                `scenesJson` TEXT NOT NULL,
                `referencesJson` TEXT NOT NULL DEFAULT '[]',
                `quizJson` TEXT NOT NULL DEFAULT '[]',
                `updatedAtMillis` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
        val values = ContentValues().apply {
            put("id", "legacy-project")
            put("title", "مشروع محفوظ قبل التحديث")
            put("description", "بيانات قديمة")
            put("domainId", "general")
            put("languageCode", "ar")
            put("aspectRatioId", "16_9")
            put("boardThemeId", "whiteboard")
            put("fontStyleId", "cairo")
            put("handStyleId", "marker")
            put("enableVoice", 1)
            put("geminiVoiceName", "Kore")
            put("musicPath", "")
            put("musicVolume", 0.25f)
            put("scenesJson", "[]")
            put("referencesJson", "[]")
            put("quizJson", "[]")
            put("updatedAtMillis", 123L)
        }
        legacy.insertOrThrow("studio_projects", null, values)
        legacy.version = 3
        legacy.close()

        val migrated = Room.databaseBuilder(
            context,
            StudioDatabase::class.java,
            databaseName,
        ).addMigrations(*StudioDatabase.ALL_MIGRATIONS).build()

        try {
            val preserved = migrated.studioProjectDao().getById("legacy-project")
            assertNotNull(preserved)
            assertEquals("مشروع محفوظ قبل التحديث", preserved?.title)
            assertEquals("{}", preserved?.contentProfileJson)

            val asset = MediaAssetEntity(
                id = "asset-1",
                displayName = "درس.mp4",
                storedFileName = "asset-1.mp4",
                localPath = File(context.filesDir, "media_library/video/asset-1.mp4").absolutePath,
                mimeType = "video/mp4",
                typeId = MediaAssetType.VIDEO.id,
                fileSizeBytes = 4096L,
                durationMs = 12000L,
                width = 1920,
                height = 1080,
                tags = "درس,تجربة",
                collectionName = "حملة العلوم",
                licenseNote = "تصوير المستخدم",
                createdAtMillis = 1000L,
                updatedAtMillis = 1000L,
            )
            migrated.mediaAssetDao().upsert(asset)
            assertEquals(asset, migrated.mediaAssetDao().getById("asset-1"))
        } finally {
            migrated.close()
            context.deleteDatabase(databaseName)
        }
    }
}
