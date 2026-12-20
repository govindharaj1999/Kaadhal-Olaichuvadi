package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralRepository
import com.example.data.KuralSection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MS = 300L

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data class Loading(
        val query: String,
        val previousResults: List<KuralEntity> = emptyList()
    ) : SearchUiState
    data class Success(
        val query: String,
        val results: List<KuralEntity>
    ) : SearchUiState
    data class Empty(val query: String) : SearchUiState
}

sealed interface SectionUiState {
    data object Loading : SectionUiState
    data class Loaded(val kurals: List<KuralEntity>) : SectionUiState
}

sealed interface KuralDetailUiState {
    data object Loading : KuralDetailUiState
    data class Found(val kural: KuralEntity) : KuralDetailUiState
    data object NotFound : KuralDetailUiState
}

private data class SearchRequest(
    val collection: KuralCollection,
    val normalizedQuery: String
)

private const val MAX_CACHED_DETAIL_FLOWS = 48

@OptIn(ExperimentalCoroutinesApi::class)
class KuralViewModel(
    private val repository: KuralRepository
) : ViewModel() {

    val activeCollection: StateFlow<KuralCollection> = repository.observeActiveCollection()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KuralCollection.ORIGINAL_KAADHAL)

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _originalDailyNumber = MutableStateFlow<Int?>(null)
    private val _thiruvalluvarDailyNumber = MutableStateFlow<Int?>(null)

    val dailyKural: StateFlow<KuralEntity?> = combine(
        activeCollection,
        _originalDailyNumber,
        _thiruvalluvarDailyNumber
    ) { collection, origNum, tvNum ->
        collection to if (collection == KuralCollection.ORIGINAL_KAADHAL) origNum else tvNum
    }.flatMapLatest { (collection, number) ->
        if (number == null) flowOf(null)
        else repository.observeKural(collection, number)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val collectionCounts: StateFlow<Map<String, Int>> = repository.observeCollectionCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val activeSectionCounts: StateFlow<Map<String, Int>> = activeCollection
        .flatMapLatest { collection -> repository.observeSectionCounts(collection) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val favouriteKurals: StateFlow<List<KuralEntity>> = activeCollection
        .flatMapLatest { collection -> repository.observeFavouriteKurals(collection) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    @Volatile
    private var lastSearchCollection: KuralCollection? = null

    @Volatile
    private var lastSearchResults: List<KuralEntity> = emptyList()

    private val cacheLock = Any()
    private val sectionStateCache = mutableMapOf<String, StateFlow<SectionUiState>>()
    private val sectionListCache = mutableMapOf<String, StateFlow<List<KuralEntity>>>()
    private val kuralDetailCache = object : LinkedHashMap<String, StateFlow<KuralDetailUiState>>(
        MAX_CACHED_DETAIL_FLOWS, 0.75f, true
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, StateFlow<KuralDetailUiState>>?
        ): Boolean = size > MAX_CACHED_DETAIL_FLOWS
    }
    private val kuralEntityCache = object : LinkedHashMap<String, StateFlow<KuralEntity?>>(
        MAX_CACHED_DETAIL_FLOWS, 0.75f, true
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, StateFlow<KuralEntity?>>?
        ): Boolean = size > MAX_CACHED_DETAIL_FLOWS
    }

    val searchUiState: StateFlow<SearchUiState> = combine(
        activeCollection,
        _searchQuery
    ) { collection, rawQuery ->
        SearchRequest(collection = collection, normalizedQuery = rawQuery.trim())
    }
        .distinctUntilChanged()
        .flatMapLatest { request ->
            if (request.normalizedQuery.isEmpty()) {
                lastSearchCollection = request.collection
                lastSearchResults = emptyList()
                flowOf<SearchUiState>(SearchUiState.Idle)
            } else {
                val isCollectionChange = lastSearchCollection != request.collection
                val retainedResults = if (isCollectionChange) emptyList() else lastSearchResults
                flow<SearchUiState> {
                    emit(
                        SearchUiState.Loading(
                            query = request.normalizedQuery,
                            previousResults = retainedResults
                        )
                    )
                    if (!isCollectionChange) {
                        delay(SEARCH_DEBOUNCE_MS)
                    }
                    emitAll(
                        repository.searchKurals(request.collection, request.normalizedQuery)
                            .map { matches ->
                                lastSearchCollection = request.collection
                                lastSearchResults = matches
                                if (matches.isEmpty()) {
                                    SearchUiState.Empty(request.normalizedQuery)
                                } else {
                                    SearchUiState.Success(request.normalizedQuery, matches)
                                }
                            }
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SearchUiState.Idle
        )

    init {
        viewModelScope.launch {
            try {
                repository.ensureSeeded()
                _originalDailyNumber.value = repository.getDailyKural(KuralCollection.ORIGINAL_KAADHAL)?.kuralNumber
                _thiruvalluvarDailyNumber.value = repository.getDailyKural(KuralCollection.THIRUVALLUVAR)?.kuralNumber
            } finally {
                _isInitializing.value = false
            }
        }
    }

    fun selectCollection(collection: KuralCollection) {
        viewModelScope.launch {
            repository.setActiveCollection(collection)
        }
    }

    fun observeSectionUiState(
        collection: KuralCollection,
        section: KuralSection
    ): StateFlow<SectionUiState> {
        val key = "${collection.id}:${section.id}"
        return synchronized(cacheLock) {
            sectionStateCache.getOrPut(key) {
                repository.observeKuralsBySection(collection, section.id)
                    .map<List<KuralEntity>, SectionUiState> { SectionUiState.Loaded(it) }
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SectionUiState.Loading)
            }
        }
    }

    fun observeSectionKurals(
        collection: KuralCollection,
        section: KuralSection
    ): StateFlow<List<KuralEntity>> {
        val key = "${collection.id}:${section.id}"
        return synchronized(cacheLock) {
            sectionListCache.getOrPut(key) {
                repository.observeKuralsBySection(collection, section.id)
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
            }
        }
    }

    fun observeKuralDetailUiState(
        collection: KuralCollection,
        kuralNumber: Int
    ): StateFlow<KuralDetailUiState> {
        val key = "${collection.id}:$kuralNumber"
        return synchronized(cacheLock) {
            kuralDetailCache.getOrPut(key) {
                repository.observeKural(collection, kuralNumber)
                    .map { entity ->
                        if (entity != null) KuralDetailUiState.Found(entity)
                        else KuralDetailUiState.NotFound
                    }
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KuralDetailUiState.Loading)
            }
        }
    }

    fun observeKural(
        collection: KuralCollection,
        kuralNumber: Int
    ): StateFlow<KuralEntity?> {
        val key = "${collection.id}:$kuralNumber"
        return synchronized(cacheLock) {
            kuralEntityCache.getOrPut(key) {
                repository.observeKural(collection, kuralNumber)
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavourite(kural: KuralEntity) {
        viewModelScope.launch {
            repository.toggleFavourite(kural)
        }
    }

    class Factory(private val repository: KuralRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KuralViewModel(repository) as T
        }
    }
}
