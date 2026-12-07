package com.riya.assistant.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.riya.assistant.MainActivity
import com.riya.assistant.core.model.AssistantState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.riya.assistant.ui.components.NexaGoogleStyleOverlayCard
import com.riya.assistant.ui.components.NexaRoamingParrotsAroundPopup
import com.riya.assistant.ui.theme.RiyaTheme

class NexaOverlayService : Service() {

    companion object {
        const val ACTION_SHOW = "com.riya.assistant.overlay.SHOW"
        const val ACTION_UPDATE = "com.riya.assistant.overlay.UPDATE"
        const val ACTION_HIDE = "com.riya.assistant.overlay.HIDE"
        const val EXTRA_STATE = "extra_state"
        const val EXTRA_HEADLINE = "extra_headline"
        const val EXTRA_SUBTEXT = "extra_subtext"

        fun canDrawOverlay(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

        fun openOverlayPermissionSettings(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            }
        }

        fun showPopup(
            context: Context,
            state: AssistantState = AssistantState.LISTENING,
            headline: String = "Hmm, vintunna cheppu rama",
            subText: String = "Say \"Nexa\", \"Hey Nexa\", or \"Ok Nexa\""
        ) {
            if (!canDrawOverlay(context)) return
            val intent = Intent(context, NexaOverlayService::class.java).apply {
                action = ACTION_SHOW
                putExtra(EXTRA_STATE, state.name)
                putExtra(EXTRA_HEADLINE, headline)
                putExtra(EXTRA_SUBTEXT, subText)
            }
            runCatching { context.startService(intent) }
        }

        fun hidePopup(context: Context) {
            val intent = Intent(context, NexaOverlayService::class.java).apply {
                action = ACTION_HIDE
            }
            runCatching { context.startService(intent) }
        }
    }

    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null
    private var isAdded = false

    private var uiState by mutableStateOf(AssistantState.LISTENING)
    private var headline by mutableStateOf("Hmm, vintunna cheppu rama")
    private var subText by mutableStateOf("Nexa Pop-Up Ready")

    private val serviceOwner = ServiceComposeOwner()

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        serviceOwner.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_HIDE -> {
                removeOverlayView()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SHOW, ACTION_UPDATE -> {
                intent.getStringExtra(EXTRA_STATE)?.let { name ->
                    uiState = runCatching { AssistantState.valueOf(name) }.getOrDefault(AssistantState.LISTENING)
                }
                intent.getStringExtra(EXTRA_HEADLINE)?.let { headline = it }
                intent.getStringExtra(EXTRA_SUBTEXT)?.let { subText = it }
                serviceOwner.onResume()
                attachOverlayViewIfNeeded()
            }
        }
        return START_STICKY
    }

    private fun attachOverlayViewIfNeeded() {
        if (!canDrawOverlay(this)) return
        val wm = windowManager ?: return

        if (composeView == null) {
            val view = ComposeView(this).apply {
                setViewTreeLifecycleOwner(serviceOwner)
                setViewTreeViewModelStoreOwner(serviceOwner)
                setViewTreeSavedStateRegistryOwner(serviceOwner)
                setContent {
                    RiyaTheme {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(230.dp)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            NexaRoamingParrotsAroundPopup(
                                reducedMotion = false,
                                lowPerformance = false,
                                modifier = Modifier.matchParentSize()
                            )
                            NexaGoogleStyleOverlayCard(
                            assistantName = "Nexa",
                            state = uiState,
                            headlineText = headline,
                            subText = subText,
                            reducedMotion = false,
                            lowPerformance = false,
                            onOrbClick = {
                                uiState = if (uiState == AssistantState.LISTENING) AssistantState.THINKING else AssistantState.LISTENING
                            },
                            onQuickCommand = { cmd ->
                                val openApp = Intent(this@NexaOverlayService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    putExtra("nexa_quick_cmd", cmd)
                                }
                                runCatching { startActivity(openApp) }
                                hidePopup(this@NexaOverlayService)
                            },
                            onExpandFullApp = {
                                val openApp = Intent(this@NexaOverlayService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                                runCatching { startActivity(openApp) }
                                hidePopup(this@NexaOverlayService)
                            },
                            onDismiss = { hidePopup(this@NexaOverlayService) }
                        )
                        }
                    }
                }
            }
            composeView = view
        }

        if (!isAdded && composeView != null) {
            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = 24
            }

            runCatching {
                wm.addView(composeView, params)
                isAdded = true
            }
        }
    }

    private fun removeOverlayView() {
        if (isAdded && composeView != null) {
            runCatching { windowManager?.removeView(composeView) }
            isAdded = false
        }
        composeView = null
    }

    override fun onDestroy() {
        removeOverlayView()
        serviceOwner.onDestroy()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private class ServiceComposeOwner : SavedStateRegistryOwner, ViewModelStoreOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        private val store = ViewModelStore()

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
        override val viewModelStore: ViewModelStore get() = store

        fun onCreate() {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }

        fun onResume() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            store.clear()
        }
    }
}
