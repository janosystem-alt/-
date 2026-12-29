package com.example.data.model

enum class ScheduleMode(val titleFa: String, val subtitleFa: String) {
    ON_AND_OFF("بازه روشن و خاموش", "روشن در ساعت شروع و خاموش در ساعت پایان"),
    TURN_ON_ONLY("فقط روشن", "فعال کردن حالت پرواز در ساعت مشخص"),
    TURN_OFF_ONLY("فقط خاموش", "غیرفعال کردن حالت پرواز در ساعت مشخص")
}

enum class ExecutionMethod(val titleFa: String, val shortTitleFa: String) {
    ROOT("دسترسی روت (Root)", "روت"),
    ACCESSIBILITY("سرویس دسترسی‌پذیری", "دسترسی‌پذیری"),
    WRITE_SECURE_SETTINGS("مجوز ADB", "ADB"),
    NOTIFICATION_FALLBACK("اعلان هوشمند", "اعلان")
}

enum class ExecutionStatus(val titleFa: String) {
    SUCCESS("موفق"),
    NEEDS_MANUAL_ACTION("نیاز به اقدام"),
    FAILED("ناموفق")
}

enum class ThemePreference(val titleFa: String) {
    SYSTEM("مطابق سیستم"),
    LIGHT("روشن"),
    DARK("تاریک")
}

enum class HistoryFilter(val titleFa: String) {
    ALL("همه"),
    SUCCESS("موفق"),
    NEEDS_ACTION("نیاز به اقدام"),
    FAILED("ناموفق")
}

data class CapabilityStatus(
    val isAirplaneModeOn: Boolean = false,
    val isRootAvailable: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isWriteSecureSettingsGranted: Boolean = false,
    val canScheduleExactAlarms: Boolean = true,
    val isNotificationPermissionGranted: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = false
) {
    val activeMethod: ExecutionMethod
        get() = when {
            isRootAvailable -> ExecutionMethod.ROOT
            isAccessibilityEnabled -> ExecutionMethod.ACCESSIBILITY
            isWriteSecureSettingsGranted -> ExecutionMethod.WRITE_SECURE_SETTINGS
            else -> ExecutionMethod.NOTIFICATION_FALLBACK
        }
}
