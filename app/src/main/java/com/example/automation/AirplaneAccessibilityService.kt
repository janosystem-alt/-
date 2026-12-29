package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Optional no-root AccessibilityService that toggles Airplane Mode when a scheduled
 * alarm fires. Strictly scoped to user-requested schedule executions only.
 */
class AirplaneAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var lastClickTimestamp = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        isRunning = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isRunning = false
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        isRunning = false
        instance = null
        super.onDestroy()
    }

    override fun onInterrupt() {
        // No continuous feedback needed
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val request = pendingRequest ?: return
        val now = System.currentTimeMillis()
        if (now > request.expiresAtMillis) {
            clearPending(success = false)
            return
        }

        // If the OS already reached the desired state, finish immediately and go back.
        if (SystemDiagnostics.isAirplaneModeOn(this) == request.desiredTurnOn) {
            handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_BACK) }, 250L)
            clearPending(success = true)
            return
        }

        // Throttle clicks to avoid double-toggling the switch while animations settle.
        if (now - lastClickTimestamp < 1200L) return

        val root = rootInActiveWindow ?: return
        val targetNode = findAirplaneToggleNode(root)
        if (targetNode != null) {
            if (performClickOnSelfOrParent(targetNode)) {
                lastClickTimestamp = now
                scheduleVerificationCheck(request)
                return
            }
        }

        // Handle OEM confirmation dialogs (e.g., "Turn on airplane mode?")
        val confirmButton = findConfirmDialogNode(root)
        if (confirmButton != null && performClickOnSelfOrParent(confirmButton)) {
            lastClickTimestamp = now
            scheduleVerificationCheck(request)
        }
    }

    private fun scheduleVerificationCheck(request: PendingToggleRequest) {
        handler.postDelayed({
            if (pendingRequest?.id != request.id) return@postDelayed
            if (SystemDiagnostics.isAirplaneModeOn(this) == request.desiredTurnOn) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                clearPending(success = true)
            }
        }, 700L)
    }

    private fun findAirplaneToggleNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val keywords = listOf(
            "airplane mode",
            "flight mode",
            "حالت پرواز",
            "پرواز",
            "هواپیما",
            "وضع الطيران",
            "flugmodus",
            "mode avion"
        )
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var bestSwitchCandidate: AccessibilityNodeInfo? = null

        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val text = "${node.text ?: ""} ${node.contentDescription ?: ""}".lowercase()
            if (keywords.any { text.contains(it) }) {
                // Prefer a nearby checkable switch inside the same parent row.
                val rowSwitch = node.parent?.let { findFirstCheckable(it) }
                if (rowSwitch != null) return rowSwitch
                if (node.isClickable || node.parent?.isClickable == true) return node
            }

            if (bestSwitchCandidate == null && node.isCheckable) {
                bestSwitchCandidate = node
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return bestSwitchCandidate
    }

    private fun findFirstCheckable(container: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (container.isCheckable) return container
        for (i in 0 until container.childCount) {
            val child = container.getChild(i) ?: continue
            val match = findFirstCheckable(child)
            if (match != null) return match
        }
        return null
    }

    private fun findConfirmDialogNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val confirmLabels = listOf("turn on", "turn off", "ok", "تایید", "تأیید", "بله", "روشن", "خاموش")
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val cls = node.className?.toString().orEmpty()
            val text = node.text?.toString()?.trim()?.lowercase().orEmpty()
            if (cls.contains("Button") && confirmLabels.any { text == it }) {
                return node
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun performClickOnSelfOrParent(node: AccessibilityNodeInfo): Boolean {
        if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true
        }
        var parent = node.parent
        var depth = 0
        while (parent != null && depth < 4) {
            if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            parent = parent.parent
            depth++
        }
        return false
    }

    private data class PendingToggleRequest(
        val id: Long,
        val desiredTurnOn: Boolean,
        val expiresAtMillis: Long,
        val onComplete: (Boolean) -> Unit
    )

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        private var instance: AirplaneAccessibilityService? = null

        @Volatile
        private var pendingRequest: PendingToggleRequest? = null

        fun triggerToggle(desiredTurnOn: Boolean, onComplete: (Boolean) -> Unit): Boolean {
            val service = instance ?: return false
            val request = PendingToggleRequest(
                id = System.nanoTime(),
                desiredTurnOn = desiredTurnOn,
                expiresAtMillis = System.currentTimeMillis() + 5_500L,
                onComplete = onComplete
            )
            pendingRequest = request
            service.lastClickTimestamp = 0L

            val opened = runCatching {
                val intent = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_NO_HISTORY
                    )
                }
                service.startActivity(intent)
            }.isSuccess

            if (!opened) {
                pendingRequest = null
                onComplete(false)
                return false
            }

            service.handler.postDelayed({
                if (pendingRequest?.id == request.id) {
                    val achieved = SystemDiagnostics.isAirplaneModeOn(service) == desiredTurnOn
                    clearPending(success = achieved)
                }
            }, 5_600L)

            return true
        }

        private fun clearPending(success: Boolean) {
            val req = pendingRequest ?: return
            pendingRequest = null
            req.onComplete(success)
        }
    }
}
