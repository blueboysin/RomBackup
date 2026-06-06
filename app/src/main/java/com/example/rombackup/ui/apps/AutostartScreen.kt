package com.example.rombackup.ui.apps

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import android.content.ComponentName
import com.example.rombackup.theme.ThemeState
import com.example.rombackup.util.ShellCommandUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class AutostartAppInfo(
    val name: String,
    val packageName: String,
    val componentName: String,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val icon: Bitmap?
)

@Composable
fun AutostartScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rombackup_prefs", android.content.Context.MODE_PRIVATE) }
    var apps by remember { mutableStateOf<List<AutostartAppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedTabIndex by remember { mutableStateOf(prefs.getInt("autostart_tab", 0)) }
    val coroutineScope = rememberCoroutineScope()

    fun loadApps() {
        isLoading = true
        coroutineScope.launch {
            apps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_BOOT_COMPLETED)
                val resolveInfos = pm.queryBroadcastReceivers(intent, PackageManager.GET_DISABLED_COMPONENTS)

                val uniqueApps = mutableMapOf<String, AutostartAppInfo>()

                resolveInfos.forEach { resolveInfo ->
                    val appInfo = resolveInfo.activityInfo.applicationInfo
                    val isSystem = (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                    
                    val packageName = appInfo.packageName
                    val componentName = resolveInfo.activityInfo.name
                    
                    if (!uniqueApps.containsKey(packageName)) {
                        val isEnabled = try {
                            val component = ComponentName(packageName, componentName)
                            val setting = pm.getComponentEnabledSetting(component)
                            if (setting == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
                                resolveInfo.activityInfo.enabled
                            } else {
                                setting == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                            }
                        } catch (e: Exception) {
                            resolveInfo.activityInfo.enabled
                        }

                        val iconDrawable = appInfo.loadIcon(pm)
                        val bitmap = try {
                            iconDrawable.toBitmap(width = 48, height = 48)
                        } catch (e: Exception) { null }

                        uniqueApps[packageName] = AutostartAppInfo(
                            name = appInfo.loadLabel(pm).toString(),
                            packageName = packageName,
                            componentName = componentName,
                            isSystemApp = isSystem,
                            isEnabled = isEnabled, // Simplified check, shell is slow, ideally we should read real state. Wait, actually we can just check `resolveInfo.activityInfo.enabled`.
                            icon = bitmap
                        )
                    }
                }
                uniqueApps.values.sortedBy { it.name.lowercase(Locale.ROOT) }
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadApps()
    }

    var searchQuery by remember { mutableStateOf(prefs.getString("autostart_search", "") ?: "") }
    var sortOption by remember { mutableStateOf(prefs.getString("autostart_sort", "A-Z") ?: "A-Z") }
    var sortExpanded by remember { mutableStateOf(false) }

    val userApps = apps.filter { !it.isSystemApp }
    val systemApps = apps.filter { it.isSystemApp }
    var currentApps = if (selectedTabIndex == 0) userApps else systemApps

    if (searchQuery.isNotBlank()) {
        currentApps = currentApps.filter { it.name.contains(searchQuery, ignoreCase = true) || it.packageName.contains(searchQuery, ignoreCase = true) }
    }

    currentApps = when (sortOption) {
        "A-Z" -> currentApps.sortedBy { it.name.lowercase(Locale.ROOT) }
        "Z-A" -> currentApps.sortedByDescending { it.name.lowercase(Locale.ROOT) }
        "Enabled First" -> currentApps.sortedByDescending { it.isEnabled }
        "Disabled First" -> currentApps.sortedBy { it.isEnabled }
        else -> currentApps
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTabIndex, containerColor = androidx.compose.ui.graphics.Color.Transparent) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { 
                    selectedTabIndex = 0 
                    prefs.edit().putInt("autostart_tab", 0).apply()
                },
                text = { Text("User Apps (${userApps.size})") }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { 
                    selectedTabIndex = 1 
                    prefs.edit().putInt("autostart_tab", 1).apply()
                },
                text = { Text("System Apps (${systemApps.size})") }
            )
        }
        
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { 
                    searchQuery = it 
                    prefs.edit().putString("autostart_search", it).apply()
                },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Search apps...") },
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box {
                Button(onClick = { sortExpanded = true }) {
                    Text("Sort: $sortOption")
                }
                DropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = { sortExpanded = false }
                ) {
                    listOf("A-Z", "Z-A", "Enabled First", "Disabled First").forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt) },
                            onClick = {
                                sortOption = opt
                                prefs.edit().putString("autostart_sort", opt).apply()
                                sortExpanded = false
                            }
                        )
                    }
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(currentApps, key = { it.packageName }) { app ->
                    AutostartAppCard(
                        app = app,
                        onToggle = { isChecked ->
                            // Update local state instantly to avoid scroll jump
                            apps = apps.map { if (it.packageName == app.packageName) it.copy(isEnabled = isChecked) else it }
                            
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) {
                                    val action = if (isChecked) "enable" else "disable"
                                    val command = "pm $action ${app.packageName}/${app.componentName}"
                                    ShellCommandUtil.executeRootCommand(command)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AutostartAppCard(app: AutostartAppInfo, onToggle: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = ThemeState.surfaceAlpha))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon.asImageBitmap(),
                    contentDescription = app.name,
                    modifier = Modifier.size(48.dp)
                )
            } else {
                Box(modifier = Modifier.size(48.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(app.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = app.isEnabled,
                onCheckedChange = { onToggle(it) }
            )
        }
    }
}
