package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.graphics.Path
import android.graphics.Rect
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.safety.SafetyController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MayaAccessibilityService : AccessibilityService() {

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _lastScreenSnapshot = MutableStateFlow<List<String>>(emptyList())
        val lastScreenSnapshot: StateFlow<List<String>> = _lastScreenSnapshot.asStateFlow()

        @Volatile
        var instance: MayaAccessibilityService? = null
            private set

        fun isServiceEnabledInSettings(context: Context): Boolean {
            val expectedComponent = ComponentName(context, MayaAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val comp = ComponentName.unflattenFromString(splitter.next())
                if (comp == expectedComponent) return true
            }
            return false
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Only capture lightweight text summary on user-requested reads or when active & not stopped
    }

    override fun onInterrupt() {
        _isConnected.value = false
    }

    override fun onDestroy() {
        if (instance == this) instance = null
        _isConnected.value = false
        super.onDestroy()
    }

    fun readVisibleScreenText(): List<String> {
        if (SafetyController.isEmergencyStopped.value) return emptyList()
        val root = rootInActiveWindow ?: return emptyList()
        val collected = mutableListOf<String>()
        collectNodeText(root, collected, depth = 0)
        val result = collected.distinct().take(60)
        _lastScreenSnapshot.value = result
        return result
    }

    fun performApprovedScroll(down: Boolean): Boolean {
        if (SafetyController.isEmergencyStopped.value) return false
        val displayMetrics = resources.displayMetrics
        val centerX = displayMetrics.widthPixels / 2f
        val startY = if (down) displayMetrics.heightPixels * 0.72f else displayMetrics.heightPixels * 0.30f
        val endY = if (down) displayMetrics.heightPixels * 0.28f else displayMetrics.heightPixels * 0.74f

        val path = Path().apply {
            moveTo(centerX, startY)
            lineTo(centerX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 320L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun performApprovedTapByText(label: String): Boolean {
        if (SafetyController.isEmergencyStopped.value) return false
        val root = rootInActiveWindow ?: return false
        val target = findNodeByText(root, label.trim()) ?: return false
        var clickableNode: AccessibilityNodeInfo? = target
        while (clickableNode != null && !clickableNode.isClickable) {
            clickableNode = clickableNode.parent
        }
        if (clickableNode != null && clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true
        }
        val bounds = Rect()
        target.getBoundsInScreen(bounds)
        if (bounds.isEmpty) return false
        val path = Path().apply {
            moveTo(bounds.exactCenterX(), bounds.exactCenterY())
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 60L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun performApprovedGlobalBack(): Boolean {
        if (SafetyController.isEmergencyStopped.value) return false
        return performGlobalAction(GLOBAL_ACTION_BACK)
    }

    fun performApprovedGlobalHome(): Boolean {
        if (SafetyController.isEmergencyStopped.value) return false
        return performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun collectNodeText(node: AccessibilityNodeInfo, out: MutableList<String>, depth: Int) {
        if (depth > 18 || out.size >= 80) return
        val txt = node.text?.toString()?.trim()
        val desc = node.contentDescription?.toString()?.trim()
        if (!txt.isNullOrBlank()) out.add(txt)
        else if (!desc.isNullOrBlank()) out.add(desc)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { collectNodeText(it, out, depth + 1) }
        }
    }

    private fun findNodeByText(node: AccessibilityNodeInfo, query: String): AccessibilityNodeInfo? {
        val q = query.lowercase()
        val txt = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        if (txt.contains(q) || desc.contains(q)) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findNodeByText(child, query)
            if (found != null) return found
        }
        return null
    }
}
