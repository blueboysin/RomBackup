package com.example.rombackup.util

import android.os.Build
import android.os.SystemClock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RomInfo(
    val romName: String,
    val androidVersion: String,
    val securityPatch: String,
    val kernelVersion: String,
    val buildInfo: String,
    val developer: String,
    val buildType: String,
    val buildDate: String,
    val uptime: String,
    val systemAppCount: Int,
    val userAppCount: Int
)

object RomInfoUtil {

    private var allPropsCache: Map<String, String>? = null

    suspend fun getRomInfo(context: android.content.Context): RomInfo = withContext(Dispatchers.IO) {
        val possibleRomNames = listOf(
            getSystemProperty("ro.rom.version"),
            getSystemProperty("ro.modversion"),
            getSystemProperty("ro.lineage.version"),
            getSystemProperty("ro.crdroid.version"),
            getSystemProperty("ro.evolution.version"),
            getSystemProperty("ro.corvus.version"),
            getSystemProperty("ro.pixelprops.version"),
            getSystemProperty("ro.build.display.id")
        )
        val romNameStr = possibleRomNames.firstOrNull { it.isNotBlank() } ?: Build.DISPLAY

        val possibleBuildTypes = listOf(
            getSystemProperty("ro.build.type"),
            getSystemProperty("ro.lineage.build.type"),
            getSystemProperty("ro.crdroid.build.type")
        )
        var buildTypeStr = possibleBuildTypes.firstOrNull { it.isNotBlank() } ?: "Unknown"
        
        // Sometimes official/unofficial is in the ROM name
        val lowerRomName = romNameStr.lowercase()
        if (lowerRomName.contains("unofficial")) {
            buildTypeStr = "Unofficial ($buildTypeStr)"
        } else if (lowerRomName.contains("official")) {
            buildTypeStr = "Official ($buildTypeStr)"
        }

        // Build Date
        val buildDateStr = getSystemProperty("ro.build.date")
        val finalBuildDate = if (buildDateStr.isNotBlank()) {
            buildDateStr
        } else {
            val sdf = SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.US)
            sdf.format(Date(Build.TIME))
        }

        // Uptime
        val uptimeMillis = SystemClock.elapsedRealtime()
        val days = TimeUnit.MILLISECONDS.toDays(uptimeMillis)
        val hours = TimeUnit.MILLISECONDS.toHours(uptimeMillis) % 24
        val minutes = TimeUnit.MILLISECONDS.toMinutes(uptimeMillis) % 60
        val uptimeStr = if (days > 0) "${days}d ${hours}h ${minutes}m" else "${hours}h ${minutes}m"

        // App counts
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(0)
        var sysApps = 0
        var usrApps = 0
        for (pack in packages) {
            val flags = pack.applicationInfo?.flags ?: 0
            if ((flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0) {
                sysApps++
            } else {
                usrApps++
            }
        }

        RomInfo(
            romName = romNameStr,
            androidVersion = Build.VERSION.RELEASE,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            kernelVersion = getKernelVersion(),
            buildInfo = Build.FINGERPRINT,
            developer = getSystemProperty("ro.build.user", "Unknown"),
            buildType = buildTypeStr,
            buildDate = finalBuildDate,
            uptime = uptimeStr,
            systemAppCount = sysApps,
            userAppCount = usrApps
        )
    }

    private fun getKernelVersion(): String {
        return try {
            val procVersionFile = File("/proc/version")
            if (procVersionFile.exists() && procVersionFile.canRead()) {
                val content = procVersionFile.readText().trim()
                if (content.isNotBlank()) return content
            }
            
            // Fallback to root fetch
            var rootContent = ShellCommandUtil.executeRootCommand("cat /proc/version").trim()
            if (rootContent.isNotBlank() && !rootContent.startsWith("Exception") && !rootContent.startsWith("Error")) {
                return rootContent
            }
            
            rootContent = ShellCommandUtil.executeRootCommand("uname -a").trim()
            if (rootContent.isNotBlank() && !rootContent.startsWith("Exception") && !rootContent.startsWith("Error")) {
                return rootContent
            }

            System.getProperty("os.version") ?: "Unknown"
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun getSystemProperty(key: String, defaultValue: String = ""): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            val value = method.invoke(null, key, "") as String
            if (value.isNotBlank()) return value
            getPropWithRoot(key, defaultValue)
        } catch (e: Exception) {
            getPropWithRoot(key, defaultValue)
        }
    }

    private fun getPropWithRoot(key: String, defaultValue: String): String {
        if (allPropsCache == null) {
            val props = mutableMapOf<String, String>()
            val output = ShellCommandUtil.executeRootCommand("getprop")
            if (!output.startsWith("Exception") && !output.startsWith("Error")) {
                val lines = output.lines()
                for (line in lines) {
                    val regex = Regex("""\[(.*?)\]: \[(.*?)\]""")
                    val match = regex.find(line)
                    if (match != null) {
                        props[match.groupValues[1]] = match.groupValues[2]
                    }
                }
            }
            allPropsCache = props
        }
        return allPropsCache?.get(key)?.takeIf { it.isNotBlank() } ?: defaultValue
    }
}
