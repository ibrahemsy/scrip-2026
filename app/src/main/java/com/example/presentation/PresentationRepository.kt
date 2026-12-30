package com.example.presentation

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PresentationRepository(context: Context) {
    private val root = File(context.applicationContext.filesDir, "presentations").apply { mkdirs() }

    suspend fun listDecks(): List<PresentationDeck> = withContext(Dispatchers.IO) {
        root.listFiles { file -> file.isDirectory }?.mapNotNull { folder ->
            val file = File(folder, "deck.json")
            if (!file.isFile) return@mapNotNull null
            runCatching { PresentationDeckCodec.decode(file.readText(Charsets.UTF_8)) }.getOrNull()
        }?.sortedByDescending { it.updatedAtMillis } ?: emptyList()
    }

    suspend fun save(deck: PresentationDeck): PresentationDeck = withContext(Dispatchers.IO) {
        val updated = deck.copy(updatedAtMillis = System.currentTimeMillis())
        val folder = File(root, updated.id).apply { mkdirs() }
        val target = File(folder, "deck.json")
        val temporary = File(folder, "deck.json.tmp")
        temporary.writeText(PresentationDeckCodec.encode(updated), Charsets.UTF_8)
        if (target.exists() && !target.delete()) {
            throw IllegalStateException("تعذر تحديث ملف العرض.")
        }
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
        updated
    }

    suspend fun delete(deckId: String) = withContext(Dispatchers.IO) {
        val folder = File(root, deckId)
        require(folder.parentFile?.canonicalFile == root.canonicalFile) {
            "Invalid presentation identifier."
        }
        folder.deleteRecursively()
    }

    fun deckFolder(deckId: String): File =
        File(root, deckId).canonicalFile.also {
            require(it.parentFile == root.canonicalFile) { "Invalid presentation identifier." }
            it.mkdirs()
        }
}
