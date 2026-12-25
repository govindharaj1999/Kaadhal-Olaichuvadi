package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.analytics.ActivityDashboardData
import com.example.analytics.ActivityFilterState
import com.example.analytics.AdminAccessEvaluator
import com.example.analytics.AdminAccessState
import com.example.analytics.AdminAnalyticsRepository
import com.example.analytics.AdminAnalyticsStats
import com.example.analytics.OwnerReleaseDownloadResult
import com.example.analytics.OwnerReleaseMetadata
import com.example.analytics.OwnerReleaseRepository
import com.example.analytics.UserActivityRepository
import com.google.firebase.auth.FirebaseAuth
import java.io.File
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

sealed interface ActivityDashboardState {
    data object Idle : ActivityDashboardState
    data object Loading : ActivityDashboardState
    data class Loaded(val data: ActivityDashboardData) : ActivityDashboardState
    data class Error(val message: String) : ActivityDashboardState
}

sealed interface OwnerReleaseUiState {
    data object Idle : OwnerReleaseUiState
    data object Loading : OwnerReleaseUiState
    data object NoRelease : OwnerReleaseUiState
    data class Available(val release: OwnerReleaseMetadata) : OwnerReleaseUiState
    data class Downloading(
        val release: OwnerReleaseMetadata,
        val progressPercent: Int
    ) : OwnerReleaseUiState
    data class Downloaded(
        val release: OwnerReleaseMetadata,
        val file: File,
        val sha256Hex: String
    ) : OwnerReleaseUiState
    data class Error(
        val message: String,
        val release: OwnerReleaseMetadata? = null
    ) : OwnerReleaseUiState
}

data class AdminDashboardUiState(
    val accessState: AdminAccessState = AdminAccessState.SignedOut,
    val dataState: AdminDashboardDataState = AdminDashboardDataState.Idle,
    val activityState: ActivityDashboardState = ActivityDashboardState.Idle,
    val activityFilter: ActivityFilterState = ActivityFilterState(),
    val retentionMessage: String? = null,
    val isSavingRetention: Boolean = false,
    val ownerReleaseState: OwnerReleaseUiState = OwnerReleaseUiState.Idle,
    val authErrorMessage: String? = null,
    val isSigningIn: Boolean = false
)

class AdminDashboardViewModel(
    private val repository: AdminAnalyticsRepository,
    private val ownerReleaseRepository: OwnerReleaseRepository? = null,
    private val userActivityRepository: UserActivityRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminDashboardUiState(accessState = repository.currentAdminAccessState())
    )
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    internal var accessStateEvaluator: () -> AdminAccessState = {
        repository.currentAdminAccessState()
    }

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        val access = AdminAccessEvaluator.evaluate(
            email = user?.email,
            emailVerified = user?.isEmailVerified == true
        )
        applyAccessTransition(access)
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

    internal fun applyAccessTransition(access: AdminAccessState) {
        val previous = _uiState.value.accessState
        if (access is AdminAccessState.Authorized) {
            _uiState.value = _uiState.value.copy(
                accessState = access,
                isSigningIn = false,
                dataState = if (previous is AdminAccessState.Authorized) _uiState.value.dataState
                else AdminDashboardDataState.Idle,
                activityState = if (previous is AdminAccessState.Authorized) _uiState.value.activityState
                else ActivityDashboardState.Idle,
                ownerReleaseState = if (previous is AdminAccessState.Authorized) {
                    _uiState.value.ownerReleaseState
                } else {
                    OwnerReleaseUiState.Idle
                }
            )
            if (previous !is AdminAccessState.Authorized) {
                refreshStats()
            }
        } else {
            // Immediately wipe all admin data, activity logs, filters, and cached private APKs on sign-out or non-owner switch
            ownerReleaseRepository?.clearCachedApks()
            _uiState.value = _uiState.value.copy(
                accessState = access,
                isSigningIn = false,
                dataState = AdminDashboardDataState.Idle,
                activityState = ActivityDashboardState.Idle,
                activityFilter = ActivityFilterState(),
                retentionMessage = null,
                isSavingRetention = false,
                ownerReleaseState = OwnerReleaseUiState.Idle
            )
        }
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
        val access = accessStateEvaluator()
        _uiState.value = _uiState.value.copy(authErrorMessage = null)
        applyAccessTransition(access)
    }

    fun updateActivityFilter(transform: (ActivityFilterState) -> ActivityFilterState) {
        if (accessStateEvaluator() !is AdminAccessState.Authorized) return
        _uiState.value = _uiState.value.copy(
            activityFilter = transform(_uiState.value.activityFilter)
        )
    }

    fun resetActivityFilter() {
        if (accessStateEvaluator() !is AdminAccessState.Authorized) return
        _uiState.value = _uiState.value.copy(activityFilter = ActivityFilterState())
    }

    fun refreshStats() {
        val access = accessStateEvaluator()
        if (access !is AdminAccessState.Authorized) {
            ownerReleaseRepository?.clearCachedApks()
            _uiState.value = _uiState.value.copy(
                accessState = access,
                dataState = AdminDashboardDataState.Idle,
                activityState = ActivityDashboardState.Idle,
                ownerReleaseState = OwnerReleaseUiState.Idle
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
        refreshActivity()
        refreshOwnerRelease()
    }

    fun refreshActivity() {
        val activityRepo = userActivityRepository ?: return
        val access = accessStateEvaluator()
        if (access !is AdminAccessState.Authorized) {
            _uiState.value = _uiState.value.copy(
                accessState = access,
                activityState = ActivityDashboardState.Idle
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                activityState = ActivityDashboardState.Loading,
                retentionMessage = null
            )
            val result = activityRepo.loadActivityDashboardData()
            if (accessStateEvaluator() !is AdminAccessState.Authorized) {
                _uiState.value = _uiState.value.copy(activityState = ActivityDashboardState.Idle)
                return@launch
            }
            _uiState.value = if (result.isSuccess) {
                _uiState.value.copy(
                    activityState = ActivityDashboardState.Loaded(result.getOrThrow())
                )
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage
                    ?: "செயல்பாட்டுப் பதிவுகளைப் பெற முடியவில்லை."
                _uiState.value.copy(
                    activityState = ActivityDashboardState.Error(msg)
                )
            }
        }
    }

    fun saveRetentionPolicy(retentionDays: Int, showDisplayNames: Boolean) {
        val activityRepo = userActivityRepository ?: return
        if (accessStateEvaluator() !is AdminAccessState.Authorized) {
            _uiState.value = _uiState.value.copy(
                activityState = ActivityDashboardState.Idle,
                retentionMessage = null
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSavingRetention = true, retentionMessage = null)
            val result = activityRepo.saveRetentionPolicy(retentionDays, showDisplayNames)
            if (accessStateEvaluator() !is AdminAccessState.Authorized) {
                _uiState.value = _uiState.value.copy(
                    isSavingRetention = false,
                    activityState = ActivityDashboardState.Idle,
                    retentionMessage = null
                )
                return@launch
            }
            if (result.isSuccess) {
                val updatedPolicy = result.getOrThrow()
                val current = _uiState.value.activityState
                val nextActivity = if (current is ActivityDashboardState.Loaded) {
                    ActivityDashboardState.Loaded(current.data.copy(retentionPolicy = updatedPolicy))
                } else {
                    current
                }
                _uiState.value = _uiState.value.copy(
                    isSavingRetention = false,
                    activityState = nextActivity,
                    retentionMessage = "தரவு சேமிப்புக் கொள்கை புதுப்பிக்கப்பட்டது."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isSavingRetention = false,
                    retentionMessage = result.exceptionOrNull()?.localizedMessage
                        ?: "கொள்கையைச் சேமிக்க முடியவில்லை."
                )
            }
        }
    }

    fun refreshOwnerRelease() {
        val releaseRepo = ownerReleaseRepository ?: return
        val access = accessStateEvaluator()
        if (access !is AdminAccessState.Authorized) {
            releaseRepo.clearCachedApks()
            _uiState.value = _uiState.value.copy(
                accessState = access,
                ownerReleaseState = OwnerReleaseUiState.Idle
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(ownerReleaseState = OwnerReleaseUiState.Loading)
            val result = releaseRepo.fetchLatestRelease()
            _uiState.value = if (result.isSuccess) {
                val release = result.getOrNull()
                if (release == null) {
                    _uiState.value.copy(ownerReleaseState = OwnerReleaseUiState.NoRelease)
                } else {
                    _uiState.value.copy(ownerReleaseState = OwnerReleaseUiState.Available(release))
                }
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage ?: "வெளியீட்டு விவரங்களைப் பெற முடியவில்லை."
                _uiState.value.copy(ownerReleaseState = OwnerReleaseUiState.Error(message = msg))
            }
        }
    }

    fun downloadOwnerApk(release: OwnerReleaseMetadata) {
        val releaseRepo = ownerReleaseRepository ?: return
        val access = accessStateEvaluator()
        if (access !is AdminAccessState.Authorized) {
            releaseRepo.clearCachedApks()
            _uiState.value = _uiState.value.copy(
                accessState = access,
                ownerReleaseState = OwnerReleaseUiState.Idle
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                ownerReleaseState = OwnerReleaseUiState.Downloading(release, progressPercent = 0)
            )
            val downloadResult = releaseRepo.downloadVerifiedApk(release) { pct ->
                if (accessStateEvaluator() is AdminAccessState.Authorized) {
                    _uiState.value = _uiState.value.copy(
                        ownerReleaseState = OwnerReleaseUiState.Downloading(release, progressPercent = pct)
                    )
                }
            }
            if (accessStateEvaluator() !is AdminAccessState.Authorized) {
                releaseRepo.clearCachedApks()
                _uiState.value = _uiState.value.copy(ownerReleaseState = OwnerReleaseUiState.Idle)
                return@launch
            }
            _uiState.value = when (downloadResult) {
                is OwnerReleaseDownloadResult.Success -> _uiState.value.copy(
                    ownerReleaseState = OwnerReleaseUiState.Downloaded(
                        release = release,
                        file = downloadResult.file,
                        sha256Hex = downloadResult.sha256Hex
                    )
                )
                is OwnerReleaseDownloadResult.Failure -> _uiState.value.copy(
                    ownerReleaseState = OwnerReleaseUiState.Error(
                        message = downloadResult.error.localizedMessage ?: "APK பதிவிறக்கம் தோல்வியடைந்தது.",
                        release = release
                    )
                )
            }
        }
    }

    fun openDownloadedApk(context: Context): Result<Unit> {
        val releaseRepo = ownerReleaseRepository
            ?: return Result.failure(IllegalStateException("Release repository unavailable."))
        if (accessStateEvaluator() !is AdminAccessState.Authorized) {
            return Result.failure(SecurityException("Owner authorization required."))
        }
        val state = _uiState.value.ownerReleaseState as? OwnerReleaseUiState.Downloaded
            ?: return Result.failure(IllegalStateException("No verified APK downloaded."))
        return runCatching {
            val intent = releaseRepo.buildInstallIntent(context, state.file)
            context.startActivity(intent)
        }
    }

    suspend fun saveDownloadedApkToUri(targetUri: Uri): Result<Unit> {
        val releaseRepo = ownerReleaseRepository
            ?: return Result.failure(IllegalStateException("Release repository unavailable."))
        if (accessStateEvaluator() !is AdminAccessState.Authorized) {
            return Result.failure(SecurityException("Owner authorization required."))
        }
        val state = _uiState.value.ownerReleaseState as? OwnerReleaseUiState.Downloaded
            ?: return Result.failure(IllegalStateException("No verified APK downloaded."))
        return releaseRepo.copyVerifiedApkToUri(state.file, targetUri)
    }

    class Factory(
        private val repository: AdminAnalyticsRepository,
        private val ownerReleaseRepository: OwnerReleaseRepository? = null,
        private val userActivityRepository: UserActivityRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminDashboardViewModel(repository, ownerReleaseRepository, userActivityRepository) as T
        }
    }
}
