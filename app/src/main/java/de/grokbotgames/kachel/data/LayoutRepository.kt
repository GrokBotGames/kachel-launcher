package de.grokbotgames.kachel.data

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LayoutRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val mutex = Mutex()
    private val _layout = MutableStateFlow(defaultLayout())
    val layout: StateFlow<LauncherLayout> = _layout.asStateFlow()

    private fun file(): File = File(context.filesDir, "layout.json")

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val f = file()
            val loaded = if (f.exists()) {
                runCatching { json.decodeFromString<LauncherLayout>(f.readText()) }.getOrNull()
            } else {
                null
            }
            val value = if (loaded == null || loaded.pages.isEmpty()) defaultLayout() else loaded
            _layout.value = value
            if (loaded == null) persistLocked(value)
        }
    }

    suspend fun update(transform: (LauncherLayout) -> LauncherLayout) {
        mutex.withLock {
            val next = transform(_layout.value)
            _layout.value = next
            withContext(Dispatchers.IO) { persistLocked(next) }
        }
    }

    suspend fun replace(layout: LauncherLayout) {
        mutex.withLock {
            val next = if (layout.pages.isEmpty()) defaultLayout() else layout
            _layout.value = next
            withContext(Dispatchers.IO) { persistLocked(next) }
        }
    }

    fun encode(layout: LauncherLayout): String = json.encodeToString(layout)

    fun decodeLayout(text: String): LauncherLayout = json.decodeFromString(text)

    fun encodeBackup(backup: BackupFile): String = json.encodeToString(backup)

    fun decodeBackup(text: String): BackupFile = json.decodeFromString(text)

    private fun persistLocked(layout: LauncherLayout) {
        val f = file()
        val tmp = File(f.parentFile, "layout.json.tmp")
        tmp.writeText(json.encodeToString(layout))
        if (!tmp.renameTo(f)) {
            tmp.copyTo(f, overwrite = true)
            tmp.delete()
        }
    }
}
