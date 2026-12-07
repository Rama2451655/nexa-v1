package com.riya.assistant.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AssistantState {
    IDLE, LISTENING, THINKING, SPEAKING
}

enum class AiEngineMode(val label: String) {
    GEMINI_CLOUD("Gemini Cloud"),
    GEMINI_LIVE("Gemini Live"),
    QWEN_OFFLINE("Qwen Offline"),
    AUTO_HYBRID("Auto (Online + Offline Fallback)")
}

enum class FeatureStatus(val label: String) {
    READY("Ready"),
    NEEDS_SETUP("Needs Setup"),
    PERMISSION_REQUIRED("Permission Required"),
    UNAVAILABLE("Unavailable")
}

enum class FeatureCategory(val label: String) {
    AI_VOICE("AI & Voice"),
    PHONE_CALLS("Phone & Calls"),
    MESSAGING_PAY("WhatsApp & Payments"),
    MEDIA_PRODUCTIVITY("Media, Reels & Notes"),
    SYSTEM_PRIVACY("Settings & Security")
}

data class RiyaSettings(
    val assistantName: String = "Nexa",
    val ownerName: String = "RK",
    val wakeWordEnabled: Boolean = true,
    val wakePhrase: String = "Hey Nexa",
    val silentAutoListen: Boolean = true,
    val engineMode: AiEngineMode = AiEngineMode.AUTO_HYBRID,
    val geminiModel: String = "gemini-2.5-flash",
    val languageTag: String = "en-IN",
    val speechRate: Float = 1.02f,
    val speechPitch: Float = 1.0f,
    val defaultCity: String = "Hanamkonda",
    val preferredMusicApp: String = "Spotify",
    val preferredUpiApp: String = "Google Pay",
    val reducedMotion: Boolean = false,
    val lowPerformanceMode: Boolean = false,
    val announceIncomingCalls: Boolean = true,
    val onboardingCompleted: Boolean = false
)

data class FeatureItem(
    val id: String,
    val title: String,
    val category: FeatureCategory,
    val description: String,
    val voiceExamples: List<String>,
    val permissions: List<String>,
    val status: FeatureStatus,
    val statusReason: String
)

data class PendingActionProposal(
    val id: String,
    val kind: ActionKind,
    val title: String,
    val detail: String,
    val targetPackageOrUri: String? = null,
    val recipient: String? = null,
    val amount: String? = null,
    val messageBody: String? = null
)

enum class ActionKind {
    UPI_PAYMENT,
    WHATSAPP_MESSAGE,
    WHATSAPP_CALL,
    PHONE_CALL
}

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val text: String,
    val engineUsed: String = "Nexa Core",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes_reminders")
data class NoteReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val content: String,
    val triggerAtMillis: Long? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_contacts")
data class SavedContactEntity(
    @PrimaryKey val normalizedName: String,
    val displayName: String,
    val phoneNumber: String
)
