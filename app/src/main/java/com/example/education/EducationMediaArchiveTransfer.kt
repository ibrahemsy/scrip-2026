package com.example.education

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Streams a generated ZIP archive to a user-selected Android document URI.
 * The copy is performed off the main thread and validated against the source size.
 */
object EducationMediaArchiveTransfer {

    suspend fun copyTo(context: Context, source: File, destination: Uri): Long =
        withContext(Dispatchers.IO) {
            require(source.isFile && source.canRead()) {
                "The generated archive does not exist or cannot be read."
            }
            val expectedBytes = source.length()
            require(expectedBytes > 0L) { "The generated archive is empty." }

            val destinationStream = context.contentResolver.openOutputStream(destination, "wt")
                ?: throw IOException("Android could not open the selected destination for writing.")

            val copiedBytes = destinationStream.buffered().use { output ->
                source.inputStream().buffered().use { input ->
                    copyStream(input, output)
                }
            }

            check(copiedBytes == expectedBytes) {
                "Archive copy is incomplete: expected $expectedBytes bytes but copied $copiedBytes."
            }
            copiedBytes
        }

    /** Copies in bounded chunks so large archives do not need to be loaded into memory. */
    internal fun copyStream(input: InputStream, output: OutputStream): Long {
        val buffer = ByteArray(64 * 1024)
        var totalBytes = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            output.write(buffer, 0, read)
            totalBytes += read.toLong()
        }
        output.flush()
        return totalBytes
    }
}
