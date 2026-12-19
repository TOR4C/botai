package com.companionai.app.data.local

import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.RoomDatabase

@Entity(tableName = "personas")
data class PersonaEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val roleLabel: String,
    val systemPrompt: String,
    val forbiddenWords: String = "",
    val maxSentences: Int = 2,
    val ttsVoiceId: String = "Kore",
    val defaultSpeechStyle: String = "santai dan natural",
    val fallbackPitch: Float = 1.0f,
    val fallbackSpeed: Float = 1.0f,
    val avatarEngine: String = "VRM",
    val avatarModelPath: String = "models/default_procedural",
    val cameraFraming: String = "upper_body",
    val avatarScale: Float = 1.0f,
    val accentColorHex: String = "#2BD4E0"
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderName: String,
    val personaId: String?,
    val personaName: String?,
    val content: String,
    val isUser: Boolean,
    val emotion: String = "NEUTRAL",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "audio_cache")
data class AudioCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personaId: String,
    val triggerType: String, // "JOIN", "GIFT", "EMERGENCY"
    val transcript: String,
    val filePath: String,
    val emotion: String = "HAPPY"
)

@Database(
    entities = [
        PersonaEntity::class,
        ChatMessageEntity::class,
        AudioCacheEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun personaDao(): PersonaDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun audioCacheDao(): AudioCacheDao
}
