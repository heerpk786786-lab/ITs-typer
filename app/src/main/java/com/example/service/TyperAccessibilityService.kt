package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.ServiceSettingsBridge
import com.example.ui.PermissionsHelper

class TyperAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        ServiceSettingsBridge.loadMirror(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString().orEmpty()
            if (pkg.isNotBlank() && pkg != packageName && pkg != "com.android.systemui") {
                ServiceSettingsBridge.updateForegroundPackage(pkg)
                syncOverlayVisibility(pkg)
            }
        }
    }

    private fun syncOverlayVisibility(foregroundPkg: String) {
        val settings = ServiceSettingsBridge.liveSettings.value
        if (!settings.floatingEnabled || !PermissionsHelper.canDrawOverlays(applicationContext)) return

        val shouldShow = !settings.onlyForYallaLudo || ServiceSettingsBridge.isYallaLudoPackage(foregroundPkg)
        val intent = Intent(applicationContext, TyperOverlayService::class.java).apply {
            action = if (shouldShow) TyperOverlayService.ACTION_SHOW_LOGO else TyperOverlayService.ACTION_HIDE_LOGO
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                applicationContext.startForegroundService(intent)
            } else {
                applicationContext.startService(intent)
            }
        } catch (_: Exception) {
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun canTypeInCurrentApp(): Boolean {
        val settings = ServiceSettingsBridge.liveSettings.value
        if (!settings.onlyForYallaLudo) return true
        val activePkg = ServiceSettingsBridge.activeAppPackage.value
        return ServiceSettingsBridge.isYallaLudoPackage(activePkg)
    }

    fun injectTextAndAutoSend(text: String, autoSend: Boolean, delayMs: Long): Boolean {
        if (!canTypeInCurrentApp()) return false
        val root = rootInActiveWindow ?: return false
        val inputNode = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstEditableNode(root)
            ?: return false

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val setOk = inputNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)

        if (setOk && autoSend) {
            val dispatchAction = Runnable {
                val latestRoot = rootInActiveWindow ?: return@Runnable
                val sendNode = findSendButtonNode(latestRoot)
                if (sendNode != null) {
                    sendNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    inputNode.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
                }
            }
            if (delayMs <= 0L) {
                dispatchAction.run()
            } else {
                mainHandler.postDelayed(dispatchAction, delayMs)
            }
        }
        return setOk
    }

    private fun findFirstEditableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isEditable && node.isEnabled) return node
        for (i in 0 until node.childCount) {
            val found = findFirstEditableNode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    private fun findSendButtonNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        val text = node.text?.toString()?.trim()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
        val viewId = node.viewIdResourceName?.lowercase().orEmpty()
        if (node.isClickable && (
                text == "send" ||
                    desc == "send" ||
                    desc.contains("send") ||
                    viewId.contains("send")
                )
        ) {
            return node
        }
        for (i in 0 until node.childCount) {
            val found = findSendButtonNode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    companion object {
        @Volatile
        var instance: TyperAccessibilityService? = null
            private set
    }
}
