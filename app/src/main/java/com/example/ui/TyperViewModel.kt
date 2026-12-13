package com.example.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DictionaryRepository
import com.example.data.ServiceSettingsBridge
import com.example.data.TyperRepository
import com.example.engine.AutoTypeEngine
import com.example.engine.EngineBufferState
import com.example.engine.VoiceTypingManager
import com.example.engine.VoiceTypingState
import com.example.model.AppConfig
import com.example.model.CountTarget
import com.example.model.CustomPhrase
import com.example.model.PhraseCategory
import com.example.model.PlanType
import com.example.model.TyperSettings
import com.example.model.TypingSpeed
import com.example.model.UiState
import com.example.model.UserSubscription
import com.example.model.VoiceMode
import com.example.model.WordMode
import com.example.service.TyperAccessibilityService
import com.example.service.TyperOverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TyperViewModel(
    private val repository: TyperRepository,
    private val dictionaryRepo: DictionaryRepository,
    appContext: Context
) : ViewModel() {

    private val context = appContext.applicationContext
    val deviceUserId: String = ServiceSettingsBridge.getOrCreateDeviceUserId(context)

    val engine = AutoTypeEngine()
    val voiceManager = VoiceTypingManager(context) { spokenText ->
        val current = currentSettings()
        engine.onVoiceRecognized(spokenText, current)
    }

    val bufferState: StateFlow<EngineBufferState> = engine.bufferState
    val voiceState: StateFlow<VoiceTypingState> = voiceManager.state
    val dictionaryLoaded: StateFlow<Boolean> = dictionaryRepo.isLoaded

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val localSettingsFlow = MutableStateFlow(ServiceSettingsBridge.loadMirror(context))
    private val localPhrasesFlow = MutableStateFlow(ServiceSettingsBridge.loadLocalPhrases(context))

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ServiceSettingsBridge.loadConfigMirror(context)
        )

    private val cloudSubscription: StateFlow<UserSubscription?> =
        repository.observeUserSubscription(deviceUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null
            )

    val settingsState: StateFlow<UiState<TyperSettings>> =
        combine(localSettingsFlow, cloudSubscription) { local, cloud ->
            val merged = if (cloud != null) {
                local.copy(
                    userId = cloud.userId.ifBlank { local.userId },
                    planType = cloud.planType,
                    planActive = cloud.planActive,
                    blocked = cloud.blocked,
                    planExpiresAtMillis = cloud.planExpiresAtMillis,
                    paymentMethod = cloud.paymentMethod
                ).also { ServiceSettingsBridge.saveMirror(context, it) }
            } else {
                local
            }
            UiState.Success(merged) as UiState<TyperSettings>
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UiState.Success(localSettingsFlow.value)
        )

    val customPhrasesState: StateFlow<UiState<List<CustomPhrase>>> =
        combine(
            repository.observeCustomPhrases(deviceUserId),
            localPhrasesFlow
        ) { cloudList, localList ->
            val merged = if (cloudList.isNotEmpty()) cloudList else localList
            UiState.Success(merged) as UiState<List<CustomPhrase>>
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(localPhrasesFlow.value)
        )

    val allUsersForAdmin: StateFlow<List<UserSubscription>> =
        repository.observeAllUsersForAdmin()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    init {
        viewModelScope.launch {
            dictionaryRepo.ensureLoaded()
        }
        viewModelScope.launch {
            repository.ensureAppConfigInitialized()
            repository.ensureUserInitialized(deviceUserId, localSettingsFlow.value)
        }
        viewModelScope.launch {
            engine.autoSendEvents.collect { event ->
                val s = currentSettings()
                val delay = if (event.source.startsWith("Numbers")) 0L else s.speedEnum.delayMs
                TyperAccessibilityService.instance?.injectTextAndAutoSend(
                    text = event.text,
                    autoSend = s.autoSendEnabled,
                    delayMs = delay
                )
                val updated = localSettingsFlow.value.copy(
                    totalSentCount = localSettingsFlow.value.totalSentCount + 1L
                )
                localSettingsFlow.value = updated
                ServiceSettingsBridge.saveMirror(context, updated)
            }
        }
    }

    fun currentSettings(): TyperSettings =
        (settingsState.value as? UiState.Success)?.data ?: localSettingsFlow.value

    fun namesCount(): Int = dictionaryRepo.namesCount
    fun wordsCount(): Int = dictionaryRepo.wordsCount

    fun getNameSuggestions(prefix: String, customPhrases: List<CustomPhrase>): List<String> {
        if (!dictionaryRepo.isLoaded.value) return emptyList()
        val customNames = customPhrases
            .filter { it.categoryEnum == PhraseCategory.NAME }
            .map { it.text }
        return dictionaryRepo.suggestNames(prefix, customNames)
    }

    fun getWordSuggestions(prefix: String, customPhrases: List<CustomPhrase>): List<String> {
        if (!dictionaryRepo.isLoaded.value) return emptyList()
        val customWords = customPhrases
            .filter { it.categoryEnum != PhraseCategory.NAME }
            .map { it.text }
        return dictionaryRepo.suggestWords(prefix, customWords)
    }

    fun updateField(key: String, value: Any) {
        val prev = localSettingsFlow.value
        val next = applyFieldLocally(prev, key, value)
        localSettingsFlow.value = next
        ServiceSettingsBridge.saveMirror(context, next)

        if (key in CLOUD_SYNCED_KEYS) {
            viewModelScope.launch {
                repository.syncUserSettings(deviceUserId, next)
            }
        }
    }

    private fun applyFieldLocally(s: TyperSettings, key: String, value: Any): TyperSettings = when (key) {
        "displayName" -> s.copy(displayName = value as? String ?: s.displayName)
        "photoUrl" -> s.copy(photoUrl = value as? String)
        "floatingEnabled" -> s.copy(floatingEnabled = value as? Boolean ?: s.floatingEnabled)
        "onlyForYallaLudo" -> s.copy(onlyForYallaLudo = value as? Boolean ?: s.onlyForYallaLudo)
        "autoNamesEnabled" -> s.copy(autoNamesEnabled = value as? Boolean ?: s.autoNamesEnabled)
        "autoWordsEnabled" -> s.copy(autoWordsEnabled = value as? Boolean ?: s.autoWordsEnabled)
        "autoSendEnabled" -> s.copy(autoSendEnabled = value as? Boolean ?: s.autoSendEnabled)
        "autoAlphaEnabled" -> s.copy(autoAlphaEnabled = value as? Boolean ?: s.autoAlphaEnabled)
        "autoNumbersEnabled" -> s.copy(autoNumbersEnabled = value as? Boolean ?: s.autoNumbersEnabled)
        "voiceTypingEnabled" -> s.copy(voiceTypingEnabled = value as? Boolean ?: s.voiceTypingEnabled)
        "voiceMode" -> s.copy(voiceMode = value as? String ?: s.voiceMode)
        "typingSpeed" -> s.copy(typingSpeed = value as? String ?: s.typingSpeed)
        "wordMode" -> s.copy(wordMode = value as? String ?: s.wordMode)
        "autoWordsCount" -> s.copy(autoWordsCount = (value as? Number)?.toLong() ?: s.autoWordsCount)
        "autoAlphaCount" -> s.copy(autoAlphaCount = (value as? Number)?.toLong() ?: s.autoAlphaCount)
        "autoNumbersCount" -> s.copy(autoNumbersCount = (value as? Number)?.toLong() ?: s.autoNumbersCount)
        "autoNamesCount" -> s.copy(autoNamesCount = (value as? Number)?.toLong() ?: s.autoNamesCount)
        "iphoneDropMode" -> s.copy(iphoneDropMode = value as? Boolean ?: s.iphoneDropMode)
        "oldVersionMode" -> s.copy(oldVersionMode = value as? Boolean ?: s.oldVersionMode)
        else -> s
    }

    fun activateFreeTrial() {
        activatePlanInternal(PlanType.FREE_TRIAL, "Free Trial (1 Day)")
    }

    fun purchasePlan(planType: PlanType, paymentMethod: String) {
        activatePlanInternal(planType, paymentMethod)
    }

    private fun activatePlanInternal(planType: PlanType, paymentMethod: String) {
        val expiresAt = System.currentTimeMillis() + planType.durationDays * 86_400_000L
        val next = localSettingsFlow.value.copy(
            planType = planType.name,
            planActive = true,
            blocked = false,
            planExpiresAtMillis = expiresAt,
            paymentMethod = paymentMethod
        )
        localSettingsFlow.value = next
        ServiceSettingsBridge.saveMirror(context, next)
        startOverlayIfPermitted()

        viewModelScope.launch {
            repository.activatePlan(deviceUserId, planType, paymentMethod, expiresAt)
        }
    }

    fun adminGrantFreePlan(
        targetIdOrPhone: String,
        planType: PlanType,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            repository.adminGrantFreePlan(targetIdOrPhone, planType)
                .onSuccess {
                    onResult(true, "${planType.label} activated for $targetIdOrPhone")
                }
                .onFailure { err ->
                    onResult(false, err.localizedMessage ?: "Failed to grant free plan")
                }
        }
    }

    fun adminSetUserStatus(
        targetUserId: String,
        planActive: Boolean,
        blocked: Boolean
    ) {
        viewModelScope.launch {
            repository.adminUpdateUserStatus(targetUserId, planActive, blocked)
                .onSuccess {
                    val statusMsg = when {
                        blocked -> "User blocked"
                        !planActive -> "Plan turned OFF"
                        else -> "Plan turned ON"
                    }
                    _toastMessage.value = "$statusMsg ($targetUserId)"
                }
                .onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "Failed to update user"
                }
        }
    }

    fun adminSaveAppConfig(
        weeklyPrice: Long,
        monthlyPrice: Long,
        yearlyPrice: Long,
        secretCode: String,
        appNotice: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val cfg = AppConfig(
            weeklyPrice = weeklyPrice.coerceIn(0L, 1_000_000L),
            monthlyPrice = monthlyPrice.coerceIn(0L, 1_000_000L),
            yearlyPrice = yearlyPrice.coerceIn(0L, 1_000_000L),
            secretCode = secretCode.trim().take(20).ifBlank { "1122" },
            appNotice = appNotice.trim().take(300)
        )
        ServiceSettingsBridge.saveConfigMirror(context, cfg)
        viewModelScope.launch {
            repository.adminUpdateAppConfig(cfg)
                .onSuccess { onResult(true, "Prices, Code & Notice saved") }
                .onFailure { err -> onResult(false, err.localizedMessage ?: "Saved locally; cloud sync pending") }
        }
    }

    fun toggleFloatingService(enabled: Boolean) {
        updateField("floatingEnabled", enabled)
        if (enabled && Settings.canDrawOverlays(context)) {
            startOverlayService(TyperOverlayService.ACTION_SHOW_LOGO)
        } else {
            startOverlayService(TyperOverlayService.ACTION_STOP)
        }
    }

    fun startOverlayIfPermitted() {
        val s = currentSettings()
        ServiceSettingsBridge.saveMirror(context, s)
        if (s.floatingEnabled && Settings.canDrawOverlays(context)) {
            startOverlayService(TyperOverlayService.ACTION_SHOW_LOGO)
        }
    }

    private fun startOverlayService(action: String) {
        val intent = Intent(context, TyperOverlayService::class.java).apply { this.action = action }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (_: Exception) {
            _toastMessage.value = "Enable Draw Over Other Apps to show floating logo"
        }
    }

    fun saveCount(target: CountTarget, count: Long) {
        val field = when (target) {
            CountTarget.AUTO_WORDS -> "autoWordsCount"
            CountTarget.AUTO_ALPHA -> "autoAlphaCount"
            CountTarget.AUTO_NUMBERS -> "autoNumbersCount"
            CountTarget.AUTO_NAMES -> "autoNamesCount"
        }
        updateField(field, count.coerceIn(1L, 50L))
    }

    fun selectSpeed(speed: TypingSpeed) = updateField("typingSpeed", speed.name)
    fun selectWordMode(mode: WordMode) = updateField("wordMode", mode.name)
    fun selectVoiceMode(mode: VoiceMode) = updateField("voiceMode", mode.name)

    fun resetCounts() {
        val next = localSettingsFlow.value.copy(
            autoWordsCount = 1L,
            autoAlphaCount = 1L,
            autoNumbersCount = 1L,
            autoNamesCount = 1L
        )
        localSettingsFlow.value = next
        ServiceSettingsBridge.saveMirror(context, next)
        viewModelScope.launch {
            repository.syncUserSettings(deviceUserId, next)
        }
        _toastMessage.value = "All 4 counts reset to 1"
    }

    fun clearAllData() {
        engine.clearSession()
        val prev = localSettingsFlow.value
        val defaults = TyperSettings(
            userId = prev.userId,
            displayName = prev.displayName,
            planType = prev.planType,
            planActive = prev.planActive,
            blocked = prev.blocked,
            planExpiresAtMillis = prev.planExpiresAtMillis,
            paymentMethod = prev.paymentMethod
        )
        localSettingsFlow.value = defaults
        localPhrasesFlow.value = emptyList()
        ServiceSettingsBridge.saveMirror(context, defaults)
        ServiceSettingsBridge.saveLocalPhrases(context, emptyList())
        viewModelScope.launch {
            repository.clearAllCustomPhrases(deviceUserId)
            repository.syncUserSettings(deviceUserId, defaults)
        }
        _toastMessage.value = "Session data and settings reset"
    }

    fun addCustomPhrase(text: String, category: PhraseCategory) {
        val trimmed = text.trim().take(160)
        if (trimmed.isEmpty()) return
        val item = CustomPhrase(
            id = "local_${System.currentTimeMillis()}",
            userId = deviceUserId,
            text = trimmed,
            category = category.name
        )
        val next = listOf(item) + localPhrasesFlow.value
        localPhrasesFlow.value = next
        ServiceSettingsBridge.saveLocalPhrases(context, next)

        viewModelScope.launch {
            repository.addCustomPhrase(deviceUserId, trimmed, category)
        }
        _toastMessage.value = "Saved \"$trimmed\""
    }

    fun deleteCustomPhrase(phraseId: String) {
        val next = localPhrasesFlow.value.filterNot { it.id == phraseId }
        localPhrasesFlow.value = next
        ServiceSettingsBridge.saveLocalPhrases(context, next)
        viewModelScope.launch {
            repository.deleteCustomPhrase(deviceUserId, phraseId)
        }
    }

    fun toggleMic() {
        val s = currentSettings()
        if (voiceManager.state.value.isListening) {
            voiceManager.stopListening()
        } else {
            voiceManager.startListening(s.voiceModeEnum)
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        voiceManager.stopListening()
        super.onCleared()
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
        val CLOUD_SYNCED_KEYS = setOf(
            "displayName",
            "onlyForYallaLudo",
            "typingSpeed",
            "autoWordsCount",
            "autoAlphaCount",
            "autoNumbersCount",
            "autoNamesCount"
        )
    }
}
