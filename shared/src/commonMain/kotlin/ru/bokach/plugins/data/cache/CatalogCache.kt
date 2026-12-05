package ru.bokach.plugins.data.cache

import kotlinx.serialization.json.Json
import ru.bokach.plugins.data.storage.KeyValueStore
import ru.bokach.plugins.domain.Plugin
import ru.bokach.plugins.domain.PluginPage
import ru.bokach.plugins.domain.Vendor

/**
 * Domain models stored as JSON in the key-value store. Keys carry the cache
 * version (`v1`): a format change gets a new version instead of a migration,
 * and an old key is simply never read again.
 *
 * Decoding and storage failures are swallowed here, so a corrupt cache is
 * indistinguishable from an empty one for the rest of the app.
 */
class CatalogCache(
    private val store: KeyValueStore,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    fun catalogPage(query: String, offset: Int): PluginPage? =
        read(catalogKey(query, offset))

    fun putCatalogPage(query: String, offset: Int, page: PluginPage) {
        write(catalogKey(query, offset), page)
    }

    fun plugin(id: Int): Plugin? = read("plugin:$VERSION:$id")

    fun putPlugin(plugin: Plugin) {
        write("plugin:$VERSION:${plugin.id}", plugin)
    }

    fun vendor(slug: String): Vendor? = read("vendor:$VERSION:$slug")

    fun putVendor(vendor: Vendor) {
        write("vendor:$VERSION:${vendor.slug}", vendor)
    }

    fun vendorPlugins(vendorName: String, offset: Int): PluginPage? =
        read("vendor-plugins:$VERSION:$vendorName:$offset")

    fun putVendorPlugins(vendorName: String, offset: Int, page: PluginPage) {
        write("vendor-plugins:$VERSION:$vendorName:$offset", page)
    }

    private fun catalogKey(query: String, offset: Int): String = "catalog:$VERSION:$query:$offset"

    private inline fun <reified T> read(key: String): T? =
        runCatching { store.getString(key)?.let { json.decodeFromString<T>(it) } }.getOrNull()

    private inline fun <reified T> write(key: String, value: T) {
        runCatching { store.putString(key, json.encodeToString(value)) }
    }

    private companion object {
        const val VERSION = "v1"
    }
}
