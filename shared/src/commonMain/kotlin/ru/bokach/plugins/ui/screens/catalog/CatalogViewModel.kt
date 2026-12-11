package ru.bokach.plugins.ui.screens.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.bokach.plugins.Screen
import ru.bokach.plugins.domain.CatalogRepository
import ru.bokach.plugins.ui.model.LoadStatus
import ru.bokach.plugins.ui.model.PluginCardUi
import ru.bokach.plugins.ui.model.toCards
import ru.bokach.plugins.ui.navigation.Navigator
import ru.bokach.plugins.utils.suspendRunCatching

private const val SEARCH_DEBOUNCE_MS = 400L

@OptIn(FlowPreview::class)
class CatalogViewModel(
    private val navigator: Navigator,
    private val repository: CatalogRepository,
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(CatalogState())
    val state: StateFlow<CatalogState> = _state.asStateFlow()

    private val query = MutableStateFlow("")

    /** The query the loaded pages belong to. */
    private var activeQuery = ""

    /** How many rows the server has returned for [activeQuery]: the next page's offset. */
    private var fetchedCount = 0

    /** The only request in flight. A new query cancels it, whatever it was loading. */
    private var loadJob: Job? = null

    /**
     * Identifies the request that owns the current query. Cache-first loading
     * has sections that cancellation cannot interrupt (a finished file read, a
     * computation on another dispatcher), so a cancelled job checks this
     * number before writing state. First-page loads and refreshes bump it; a
     * next-page load remembers it and is discarded once a newer query exists.
     */
    private var loadGeneration = 0

    init {
        // Typing is debounced so that every keystroke is not a request; clearing
        // the field brings the full list back at once.
        query
            .map { it.trim() }
            .debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
            .distinctUntilChanged()
            .onEach { loadFirstPage(it) }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: CatalogIntent) {
        when (intent) {
            is CatalogIntent.QueryChanged -> {
                _state.update { it.copy(query = intent.query) }
                query.value = intent.query
            }
            is CatalogIntent.PluginClicked ->
                navigator.open(Screen.PluginDetail(intent.pluginId))
            CatalogIntent.LoadMore -> {
                if (_state.value.appendStatus == LoadStatus.Idle) loadNextPage()
            }
            CatalogIntent.Retry -> when {
                _state.value.appendStatus == LoadStatus.Error -> loadNextPage()
                else -> refreshFirstPage()
            }
        }
    }

    /**
     * Cache first: a cached first page is shown immediately and refreshed in
     * the background. If the network fails, the cached page stays on screen
     * with the offline flag instead of an error screen.
     */
    private fun loadFirstPage(query: String) {
        loadJob?.cancel()
        val generation = ++loadGeneration
        activeQuery = query
        fetchedCount = 0
        _state.update {
            it.copy(
                items = emptyList(),
                status = LoadStatus.Loading,
                appendStatus = LoadStatus.Idle,
                endReached = false,
                isOffline = false,
                isRefreshing = false,
            )
        }
        loadJob = viewModelScope.launch {
            val cached = suspendRunCatching { repository.cachedPlugins(query, 0) }.getOrNull()
            if (generation != loadGeneration) return@launch
            val hasCache = cached != null
            if (cached != null) {
                val cards = withContext(computationDispatcher) { cached.items.toCards() }
                if (generation != loadGeneration) return@launch
                fetchedCount = cached.items.size
                _state.update {
                    it.copy(
                        items = cards,
                        status = LoadStatus.Idle,
                        endReached = cached.items.size >= cached.total,
                        isRefreshing = true,
                    )
                }
            }

            val fetched = suspendRunCatching { fetchPage(query, offset = 0, loaded = emptyList()) }
            if (generation != loadGeneration) return@launch
            val page = fetched.getOrNull()
            if (page != null) {
                fetchedCount = page.fetchedCount
                _state.update {
                    it.copy(
                        items = page.items,
                        status = LoadStatus.Idle,
                        appendStatus = LoadStatus.Idle,
                        endReached = page.endReached,
                        isOffline = false,
                        isRefreshing = false,
                    )
                }
            } else {
                _state.update { state ->
                    if (hasCache) {
                        state.copy(status = LoadStatus.Idle, isOffline = true, isRefreshing = false)
                    } else {
                        state.copy(status = LoadStatus.Error, isOffline = false, isRefreshing = false)
                    }
                }
            }
        }
    }

    /** Retry keeps whatever is already on screen; it never blanks a cached list. */
    private fun refreshFirstPage() {
        loadJob?.cancel()
        val generation = ++loadGeneration
        val query = activeQuery
        val hasContent = _state.value.items.isNotEmpty()
        _state.update {
            it.copy(
                status = if (hasContent) LoadStatus.Idle else LoadStatus.Loading,
                appendStatus = LoadStatus.Idle,
                isRefreshing = hasContent,
            )
        }
        loadJob = viewModelScope.launch {
            val fetched = suspendRunCatching { fetchPage(query, offset = 0, loaded = emptyList()) }
            if (generation != loadGeneration) return@launch
            val page = fetched.getOrNull()
            if (page != null) {
                fetchedCount = page.fetchedCount
                _state.update {
                    it.copy(
                        items = page.items,
                        status = LoadStatus.Idle,
                        appendStatus = LoadStatus.Idle,
                        endReached = page.endReached,
                        isOffline = false,
                        isRefreshing = false,
                    )
                }
            } else {
                _state.update { state ->
                    if (state.items.isEmpty()) {
                        state.copy(status = LoadStatus.Error, isOffline = false, isRefreshing = false)
                    } else {
                        state.copy(status = LoadStatus.Idle, isOffline = true, isRefreshing = false)
                    }
                }
            }
        }
    }

    private fun loadNextPage() {
        val current = _state.value
        if (loadJob?.isActive == true || current.status != LoadStatus.Idle || current.endReached) return
        val generation = loadGeneration
        val query = activeQuery
        val offset = fetchedCount
        _state.update { it.copy(appendStatus = LoadStatus.Loading) }
        loadJob = viewModelScope.launch {
            val fetched = suspendRunCatching { fetchPage(query, offset = offset, loaded = current.items) }
            if (generation != loadGeneration) return@launch
            val page = fetched.getOrNull()
            if (page != null) {
                fetchedCount = page.fetchedCount
                _state.update {
                    it.copy(
                        items = page.items,
                        appendStatus = LoadStatus.Idle,
                        endReached = page.endReached,
                        isOffline = false,
                    )
                }
                return@launch
            }

            // The next page may already be in the cache from an earlier run.
            val cached = suspendRunCatching { repository.cachedPlugins(query, offset) }.getOrNull()
            if (generation != loadGeneration) return@launch
            if (cached != null && cached.items.isNotEmpty()) {
                val merged = withContext(computationDispatcher) {
                    (current.items + cached.items.toCards()).distinctBy { it.id }
                }
                if (generation != loadGeneration) return@launch
                fetchedCount = offset + cached.items.size
                _state.update {
                    it.copy(
                        items = merged,
                        appendStatus = LoadStatus.Idle,
                        endReached = fetchedCount >= cached.total,
                        isOffline = true,
                    )
                }
            } else {
                _state.update { it.copy(appendStatus = LoadStatus.Error) }
            }
        }
    }

    /**
     * Requests [offset] and glues the page to [loaded] off the main thread. The
     * marketplace can shift a plugin between pages while we scroll, so
     * duplicates are dropped: the list keys items by id.
     */
    private suspend fun fetchPage(
        query: String,
        offset: Int,
        loaded: List<PluginCardUi>,
    ): LoadedPage {
        val page = repository.searchPlugins(query, offset)
        return withContext(computationDispatcher) {
            val fetched = offset + page.items.size
            LoadedPage(
                items = (loaded + page.items.toCards()).distinctBy { it.id },
                fetchedCount = fetched,
                endReached = page.items.isEmpty() || fetched >= page.total,
            )
        }
    }

    private class LoadedPage(
        val items: List<PluginCardUi>,
        val fetchedCount: Int,
        val endReached: Boolean,
    )
}
