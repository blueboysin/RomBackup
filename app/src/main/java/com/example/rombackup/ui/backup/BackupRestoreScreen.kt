package com.example.rombackup.ui.backup

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.example.rombackup.util.RomInfoUtil
import com.example.rombackup.util.ShellCommandUtil
import com.example.rombackup.util.ZipUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

@Composable
fun BackupRestoreScreen(onNavigateToComparison: () -> Unit = {}) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("rombackup_prefs", Context.MODE_PRIVATE) }
    var statusText by remember { mutableStateOf("Ready") }
    
    var backupSystem by remember { mutableStateOf(true) }
    var backupSecure by remember { mutableStateOf(true) }
    var backupGlobal by remember { mutableStateOf(true) }
    var backupSystemUi by remember { mutableStateOf(false) }
    var backupUserAppsList by remember { mutableStateOf(false) }
    var backupSystemAppsList by remember { mutableStateOf(false) }

    var showRestoreWarning by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var mismatchDetails by remember { mutableStateOf("") }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch {
                statusText = "Checking compatibility..."
                val mismatch = checkBackupCompatibilityZip(context, it)
                if (mismatch != null) {
                    mismatchDetails = mismatch
                    pendingRestoreUri = it
                    showRestoreWarning = true
                } else {
                    statusText = "Restoring..."
                    restoreSettingsZip(context, it, backupSystem, backupSecure, backupGlobal, backupSystemUi) { status ->
                        statusText = status
                    }
                }
            }
        }
    }

    val compareAppsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch {
                statusText = "Comparing apps..."
                withContext(Dispatchers.IO) {
                    try {
                        val stageDir = File(context.cacheDir, "compare_stage")
                        stageDir.deleteRecursively()
                        stageDir.mkdirs()

                        val tempZip = File(context.cacheDir, "temp_compare.zip")
                        context.contentResolver.openInputStream(it)?.use { input ->
                            FileOutputStream(tempZip).use { output ->
                                input.copyTo(output)
                            }
                        }

                        ZipUtil.unzip(FileInputStream(tempZip), stageDir)

                        val backupUserApps = File(stageDir, "user_apps_list.txt")
                        val backupSystemApps = File(stageDir, "system_apps_list.txt")
                        
                        val backupAppMap = mutableMapOf<String, String>() // PackageName -> Version
                        
                        fun parseFile(file: File) {
                            if (file.exists()) {
                                file.readLines().forEach { line ->
                                    // format: AppName (com.package.name) - Version: 1.0.0 - Installed: 2026...
                                    val pkgMatch = Regex("""\((.*?)\) - Version: (.*?) -""").find(line)
                                    if (pkgMatch != null) {
                                        val pkg = pkgMatch.groupValues[1]
                                        val ver = pkgMatch.groupValues[2]
                                        backupAppMap[pkg] = ver
                                    }
                                }
                            }
                        }
                        
                        parseFile(backupUserApps)
                        parseFile(backupSystemApps)
                        
                        if (backupAppMap.isEmpty()) {
                            withContext(Dispatchers.Main) { statusText = "No app lists found in this backup zip." }
                            return@withContext
                        }
                        
                        // Get current apps
                        val pm = context.packageManager
                        val currentPackages = pm.getInstalledPackages(0)
                        val currentAppMap = mutableMapOf<String, String>()
                        val currentNames = mutableMapOf<String, String>()
                        
                        currentPackages.forEach { pack ->
                            val pkg = pack.packageName
                            val ver = pack.versionName ?: "Unknown"
                            currentAppMap[pkg] = ver
                            currentNames[pkg] = pack.applicationInfo?.loadLabel(pm)?.toString() ?: pkg
                        }
                        
                        val newApps = mutableListOf<String>()
                        val missingApps = mutableListOf<String>()
                        val updatedApps = mutableListOf<String>()
                        
                        // Check missing and updated
                        backupAppMap.forEach { (pkg, oldVer) ->
                            if (!currentAppMap.containsKey(pkg)) {
                                missingApps.add(pkg)
                            } else {
                                val newVer = currentAppMap[pkg]
                                if (oldVer != newVer) {
                                    updatedApps.add("${currentNames[pkg] ?: pkg} ($oldVer -> $newVer)")
                                }
                            }
                        }
                        
                        // Check new
                        currentAppMap.forEach { (pkg, newVer) ->
                            if (!backupAppMap.containsKey(pkg)) {
                                newApps.add("${currentNames[pkg] ?: pkg} (Version $newVer)")
                            }
                        }
                        
                        com.example.rombackup.ui.apps.AppComparisonState.newApps = newApps.sorted()
                        com.example.rombackup.ui.apps.AppComparisonState.missingApps = missingApps.sorted()
                        com.example.rombackup.ui.apps.AppComparisonState.updatedApps = updatedApps.sorted()
                        com.example.rombackup.ui.apps.AppComparisonState.isDataReady = true
                        
                        withContext(Dispatchers.Main) {
                            statusText = "Comparison ready"
                            onNavigateToComparison()
                        }
                        
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) { statusText = "Comparison failed: ${e.message}" }
                    }
                }
            }
        }
    }

    if (showRestoreWarning && pendingRestoreUri != null) {
        AlertDialog(
            onDismissRequest = { 
                showRestoreWarning = false 
                pendingRestoreUri = null
                statusText = "Restore cancelled"
            },
            title = { Text("ROM Mismatch Warning") },
            text = { Text(mismatchDetails) },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreWarning = false
                    val uriToRestore = pendingRestoreUri
                    pendingRestoreUri = null
                    if (uriToRestore != null) {
                        coroutineScope.launch {
                            statusText = "Restoring..."
                            restoreSettingsZip(context, uriToRestore, backupSystem, backupSecure, backupGlobal, backupSystemUi) { status ->
                                statusText = status
                            }
                        }
                    }
                }) {
                    Text("Proceed Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showRestoreWarning = false 
                    pendingRestoreUri = null
                    statusText = "Restore cancelled"
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Backup & Restore", style = MaterialTheme.typography.headlineMedium)
        
        Text("Status: $statusText", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = com.example.rombackup.theme.ThemeState.surfaceAlpha))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Modules:", style = MaterialTheme.typography.titleMedium)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = backupSystem, onCheckedChange = { backupSystem = it })
                    Text("System Settings (Standard configs)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = backupSecure, onCheckedChange = { backupSecure = it })
                    Text("Secure Settings (Permissions, tweaks)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = backupGlobal, onCheckedChange = { backupGlobal = it })
                    Text("Global Settings (Device-wide)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = backupSystemUi, onCheckedChange = { backupSystemUi = it })
                    Text("System UI Preferences (Experimental)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = backupUserAppsList, onCheckedChange = { backupUserAppsList = it })
                    Text("User App List (Text only, for comparison)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = backupSystemAppsList, onCheckedChange = { backupSystemAppsList = it })
                    Text("System App List (Text only, for comparison)")
                }
                
                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        val location = prefs.getString("backup_location", null)
                        if (location == null) {
                            Toast.makeText(context, "Please select a backup location in Settings first", Toast.LENGTH_LONG).show()
                        } else {
                            coroutineScope.launch {
                                statusText = "Backing up to Zip..."
                                backupSettingsZip(context, Uri.parse(location), backupSystem, backupSecure, backupGlobal, backupSystemUi, backupUserAppsList, backupSystemAppsList) { status ->
                                    statusText = status
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Backup Selected Modules")
                }

                Button(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Restore Selected Modules")
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        compareAppsLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Text("Compare Apps with Backup")
                }
            }
        }
    }
}

suspend fun checkBackupCompatibilityZip(context: Context, fileUri: Uri): String? {
    return withContext(Dispatchers.IO) {
        try {
            val stageDir = File(context.cacheDir, "restore_stage")
            stageDir.deleteRecursively()
            stageDir.mkdirs()

            val tempZip = File(context.cacheDir, "temp_restore.zip")
            context.contentResolver.openInputStream(fileUri)?.use { input ->
                FileOutputStream(tempZip).use { output ->
                    input.copyTo(output)
                }
            }

            ZipUtil.unzip(FileInputStream(tempZip), stageDir)

            val romInfoFile = File(stageDir, "rom_info.txt")
            if (!romInfoFile.exists()) return@withContext null

            var backedUpRom = "Unknown"
            var backedUpVersion = "Unknown"
            
            romInfoFile.readLines().forEach { l ->
                if (l.startsWith("ROM Name:")) backedUpRom = l.substringAfter("ROM Name:").trim()
                else if (l.startsWith("Android Version:")) backedUpVersion = l.substringAfter("Android Version:").trim()
            }
            
            val currentInfo = RomInfoUtil.getRomInfo(context)
            if (backedUpRom != "Unknown" && (backedUpRom != currentInfo.romName || backedUpVersion != currentInfo.androidVersion)) {
                "This backup was created on:\nROM: $backedUpRom\nVersion: $backedUpVersion\n\nCurrent device:\nROM: ${currentInfo.romName}\nVersion: ${currentInfo.androidVersion}\n\nRestoring settings across different ROMs or versions can cause system instability or bootloops. Are you sure you want to proceed?"
            } else null
        } catch (e: Exception) {
            "Failed to read backup file for compatibility check."
        }
    }
}

suspend fun backupSettingsZip(
    context: Context, 
    folderUri: Uri, 
    doSystem: Boolean, 
    doSecure: Boolean, 
    doGlobal: Boolean, 
    doSystemUi: Boolean, 
    doUserAppsList: Boolean,
    doSystemAppsList: Boolean,
    onStatusUpdate: (String) -> Unit
) {
    withContext(Dispatchers.IO) {
        try {
            val stageDir = File(context.cacheDir, "backup_stage")
            stageDir.deleteRecursively()
            stageDir.mkdirs()

            if (doSystem) {
                val sys = ShellCommandUtil.executeRootCommand("settings list system")
                File(stageDir, "system_settings.txt").writeText(sys)
            }
            if (doSecure) {
                val sec = ShellCommandUtil.executeRootCommand("settings list secure")
                File(stageDir, "secure_settings.txt").writeText(sec)
            }
            if (doGlobal) {
                val glob = ShellCommandUtil.executeRootCommand("settings list global")
                File(stageDir, "global_settings.txt").writeText(glob)
            }
            if (doSystemUi) {
                val sysUiDir = File(stageDir, "systemui_prefs")
                sysUiDir.mkdirs()
                ShellCommandUtil.executeRootCommand("cp -r /data/user_de/0/com.android.systemui/shared_prefs/* ${sysUiDir.absolutePath}/")
                // Sometimes it's in data/data
                ShellCommandUtil.executeRootCommand("cp -r /data/data/com.android.systemui/shared_prefs/* ${sysUiDir.absolutePath}/")
                // Make sure we can read it to zip
                ShellCommandUtil.executeRootCommand("chmod -R 777 ${sysUiDir.absolutePath}")
            }

            if (doUserAppsList || doSystemAppsList) {
                val pm = context.packageManager
                val packages = pm.getInstalledPackages(0)
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                
                val userList = StringBuilder()
                val systemList = StringBuilder()

                packages.forEach { pack ->
                    val isSystem = (pack.applicationInfo?.flags ?: 0) and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
                    val name = pack.applicationInfo?.loadLabel(pm)?.toString() ?: pack.packageName
                    val ver = pack.versionName ?: "Unknown"
                    val date = sdf.format(java.util.Date(pack.firstInstallTime))
                    val line = "$name (${pack.packageName}) - Version: $ver - Installed: $date\n"
                    
                    if (isSystem) systemList.append(line) else userList.append(line)
                }

                if (doUserAppsList) File(stageDir, "user_apps_list.txt").writeText(userList.toString())
                if (doSystemAppsList) File(stageDir, "system_apps_list.txt").writeText(systemList.toString())
            }

            val currentInfo = RomInfoUtil.getRomInfo(context)
            val infoContent = "ROM Name: ${currentInfo.romName}\nAndroid Version: ${currentInfo.androidVersion}\n"
            File(stageDir, "rom_info.txt").writeText(infoContent)

            val documentFile = DocumentFile.fromTreeUri(context, folderUri)
            if (documentFile == null || !documentFile.canWrite()) {
                withContext(Dispatchers.Main) { onStatusUpdate("Cannot write to selected folder.") }
                return@withContext
            }

            val timestamp = java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm", java.util.Locale.US).format(java.util.Date())
            val file = documentFile.createFile("application/zip", "rom_backup_$timestamp.zip")
            if (file == null) {
                withContext(Dispatchers.Main) { onStatusUpdate("Failed to create zip file.") }
                return@withContext
            }

            context.contentResolver.openOutputStream(file.uri)?.use { outputStream ->
                ZipUtil.zipDirectory(stageDir, outputStream)
            }
            
            stageDir.deleteRecursively()

            withContext(Dispatchers.Main) { onStatusUpdate("Backup to Zip completed successfully.") }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { onStatusUpdate("Backup failed: ${e.message}") }
        }
    }
}

suspend fun restoreSettingsZip(
    context: Context, 
    fileUri: Uri,
    doSystem: Boolean, 
    doSecure: Boolean, 
    doGlobal: Boolean, 
    doSystemUi: Boolean, 
    onStatusUpdate: (String) -> Unit
) {
    withContext(Dispatchers.IO) {
        try {
            val stageDir = File(context.cacheDir, "restore_stage")
            // Extracted during compatibility check, but let's be safe
            if (!stageDir.exists() || stageDir.listFiles()?.isEmpty() == true) {
                val tempZip = File(context.cacheDir, "temp_restore.zip")
                context.contentResolver.openInputStream(fileUri)?.use { input ->
                    FileOutputStream(tempZip).use { output ->
                        input.copyTo(output)
                    }
                }
                ZipUtil.unzip(FileInputStream(tempZip), stageDir)
            }

            var successCount = 0
            var errorCount = 0

            fun restoreList(file: File, namespace: String) {
                if (!file.exists()) return
                file.readLines().forEach { l ->
                    val line = l.trim()
                    if (line.isNotEmpty()) {
                        val parts = line.split("=", limit = 2)
                        if (parts.size == 2) {
                            val res = ShellCommandUtil.executeRootCommand("settings put $namespace ${parts[0]} '${parts[1]}'")
                            if (res.startsWith("Exception") || res.startsWith("Error")) errorCount++ else successCount++
                        }
                    }
                }
            }

            if (doSystem) restoreList(File(stageDir, "system_settings.txt"), "system")
            if (doSecure) restoreList(File(stageDir, "secure_settings.txt"), "secure")
            if (doGlobal) restoreList(File(stageDir, "global_settings.txt"), "global")

            if (doSystemUi) {
                val sysUiDir = File(stageDir, "systemui_prefs")
                if (sysUiDir.exists() && sysUiDir.isDirectory) {
                    // Copy to /data/user_de/0/com.android.systemui/shared_prefs
                    ShellCommandUtil.executeRootCommand("mkdir -p /data/user_de/0/com.android.systemui/shared_prefs")
                    ShellCommandUtil.executeRootCommand("cp -r ${sysUiDir.absolutePath}/* /data/user_de/0/com.android.systemui/shared_prefs/")
                    ShellCommandUtil.executeRootCommand("chown -R system:system /data/user_de/0/com.android.systemui/shared_prefs")
                    
                    ShellCommandUtil.executeRootCommand("mkdir -p /data/data/com.android.systemui/shared_prefs")
                    ShellCommandUtil.executeRootCommand("cp -r ${sysUiDir.absolutePath}/* /data/data/com.android.systemui/shared_prefs/")
                    ShellCommandUtil.executeRootCommand("chown -R system:system /data/data/com.android.systemui/shared_prefs")
                    
                    // Restart System UI to apply
                    ShellCommandUtil.executeRootCommand("killall com.android.systemui")
                    successCount++
                }
            }

            stageDir.deleteRecursively()
            withContext(Dispatchers.Main) { onStatusUpdate("Restore completed. Success ops: $successCount, Errors: $errorCount") }
        } catch (e: Exception) {
             withContext(Dispatchers.Main) { onStatusUpdate("Restore failed: ${e.message}") }
        }
    }
}
