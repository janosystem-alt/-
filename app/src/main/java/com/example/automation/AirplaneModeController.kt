package com.example.automation

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.example.data.local.ExecutionLogEntity
import com.example.data.model.ExecutionMethod
import com.example.data.model.ExecutionStatus
import com.example.data.repository.SchedulerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class ToggleResult(
    val status: ExecutionStatus,
    val method: ExecutionMethod,
    val message: String,
    val actualAirplaneModeOn: Boolean
)

class AirplaneModeController(
    private val context: Context,
    private val repository: SchedulerRepository
) {

    suspend fun setAirplaneMode(
        desiredTurnOn: Boolean,
        scheduleLabel: String,
        notifyUser: Boolean = true
    ): ToggleResult = withContext(Dispatchers.IO) {
        val actionText = if (desiredTurnOn) "روشن کردن" else "خاموش کردن"
        val currentlyOn = SystemDiagnostics.isAirplaneModeOn(context)

        if (currentlyOn == desiredTurnOn) {
            val message = "حالت پرواز از قبل در وضعیت مورد نظر قرار داشت."
            val method = detectPreferredPassiveMethod()
            recordLog(scheduleLabel, desiredTurnOn, method, ExecutionStatus.SUCCESS, message)
            return@withContext ToggleResult(ExecutionStatus.SUCCESS, method, message, currentlyOn)
        }

        // 1) Try Root (su) if available — direct silent toggle on Android 7+ through newest versions
        if (SystemDiagnostics.hasSuBinary()) {
            val rootSuccess = toggleViaRoot(desiredTurnOn)
            if (rootSuccess && waitForState(desiredTurnOn, timeoutMs = 1_500L)) {
                val message = "$actionText حالت پرواز با دسترسی روت با موفقیت انجام شد."
                recordLog(
                    scheduleLabel,
                    desiredTurnOn,
                    ExecutionMethod.ROOT,
                    ExecutionStatus.SUCCESS,
                    message
                )
                if (notifyUser) {
                    NotificationHelper.showResultNotification(
                        context,
                        title = "زمان‌بند پرواز • $scheduleLabel",
                        body = message,
                        notificationId = scheduleLabel.hashCode()
                    )
                }
                return@withContext ToggleResult(
                    ExecutionStatus.SUCCESS,
                    ExecutionMethod.ROOT,
                    message,
                    desiredTurnOn
                )
            }
        }

        // 2) Try AccessibilityService (no root needed on Android 7+)
        if (AirplaneAccessibilityService.isRunning) {
            val achieved = suspendCancellableCoroutine<Boolean> { continuation ->
                val started = AirplaneAccessibilityService.triggerToggle(desiredTurnOn) { success ->
                    if (continuation.isActive) continuation.resume(success)
                }
                if (!started && continuation.isActive) {
                    continuation.resume(false)
                }
            }
            val nowOn = SystemDiagnostics.isAirplaneModeOn(context)
            if (achieved || nowOn == desiredTurnOn) {
                val message = "$actionText حالت پرواز از طریق سرویس دسترسی‌پذیری با موفقیت انجام شد."
                recordLog(
                    scheduleLabel,
                    desiredTurnOn,
                    ExecutionMethod.ACCESSIBILITY,
                    ExecutionStatus.SUCCESS,
                    message
                )
                if (notifyUser) {
                    NotificationHelper.showResultNotification(
                        context,
                        title = "زمان‌بند پرواز • $scheduleLabel",
                        body = message,
                        notificationId = scheduleLabel.hashCode()
                    )
                }
                return@withContext ToggleResult(
                    ExecutionStatus.SUCCESS,
                    ExecutionMethod.ACCESSIBILITY,
                    message,
                    nowOn
                )
            }
        }

        // 3) Try WRITE_SECURE_SETTINGS (granted via ADB) — note: protected broadcast may still fail on non-rooted phones
        if (SystemDiagnostics.isWriteSecureSettingsGranted(context)) {
            val wroteFlag = runCatching {
                Settings.Global.putInt(
                    context.contentResolver,
                    Settings.Global.AIRPLANE_MODE_ON,
                    if (desiredTurnOn) 1 else 0
                )
            }.getOrDefault(false)

            if (wroteFlag) {
                runCatching {
                    val intent = Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED).apply {
                        putExtra("state", desiredTurnOn)
                    }
                    context.sendBroadcast(intent)
                }
                if (waitForState(desiredTurnOn, timeoutMs = 1_000L)) {
                    val message = "$actionText حالت پرواز با مجوز ADB با موفقیت انجام شد."
                    recordLog(
                        scheduleLabel,
                        desiredTurnOn,
                        ExecutionMethod.WRITE_SECURE_SETTINGS,
                        ExecutionStatus.SUCCESS,
                        message
                    )
                    return@withContext ToggleResult(
                        ExecutionStatus.SUCCESS,
                        ExecutionMethod.WRITE_SECURE_SETTINGS,
                        message,
                        desiredTurnOn
                    )
                }
            }
        }

        // 4) Honest Smart Notification Fallback when OS blocks silent toggling
        val fallbackMessage = "زمان $actionText حالت پرواز ($scheduleLabel) فرا رسید. برای تغییر خودکار، سرویس دسترسی‌پذیری یا روت را فعال کنید، یا برای تغییر دستی روی اعلان بزنید."
        recordLog(
            scheduleLabel,
            desiredTurnOn,
            ExecutionMethod.NOTIFICATION_FALLBACK,
            ExecutionStatus.NEEDS_MANUAL_ACTION,
            fallbackMessage
        )
        if (notifyUser) {
            NotificationHelper.showActionNeededNotification(
                context = context,
                title = "زمان $actionText حالت پرواز",
                body = fallbackMessage,
                notificationId = (System.currentTimeMillis() and 0x7FFF).toInt()
            )
        }
        ToggleResult(
            status = ExecutionStatus.NEEDS_MANUAL_ACTION,
            method = ExecutionMethod.NOTIFICATION_FALLBACK,
            message = fallbackMessage,
            actualAirplaneModeOn = SystemDiagnostics.isAirplaneModeOn(context)
        )
    }

    private fun detectPreferredPassiveMethod(): ExecutionMethod {
        return when {
            SystemDiagnostics.isAccessibilityServiceEnabled(context) -> ExecutionMethod.ACCESSIBILITY
            SystemDiagnostics.isWriteSecureSettingsGranted(context) -> ExecutionMethod.WRITE_SECURE_SETTINGS
            else -> ExecutionMethod.NOTIFICATION_FALLBACK
        }
    }

    private fun toggleViaRoot(desiredTurnOn: Boolean): Boolean {
        val stateInt = if (desiredTurnOn) "1" else "0"
        val stateBool = if (desiredTurnOn) "true" else "false"
        val command = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val mode = if (desiredTurnOn) "enable" else "disable"
            "cmd connectivity airplane-mode $mode"
        } else {
            "settings put global airplane_mode_on $stateInt && am broadcast -a android.intent.action.AIRPLANE_MODE --ez state $stateBool"
        }
        return runCatching {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            val exitCode = process.waitFor()
            exitCode == 0
        }.getOrDefault(false)
    }

    private fun waitForState(desiredTurnOn: Boolean, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (SystemDiagnostics.isAirplaneModeOn(context) == desiredTurnOn) return true
            runCatching { Thread.sleep(150L) }
        }
        return SystemDiagnostics.isAirplaneModeOn(context) == desiredTurnOn
    }

    private suspend fun recordLog(
        scheduleLabel: String,
        targetTurnOn: Boolean,
        method: ExecutionMethod,
        status: ExecutionStatus,
        message: String
    ) {
        runCatching {
            repository.addLog(
                ExecutionLogEntity(
                    timestamp = System.currentTimeMillis(),
                    scheduleLabel = scheduleLabel,
                    targetTurnOn = targetTurnOn,
                    methodUsed = method.name,
                    status = status.name,
                    message = message
                )
            )
        }
    }
}
