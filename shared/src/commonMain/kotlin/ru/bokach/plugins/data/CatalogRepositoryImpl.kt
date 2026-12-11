package ru.bokach.plugins.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import ru.bokach.plugins.data.cache.CatalogCache
import ru.bokach.plugins.data.remote.MarketplaceApi
import ru.bokach.plugins.data.remote.toDomain
import ru.bokach.plugins.domain.CatalogRepository
import ru.bokach.plugins.domain.Plugin
import ru.bokach.plugins.domain.PluginPage
import ru.bokach.plugins.domain.Vendor

internal class CatalogRepositoryImpl(
    private val api: MarketplaceApi,
    private val cache: CatalogCache,
    /** Storage reads and writes touch a file or preferences, so they stay off the UI thread. */
    private val storageDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : CatalogRepository {

    override suspend fun searchPlugins(query: String, offset: Int): PluginPage {
        val normalized = query.trim()
        val page = api.searchPlugins(query = normalized, offset = offset, max = PAGE_SIZE).toDomain()
        write { cache.putCatalogPage(normalized, offset, page) }
        return page
    }

    /** The detail and the rating are separate endpoints, so both are requested at once. */
    override suspend fun getPlugin(id: Int): Plugin = coroutineScope {
        val plugin = async { api.plugin(id) }
        val rating = async { api.rating(id) }
        plugin.await().toDomain(rating.await()).also { write { cache.putPlugin(it) } }
    }

    override suspend fun getVendor(slug: String): Vendor =
        api.vendor(slug).toDomain().also { write { cache.putVendor(it) } }

    /**
     * The `organization` filter matches loosely ("zhihao" finds "Zhihao Zhang"),
     * so only the vendor's own plugins are kept.
     */
    override suspend fun getPluginsByVendor(vendorName: String): PluginPage {
        val page = api.searchPlugins(
            query = "",
            offset = 0,
            max = PAGE_SIZE,
            organization = vendorName,
        ).toDomain()
        val filtered = page.copy(items = page.items.filter { it.vendorName == vendorName })
        write { cache.putVendorPlugins(vendorName, offset = 0, page = filtered) }
        return filtered
    }

    override suspend fun cachedPlugins(query: String, offset: Int): PluginPage? =
        read { cache.catalogPage(query.trim(), offset) }

    override suspend fun cachedPlugin(id: Int): Plugin? = read { cache.plugin(id) }

    override suspend fun cachedVendor(slug: String): Vendor? = read { cache.vendor(slug) }

    override suspend fun cachedPluginsByVendor(vendorName: String, offset: Int): PluginPage? =
        read { cache.vendorPlugins(vendorName, offset) }

    private suspend fun <T> read(block: () -> T): T =
        withContext(storageDispatcher) { block() }

    private suspend fun write(block: () -> Unit) {
        withContext(storageDispatcher) { block() }
    }

    companion object {
        /** The largest page `/api/searchPlugins` agrees to return. */
        const val PAGE_SIZE = 20
    }
}
