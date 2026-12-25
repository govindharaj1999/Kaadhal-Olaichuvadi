package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppFontScale
import com.example.data.AppLanguage
import com.example.data.AppSettingsPreferences
import com.example.data.AppThemeMode
import com.example.data.KuralAiTranslator
import com.example.data.KuralBatchTranslationResult
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralTranslationRepository
import com.example.data.KuralTranslationResult
import com.example.data.PreferencesRepository
import com.example.data.TranslationCoverage
import com.example.data.TranslationFailureReason
import com.example.data.TranslationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface KuralTranslationActionState {
    data object Idle : KuralTranslationActionState
    data object Translating : KuralTranslationActionState
    data class Error(val reason: TranslationFailureReason, val detail: String = "") : KuralTranslationActionState
}

sealed interface BatchTranslationState {
    data object Idle : BatchTranslationState
    data class Translating(val count: Int) : BatchTranslationState
    data class Completed(val savedCount: Int, val skippedCount: Int) : BatchTranslationState
    data class Error(val reason: TranslationFailureReason, val detail: String = "") : BatchTranslationState
}

data class SettingsUiState(
    val settings: AppSettingsPreferences = AppSettingsPreferences(),
    val kaadhalTranslationAvailableCount: Int = KuralCollection.ORIGINAL_KAADHAL.expectedCount,
    val thiruvalluvarTranslationAvailableCount: Int = KuralCollection.THIRUVALLUVAR.expectedCount,
    val translationCoverage: TranslationCoverage = TranslationCoverage(
        language = AppLanguage.TAMIL,
        originalKaadhalBundled = KuralCollection.ORIGINAL_KAADHAL.expectedCount,
        originalKaadhalCached = 0,
        originalKaadhalTotal = KuralCollection.ORIGINAL_KAADHAL.expectedCount,
        thiruvalluvarBundled = KuralCollection.THIRUVALLUVAR.expectedCount,
        thiruvalluvarCached = 0,
        thiruvalluvarTotal = KuralCollection.THIRUVALLUVAR.expectedCount
    ),
    val translationCacheVersion: Long = 0L
) {
    val language: AppLanguage get() = settings.language
    val fontScale: AppFontScale get() = settings.fontScale
    val themeMode: AppThemeMode get() = settings.themeMode
}

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val translationRepository: KuralTranslationRepository,
    private val aiTranslator: KuralAiTranslator? = null
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.appSettings,
        translationRepository.cacheVersion
    ) { prefs, version ->
        val coverage = translationRepository.getTranslationCoverage(prefs.language)
        SettingsUiState(
            settings = prefs,
            kaadhalTranslationAvailableCount = coverage.originalKaadhalAvailable,
            thiruvalluvarTranslationAvailableCount = coverage.thiruvalluvarAvailable,
            translationCoverage = coverage,
            translationCacheVersion = version
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    private val _translationActionStates =
        MutableStateFlow<Map<String, KuralTranslationActionState>>(emptyMap())
    val translationActionStates: StateFlow<Map<String, KuralTranslationActionState>> =
        _translationActionStates.asStateFlow()

    private val _batchTranslationState =
        MutableStateFlow<BatchTranslationState>(BatchTranslationState.Idle)
    val batchTranslationState: StateFlow<BatchTranslationState> =
        _batchTranslationState.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setAppLanguage(language.code)
        }
        _batchTranslationState.value = BatchTranslationState.Idle
    }

    fun setFontScale(fontScale: AppFontScale) {
        viewModelScope.launch {
            preferencesRepository.setFontScale(fontScale.id)
        }
    }

    fun setThemeMode(themeMode: AppThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(themeMode.id)
        }
    }

    fun getTranslationStatus(
        language: AppLanguage,
        collectionId: String,
        kuralNumber: Int
    ): TranslationStatus = translationRepository.getTranslationStatus(
        language = language,
        collectionId = collectionId,
        kuralNumber = kuralNumber
    )

    fun translationActionKey(
        language: AppLanguage,
        collectionId: String,
        kuralNumber: Int
    ): String = "${language.code}:$collectionId:$kuralNumber"

    fun translateKural(language: AppLanguage, kural: KuralEntity) {
        if (language == AppLanguage.TAMIL) return
        val key = translationActionKey(language, kural.collectionId, kural.kuralNumber)
        if (_translationActionStates.value[key] is KuralTranslationActionState.Translating) {
            return
        }
        val translator = aiTranslator
        if (translator == null) {
            _translationActionStates.update {
                it + (key to KuralTranslationActionState.Error(
                    TranslationFailureReason.NETWORK_OR_SERVICE,
                    "Translation service unavailable."
                ))
            }
            return
        }
        _translationActionStates.update { it + (key to KuralTranslationActionState.Translating) }
        viewModelScope.launch {
            when (val result = translator.translateSingle(language, kural)) {
                is KuralTranslationResult.Success -> {
                    val saved = withContext(Dispatchers.IO) {
                        translationRepository.saveTranslation(result.entry, sourceKural = kural)
                    }
                    if (saved) {
                        _translationActionStates.update { it - key }
                    } else {
                        _translationActionStates.update {
                            it + (key to KuralTranslationActionState.Error(
                                TranslationFailureReason.INVALID_OUTPUT,
                                "Translation failed validation."
                            ))
                        }
                    }
                }
                is KuralTranslationResult.Failure -> {
                    _translationActionStates.update {
                        it + (key to KuralTranslationActionState.Error(result.reason, result.detail))
                    }
                }
            }
        }
    }

    fun translateMissingBatch(language: AppLanguage, kurals: List<KuralEntity>) {
        if (language == AppLanguage.TAMIL) return
        if (_batchTranslationState.value is BatchTranslationState.Translating) return
        val missing = kurals.filter {
            translationRepository.getTranslationStatus(
                language = language,
                collectionId = it.collectionId,
                kuralNumber = it.kuralNumber
            ) is TranslationStatus.NotAvailable
        }.take(5)
        if (missing.isEmpty()) return
        val translator = aiTranslator
        if (translator == null) {
            _batchTranslationState.value = BatchTranslationState.Error(
                TranslationFailureReason.NETWORK_OR_SERVICE,
                "Translation service unavailable."
            )
            return
        }
        _batchTranslationState.value = BatchTranslationState.Translating(missing.size)
        viewModelScope.launch {
            when (val result = translator.translateBatch(language, missing)) {
                is KuralBatchTranslationResult.Success -> {
                    val savedCount = withContext(Dispatchers.IO) {
                        translationRepository.saveTranslationsBatch(
                            entries = result.entries,
                            sourceKuralsByNumber = missing.associateBy { it.kuralNumber }
                        )
                    }
                    _batchTranslationState.value = BatchTranslationState.Completed(
                        savedCount = savedCount,
                        skippedCount = (missing.size - savedCount).coerceAtLeast(0)
                    )
                }
                is KuralBatchTranslationResult.Failure -> {
                    _batchTranslationState.value = BatchTranslationState.Error(result.reason, result.detail)
                }
            }
        }
    }

    fun clearBatchTranslationState() {
        _batchTranslationState.value = BatchTranslationState.Idle
    }

    fun clearLanguageCache(language: AppLanguage) {
        viewModelScope.launch(Dispatchers.IO) {
            translationRepository.clearLocalCache(language = language)
        }
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val translationRepository: KuralTranslationRepository,
        private val aiTranslator: KuralAiTranslator? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesRepository, translationRepository, aiTranslator) as T
        }
    }
}
