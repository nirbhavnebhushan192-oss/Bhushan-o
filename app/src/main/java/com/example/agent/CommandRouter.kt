package com.example.agent

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import java.util.Locale

data class DeviceTelemetry(
    val modelName: String,
    val androidVersion: String,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val networkLabel: String,
    val isOnline: Boolean,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val freeStorageGb: Double,
    val flashlightAvailable: Boolean
)

data class LaunchableApp(
    val label: String,
    val packageName: String
)

data class CommandExecutionResult(
    val succeeded: Boolean,
    val actionTitle: String,
    val detail: String,
    val handledLocally: Boolean = true
)

class CommandRouter(private val context: Context) {
    private val appContext = context.applicationContext
    private var torchEnabled = false

    val isFlashlightOn: Boolean
        get() = torchEnabled

    fun getTelemetry(): DeviceTelemetry {
        val batteryIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val (netLabel, isOnline) = when {
            caps == null -> "Offline" to false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi" to true
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data" to true
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet" to true
            else -> "Connected" to true
        }

        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)

        return DeviceTelemetry(
            modelName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase(Locale.getDefault()) }} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            batteryPercent = batteryPct,
            isCharging = isCharging,
            networkLabel = netLabel,
            isOnline = isOnline,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            freeStorageGb = freeGb,
            flashlightAvailable = findFlashCameraId() != null
        )
    }

    fun getLaunchableApps(): List<LaunchableApp> {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return try {
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolved
                .map {
                    LaunchableApp(
                        label = it.loadLabel(pm).toString(),
                        packageName = it.activityInfo.packageName
                    )
                }
                .filter { it.packageName != appContext.packageName }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
                .take(40)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun findFlashCameraId(): String? {
        val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        return try {
            cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        }
    }

    fun toggleFlashlight(enable: Boolean? = null): CommandExecutionResult {
        val target = enable ?: !torchEnabled
        val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return CommandExecutionResult(false, "Flashlight", "CameraManager unavailable on this device.")
        val id = findFlashCameraId()
            ?: return CommandExecutionResult(false, "Flashlight", "No flashlight hardware detected on this device.")
        return try {
            cm.setTorchMode(id, target)
            torchEnabled = target
            CommandExecutionResult(true, "Flashlight", if (target) "Flashlight turned ON." else "Flashlight turned OFF.")
        } catch (e: Exception) {
            CommandExecutionResult(false, "Flashlight", "Could not toggle flashlight: ${e.localizedMessage}")
        }
    }

    fun openSettingsScreen(action: String, label: String): CommandExecutionResult {
        return launchIntent(Intent(action), label)
    }

    fun openAppByPackage(packageName: String, label: String): CommandExecutionResult {
        val intent = appContext.packageManager.getLaunchIntentForPackage(packageName)
            ?: return CommandExecutionResult(false, "Open $label", "App is not installed or cannot be launched.")
        return launchIntent(intent, "Open $label")
    }

    fun openCamera(): CommandExecutionResult {
        return launchIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Open Camera")
    }

    fun setAlarm(hour: Int, minute: Int, label: String): CommandExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Kaveri Reminder" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return launchIntent(intent, "Set Alarm")
    }

    fun shareText(title: String, body: String): CommandExecutionResult {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return launchIntent(Intent.createChooser(intent, "Share via"), "Share")
    }

    fun openUrl(url: String, label: String = "Open Link"): CommandExecutionResult {
        val safeUrl = url.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://") || it.startsWith("geo:")) it
            else "https://$it"
        }
        return launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)), label)
    }

    fun getVolumePercent(streamType: Int): Int {
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0
        val max = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val current = am.getStreamVolume(streamType)
        return ((current * 100f) / max).toInt().coerceIn(0, 100)
    }

    fun setVolumePercent(streamType: Int, percent: Int, label: String): CommandExecutionResult {
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return CommandExecutionResult(false, "$label Volume", "AudioManager unavailable on this device.")
        val clamped = percent.coerceIn(0, 100)
        val max = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val target = ((clamped / 100f) * max).toInt().coerceIn(0, max)
        return try {
            am.setStreamVolume(streamType, target, AudioManager.FLAG_SHOW_UI)
            CommandExecutionResult(true, "$label Volume", "$label volume set to $clamped%.")
        } catch (se: SecurityException) {
            CommandExecutionResult(false, "$label Volume", "Blocked by Do Not Disturb policy. Grant DND access in Android Settings.")
        } catch (e: Exception) {
            CommandExecutionResult(false, "$label Volume", "Could not change volume: ${e.localizedMessage}")
        }
    }

    fun isTermuxInstalled(): Boolean =
        appContext.packageManager.getLaunchIntentForPackage("com.termux") != null

    fun openTermux(): CommandExecutionResult {
        val intent = appContext.packageManager.getLaunchIntentForPackage("com.termux")
            ?: return CommandExecutionResult(
                succeeded = false,
                actionTitle = "Termux",
                detail = "Termux is not installed on this device. Install Termux (F-Droid) to hand off shell workflows."
            )
        return launchIntent(intent, "Termux")
    }

    fun canWriteSystemSettings(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.System.canWrite(appContext) else true

    fun openBrightnessSettings(): CommandExecutionResult =
        openSettingsScreen(Settings.ACTION_DISPLAY_SETTINGS, "Display & Brightness Settings")

    fun openWriteSettingsPermission(): CommandExecutionResult {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            launchIntent(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${appContext.packageName}")),
                "Modify System Settings Permission"
            )
        } else {
            openBrightnessSettings()
        }
    }

    fun openNotificationSettings(): CommandExecutionResult {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${appContext.packageName}"))
        }
        return launchIntent(intent, "Notification Settings")
    }

    fun routeNaturalCommand(rawCommand: String): CommandExecutionResult {
        val cmd = rawCommand.trim().lowercase(Locale.getDefault())
        return when {
            ("flashlight" in cmd || "torch" in cmd) && ("off" in cmd || "band" in cmd) ->
                toggleFlashlight(false)
            "flashlight" in cmd || "torch" in cmd ->
                toggleFlashlight(true)
            "wifi" in cmd || "wi-fi" in cmd ->
                openSettingsScreen(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings")
            "bluetooth" in cmd ->
                openSettingsScreen(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth Settings")
            "location" in cmd || "gps" in cmd ->
                openSettingsScreen(Settings.ACTION_LOCATION_SOURCE_SETTINGS, "Location Settings")
            "battery" in cmd && "setting" in cmd ->
                openSettingsScreen(Intent.ACTION_POWER_USAGE_SUMMARY, "Battery Settings")
            "battery" in cmd -> {
                val t = getTelemetry()
                val pct = if (t.batteryPercent >= 0) "${t.batteryPercent}%" else "Unknown"
                val charge = if (t.isCharging) "charging" else "on battery"
                CommandExecutionResult(true, "Battery Status", "Battery is $pct ($charge). Network: ${t.networkLabel}.")
            }
            "open setting" in cmd || cmd == "settings" ->
                openSettingsScreen(Settings.ACTION_SETTINGS, "System Settings")
            "camera" in cmd ->
                openCamera()
            "alarm" in cmd -> {
                val digits = Regex("(\\d{1,2})(?::(\\d{2}))?").find(cmd)
                val hour = digits?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
                val min = digits?.groupValues?.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                setAlarm(hour, min, "Kaveri Alarm")
            }
            "youtube" in cmd -> {
                val app = openAppByPackage("com.google.android.youtube", "YouTube")
                if (app.succeeded) app else openUrl("https://www.youtube.com", "Open YouTube")
            }
            "brightness" in cmd || "display" in cmd ->
                openBrightnessSettings()
            "notification" in cmd ->
                openNotificationSettings()
            "termux" in cmd || "terminal" in cmd ->
                openTermux()
            "mute" in cmd ->
                setVolumePercent(AudioManager.STREAM_MUSIC, 0, "Media")
            "volume" in cmd -> {
                val digits = Regex("(\\d{1,3})").find(cmd)?.groupValues?.getOrNull(1)?.toIntOrNull()
                val target = when {
                    digits != null -> digits.coerceIn(0, 100)
                    "max" in cmd || "full" in cmd -> 100
                    "half" in cmd || "50" in cmd -> 50
                    "up" in cmd || "increase" in cmd || "badhao" in cmd -> (getVolumePercent(AudioManager.STREAM_MUSIC) + 20).coerceAtMost(100)
                    "down" in cmd || "decrease" in cmd || "kam" in cmd -> (getVolumePercent(AudioManager.STREAM_MUSIC) - 20).coerceAtLeast(0)
                    else -> getVolumePercent(AudioManager.STREAM_MUSIC)
                }
                if (digits == null && "up" !in cmd && "down" !in cmd && "max" !in cmd && "full" !in cmd && "half" !in cmd && "increase" !in cmd && "decrease" !in cmd && "badhao" !in cmd && "kam" !in cmd) {
                    CommandExecutionResult(true, "Volume Status", "Media volume is currently $target%.")
                } else {
                    setVolumePercent(AudioManager.STREAM_MUSIC, target, "Media")
                }
            }
            "map" in cmd || "navigate" in cmd -> {
                val query = rawCommand.replace(Regex("(?i)open maps|navigate to|maps|nearby"), "").trim()
                val uri = if (query.isNotBlank()) "geo:0,0?q=${Uri.encode(query)}" else "geo:0,0"
                openUrl(uri, "Open Maps")
            }
            "open " in cmd -> {
                val targetName = cmd.substringAfter("open ").trim()
                val match = getLaunchableApps().firstOrNull {
                    it.label.lowercase(Locale.getDefault()).contains(targetName)
                }
                if (match != null) {
                    openAppByPackage(match.packageName, match.label)
                } else {
                    CommandExecutionResult(
                        succeeded = false,
                        actionTitle = "Open App",
                        detail = "No installed app matched '$targetName'. Routing to AI assistant instead.",
                        handledLocally = false
                    )
                }
            }
            else -> CommandExecutionResult(
                succeeded = false,
                actionTitle = "Route to AI",
                detail = "Forwarding command to Kaveri AI Brain.",
                handledLocally = false
            )
        }
    }

    private fun launchIntent(intent: Intent, label: String): CommandExecutionResult = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        CommandExecutionResult(true, label, "Launched $label successfully.")
    } catch (e: Exception) {
        CommandExecutionResult(false, label, "Could not launch $label: ${e.localizedMessage ?: "No handler app found."}")
    }
}
