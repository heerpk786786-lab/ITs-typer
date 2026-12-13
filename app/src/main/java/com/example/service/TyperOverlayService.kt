package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.DictionaryRepository
import com.example.data.ServiceSettingsBridge
import com.example.engine.AutoTypeEngine
import com.example.engine.VoiceTypingManager
import com.example.model.CountTarget
import com.example.model.TyperSettings
import com.example.ui.PermissionsHelper
import com.example.ui.components.FloatingTLogo
import com.example.ui.components.TypeBoardPanel
import com.example.ui.theme.ItsTyperTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

class TyperOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var dictionaryRepo: DictionaryRepository
    private lateinit var autoTypeEngine: AutoTypeEngine
    private lateinit var voiceManager: VoiceTypingManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var logoView: ComposeView? = null
    private var logoParams: WindowManager.LayoutParams? = null
    private var logoLifecycle: OverlayLifecycleOwner? = null

    private var boardView: ComposeView? = null
    private var boardParams: WindowManager.LayoutParams? = null
    private var boardLifecycle: OverlayLifecycleOwner? = null

    private var isBoardOpen by mutableStateOf(false)
    private var isLogoVisible by mutableStateOf(true)
    private var boardHeightDp by mutableStateOf(390.dp)
    private var collectJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        dictionaryRepo = DictionaryRepository(applicationContext)
        autoTypeEngine = AutoTypeEngine()
        voiceManager = VoiceTypingManager(applicationContext) { spoken ->
            autoTypeEngine.onVoiceRecognized(spoken, ServiceSettingsBridge.liveSettings.value)
        }

        ServiceSettingsBridge.loadMirror(applicationContext)
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        serviceScope.launch {
            dictionaryRepo.ensureLoaded()
        }

        collectJob = serviceScope.launch {
            autoTypeEngine.autoSendEvents.collectLatest { event ->
                val settings = ServiceSettingsBridge.liveSettings.value
                val delay = if (event.source.startsWith("Numbers")) 0L else settings.speedEnum.delayMs
                TyperAccessibilityService.instance?.injectTextAndAutoSend(
                    text = event.text,
                    autoSend = settings.autoSendEnabled,
                    delayMs = delay
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!PermissionsHelper.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_HIDE_LOGO -> {
                isLogoVisible = false
                isBoardOpen = false
                removeBoardOverlay()
                removeLogoOverlay()
            }
            ACTION_SHOW_LOGO, ACTION_START, null -> {
                isLogoVisible = true
                ensureLogoOverlay()
            }
            ACTION_STOP -> {
                isBoardOpen = false
                removeBoardOverlay()
                removeLogoOverlay()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun ensureLogoOverlay() {
        if (logoView != null || !isLogoVisible) return

        val metrics = resources.displayMetrics
        val logoSizePx = (50 * metrics.density).toInt()
        val marginPx = (12 * metrics.density).toInt()

        val params = WindowManager.LayoutParams(
            logoSizePx,
            logoSizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            // Default to RIGHT SIDE of screen
            x = (metrics.widthPixels - logoSizePx - marginPx).coerceAtLeast(0)
            y = metrics.heightPixels / 3
        }

        val lifecycle = OverlayLifecycleOwner().apply { onCreate() }
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycle)
            setViewTreeViewModelStoreOwner(lifecycle)
            setViewTreeSavedStateRegistryOwner(lifecycle)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                ItsTyperTheme {
                    FloatingTLogo(
                        size = 50.dp,
                        logoAlpha = 0.50f,
                        isBoardOpen = isBoardOpen
                    )
                }
            }
        }

        attachDragAndTapTouchListener(view, params)

        logoParams = params
        logoLifecycle = lifecycle
        logoView = view
        windowManager.addView(view, params)
    }

    private fun attachDragAndTapTouchListener(view: View, params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) {
                        moved = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        if (logoView != null) {
                            windowManager.updateViewLayout(logoView, params)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        toggleTypeBoard()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun toggleTypeBoard() {
        isBoardOpen = !isBoardOpen
        if (isBoardOpen) {
            showBoardOverlay()
        } else {
            removeBoardOverlay()
        }
    }

    private fun showBoardOverlay() {
        if (boardView != null) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = 12
        }

        val lifecycle = OverlayLifecycleOwner().apply { onCreate() }
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycle)
            setViewTreeViewModelStoreOwner(lifecycle)
            setViewTreeSavedStateRegistryOwner(lifecycle)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val settings by ServiceSettingsBridge.liveSettings.collectAsState()
                val buffer by autoTypeEngine.bufferState.collectAsState()
                val voice by voiceManager.state.collectAsState()
                val isLoaded by dictionaryRepo.isLoaded.collectAsState()

                val nameSuggestions = if (isLoaded) {
                    dictionaryRepo.suggestNames(buffer.currentInput)
                } else emptyList()
                val wordSuggestions = if (isLoaded) {
                    dictionaryRepo.suggestWords(buffer.currentInput)
                } else emptyList()

                ItsTyperTheme {
                    Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                        TypeBoardPanel(
                            settings = settings,
                            bufferState = buffer,
                            voiceState = voice,
                            nameSuggestions = nameSuggestions,
                            wordSuggestions = wordSuggestions,
                            boardHeight = boardHeightDp,
                            onBoardHeightDelta = { deltaPx ->
                                val density = resources.displayMetrics.density
                                val nextDp = (boardHeightDp.value - deltaPx / density).coerceIn(250f, 560f)
                                boardHeightDp = nextDp.dp
                            },
                            onToggleAutoNames = { updateMirror(settings.copy(autoNamesEnabled = it)) },
                            onToggleAutoWords = { updateMirror(settings.copy(autoWordsEnabled = it)) },
                            onToggleAutoSend = { updateMirror(settings.copy(autoSendEnabled = it)) },
                            onToggleAutoAlpha = { updateMirror(settings.copy(autoAlphaEnabled = it)) },
                            onToggleAutoNumbers = { updateMirror(settings.copy(autoNumbersEnabled = it)) },
                            onToggleVoiceTyping = { updateMirror(settings.copy(voiceTypingEnabled = it)) },
                            onSelectVoiceMode = { updateMirror(settings.copy(voiceMode = it.name)) },
                            onSelectSpeed = { updateMirror(settings.copy(typingSpeed = it.name)) },
                            onSelectWordMode = { updateMirror(settings.copy(wordMode = it.name)) },
                            onSaveCount = { target, count ->
                                val next = when (target) {
                                    CountTarget.AUTO_WORDS -> settings.copy(autoWordsCount = count)
                                    CountTarget.AUTO_ALPHA -> settings.copy(autoAlphaCount = count)
                                    CountTarget.AUTO_NUMBERS -> settings.copy(autoNumbersCount = count)
                                    CountTarget.AUTO_NAMES -> settings.copy(autoNamesCount = count)
                                }
                                updateMirror(next)
                            },
                            onAlphabetTap = { ch -> autoTypeEngine.onAlphabetTap(ch, settings) },
                            onNumberTap = { digit -> autoTypeEngine.onNumberTap(digit, settings) },
                            onWordTap = { w -> autoTypeEngine.onWordSelected(w, settings) },
                            onNameTap = { n -> autoTypeEngine.onNameSelected(n, settings) },
                            onBackspace = { autoTypeEngine.onBackspace() },
                            onClearBuffer = { autoTypeEngine.clearSession() },
                            onManualSend = { autoTypeEngine.onManualSend(settings) },
                            onToggleMic = {
                                if (voice.isListening) voiceManager.stopListening()
                                else voiceManager.startListening(settings.voiceModeEnum)
                            },
                            onCloseBoard = { toggleTypeBoard() }
                        )
                    }
                }
            }
        }

        boardParams = params
        boardLifecycle = lifecycle
        boardView = view
        windowManager.addView(view, params)
    }

    private fun updateMirror(updated: TyperSettings) {
        ServiceSettingsBridge.saveMirror(applicationContext, updated)
    }

    private fun removeLogoOverlay() {
        logoView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }
        logoLifecycle?.onDestroy()
        logoView = null
        logoLifecycle = null
        logoParams = null
    }

    private fun removeBoardOverlay() {
        boardView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }
        boardLifecycle?.onDestroy()
        boardView = null
        boardLifecycle = null
        boardParams = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ITS TYPER Floating Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the 50x50 Floating T Logo ready for Yalla Ludo"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ITS TYPER Active")
            .setContentText("Floating T Logo ready for Yalla Ludo")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        voiceManager.stopListening()
        collectJob?.cancel()
        serviceScope.cancel()
        removeBoardOverlay()
        removeLogoOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "its_typer_overlay_channel"
        const val NOTIFICATION_ID = 7861
        const val ACTION_START = "com.itstyper.action.START"
        const val ACTION_STOP = "com.itstyper.action.STOP"
        const val ACTION_SHOW_LOGO = "com.itstyper.action.SHOW_LOGO"
        const val ACTION_HIDE_LOGO = "com.itstyper.action.HIDE_LOGO"
    }
}
