package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.analytics.AdminAccessEvaluator
import com.example.analytics.AdminAccessState
import com.example.analytics.AdminAnalyticsRepository
import com.example.analytics.AdminAnalyticsStats
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AdminDashboardDataState {
    data object Idle : AdminDashboardDataState
    data object Loading : AdminDashboardDataState
    data class Loaded(val stats: AdminAnalyticsStats) : AdminDashboardDataState
    data class Error(val message: String) : AdminDashboardDataState
}

data class AdminDashboardUiState(
    val accessState: AdminAccessState = AdminAccessState.SignedOut,
    val dataState: AdminDashboardDataState = AdminDashboardDataState.Idle,
    val authErrorMessage: String? = null,
    val isSigningIn: Boolean = false
)

class AdminDashboardViewModel(
    private val repository: AdminAnalyticsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminDashboardUiState(accessState = repository.currentAdminAccessState())
    )
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        val access = AdminAccessEvaluator.evaluate(
            email = user?.email,
            emailVerified = user?.isEmailVerified == true
        )
        val previous = _uiState.value.accessState
        _uiState.value = _uiState.value.copy(
            accessState = access,
            isSigningIn = false,
            dataState = if (access is AdminAccessState.Authorized) {
                if (previous is AdminAccessState.Authorized) _uiState.value.dataState
                else AdminDashboardDataState.Idle
            } else {
                AdminDashboardDataState.Idle
            }
        )
        if (access is AdminAccessState.Authorized && previous !is AdminAccessState.Authorized) {
            refreshStats()
        }
    }

    init {
        runCatching { FirebaseAuth.getInstance().addAuthStateListener(authListener) }
        if (_uiState.value.accessState is AdminAccessState.Authorized) {
            refreshStats()
        }
    }

    override fun onCleared() {
        runCatching { FirebaseAuth.getInstance().removeAuthStateListener(authListener) }
        super.onCleared()
    }

    fun setSigningIn(active: Boolean) {
        _uiState.value = _uiState.value.copy(
            isSigningIn = active,
            authErrorMessage = if (active) null else _uiState.value.authErrorMessage
        )
    }

    fun setAuthError(message: String?) {
        _uiState.value = _uiState.value.copy(
            isSigningIn = false,
            authErrorMessage = message
        )
    }

    fun onAuthStateChangedManually() {
        val access = repository.currentAdminAccessState()
        _uiState.value = _uiState.value.copy(
            accessState = access,
            isSigningIn = false,
            authErrorMessage = null
        )
        if (access is AdminAccessState.Authorized) {
            refreshStats()
        } else {
            _uiState.value = _uiState.value.copy(dataState = AdminDashboardDataState.Idle)
        }
    }

    fun refreshStats() {
        val access = repository.currentAdminAccessState()
        if (access !is AdminAccessState.Authorized) {
            _uiState.value = _uiState.value.copy(
                accessState = access,
                dataState = AdminDashboardDataState.Idle
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                accessState = access,
                dataState = AdminDashboardDataState.Loading
            )
            val result = repository.loadAdminAnalyticsStats()
            _uiState.value = if (result.isSuccess) {
                _uiState.value.copy(
                    dataState = AdminDashboardDataState.Loaded(result.getOrThrow())
                )
            } else {
                val errMsg = result.exceptionOrNull()?.localizedMessage
                    ?: "தரவைப் பெற இயலவில்லை."
                _uiState.value.copy(
                    dataState = AdminDashboardDataState.Error(errMsg)
                )
            }
        }
    }

    class Factory(
        private val repository: AdminAnalyticsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminDashboardViewModel(repository) as T
        }
    }
}
