package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mantras")
data class MantraEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val devanagari: String,
    val transliteration: String,
    val meaning: String,
    val deity: String,
    val recommendedCount: Int = 108,
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chant_sessions")
data class ChantSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mantraId: Long,
    val mantraTitle: String,
    val beadsCompleted: Int,
    val targetPerMala: Int,
    val malasCompleted: Int,
    val durationSeconds: Int,
    val dateKey: String, // YYYY-MM-DD in device local timezone
    val completedAtMillis: Long = System.currentTimeMillis(),
)
