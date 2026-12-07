package com.riya.assistant.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.media.AudioManager
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.riya.assistant.ai.AiEngineRouter
import com.riya.assistant.ai.CommandIntent
import com.riya.assistant.ai.NexaLanguage
import com.riya.assistant.core.AppForeground
import com.riya.assistant.ai.WakeMatchResult
import com.riya.assistant.core.model.ActionKind
import com.riya.assistant.core.model.AiEngineMode
import com.riya.assistant.core.model.AssistantState
import com.riya.assistant.core.model.ChatMessageEntity
import com.riya.assistant.core.model.FeatureCategory
import com.riya.assistant.core.model.FeatureItem
import com.riya.assistant.core.model.FeatureStatus
import com.riya.assistant.core.model.NoteReminderEntity
import com.riya.assistant.core.model.PendingActionProposal
import com.riya.assistant.core.model.RiyaSettings
import com.riya.assistant.core.model.SavedContactEntity
import com.riya.assistant.core.security.KeystoreCryptoManager
import com.riya.assistant.core.storage.RiyaDatabase
import com.riya.assistant.core.storage.SettingsDataStore
import com.riya.assistant.service.NexaAccessibilityService
import com.riya.assistant.service.NexaInCallService
import com.riya.assistant.service.NexaMediaNotificationListener
import com.riya.assistant.service.NexaOverlayService
import com.riya.assistant.service.RiyaVoiceForegroundService
import com.riya.assistant.service.WakeBridge
import com.riya.assistant.voice.NexaLiveVoiceClient
import com.riya.assistant.voice.VoiceAndSystemController
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.UUID

class RiyaViewModel(app: Application) : AndroidViewModel(app) {

    private val crypto = KeystoreCryptoManager()
    private val settingsStore = SettingsDataStore(app, crypto)
    private val db = RiyaDatabase.get(app)
    private val router = AiEngineRouter()

    private var activityRef: WeakReference<Activity>? = null

    private val _assistantState = MutableStateFlow(AssistantState.IDLE)
    val assistantState: StateFlow<AssistantState> = _assistantState.asStateFlow()

    private val _liveTranscript = MutableStateFlow("")
    val liveTranscript: StateFlow<String> = _liveTranscript.asStateFlow()

    private val _lastHeardExact = MutableStateFlow("")
    val lastHeardExact: StateFlow<String> = _lastHeardExact.asStateFlow()

    private val _isContinuousDictationActive = MutableStateFlow(false)
    val isContinuousDictationActive: StateFlow<Boolean> = _isContinuousDictationActive.asStateFlow()

    private val _pendingContactChoices = MutableStateFlow<List<VoiceAndSystemController.ContactCandidate>>(emptyList())
    val pendingContactChoices: StateFlow<List<VoiceAndSystemController.ContactCandidate>> = _pendingContactChoices.asStateFlow()

    private val safeHandler = CoroutineExceptionHandler { _, t ->
        android.util.Log.e("NexaViewModel", "Background task failed", t)
        _assistantState.value = AssistantState.IDLE
        _lastError.value = "Something went wrong: ${t.localizedMessage ?: t.javaClass.simpleName}"
    }

    private val _pendingWhatsAppChoices = MutableStateFlow<List<VoiceAndSystemController.ContactCandidate>>(emptyList())
    val pendingWhatsAppChoices: StateFlow<List<VoiceAndSystemController.ContactCandidate>> = _pendingWhatsAppChoices.asStateFlow()

    private var pendingWhatsAppMessage: String? = null

    private val _isLiveConversationActive = MutableStateFlow(false)
    val isLiveConversationActive: StateFlow<Boolean> = _isLiveConversationActive.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingActionProposal?>(null)
    val pendingAction: StateFlow<PendingActionProposal?> = _pendingAction.asStateFlow()

    private val _hasApiKey = MutableStateFlow(false)
    val hasApiKey: StateFlow<Boolean> = _hasApiKey.asStateFlow()

    private val _hasDevicePin = MutableStateFlow(false)
    val hasDevicePin: StateFlow<Boolean> = _hasDevicePin.asStateFlow()

    private val _hasVaultPass = MutableStateFlow(false)
    val hasVaultPass: StateFlow<Boolean> = _hasVaultPass.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val navigationEvent: SharedFlow<String> = _navigationEvent.asSharedFlow()

    val settings: StateFlow<RiyaSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RiyaSettings())

    val messages: StateFlow<List<ChatMessageEntity>> = db.chatDao().observeMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notesAndReminders: StateFlow<List<NoteReminderEntity>> = db.noteReminderDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<SavedContactEntity>> = db.contactDao().observeContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val controller = VoiceAndSystemController(
        context = app,
        onStateChanged = { _assistantState.value = it },
        onPartialSpeech = { _liveTranscript.value = it },
        onSpeechResult = { spoken -> onFinalSpeechHeard(spoken) },
        onSpeechError = { err -> _lastError.value = err },
        isContinuousDictationActiveProvider = { _isContinuousDictationActive.value }
    )

    private val liveVoiceClient = NexaLiveVoiceClient(
        onStateChanged = { _assistantState.value = it },
        onUserTranscript = { tx ->
            _liveTranscript.value = tx
            _lastHeardExact.value = tx
        },
        onAssistantTranscript = { tx ->
            viewModelScope.launch(safeHandler) {
                db.chatDao().insert(ChatMessageEntity(sender = "riya", text = tx, engineUsed = "Gemini Live (Real-Time)"))
            }
        },
        onSessionClosed = {
            _isLiveConversationActive.value = false
            _liveTranscript.value = ""
        },
        onError = { err ->
            _isLiveConversationActive.value = false
            _lastError.value = err
        }
    )

    private var wakeTileVisible = false

    /** Google-style continued conversation: keep listening for follow-ups until silence or "thanks/bye". */
    @Volatile
    private var conversationMode = false

    fun markWakeTriggered() {
        wakeTileVisible = true
    }

    fun startWakeServiceIfEnabled() {
        viewModelScope.launch(safeHandler) {
            val s = settingsStore.settingsFlow.first()
            val ctx = getApplication<Application>()
            val micOk = ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (s.wakeWordEnabled && micOk) {
                runCatching {
                    ContextCompat.startForegroundService(ctx, Intent(ctx, RiyaVoiceForegroundService::class.java))
                }
            }
        }
    }

    init {
        WakeBridge.handler = { heard ->
            markWakeTriggered()
            conversationMode = true
            controller.stopSpeaking()
            submitCommand(heard, fromVoice = true)
        }
        WakeBridge.busyProvider = {
            _assistantState.value != AssistantState.IDLE || _isLiveConversationActive.value
        }
        startWakeServiceIfEnabled()
        // Continued conversation ends after a few seconds of silence (nobody answered the follow-up).
        viewModelScope.launch(safeHandler) {
            _assistantState.collectLatest { st ->
                if (st == AssistantState.IDLE && conversationMode) {
                    delay(7000)
                    if (_assistantState.value == AssistantState.IDLE) conversationMode = false
                }
            }
        }
        // The Nexa tile follows the assistant state after a wake-name trigger and hides when idle.
        viewModelScope.launch(safeHandler) {
            _assistantState.collectLatest { st ->
                if (!wakeTileVisible) return@collectLatest
                val ctx = getApplication<Application>()
                if (st == AssistantState.IDLE) {
                    delay(2500)
                    if (_assistantState.value == AssistantState.IDLE && wakeTileVisible) {
                        wakeTileVisible = false
                        NexaOverlayService.hidePopup(ctx)
                    }
                } else {
                    val label = when (st) {
                        AssistantState.LISTENING -> "Listening..."
                        AssistantState.THINKING -> "Thinking..."
                        AssistantState.SPEAKING -> "Speaking..."
                        else -> "Nexa"
                    }
                    NexaOverlayService.showPopup(ctx, st, label, "Nexa is active")
                }
            }
        }
        viewModelScope.launch(safeHandler) {
            _hasApiKey.value = settingsStore.getDecryptedApiKey().isNotBlank()
            _hasVaultPass.value = settingsStore.hasVaultPassphrase()
            _hasDevicePin.value = settingsStore.getDevicePin().isNotEmpty()
            val existing = db.chatDao().observeMessages().first()
            if (existing.isEmpty()) {
                val cur = settings.value
                db.chatDao().insert(
                    ChatMessageEntity(
                        sender = "riya",
                        text = "Hi ${cur.ownerName}, I'm ${cur.assistantName}. Say \"Nexa\", \"Hey Nexa\", or \"Ok Nexa\"—I listen silently with zero beep sound.",
                        engineUsed = "Nexa Core"
                    )
                )
            }
        }

        // Countdown ticker for due timers and reminders
        viewModelScope.launch(safeHandler) {
            while (true) {
                delay(5_000L)
                val now = System.currentTimeMillis()
                val due = notesAndReminders.value.filter { !it.isCompleted && it.triggerAtMillis != null && it.triggerAtMillis <= now }
                for (item in due) {
                    db.noteReminderDao().insert(item.copy(isCompleted = true))
                    val alert = if (item.type == "timer") "Timer finished: ${item.content}." else "Reminder: ${item.content}."
                    respond(alert, "Nexa Clock", settings.value, autoListenAfter = false)
                }
            }
        }
    }

    fun attachActivity(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    fun getFeatureDirectory(): List<FeatureItem> {
        val keyReady = _hasApiKey.value
        val a11yReady = NexaAccessibilityService.instance != null
        return listOf(
            FeatureItem(
                id = "wake_nexa",
                title = "Nexa / Hey Nexa / Ok Nexa (Zero Beep)",
                category = FeatureCategory.AI_VOICE,
                description = "Responds with \"Hmm, vintunna cheppu rama\" and listens silently after replies.",
                voiceExamples = listOf("Nexa", "Hey Nexa, weather in Hanamkonda", "Ok Nexa, flip a coin"),
                permissions = listOf("RECORD_AUDIO"),
                status = FeatureStatus.READY,
                statusReason = "Silent STT/TTS loop active."
            ),
            FeatureItem(
                id = "gemini_ai",
                title = "Gemini Cloud, Live & Qwen Offline",
                category = FeatureCategory.AI_VOICE,
                description = "Answers any topic with Google Search grounding when online and Qwen offline fallback when offline.",
                voiceExamples = listOf("What movies released recently in Kadapa?", "Who are you?"),
                permissions = listOf("INTERNET"),
                status = if (keyReady) FeatureStatus.READY else FeatureStatus.NEEDS_SETUP,
                statusReason = if (keyReady) "API key encrypted in Android Keystore." else "Add Gemini API key in Settings; offline mode works now."
            ),
            FeatureItem(
                id = "media_reels",
                title = "Next / Previous in Music, YouTube & Reels",
                category = FeatureCategory.MEDIA_PRODUCTIVITY,
                description = "Skips songs/videos in any media app and swipes Reels/Shorts when saying \"next\" or \"previous\".",
                voiceExamples = listOf("Next song", "Previous song", "Next"),
                permissions = listOf("NotificationListener", "AccessibilityService"),
                status = if (a11yReady) FeatureStatus.READY else FeatureStatus.NEEDS_SETUP,
                statusReason = if (a11yReady) "Accessibility & media session controls active." else "Enable Nexa Accessibility & Notification Access for Reels swipe."
            ),
            FeatureItem(
                id = "calls_announce",
                title = "Smart Calling, Contact Match & Call Announcer",
                category = FeatureCategory.PHONE_CALLS,
                description = "Announces similar contacts aloud to pick the right person, dials directly via ACTION_CALL, announces incoming callers, and answers/rejects calls.",
                voiceExamples = listOf("Call Ravi", "Answer call", "Reject call"),
                permissions = listOf("READ_CONTACTS", "CALL_PHONE", "READ_PHONE_STATE", "ANSWER_PHONE_CALLS"),
                status = FeatureStatus.READY,
                statusReason = "Supports direct ACTION_CALL, disambiguation, and incoming caller announcements."
            ),
            FeatureItem(
                id = "open_any_app",
                title = "Open Any Installed App",
                category = FeatureCategory.PHONE_CALLS,
                description = "Discovers all installed apps dynamically via PackageManager and opens any app you name.",
                voiceExamples = listOf("Open YouTube", "Open Spotify", "Open PhonePe", "Open Camera"),
                permissions = listOf("QUERY_ALL_PACKAGES"),
                status = FeatureStatus.READY,
                statusReason = "Scans all installed launcher apps dynamically."
            ),
            FeatureItem(
                id = "dictation_send",
                title = "Continuous Voice Typing & Hands-Free Send",
                category = FeatureCategory.MESSAGING_PAY,
                description = "Types every spoken sentence into the active text box until you say \"send\" or \"stop typing\".",
                voiceExamples = listOf("Start typing", "Type I am on my way", "Send"),
                permissions = listOf("AccessibilityService"),
                status = if (a11yReady) FeatureStatus.READY else FeatureStatus.NEEDS_SETUP,
                statusReason = if (a11yReady) "Accessibility text injection & Send click ready." else "Enable Nexa Accessibility service to type and send in any app."
            ),
            FeatureItem(
                id = "whatsapp_upi",
                title = "WhatsApp & Safe UPI Payments",
                category = FeatureCategory.MESSAGING_PAY,
                description = "Prepares WhatsApp chats/video calls and UPI payments (PhonePe, GPay, Paytm, BHIM) with confirmation and manual PIN.",
                voiceExamples = listOf("Pay 250 to Ravi on PhonePe", "WhatsApp 9876543210 saying Hello"),
                permissions = emptyList(),
                status = FeatureStatus.READY,
                statusReason = "Manual confirmation and manual UPI PIN entry enforced."
            ),
            FeatureItem(
                id = "screen_lock",
                title = "Screen Lock & Keystore Vault Unlock",
                category = FeatureCategory.SYSTEM_PRIVACY,
                description = "Locks the device screen on \"lock\" / \"lock them\" and verifies your encrypted passphrase on \"open lock\".",
                voiceExamples = listOf("Lock them", "Open lock"),
                permissions = listOf("AccessibilityService"),
                status = if (a11yReady) FeatureStatus.READY else FeatureStatus.NEEDS_SETUP,
                statusReason = if (a11yReady) "Screen lock & Keystore passphrase check ready." else "Enable Nexa Accessibility service for screen lock."
            )
        )
    }

    fun toggleListening() {
        if (_isLiveConversationActive.value || liveVoiceClient.isSessionActive) {
            stopRealTimeConversation()
            return
        }
        if (_assistantState.value == AssistantState.LISTENING) {
            _isContinuousDictationActive.value = false
            controller.hardResetRecognizer()
            _assistantState.value = AssistantState.IDLE
        } else {
            controller.stopSpeaking()
            WakeBridge.pauseWakeListening()
            conversationMode = true
            controller.startListeningSilent(settings.value.languageTag)
        }
    }

    fun startRealTimeConversation() {
        viewModelScope.launch(safeHandler) {
            val apiKey = settingsStore.getDecryptedApiKey()
            val cur = settings.value
            if (apiKey.isNotBlank() && (cur.engineMode == AiEngineMode.GEMINI_LIVE || cur.engineMode == AiEngineMode.AUTO_HYBRID)) {
                controller.stopSpeaking()
                controller.hardResetRecognizer()
                WakeBridge.pauseWakeListening()
                _isLiveConversationActive.value = true
                liveVoiceClient.startLiveConversation(apiKey, cur)
            } else {
                // Fallback to silent continuous turn-taking if offline / no Gemini key
                controller.startListeningSilent(cur.languageTag)
            }
        }
    }

    fun stopRealTimeConversation() {
        _isLiveConversationActive.value = false
        liveVoiceClient.stopLiveConversation()
    }

    fun stopSpeaking() {
        controller.stopSpeaking()
    }

    fun triggerOverlayPopup() {
        val ctx = getApplication<Application>()
        if (!NexaOverlayService.canDrawOverlay(ctx)) {
            NexaOverlayService.openOverlayPermissionSettings(ctx)
            return
        }
        NexaOverlayService.showPopup(
            context = ctx,
            state = AssistantState.LISTENING,
            headline = "Hmm, vintunna cheppu rama",
            subText = "Say \"Nexa\", \"Hey Nexa\", or \"Ok Nexa\""
        )
    }

    fun onFinalSpeechHeard(finalText: String) {
        val exact = finalText.trim()
        _liveTranscript.value = ""
        if (exact.isEmpty()) {
            _assistantState.value = AssistantState.IDLE
            return
        }
        _lastHeardExact.value = exact

        val curSettings = settings.value
        if (conversationMode &&
            !_isContinuousDictationActive.value &&
            _pendingWhatsAppChoices.value.isEmpty() &&
            _pendingContactChoices.value.isEmpty() &&
            _pendingAction.value == null &&
            Regex("""^(?:ok(?:ay)?[, ]+)?(?:thanks|thank you|bye|goodbye|that'?s all|that is all|no thanks|no thank you)\b.*$""", RegexOption.IGNORE_CASE)
                .matches(exact)
        ) {
            conversationMode = false
            viewModelScope.launch(safeHandler) {
                respond("Okay.", "Nexa", curSettings, autoListenAfter = false, insertDb = false)
            }
            return
        }
        val stripped = when (val wake = router.matchWakePhrase(exact, curSettings)) {
            is WakeMatchResult.WakeOnly -> {
                if (_isContinuousDictationActive.value) {
                    controller.startListeningSilent(curSettings.languageTag)
                    return
                }
                viewModelScope.launch(safeHandler) {
                    val greeting = NexaLanguage.greeting(curSettings.languageTag)
                    db.chatDao().insert(ChatMessageEntity(sender = "user", text = exact, engineUsed = "Wake Word"))
                    db.chatDao().insert(ChatMessageEntity(sender = "riya", text = greeting, engineUsed = "Nexa Wake"))
                    val apiKey = settingsStore.getDecryptedApiKey()
                    if (apiKey.isNotBlank() && curSettings.engineMode == AiEngineMode.GEMINI_LIVE) {
                        startRealTimeConversation()
                    } else {
                        respond(greeting, "Nexa Wake", curSettings, autoListenAfter = true, insertDb = false)
                    }
                }
                return
            }
            is WakeMatchResult.WakeWithCommand -> wake.command
            is WakeMatchResult.NoWakePhrase -> exact
        }

        if (_isContinuousDictationActive.value) {
            handleContinuousDictationUtterance(stripped, curSettings)
            return
        }

        if (resolvePendingContactReply(stripped, curSettings)) {
            return
        }

        if (resolvePendingWhatsAppReply(stripped, curSettings)) {
            return
        }

        submitCommand(stripped, fromVoice = true)
    }

    private fun handleContinuousDictationUtterance(utterance: String, curSettings: RiyaSettings) {
        val lower = utterance.lowercase().trim()
        val a11y = NexaAccessibilityService.instance

        when {
            lower in setOf("stop", "stop typing", "stop dictation", "cancel dictation", "exit typing") -> {
                _isContinuousDictationActive.value = false
                viewModelScope.launch(safeHandler) {
                    respond("Dictation stopped.", "Voice Typing", curSettings, autoListenAfter = false)
                }
            }
            lower in setOf("send", "send it", "send message", "send now", "submit") -> {
                _isContinuousDictationActive.value = false
                val sent = a11y?.clickSendButtonInActiveApp() == true
                viewModelScope.launch(safeHandler) {
                    respond(
                        if (sent) "Sent." else "Couldn't find a Send button on this screen.",
                        "Voice Send",
                        curSettings,
                        autoListenAfter = false
                    )
                }
            }
            lower in setOf("clear text", "delete all", "erase all") -> {
                a11y?.clearActiveInputText()
                controller.startListeningSilent(curSettings.languageTag)
            }
            else -> {
                if (a11y == null) {
                    _isContinuousDictationActive.value = false
                    viewModelScope.launch(safeHandler) {
                        respond("Enable Nexa Accessibility service to type into other apps.", "Voice Typing", curSettings, autoListenAfter = false)
                    }
                    return
                }
                val formatted = formatSpokenPunctuation(utterance)
                val typed = a11y.typeTextInActiveApp(formatted, append = true)
                if (typed) {
                    controller.startListeningSilent(curSettings.languageTag)
                } else {
                    _isContinuousDictationActive.value = false
                    viewModelScope.launch(safeHandler) {
                        respond("Tap a text box first, then say start typing.", "Voice Typing", curSettings, autoListenAfter = false)
                    }
                }
            }
        }
    }

    private fun formatSpokenPunctuation(raw: String): String {
        return raw
            .replace(Regex("""\s*\bcomma\b""", RegexOption.IGNORE_CASE), ",")
            .replace(Regex("""\s*\b(?:full stop|period)\b""", RegexOption.IGNORE_CASE), ".")
            .replace(Regex("""\s*\bquestion mark\b""", RegexOption.IGNORE_CASE), "?")
            .replace(Regex("""\s*\bexclamation mark\b""", RegexOption.IGNORE_CASE), "!")
            .replace(Regex("""\s*\bnew line\b""", RegexOption.IGNORE_CASE), "\n")
            .trim()
    }

    fun submitCommand(rawText: String, fromVoice: Boolean = false) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        _lastError.value = null

        viewModelScope.launch(safeHandler) {
            val curSettings = settings.value
            val stripped = when (val w = router.matchWakePhrase(trimmed, curSettings)) {
                is WakeMatchResult.WakeOnly -> {
                    respond(NexaLanguage.greeting(curSettings.languageTag), "Nexa Wake", curSettings, autoListenAfter = true)
                    return@launch
                }
                is WakeMatchResult.WakeWithCommand -> w.command
                is WakeMatchResult.NoWakePhrase -> trimmed
            }

            db.chatDao().insert(
                ChatMessageEntity(
                    sender = "user",
                    text = stripped,
                    engineUsed = if (fromVoice) "Voice (Exact)" else "Text"
                )
            )
            _assistantState.value = AssistantState.THINKING

            val subCommands = router.splitCompoundCommands(stripped)
            for (singleCmd in subCommands) {
                when (val intent = router.parseIntent(singleCmd, curSettings)) {
                    is CommandIntent.SwitchLanguage -> {
                        settingsStore.updateSettings { it.copy(languageTag = intent.languageTag) }
                        val newSettings = curSettings.copy(languageTag = intent.languageTag)
                        val msg = if (NexaLanguage.isTelugu(intent.languageTag)) NexaLanguage.SWITCHED_TE else NexaLanguage.SWITCHED_EN
                        respond(msg, "Language", newSettings, autoListenAfter = true)
                    }
                    is CommandIntent.NavigateHome -> {
                        val a11y = NexaAccessibilityService.instance
                        if (AppForeground.visible) {
                            _navigationEvent.tryEmit("home")
                        } else if (a11y != null) {
                            a11y.pressHome()
                        } else {
                            runCatching {
                                getApplication<Application>().startActivity(
                                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        respond("Going home.", "Navigation", curSettings, autoListenAfter = false)
                    }
                    is CommandIntent.NavigateBack -> {
                        val a11y = NexaAccessibilityService.instance
                        if (AppForeground.visible) {
                            _navigationEvent.tryEmit("back")
                            respond("Going back.", "Navigation", curSettings, autoListenAfter = false)
                        } else if (a11y != null) {
                            a11y.pressBack()
                            respond("Going back.", "Navigation", curSettings, autoListenAfter = false)
                        } else {
                            respond(
                                "Enable Nexa Accessibility service so I can press Back in other apps.",
                                "Navigation", curSettings, autoListenAfter = false
                            )
                        }
                    }
                    is CommandIntent.SearchInApp -> {
                        // Unknown app name ("search pizza in chennai") -> treat the whole thing as the query.
                        val appKnown = intent.appName == null ||
                            controller.resolveInstalledApp(intent.appName) != null ||
                            intent.appName.lowercase().replace(" ", "") in setOf("google", "web", "theweb", "internet")
                        val outcome = if (appKnown) controller.searchInApp(intent.appName, intent.query)
                        else controller.searchInApp(null, intent.rawQuery)
                        respond(outcome.message, "Search", curSettings, autoListenAfter = false)
                    }
                    is CommandIntent.LockPhone -> {
                        val locked = NexaAccessibilityService.instance?.lockDeviceScreen() == true
                        respond(
                            if (locked) "Locked." else "Enable Nexa Accessibility service first so I can lock the screen.",
                            "Device Lock",
                            curSettings,
                            autoListenAfter = false
                        )
                    }
                    is CommandIntent.UnlockPhone -> {
                        run {
                            val res = controller.wakeAndRequestUnlock(activityRef?.get())
                            val km = getApplication<Application>().getSystemService(android.content.Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
                            val reply = when {
                                res == VoiceAndSystemController.ScreenUnlockResult.UNLOCKED_OR_DISMISSED -> "Unlocked."
                                else -> {
                                    val pin = settingsStore.getDevicePin()
                                    val a11y = NexaAccessibilityService.instance
                                    when {
                                        pin.isEmpty() -> "Screen woken. Save your phone PIN in Privacy and Security so I can enter it, or unlock manually."
                                        a11y == null -> "Screen woken. Enable Nexa Accessibility service so I can enter your PIN."
                                        else -> {
                                            val entered = a11y.unlockWithPin(pin)
                                            delay(800)
                                            when {
                                                !km.isKeyguardLocked -> "Unlocked."
                                                entered -> "I entered the PIN but the phone is still locked. Check the saved PIN."
                                                else -> "I could not reach the PIN pad on this phone. Please unlock manually."
                                            }
                                        }
                                    }
                                }
                            }
                            respond(reply, "Security Guard", curSettings, autoListenAfter = false)
                        }
                    }
                    is CommandIntent.AnswerIncomingCall -> {
                        val answered = NexaInCallService.instance?.answerRingingCallNow() == true
                        respond(
                            if (answered) "Answering call." else "No ringing call found or Android requires default phone role to answer.",
                            "Call Control",
                            curSettings,
                            autoListenAfter = false
                        )
                    }
                    is CommandIntent.RejectIncomingCall -> {
                        val rejected = NexaInCallService.instance?.rejectRingingCallNow() == true
                        respond(
                            if (rejected) "Call rejected." else "No ringing call found or Android requires default phone role to reject.",
                            "Call Control",
                            curSettings,
                            autoListenAfter = false
                        )
                    }
                    is CommandIntent.DictateText -> {
                        val a11y = NexaAccessibilityService.instance
                        if (a11y == null) {
                            respond("Enable Nexa Accessibility service first so I can type into other apps.", "Voice Typing", curSettings, autoListenAfter = false)
                        } else {
                            _isContinuousDictationActive.value = true
                            if (intent.sentence.isNotBlank()) {
                                a11y.typeTextInActiveApp(formatSpokenPunctuation(intent.sentence), append = true)
                            }
                            controller.startListeningSilent(curSettings.languageTag)
                        }
                    }
                    is CommandIntent.ClearTypedText -> {
                        val cleared = NexaAccessibilityService.instance?.clearActiveInputText() == true
                        respond(if (cleared) "Cleared." else "No active text box found.", "Voice Typing", curSettings)
                    }
                    is CommandIntent.SendActiveMessage -> {
                        val sent = NexaAccessibilityService.instance?.clickSendButtonInActiveApp() == true
                        respond(
                            if (sent) "Sent." else "Couldn't find a Send button on this screen.",
                            "Voice Send",
                            curSettings,
                            autoListenAfter = false
                        )
                    }
                    is CommandIntent.SaveContact -> {
                        val norm = intent.name.lowercase().trim()
                        db.contactDao().upsert(SavedContactEntity(norm, intent.name.trim(), intent.phone.trim()))
                        respond("Saved ${intent.name} (${intent.phone}) to Nexa contacts.", "Contacts", curSettings)
                    }
                    is CommandIntent.AddNote -> {
                        db.noteReminderDao().insert(NoteReminderEntity(type = intent.listName, content = intent.content))
                        respond("Added ${intent.content} to ${intent.listName}.", "Notes", curSettings)
                    }
                    is CommandIntent.AddReminder -> {
                        val trigger = System.currentTimeMillis() + intent.minutesFromNow * 60_000L
                        db.noteReminderDao().insert(
                            NoteReminderEntity(type = "reminder", content = intent.content, triggerAtMillis = trigger)
                        )
                        respond("Reminder set for ${intent.minutesFromNow} minutes: ${intent.content}.", "Reminders", curSettings)
                    }
                    is CommandIntent.SetTimer -> {
                        db.noteReminderDao().insert(
                            NoteReminderEntity(
                                type = "timer",
                                content = intent.label,
                                triggerAtMillis = System.currentTimeMillis() + intent.seconds * 1000L
                            )
                        )
                        respond("Timer set for ${intent.label}.", "Timer", curSettings)
                    }
                    is CommandIntent.SetAlarm -> {
                        val timeLabel = "%02d:%02d".format(intent.hour24, intent.minute)
                        db.noteReminderDao().insert(
                            NoteReminderEntity(type = "alarm", content = "${intent.label} at $timeLabel")
                        )
                        respond("Alarm recorded for $timeLabel (${intent.label}).", "Alarm", curSettings)
                    }
                    is CommandIntent.Calculate -> {
                        val res = router.evaluateSimpleMath(intent.expression)
                        val reply = if (res != null) {
                            val formatted = if (res % 1.0 == 0.0) res.toLong().toString() else "%.4f".format(res)
                            "${intent.expression} equals $formatted."
                        } else {
                            "I couldn't evaluate \"${intent.expression}\"."
                        }
                        respond(reply, "Calculator", curSettings)
                    }
                    is CommandIntent.ConvertUnit -> {
                        val converted = router.convertUnit(intent.value, intent.fromUnit, intent.toUnit)
                            ?: "Unsupported conversion from ${intent.fromUnit} to ${intent.toUnit}."
                        respond(converted, "Converter", curSettings)
                    }
                    is CommandIntent.CoinOrDice -> {
                        respond(router.rollCoinOrDice(intent.isCoin, intent.sides), "Randomizer", curSettings)
                    }
                    is CommandIntent.RandomNumber -> {
                        respond(router.randomBetween(intent.min, intent.max), "Randomizer", curSettings)
                    }
                    is CommandIntent.BatteryCheck -> {
                        respond(controller.getBatterySummary(), "Battery", curSettings)
                    }
                    is CommandIntent.WeatherCheck -> {
                        respond(router.fetchWeather(intent.city), "Open-Meteo", curSettings)
                    }
                    is CommandIntent.CallContact -> {
                        handleCallRequest(intent.query, curSettings)
                    }
                    is CommandIntent.WhatsAppAction -> {
                        handleWhatsAppRequest(intent.contactOrPhone, intent.message, curSettings)
                    }
                    is CommandIntent.UpiPayment -> {
                        _pendingAction.value = PendingActionProposal(
                            id = UUID.randomUUID().toString(),
                            kind = ActionKind.UPI_PAYMENT,
                            title = "Confirm UPI Payment (${intent.appName})",
                            detail = "Pay ₹${intent.amount} to ${intent.recipient} via ${intent.appName}. Enter your UPI PIN manually inside the payment app.",
                            recipient = intent.recipient,
                            amount = intent.amount,
                            targetPackageOrUri = intent.appName
                        )
                        respond(
                            "Payment summary: ₹${intent.amount} to ${intent.recipient} on ${intent.appName}. Confirm to continue.",
                            "UPI Guard",
                            curSettings,
                            autoListenAfter = false
                        )
                    }
                    is CommandIntent.MediaAction -> {
                        val cmd = intent.command
                        val isSkip = cmd == "next" || cmd == "previous"
                        val a11y = NexaAccessibilityService.instance
                        val swipe = isSkip && when (intent.target) {
                            "reel" -> a11y != null
                            "any" -> a11y != null && NexaAccessibilityService.isReelsAppActive()
                            else -> false
                        }

                        if (swipe && a11y != null) {
                            val swiped = if (cmd == "next") a11y.swipeNextReel() else a11y.swipePreviousReel()
                            respond(
                                if (swiped) (if (cmd == "next") "Next." else "Previous.") else "Could not swipe reel.",
                                "Reels Gesture",
                                curSettings,
                                autoListenAfter = false
                            )
                        } else if (!isSkip && a11y != null && NexaAccessibilityService.isTapPauseAppActive()) {
                            // Reels/Shorts have no media session: a centre tap toggles play/pause.
                            val am = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as AudioManager
                            val playingNow = am.isMusicActive
                            val reply = when {
                                cmd == "pause" && !playingNow -> "Already paused."
                                cmd == "play" && playingNow -> "Already playing."
                                else -> {
                                    a11y.tapScreenCenter()
                                    if (cmd == "pause" || (cmd == "toggle" && playingNow)) "Paused." else "Playing."
                                }
                            }
                            respond(reply, "Reels Gesture", curSettings, autoListenAfter = false)
                        } else if (isSkip && intent.target == "reel") {
                            respond(
                                "Turn on Nexa Accessibility in Android Settings to swipe reels.",
                                "Reels Gesture",
                                curSettings,
                                autoListenAfter = false
                            )
                        } else {
                            val app = getApplication<Application>()
                            val result = NexaMediaNotificationListener.dispatchMediaAction(app, cmd)
                            val hasAccess = NexaMediaNotificationListener.isNotificationAccessEnabled(app)
                            val reply = when {
                                result == NexaMediaNotificationListener.MediaResult.NO_PLAYER && !hasAccess -> {
                                    runCatching { NexaMediaNotificationListener.openNotificationAccessSettings(app) }
                                    "Please enable Notification Access for Nexa so I can control your music and videos."
                                }
                                result == NexaMediaNotificationListener.MediaResult.NO_PLAYER ->
                                    "No active media player found."
                                else -> when (cmd) {
                                    "next" -> "Next."
                                    "previous" -> "Previous."
                                    "pause" -> "Paused."
                                    "play" -> "Playing."
                                    else -> "Done."
                                }
                            }
                            respond(reply, "Media Session", curSettings, autoListenAfter = false)
                        }
                    }
                    is CommandIntent.OpenApp -> {
                        val outcome = controller.openAnyInstalledApp(intent.appName)
                        respond(outcome.message, "App Launcher", curSettings, autoListenAfter = false)
                    }
                    is CommandIntent.AiPrompt -> {
                        val apiKey = settingsStore.getDecryptedApiKey()
                        val recent = messages.value.takeLast(8).map { it.sender to it.text }
                        val aiReply = router.generateResponse(intent.text, apiKey, curSettings, recent)
                        respond(aiReply.text, aiReply.engineUsed, curSettings)
                    }
                }
            }
        }
    }

    private suspend fun handleCallRequest(rawQuery: String, curSettings: RiyaSettings) {
        val digitsOnly = rawQuery.filter { it.isDigit() || it == '+' }
        if (digitsOnly.length >= 7 && rawQuery.none { it.isLetter() }) {
            val res = controller.placeDirectOrDialCall(digitsOnly)
            respond(
                if (res == VoiceAndSystemController.CallLaunchResult.DIRECT_CALL_STARTED) "Calling $digitsOnly." else "Opening dialer for $digitsOnly.",
                "Call Dialer",
                curSettings,
                autoListenAfter = false
            )
            return
        }

        val deviceMatches = controller.searchDeviceContacts(rawQuery)
        val localMatches = contacts.value
            .filter { it.displayName.contains(rawQuery, ignoreCase = true) }
            .map { VoiceAndSystemController.ContactCandidate(it.displayName, it.phoneNumber) }

        val allMatches = (deviceMatches + localMatches)
            .distinctBy { "${it.displayName.lowercase()}|${it.phoneNumber}" }

        when {
            allMatches.isEmpty() -> {
                respond(
                    "I couldn't find anyone named $rawQuery in your contacts. Please tell me the phone number to call.",
                    "Contacts",
                    curSettings,
                    autoListenAfter = true
                )
            }
            allMatches.size == 1 -> {
                val chosen = allMatches.first()
                _pendingContactChoices.value = emptyList()
                val res = controller.placeDirectOrDialCall(chosen.phoneNumber)
                respond(
                    if (res == VoiceAndSystemController.CallLaunchResult.DIRECT_CALL_STARTED) "Calling ${chosen.displayName}." else "Opening dialer for ${chosen.displayName}.",
                    "Call Dialer",
                    curSettings,
                    autoListenAfter = false
                )
            }
            else -> {
                _pendingContactChoices.value = allMatches
                val spokenList = allMatches.mapIndexed { idx, c ->
                    "Option ${idx + 1}: ${c.displayName}, number ${c.phoneNumber.toCharArray().joinToString(" ")}"
                }.joinToString(". ")
                val prompt = "I found ${allMatches.size} contacts matching $rawQuery. $spokenList. Whom should I call, or tell me the number?"
                respond(prompt, "Contact Disambiguation", curSettings, autoListenAfter = true)
            }
        }
    }

    private fun resolvePendingContactReply(utterance: String, curSettings: RiyaSettings): Boolean {
        val choices = _pendingContactChoices.value
        if (choices.isEmpty()) return false

        val lower = utterance.lowercase().trim()
        if (lower in setOf("cancel", "stop", "never mind")) {
            _pendingContactChoices.value = emptyList()
            viewModelScope.launch(safeHandler) { respond("Call cancelled.", "Call Guard", curSettings, autoListenAfter = false) }
            return true
        }

        val indexMatch = when {
            Regex("""\b(1|one|first)\b""").containsMatchIn(lower) -> 0
            Regex("""\b(2|two|second)\b""").containsMatchIn(lower) -> 1
            Regex("""\b(3|three|third)\b""").containsMatchIn(lower) -> 2
            Regex("""\b(4|four|fourth)\b""").containsMatchIn(lower) -> 3
            else -> null
        }
        val picked = if (indexMatch != null && indexMatch in choices.indices) {
            choices[indexMatch]
        } else {
            choices.firstOrNull { lower.contains(it.displayName.lowercase()) }
        }

        if (picked != null) {
            _pendingContactChoices.value = emptyList()
            val res = controller.placeDirectOrDialCall(picked.phoneNumber)
            viewModelScope.launch(safeHandler) {
                val msg = if (res == VoiceAndSystemController.CallLaunchResult.DIRECT_CALL_STARTED) {
                    "Calling ${picked.displayName}."
                } else {
                    "Opening dialer for ${picked.displayName}."
                }
                respond(msg, "Call Dialer", curSettings, autoListenAfter = false)
            }
            return true
        }

        val spokenDigits = utterance.filter { it.isDigit() || it == '+' }
        if (spokenDigits.length >= 7) {
            _pendingContactChoices.value = emptyList()
            val res = controller.placeDirectOrDialCall(spokenDigits)
            viewModelScope.launch(safeHandler) {
                respond(
                    if (res == VoiceAndSystemController.CallLaunchResult.DIRECT_CALL_STARTED) "Calling $spokenDigits." else "Opening dialer for $spokenDigits.",
                    "Call Dialer",
                    curSettings,
                    autoListenAfter = false
                )
            }
            return true
        }

        return false
    }


    private suspend fun handleWhatsAppRequest(rawTarget: String, message: String?, curSettings: RiyaSettings) {
        val trimmed = rawTarget.trim()
        val directDigits = trimmed.filter { it.isDigit() }

        if (directDigits.length >= 7 && trimmed.none { it.isLetter() }) {
            val opened = controller.openWhatsAppChatForNumber(directDigits, message)
            respond(
                if (opened) "Opening WhatsApp for $directDigits." else "Could not open WhatsApp.",
                "WhatsApp",
                curSettings,
                autoListenAfter = false
            )
            return
        }

        val deviceMatches = controller.searchDeviceContacts(trimmed)
        val localMatches = contacts.value
            .filter { it.displayName.contains(trimmed, ignoreCase = true) }
            .map { VoiceAndSystemController.ContactCandidate(it.displayName, it.phoneNumber) }

        val allMatches = (deviceMatches + localMatches)
            .distinctBy { "${it.displayName.lowercase()}|${it.phoneNumber.filter { ch -> ch.isDigit() }}" }

        when {
            allMatches.isEmpty() -> {
                respond(
                    "I couldn't find any contact matching $trimmed. Please say the WhatsApp number.",
                    "WhatsApp",
                    curSettings,
                    autoListenAfter = true
                )
            }
            allMatches.size == 1 -> {
                val chosen = allMatches.first()
                _pendingWhatsAppChoices.value = emptyList()
                pendingWhatsAppMessage = null
                val opened = controller.openWhatsAppChatForNumber(chosen.phoneNumber, message)
                respond(
                    if (opened) "Opening WhatsApp for ${chosen.displayName}." else "Could not open WhatsApp for ${chosen.displayName}.",
                    "WhatsApp",
                    curSettings,
                    autoListenAfter = false
                )
            }
            else -> {
                _pendingWhatsAppChoices.value = allMatches
                pendingWhatsAppMessage = message
                val spokenOptions = allMatches.mapIndexed { idx, c ->
                    val digitsSpoken = c.phoneNumber.filter { it.isDigit() }.toCharArray().joinToString(" ")
                    "Option ${idx + 1}: ${c.displayName}, number $digitsSpoken"
                }.joinToString(". ")
                respond(
                    "I found ${allMatches.size} contacts matching $trimmed. $spokenOptions. Which one should I open on WhatsApp?",
                    "WhatsApp Disambiguation",
                    curSettings,
                    autoListenAfter = true
                )
            }
        }
    }

    private fun resolvePendingWhatsAppReply(utterance: String, curSettings: RiyaSettings): Boolean {
        val choices = _pendingWhatsAppChoices.value
        if (choices.isEmpty()) return false

        val lower = utterance.lowercase().trim()
        if (lower in setOf("cancel", "stop", "never mind")) {
            _pendingWhatsAppChoices.value = emptyList()
            pendingWhatsAppMessage = null
            viewModelScope.launch(safeHandler) { respond("WhatsApp cancelled.", "WhatsApp", curSettings, autoListenAfter = false) }
            return true
        }

        val indexMatch = when {
            Regex("""\b(1|one|first)\b""").containsMatchIn(lower) -> 0
            Regex("""\b(2|two|second)\b""").containsMatchIn(lower) -> 1
            Regex("""\b(3|three|third)\b""").containsMatchIn(lower) -> 2
            Regex("""\b(4|four|fourth)\b""").containsMatchIn(lower) -> 3
            else -> null
        }

        val picked = if (indexMatch != null && indexMatch in choices.indices) {
            choices[indexMatch]
        } else {
            choices.firstOrNull { lower.contains(it.displayName.lowercase()) }
        }

        if (picked != null) {
            val msg = pendingWhatsAppMessage
            _pendingWhatsAppChoices.value = emptyList()
            pendingWhatsAppMessage = null
            viewModelScope.launch(safeHandler) {
                val opened = controller.openWhatsAppChatForNumber(picked.phoneNumber, msg)
                respond(
                    if (opened) "Opening WhatsApp for ${picked.displayName}." else "Could not open WhatsApp for ${picked.displayName}.",
                    "WhatsApp",
                    curSettings,
                    autoListenAfter = false
                )
            }
            return true
        }

        val digits = utterance.filter { it.isDigit() }
        if (digits.length >= 7) {
            val msg = pendingWhatsAppMessage
            _pendingWhatsAppChoices.value = emptyList()
            pendingWhatsAppMessage = null
            viewModelScope.launch(safeHandler) {
                val opened = controller.openWhatsAppChatForNumber(digits, msg)
                respond(
                    if (opened) "Opening WhatsApp for $digits." else "Could not open WhatsApp for $digits.",
                    "WhatsApp",
                    curSettings,
                    autoListenAfter = false
                )
            }
            return true
        }

        return false
    }

    fun confirmPendingAction() {
        val proposal = _pendingAction.value ?: return
        _pendingAction.value = null
        viewModelScope.launch(safeHandler) {
            when (proposal.kind) {
                ActionKind.PHONE_CALL -> {
                    val res = controller.placeDirectOrDialCall(proposal.recipient.orEmpty())
                    db.chatDao().insert(
                        ChatMessageEntity(
                            sender = "riya",
                            text = if (res == VoiceAndSystemController.CallLaunchResult.DIRECT_CALL_STARTED) "Calling ${proposal.recipient}." else "Dialer opened.",
                            engineUsed = "Call Guard"
                        )
                    )
                }
                ActionKind.WHATSAPP_MESSAGE, ActionKind.WHATSAPP_CALL -> {
                    val ok = controller.launchWhatsAppMessageOrChat(proposal.recipient.orEmpty(), proposal.messageBody)
                    db.chatDao().insert(ChatMessageEntity(sender = "riya", text = if (ok) "WhatsApp opened." else "WhatsApp could not be opened.", engineUsed = "WhatsApp Guard"))
                }
                ActionKind.UPI_PAYMENT -> {
                    val ok = controller.launchUpiChooser(
                        recipient = proposal.recipient.orEmpty(),
                        amount = proposal.amount.orEmpty(),
                        preferredApp = proposal.targetPackageOrUri ?: settings.value.preferredUpiApp
                    )
                    db.chatDao().insert(
                        ChatMessageEntity(
                            sender = "riya",
                            text = if (ok) "Payment app opened. Please authorize manually with your UPI PIN." else "UPI launch failed.",
                            engineUsed = "UPI Guard"
                        )
                    )
                }
            }
        }
    }

    fun cancelPendingAction() {
        _pendingAction.value = null
        viewModelScope.launch(safeHandler) {
            db.chatDao().insert(ChatMessageEntity(sender = "riya", text = "Action cancelled.", engineUsed = "Safety Guard"))
        }
    }

    private suspend fun respond(
        text: String,
        engine: String,
        s: RiyaSettings,
        autoListenAfter: Boolean = s.silentAutoListen || conversationMode,
        insertDb: Boolean = true
    ) {
        if (insertDb) {
            db.chatDao().insert(ChatMessageEntity(sender = "riya", text = text, engineUsed = engine))
        }
        val shouldListen = autoListenAfter && _pendingAction.value == null
        controller.speak(
            text = NexaLanguage.spokenForm(text, s.languageTag),
            languageTag = s.languageTag,
            rate = s.speechRate,
            pitch = s.speechPitch,
            listenAfterDone = shouldListen,
            onDoneCallback = {
                if (_pendingAction.value == null) {
                    controller.startListeningSilent(s.languageTag)
                }
            }
        )
        if (_assistantState.value == AssistantState.THINKING) {
            _assistantState.value = AssistantState.IDLE
        }
    }

    fun saveSettings(updated: RiyaSettings, newApiKey: String?, newVaultPass: String? = null) {
        viewModelScope.launch(safeHandler) {
            val prevWake = settings.value.wakeWordEnabled
            settingsStore.updateSettings { updated }
            if (newApiKey != null) {
                settingsStore.saveApiKey(newApiKey)
                _hasApiKey.value = newApiKey.isNotBlank()
            }
            if (newVaultPass != null) {
                settingsStore.saveVaultPassphrase(newVaultPass)
                _hasVaultPass.value = newVaultPass.isNotBlank()
            }
            val ctx = getApplication<Application>()
            val svcIntent = Intent(ctx, RiyaVoiceForegroundService::class.java)
            if (updated.wakeWordEnabled && !prevWake) {
                val micOk = ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                if (micOk) ContextCompat.startForegroundService(ctx, svcIntent)
            } else if (!updated.wakeWordEnabled && prevWake) {
                ctx.stopService(svcIntent)
            }
        }
    }

    fun deleteNoteOrReminder(id: Long) {
        viewModelScope.launch(safeHandler) { db.noteReminderDao().deleteById(id) }
    }

    fun wipeAllLocalData() {
        viewModelScope.launch(safeHandler) {
            _isContinuousDictationActive.value = false
            controller.stopSpeaking()
            controller.hardResetRecognizer()
            db.chatDao().clearAll()
            db.noteReminderDao().clearAll()
            db.contactDao().clearAll()
            settingsStore.clearAllData()
            _hasApiKey.value = false
            _hasVaultPass.value = false
            _hasDevicePin.value = false
        }
    }

    fun saveDevicePin(pin: String) {
        viewModelScope.launch(safeHandler) {
            val clean = pin.trim()
            settingsStore.saveDevicePin(clean)
            _hasDevicePin.value = clean.isNotEmpty()
        }
    }

    override fun onCleared() {
        WakeBridge.handler = null
        WakeBridge.busyProvider = null
        liveVoiceClient.release()
        controller.destroy()
        super.onCleared()
    }
}
