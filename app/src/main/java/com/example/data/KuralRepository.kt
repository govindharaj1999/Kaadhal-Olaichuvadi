package com.example.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class KuralRepository(
    private val context: Context,
    private val kuralDao: KuralDao,
    private val preferencesRepository: PreferencesRepository
) {
    private val seedMutex = Mutex()

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            withContext(Dispatchers.IO) {
                // 1. Classical Thiruvalluvar collection (1,330)
                val tvCount = kuralDao.getCountByCollection(KuralCollection.THIRUVALLUVAR.id)
                val tvDistinct = kuralDao.getDistinctCoupletCountByCollection(KuralCollection.THIRUVALLUVAR.id)
                if (tvCount != KuralCollection.THIRUVALLUVAR.expectedCount ||
                    tvDistinct != KuralCollection.THIRUVALLUVAR.expectedCount
                ) {
                    val tvKurals = KuralSeedData.loadThiruvalluvarFromAssets(context)
                    kuralDao.replaceCollectionPreservingFavourites(
                        collectionId = KuralCollection.THIRUVALLUVAR.id,
                        kurals = tvKurals
                    )
                }

                // 2. Original Kaadhal collection (1,330 original couplets)
                val origCount = kuralDao.getCountByCollection(KuralCollection.ORIGINAL_KAADHAL.id)
                val origDistinct = kuralDao.getDistinctCoupletCountByCollection(KuralCollection.ORIGINAL_KAADHAL.id)
                if (origCount != KuralCollection.ORIGINAL_KAADHAL.expectedCount ||
                    origDistinct != KuralCollection.ORIGINAL_KAADHAL.expectedCount
                ) {
                    val origKurals = KuralSeedData.loadOriginalKaadhalFromAssets(context)
                    if (origKurals.isNotEmpty()) {
                        kuralDao.replaceCollectionPreservingFavourites(
                            collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
                            kurals = origKurals
                        )
                    }
                }
            }
        }
    }

    fun observeActiveCollection(): Flow<KuralCollection> =
        preferencesRepository.activeCollectionId.map { KuralCollection.fromId(it) }

    suspend fun setActiveCollection(collection: KuralCollection) {
        preferencesRepository.setActiveCollectionId(collection.id)
    }

    fun observeCollectionCounts(): Flow<Map<String, Int>> =
        kuralDao.getCollectionCounts().map { rows ->
            rows.associate { it.collectionId to it.count }
        }

    fun observeSectionCounts(collection: KuralCollection): Flow<Map<String, Int>> =
        kuralDao.getSectionCountsByCollection(collection.id).map { rows ->
            rows.associate { it.sectionId to it.count }
        }

    fun observeKuralsBySection(collection: KuralCollection, sectionId: String): Flow<List<KuralEntity>> =
        kuralDao.getKuralsBySection(collection.id, sectionId)

    fun observeFavouriteKurals(collection: KuralCollection): Flow<List<KuralEntity>> =
        kuralDao.getFavouriteKurals(collection.id)

    fun observeKural(collection: KuralCollection, kuralNumber: Int): Flow<KuralEntity?> =
        kuralDao.observeKural(collection.id, kuralNumber)

    fun searchKurals(collection: KuralCollection, query: String): Flow<List<KuralEntity>> =
        kuralDao.searchKurals(collection.id, query.trim())

    suspend fun getKuralsByNumbers(collection: KuralCollection, numbers: List<Int>): List<KuralEntity> {
        if (numbers.isEmpty()) return emptyList()
        return numbers.chunked(500).flatMap { chunk ->
            kuralDao.getKuralsByNumbers(collection.id, chunk)
        }.sortedBy { it.kuralNumber }
    }

    suspend fun toggleFavourite(kural: KuralEntity) {
        kuralDao.updateFavourite(kural.uid, !kural.isFavourite)
    }

    suspend fun getDailyKural(collection: KuralCollection): KuralEntity? {
        ensureSeeded()
        val numbers = kuralDao.getKuralNumbers(collection.id)
        if (numbers.isEmpty()) return null
        val candidatePool = if (collection == KuralCollection.THIRUVALLUVAR) {
            numbers.filter { it in 1081..1330 }.ifEmpty { numbers }
        } else {
            numbers
        }
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val dailyNumber = preferencesRepository.getOrAssignDailyKuralNumber(
            collectionId = collection.id,
            todayKey = todayKey,
            availableNumbers = candidatePool
        )
        return kuralDao.observeKural(collection.id, dailyNumber).first()
    }
}
