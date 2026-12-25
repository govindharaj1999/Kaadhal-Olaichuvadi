package com.example.data

import android.content.Context
import com.example.analytics.AdminAnalyticsRepository
import com.example.analytics.AnalyticsManager
import com.example.analytics.FirstOpenTimestampTracker
import com.example.analytics.OwnerReleaseRepository
import com.example.analytics.UserActivityRepository
import com.example.audio.HumanAudioRepository
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    val preferencesRepository = PreferencesRepository(appContext)
    val analyticsManager = AnalyticsManager(appContext, preferencesRepository)
    val firstOpenTimestampTracker = FirstOpenTimestampTracker(appContext, preferencesRepository)
    val adminAnalyticsRepository = AdminAnalyticsRepository(
        context = appContext,
        preferencesRepository = preferencesRepository,
        analyticsManager = analyticsManager
    )
    val userActivityRepository = UserActivityRepository(
        context = appContext,
        preferencesRepository = preferencesRepository
    )
    val ownerReleaseRepository = OwnerReleaseRepository(appContext)
    val humanAudioRepository = HumanAudioRepository(appContext)
    val qrCodeRepository = QrCodeRepository(appContext)
    val kuralTranslationRepository = KuralTranslationRepository(appContext)
    val kuralAiTranslator = KuralAiTranslator(appContext)
    val kuralRepository = KuralRepository(
        context = appContext,
        kuralDao = database.kuralDao(),
        preferencesRepository = preferencesRepository
    )
    val translationGenerationStore = TranslationGenerationStore(appContext)
    val translationBatchManager = TranslationBatchManager(
        translationRepository = kuralTranslationRepository,
        generationStore = translationGenerationStore,
        sourceLoader = { collection ->
            kuralRepository.ensureSeeded()
            kuralRepository.getKuralsByNumbers(collection, (1..collection.expectedCount).toList())
        },
        batchExecutor = { language, batch ->
            kuralAiTranslator.translateBatch(language, batch)
        },
        isOwnerAuthorized = {
            userActivityRepository.currentAccessState() is com.example.analytics.AdminAccessState.Authorized
        }
    )
}
