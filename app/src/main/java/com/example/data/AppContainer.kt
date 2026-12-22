package com.example.data

import android.content.Context
import com.example.analytics.AdminAnalyticsRepository
import com.example.analytics.AnalyticsManager
import com.example.audio.HumanAudioRepository
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    val preferencesRepository = PreferencesRepository(appContext)
    val analyticsManager = AnalyticsManager(appContext, preferencesRepository)
    val adminAnalyticsRepository = AdminAnalyticsRepository(
        context = appContext,
        preferencesRepository = preferencesRepository,
        analyticsManager = analyticsManager
    )
    val humanAudioRepository = HumanAudioRepository(appContext)
    val qrCodeRepository = QrCodeRepository(appContext)
    val kuralRepository = KuralRepository(
        context = appContext,
        kuralDao = database.kuralDao(),
        preferencesRepository = preferencesRepository
    )
}
