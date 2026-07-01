package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "apps")
data class AppEntity(
    @PrimaryKey val packageName: String,
    val name: String,
    val developer: String,
    val category: String, // GAMES, PRODUCTIVITY, SOCIAL, UTILITIES, MUSIC
    val rating: Float,
    val ratingCount: Int,
    val sizeMb: Float,
    val downloads: String,
    val description: String,
    val isInstalled: Boolean = false,
    val installProgress: Float = 0f,
    val version: String = "1.0.0",
    val isFeatured: Boolean = false,
    val price: Double = 0.0, // 0.0 means Free
    val accentColorHex: String = "#1A73E8",
    val secondaryColorHex: String = "#34A853",
    val longDescription: String = "",
    val miniAppType: String = "" // "RUNNER", "SYNTH", "KANBAN", "VAULT", ""
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val appPackageName: String,
    val userName: String,
    val rating: Int,
    val comment: String,
    val timestamp: Long = System.currentTimeMillis(),
    val avatarColorHex: String = "#4285F4"
)
