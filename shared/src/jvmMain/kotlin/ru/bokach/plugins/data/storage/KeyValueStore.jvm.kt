package ru.bokach.plugins.data.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

@Composable
actual fun rememberKeyValueStore(): KeyValueStore = remember { JsonFileKeyValueStore() }

/**
 * A JSON file under the user's home. `java.util.prefs` is not used on purpose:
 * it limits a single value to 8 KiB, and one cached catalog page is larger.
 * Read and write failures are swallowed: a broken store must not break startup.
 */
internal class JsonFileKeyValueStore(
    private val file: File = defaultFile(),
) : KeyValueStore {

    private val lock = Any()
    private var values: MutableMap<String, String>? = null

    override fun getString(key: String): String? = synchronized(lock) { loaded()[key] }

    override fun putString(key: String, value: String) {
        synchronized(lock) {
            loaded()[key] = value
            persist()
        }
    }

    override fun remove(key: String) {
        synchronized(lock) {
            if (loaded().remove(key) != null) persist()
        }
    }

    private fun loaded(): MutableMap<String, String> =
        values ?: readFile().also { values = it }

    private fun readFile(): MutableMap<String, String> = try {
        if (file.isFile) {
            json.decodeFromString(mapSerializer, file.readText()).toMutableMap()
        } else {
            mutableMapOf()
        }
    } catch (e: Exception) {
        // A corrupt file is treated as an empty one, so the app starts clean.
        mutableMapOf()
    }

    private fun persist() {
        try {
            val directory = file.parentFile
            directory?.mkdirs()
            val temp = File(directory, "${file.name}.tmp")
            temp.writeText(json.encodeToString(mapSerializer, values.orEmpty()))
            try {
                Files.move(
                    temp.toPath(),
                    file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (e: Exception) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: Exception) {
            // Best effort: a failed write leaves the previous file in place.
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
        val mapSerializer = MapSerializer(String.serializer(), String.serializer())

        fun defaultFile(): File {
            val home = System.getProperty("user.home") ?: "."
            return File(File(home, ".jetbrains-plugins"), "store.json")
        }
    }
}
