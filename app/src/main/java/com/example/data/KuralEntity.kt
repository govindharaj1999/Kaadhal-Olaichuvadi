package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "kurals",
    indices = [
        Index(value = ["collectionId", "kuralNumber"], unique = true),
        Index(value = ["collectionId", "line1", "line2"], unique = true)
    ]
)
data class KuralEntity(
    @PrimaryKey val uid: String,
    val collectionId: String,
    val kuralNumber: Int,
    val id: Int = kuralNumber,
    val sectionId: String,
    val paalName: String = "",
    val chapterNumber: Int = 0,
    val chapterName: String,
    val line1: String,
    val line2: String,
    val meaning: String,
    val explanation: String,
    val realLifeExample: String = "",
    val lifeLesson: String = "",
    val isFavourite: Boolean = false,
    val sortOrder: Int = kuralNumber
) {
    val collection: KuralCollection
        get() = KuralCollection.fromId(collectionId)

    companion object {
        fun makeUid(collectionId: String, kuralNumber: Int): String = "${collectionId}_$kuralNumber"
    }
}
