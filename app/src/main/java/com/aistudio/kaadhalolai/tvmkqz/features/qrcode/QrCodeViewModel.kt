package com.aistudio.kaadhalolai.tvmkqz.features.qrcode

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class QrErrorType {
    EMPTY_URL,
    INVALID_SCHEME,
    INVALID_URL,
    GENERATION_FAILED
}

data class QrCodeUiState(
    val urlInput: String = "",
    val savedUrl: String = "",
    val qrBitmap: Bitmap? = null,
    val isGenerating: Boolean = false,
    val errorType: QrErrorType? = null,
    val generationCount: Int = 0
)

class QrCodeViewModel(
    private val repository: QrCodeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QrCodeUiState())
    val uiState: StateFlow<QrCodeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val stored = repository.savedUrlFlow.first()
            if (stored.isNotBlank()) {
                _uiState.update { it.copy(urlInput = stored, savedUrl = stored) }
                generateForValidatedUrl(stored, persist = false)
            }
        }
    }

    fun onUrlInputChange(value: String) {
        _uiState.update { it.copy(urlInput = value, errorType = null) }
    }

    fun saveAndGenerateQr() {
        val raw = _uiState.value.urlInput
        when (val validation = QrCodeGenerator.validateHttpsUrl(raw)) {
            QrUrlValidationResult.Empty -> {
                _uiState.update { it.copy(errorType = QrErrorType.EMPTY_URL) }
            }
            QrUrlValidationResult.InvalidScheme -> {
                _uiState.update { it.copy(errorType = QrErrorType.INVALID_SCHEME) }
            }
            QrUrlValidationResult.InvalidUrl -> {
                _uiState.update { it.copy(errorType = QrErrorType.INVALID_URL) }
            }
            is QrUrlValidationResult.Valid -> {
                generateForValidatedUrl(validation.normalizedUrl, persist = true)
            }
        }
    }

    fun regenerateQr(): Boolean {
        val activeUrl = _uiState.value.savedUrl
        if (activeUrl.isBlank()) {
            _uiState.update { it.copy(errorType = QrErrorType.EMPTY_URL) }
            return false
        }
        return when (val validation = QrCodeGenerator.validateHttpsUrl(activeUrl)) {
            is QrUrlValidationResult.Valid -> {
                generateForValidatedUrl(validation.normalizedUrl, persist = false)
                true
            }
            QrUrlValidationResult.Empty -> {
                _uiState.update { it.copy(errorType = QrErrorType.EMPTY_URL) }
                false
            }
            QrUrlValidationResult.InvalidScheme -> {
                _uiState.update { it.copy(errorType = QrErrorType.INVALID_SCHEME) }
                false
            }
            QrUrlValidationResult.InvalidUrl -> {
                _uiState.update { it.copy(errorType = QrErrorType.INVALID_URL) }
                false
            }
        }
    }

    private fun generateForValidatedUrl(normalizedUrl: String, persist: Boolean) {
        _uiState.update {
            it.copy(
                urlInput = normalizedUrl,
                isGenerating = true,
                errorType = null
            )
        }

        viewModelScope.launch {
            val bitmapResult = withContext(Dispatchers.Default) {
                QrCodeGenerator.generateQrBitmap(
                    url = normalizedUrl,
                    sizePx = QrCodeGenerator.DEFAULT_QR_SIZE_PX
                )
            }

            if (bitmapResult.isSuccess) {
                if (persist) {
                    repository.saveOfficialUrl(normalizedUrl)
                }
                _uiState.update { current ->
                    current.copy(
                        savedUrl = normalizedUrl,
                        qrBitmap = bitmapResult.getOrNull(),
                        isGenerating = false,
                        errorType = null,
                        generationCount = current.generationCount + 1
                    )
                }
            } else {
                _uiState.update { current ->
                    current.copy(
                        isGenerating = false,
                        errorType = QrErrorType.GENERATION_FAILED
                    )
                }
            }
        }
    }

    class Factory(private val repository: QrCodeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(QrCodeViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return QrCodeViewModel(repository) as T
        }
    }
}
