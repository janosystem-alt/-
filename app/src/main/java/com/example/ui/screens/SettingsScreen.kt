package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.automation.SystemDiagnostics
import com.example.data.model.CapabilityStatus
import com.example.data.model.ThemePreference
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.PersianFormat

@Composable
fun SettingsScreen(
    capabilities: CapabilityStatus,
    themePreference: ThemePreference,
    adbCommand: String,
    isCheckingRoot: Boolean,
    isExecutingAction: Boolean,
    onRefreshDiagnostics: (probeRoot: Boolean) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onLiveTest: (turnOn: Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val copiedMsg = stringResource(R.string.command_copied)

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshDiagnostics(false)
        if (granted) {
            onShowMessage("مجوز اعلان‌ها فعال شد.")
        } else {
            onShowMessage("مجوز اعلان‌ها رد شد. می‌توانید از تنظیمات برنامه آن را فعال کنید.")
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_header") {
                Column {
                    Text(
                        text = "تنظیمات و مجوزها",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "روش فعال اجرا: ${capabilities.activeMethod.titleFa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Test Card
            item(key = "live_test_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "آزمایش زنده",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "هم‌اکنون عملکرد روش فعال (${capabilities.activeMethod.shortTitleFa}) را روی دستگاه خود تست کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onLiveTest(true) },
                                enabled = !isExecutingAction,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("test_turn_on_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AirplanemodeActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.test_turn_on), maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { onLiveTest(false) },
                                enabled = !isExecutingAction,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("test_turn_off_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AirplanemodeInactive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.test_turn_off), maxLines = 1)
                            }
                        }
                    }
                }
            }

            item(key = "section_automation") {
                Text(
                    text = "روش‌های تغییر خودکار حالت پرواز",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            // 1. Accessibility Service
            item(key = "cap_accessibility") {
                CapabilityCard(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "سرویس دسترسی‌پذیری (بدون نیاز به روت)",
                    description = "پیشنهادی برای اکثر گوشی‌ها (اندروید ۷+). در زمان مقرر صفحه تنظیمات پرواز را باز کرده و کلید آن را تغییر می‌دهد.",
                    isReady = capabilities.isAccessibilityEnabled,
                    readyText = "فعال",
                    notReadyText = "غیرفعال",
                    actionLabel = if (capabilities.isAccessibilityEnabled) "مدیریت" else "فعال‌سازی",
                    onAction = { SystemDiagnostics.openAccessibilitySettings(context) },
                    testTag = "accessibility_settings_button"
                )
            }

            // 2. Root Access
            item(key = "cap_root") {
                CapabilityCard(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "دسترسی روت (Root / su)",
                    description = "سریع‌ترین و خاموش‌ترین روش در تمام نسخه‌های اندروید ۷ تا جدیدترین نسخه بدون نیاز به باز کردن صفحه تنظیمات.",
                    isReady = capabilities.isRootAvailable,
                    readyText = "تایید شده",
                    notReadyText = "بررسی نشده / غیرفعال",
                    actionLabel = stringResource(R.string.check_again),
                    isLoading = isCheckingRoot,
                    onAction = { onRefreshDiagnostics(true) },
                    testTag = "check_root_button"
                )
            }

            // 3. ADB / WRITE_SECURE_SETTINGS
            item(key = "cap_adb") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "مجوز سیستمی ADB (اختیاری)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                isReady = capabilities.isWriteSecureSettingsGranted,
                                readyText = "دارد",
                                notReadyText = "ندارد"
                            )
                        }
                        Text(
                            text = "برای دستگاه‌های غیرروت که از طریق رایانه مجوز WRITE_SECURE_SETTINGS می‌دهید (توجه: برخی گوشی‌ها همچنان برای ارسال دستور تغییر نیازمند دسترسی‌پذیری یا روت هستند):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = adbCommand,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("adb_cmd", adbCommand))
                                onShowMessage(copiedMsg)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("copy_adb_command_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.copy_command))
                        }
                    }
                }
            }

            item(key = "section_reliability") {
                Text(
                    text = "دقت زمان‌بندی و اعلان‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            // 4. Exact Alarms (Android 12+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item(key = "cap_exact_alarm") {
                    CapabilityCard(
                        icon = Icons.Rounded.Alarm,
                        title = "زنگ دقیق (Exact Alarms)",
                        description = "برای اینکه زمان‌بندی در اندروید ۱۲ به بالا بدون تاخیر در ساعت دقیق اجرا شود.",
                        isReady = capabilities.canScheduleExactAlarms,
                        readyText = "مجاز",
                        notReadyText = "نیازمند مجوز",
                        actionLabel = "تنظیم",
                        onAction = { SystemDiagnostics.openExactAlarmSettings(context) },
                        testTag = "exact_alarm_settings_button"
                    )
                }
            }

            // 5. Notifications
            item(key = "cap_notifications") {
                CapabilityCard(
                    icon = Icons.Rounded.Notifications,
                    title = "اعلان‌ها",
                    description = "برای نمایش یادآور هوشمند و گزارش نتیجه اجرای برنامه‌ها.",
                    isReady = capabilities.isNotificationPermissionGranted,
                    readyText = "فعال",
                    notReadyText = "غیرفعال",
                    actionLabel = if (capabilities.isNotificationPermissionGranted) "تنظیمات" else "درخواست مجوز",
                    onAction = {
                        if (!capabilities.isNotificationPermissionGranted &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        ) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            SystemDiagnostics.openNotificationSettings(context)
                        }
                    },
                    testTag = "notification_permission_button"
                )
            }

            // 6. Battery Optimization
            item(key = "cap_battery") {
                CapabilityCard(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "معافیت از بهینه‌سازی باتری",
                    description = "جلوگیری از توقف زنگ‌ها در حالت استراحت (Doze Mode) به‌ویژه در گوشی‌های شیائومی، سامسونگ و هواوی.",
                    isReady = capabilities.isIgnoringBatteryOptimizations,
                    readyText = "معاف",
                    notReadyText = "محدود شده",
                    actionLabel = "مدیریت",
                    onAction = { SystemDiagnostics.openBatteryOptimizationSettings(context) },
                    testTag = "battery_optimization_button"
                )
            }

            // Appearance
            item(key = "appearance_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "ظاهر برنامه",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val options = ThemePreference.entries
                            options.forEachIndexed { index, option ->
                                SegmentedButton(
                                    selected = themePreference == option,
                                    onClick = { onSelectTheme(option) },
                                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                                    modifier = Modifier.testTag("theme_${option.name.lowercase()}")
                                ) {
                                    Text(option.titleFa, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Compatibility Info
            item(key = "device_info") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(
                                text = "سازگاری: اندروید ۷.۰ به بالا (API 24+)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "نسخه اندروید این دستگاه: ${PersianFormat.digits(Build.VERSION.RELEASE)} (API ${PersianFormat.number(Build.VERSION.SDK_INT)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CapabilityCard(
    icon: ImageVector,
    title: String,
    description: String,
    isReady: Boolean,
    readyText: String,
    notReadyText: String,
    actionLabel: String,
    isLoading: Boolean = false,
    onAction: () -> Unit,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isReady) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isReady) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(isReady = isReady, readyText = readyText, notReadyText = notReadyText)
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onAction,
                enabled = !isLoading,
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun StatusPill(
    isReady: Boolean,
    readyText: String,
    notReadyText: String
) {
    val bg = if (isReady) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer
    val fg = if (isReady) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isReady) readyText else notReadyText,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}
