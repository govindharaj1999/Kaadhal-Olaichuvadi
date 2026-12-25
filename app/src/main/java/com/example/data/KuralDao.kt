package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class SectionCount(
    val sectionId: String,
    val count: Int
)

data class CollectionCount(
    val collectionId: String,
    val count: Int
)

@Dao
interface KuralDao {

    @Query("SELECT collectionId, COUNT(*) AS count FROM kurals GROUP BY collectionId")
    fun getCollectionCounts(): Flow<List<CollectionCount>>

    @Query("SELECT sectionId, COUNT(*) AS count FROM kurals WHERE collectionId = :collectionId GROUP BY sectionId")
    fun getSectionCountsByCollection(collectionId: String): Flow<List<SectionCount>>

    @Query("SELECT * FROM kurals WHERE collectionId = :collectionId AND sectionId = :sectionId ORDER BY sortOrder ASC")
    fun getKuralsBySection(collectionId: String, sectionId: String): Flow<List<KuralEntity>>

    @Query("SELECT * FROM kurals WHERE collectionId = :collectionId AND isFavourite = 1 ORDER BY kuralNumber ASC")
    fun getFavouriteKurals(collectionId: String): Flow<List<KuralEntity>>

    @Query("SELECT * FROM kurals WHERE collectionId = :collectionId AND kuralNumber = :kuralNumber LIMIT 1")
    fun observeKural(collectionId: String, kuralNumber: Int): Flow<KuralEntity?>

    @Query(
        """
        SELECT * FROM kurals
        WHERE collectionId = :collectionId
          AND (
               CAST(kuralNumber AS TEXT) LIKE '%' || :query || '%'
            OR line1 LIKE '%' || :query || '%'
            OR line2 LIKE '%' || :query || '%'
            OR meaning LIKE '%' || :query || '%'
            OR explanation LIKE '%' || :query || '%'
            OR realLifeExample LIKE '%' || :query || '%'
            OR lifeLesson LIKE '%' || :query || '%'
            OR chapterName LIKE '%' || :query || '%'
            OR paalName LIKE '%' || :query || '%'
          )
        ORDER BY CASE WHEN CAST(kuralNumber AS TEXT) = :query THEN 0 ELSE 1 END,
                 kuralNumber ASC
        LIMIT 150
        """
    )
    fun searchKurals(collectionId: String, query: String): Flow<List<KuralEntity>>

    @Query("UPDATE kurals SET isFavourite = :isFavourite WHERE uid = :uid")
    suspend fun updateFavourite(uid: String, isFavourite: Boolean)

    @Query("SELECT COUNT(*) FROM kurals WHERE collectionId = :collectionId")
    suspend fun getCountByCollection(collectionId: String): Int

    @Query("SELECT COUNT(*) FROM (SELECT DISTINCT line1, line2 FROM kurals WHERE collectionId = :collectionId)")
    suspend fun getDistinctCoupletCountByCollection(collectionId: String): Int

    @Query("SELECT kuralNumber FROM kurals WHERE collectionId = :collectionId AND isFavourite = 1")
    suspend fun getFavouriteNumbers(collectionId: String): List<Int>

    @Query("SELECT kuralNumber FROM kurals WHERE collectionId = :collectionId ORDER BY sortOrder ASC")
    suspend fun getKuralNumbers(collectionId: String): List<Int>

    @Query("SELECT * FROM kurals WHERE collectionId = :collectionId AND kuralNumber IN (:numbers) ORDER BY kuralNumber ASC")
    suspend fun getKuralsByNumbers(collectionId: String, numbers: List<Int>): List<KuralEntity>

    @Query("DELETE FROM kurals WHERE collectionId = :collectionId")
    suspend fun deleteByCollection(collectionId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(kurals: List<KuralEntity>)

    @Transaction
    suspend fun replaceCollectionPreservingFavourites(
        collectionId: String,
        kurals: List<KuralEntity>
    ) {
        val favouriteSet = getFavouriteNumbers(collectionId).toSet()
        deleteByCollection(collectionId)
        val withFavs = if (favouriteSet.isEmpty()) {
            kurals
        } else {
            kurals.map { it.copy(isFavourite = it.kuralNumber in favouriteSet) }
        }
        insertAll(withFavs)
    }
}
