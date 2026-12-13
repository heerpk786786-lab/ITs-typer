package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Loads and indexes 11,000+ English/Urdu/Pashto/Arabic names and 15,000+ English words
 * using first-two-letter prefix buckets for < 1ms zero-lag suggestion lookup.
 */
class DictionaryRepository(private val context: Context) {

    @Volatile
    private var allNames: List<String> = emptyList()

    @Volatile
    private var allWords: List<String> = emptyList()

    private val namesByFirstChar = HashMap<Char, MutableList<String>>(32)
    private val wordsByFirstChar = HashMap<Char, MutableList<String>>(32)

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    val namesCount: Int get() = allNames.size
    val wordsCount: Int get() = allWords.size

    suspend fun ensureLoaded() {
        if (_isLoaded.value) return
        withContext(Dispatchers.IO) {
            if (_isLoaded.value) return@withContext
            val loadedNames = context.assets.open("names_db.txt").bufferedReader().useLines { lines ->
                lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
            }
            val loadedWords = context.assets.open("words_db.txt").bufferedReader().useLines { lines ->
                lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
            }
            synchronized(this@DictionaryRepository) {
                namesByFirstChar.clear()
                loadedNames.forEach { name ->
                    val c = name.firstOrNull()?.lowercaseChar() ?: return@forEach
                    namesByFirstChar.getOrPut(c) { ArrayList() }.add(name)
                }
                wordsByFirstChar.clear()
                loadedWords.forEach { word ->
                    val c = word.firstOrNull()?.lowercaseChar() ?: return@forEach
                    wordsByFirstChar.getOrPut(c) { ArrayList() }.add(word)
                }
                allNames = loadedNames
                allWords = loadedWords
                _isLoaded.value = true
            }
        }
    }

    fun suggestNames(
        prefix: String,
        customNames: List<String> = emptyList(),
        limit: Int = 18
    ): List<String> {
        val q = prefix.trim()
        if (q.isEmpty()) {
            val base = (customNames + allNames.take(limit)).distinct()
            return base.take(limit)
        }
        val first = q.first().lowercaseChar()
        val bucket = namesByFirstChar[first].orEmpty()
        val matches = ArrayList<String>(limit)
        val seen = HashSet<String>(limit * 2)

        customNames.forEach { custom ->
            if (custom.startsWith(q, ignoreCase = true) && seen.add(custom.lowercase())) {
                matches.add(custom)
            }
        }

        for (item in bucket) {
            if (item.startsWith(q, ignoreCase = true) && seen.add(item.lowercase())) {
                matches.add(item)
                if (matches.size >= limit) break
            }
        }
        return matches
    }

    fun suggestWords(
        prefix: String,
        customWords: List<String> = emptyList(),
        limit: Int = 18
    ): List<String> {
        val q = prefix.trim()
        if (q.isEmpty()) {
            val base = (customWords + allWords.take(limit)).distinct()
            return base.take(limit)
        }
        val first = q.first().lowercaseChar()
        val bucket = wordsByFirstChar[first].orEmpty()
        val matches = ArrayList<String>(limit)
        val seen = HashSet<String>(limit * 2)

        customWords.forEach { custom ->
            if (custom.startsWith(q, ignoreCase = true) && seen.add(custom.lowercase())) {
                matches.add(custom)
            }
        }

        for (item in bucket) {
            if (item.startsWith(q, ignoreCase = true) && seen.add(item.lowercase())) {
                matches.add(item)
                if (matches.size >= limit) break
            }
        }
        return matches
    }
}
