package com.example

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.audio.WavEncoder
import com.example.data.StudioDatabase
import com.example.export.PcmAudioProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhaseAIntegrityTest {

    @Test
    fun pcmAudioProcessor_parsesValidWavAndRejectsInvalid() {
        val rawShorts = ShortArray(240) { i -> (i * 50).toShort() }
        val rawBytes = ByteArray(rawShorts.size * 2)
        ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(rawShorts)
        val wavBytes = WavEncoder.pcm16ToWav(rawBytes, sampleRateHz = 24_000, channels = 1)

        val parsed = PcmAudioProcessor.parseWavPcm16(wavBytes)
        assertNotNull(parsed)
        assertEquals(24_000, parsed!!.sampleRateHz)
        assertEquals(1, parsed.channels)
        assertEquals(rawShorts.size, parsed.samples.size)
        assertEquals(rawShorts[100], parsed.samples[100])

        assertNull(PcmAudioProcessor.parseWavPcm16("NOT_A_WAV".toByteArray()))
    }

    @Test
    fun pcmAudioProcessor_downmixesStereoAndResamplesTo44100() {
        // 100 stereo frames at 22050 Hz -> ~200 mono frames at 44100 Hz
        val stereo = ShortArray(200) { idx -> if (idx % 2 == 0) 16384 else -8192 }
        val resampled = PcmAudioProcessor.toMonoResampled(
            samples = stereo,
            sourceRateHz = 22_050,
            channels = 2,
            targetRateHz = 44_100,
        )
        assertEquals(200, resampled.size)
        // Average of +0.5 and -0.25 is +0.125
        assertEquals(0.125f, resampled[100], 0.02f)
    }

    @Test
    fun pcmAudioProcessor_mixesVoiceAndMusicWithSoftLimiting() {
        val rate = 1000
        val voice = FloatArray(1000) { 0.85f }
        val music = FloatArray(500) { 0.8f }
        val mixed = PcmAudioProcessor.mixTimeline(
            totalDurationSec = 2.0f,
            clips = listOf(
                PcmAudioProcessor.PositionedTrack(
                    startTimeSec = 0.0f,
                    samples = voice,
                    volume = 1.0f,
                )
            ),
            musicSamples = music,
            musicVolume = 0.5f,
            sampleRateHz = rate,
        )
        assertEquals(2000, mixed.size)
        // During voiceover (t=0.5s), output is active and never overflows Short range
        val midVoice = mixed[500].toInt()
        assertTrue("Expected positive active signal during voiceover", midVoice > 15_000)
        // After voiceover ends (t=1.1s), looping music continues before end fade
        val duringMusicOnly = abs(mixed[1100].toInt())
        assertTrue("Expected looping music after voiceover ends", duringMusicOnly > 5_000)
        // Soft clipping ensures no wraparound across the entire buffer
        assertFalse(mixed.any { it.toInt() < -32767 })
    }

    @Test
    fun pcmAudioProcessor_startsMixingAtTrimmedSourceOffset() {
        val source = FloatArray(100) { it / 100f }
        val mixed = PcmAudioProcessor.mixTimeline(
            totalDurationSec = 0.1f,
            clips = listOf(
                PcmAudioProcessor.PositionedTrack(
                    startTimeSec = 0f,
                    samples = source,
                    volume = 1f,
                    maxDurationSec = 0.02f,
                    sourceStartSec = 0.05f,
                )
            ),
            sampleRateHz = 1000,
        )

        assertEquals(100, mixed.size)
        // At 10 ms, the trimmed source should contribute sample 60 (not sample 10).
        assertTrue("Expected the mixer to start from the trimmed source position", mixed[10].toInt() > 15_000)
        // The clip duration is still limited to 20 ms.
        assertEquals(0, mixed[25].toInt())
    }

    @Test
    fun pcmAudioProcessor_computesNormalizedWaveformPeaks() {
        val samples = ShortArray(400) { i ->
            when {
                i < 100 -> 1000
                i < 200 -> 20000
                i < 300 -> 10000
                else -> 500
            }
        }
        val peaks = PcmAudioProcessor.computeWaveformPeaks(samples, bucketCount = 4)
        assertEquals(4, peaks.size)
        assertEquals(1.0f, peaks[1], 0.01f)
        assertEquals(0.5f, peaks[2], 0.02f)
        assertTrue(peaks[0] < peaks[2])
    }

    @Test
    fun studioDatabase_migrationsPreserveExistingUserProjects() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `studio_projects` (
                                `id` TEXT NOT NULL,
                                `title` TEXT NOT NULL,
                                `description` TEXT NOT NULL,
                                `languageCode` TEXT NOT NULL,
                                `aspectRatioId` TEXT NOT NULL,
                                `boardThemeId` TEXT NOT NULL,
                                `fontStyleId` TEXT NOT NULL,
                                `handStyleId` TEXT NOT NULL,
                                `enableVoice` INTEGER NOT NULL,
                                `musicPath` TEXT NOT NULL,
                                `musicVolume` REAL NOT NULL,
                                `scenesJson` TEXT NOT NULL,
                                `updatedAtMillis` INTEGER NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val db = helper.writableDatabase
        // Insert an existing v1 user project
        val values = ContentValues().apply {
            put("id", "user_proj_1")
            put("title", "درس الفيزياء المحفوظ")
            put("description", "وصف مهم لا يجب فقدانه")
            put("languageCode", "ar")
            put("aspectRatioId", "9_16")
            put("boardThemeId", "whiteboard")
            put("fontStyleId", "cairo")
            put("handStyleId", "marker")
            put("enableVoice", 1)
            put("musicPath", "")
            put("musicVolume", 0.25f)
            put("scenesJson", "[]")
            put("updatedAtMillis", 123456789L)
        }
        db.insert("studio_projects", SQLiteDatabase.CONFLICT_REPLACE, values)

        // Run both real migrations in sequence (1 -> 2 -> 3)
        StudioDatabase.MIGRATION_1_2.migrate(db)
        StudioDatabase.MIGRATION_2_3.migrate(db)
        // Verify idempotency (running again must not throw)
        StudioDatabase.MIGRATION_1_2.migrate(db)
        StudioDatabase.MIGRATION_2_3.migrate(db)

        db.query("SELECT id, title, aspectRatioId, domainId, referencesJson, quizJson, geminiVoiceName FROM studio_projects WHERE id = 'user_proj_1'").use { cursor ->
            assertTrue("Existing v1 project must be preserved after migrations", cursor.moveToFirst())
            assertEquals("user_proj_1", cursor.getString(0))
            assertEquals("درس الفيزياء المحفوظ", cursor.getString(1))
            assertEquals("9_16", cursor.getString(2))
            assertEquals("general", cursor.getString(3))
            assertEquals("[]", cursor.getString(4))
            assertEquals("[]", cursor.getString(5))
            assertEquals("Kore", cursor.getString(6))
        }

        helper.close()
        context.deleteDatabase(dbName)
    }
}
