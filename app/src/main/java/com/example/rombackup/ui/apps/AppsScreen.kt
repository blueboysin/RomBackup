package com.example.rombackup.ui.apps

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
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
import com.example.rombackup.theme.ThemeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class DetailedAppInfo(
    val name: String,
    val packageName: String,
    val versionName: String,
    val isSystemApp: Boolean,
    val installDate: String,
    val updateDate: String,
    val source: String,
    val icon: android.graphics.Bitmap?
)

@Composable
fun AppsScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rombackup_prefs", android.content.Context.MODE_PRIVATE) }
    var apps by remember { mutableStateOf<List<DetailedAppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedTabIndex by remember { mutableStateOf(prefs.getInt("apps_tab", 0)) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val packages = pm.getInstalledPackages(0)
            val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US)

            packages.mapNotNull { pack ->
                try {
                    val appInfo = pack.applicationInfo ?: return@mapNotNull null
                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    
                    val installSource = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        try {
                            pm.getInstallSourceInfo(pack.packageName).installingPackageName
                        } catch (e: Exception) { null }
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getInstallerPackageName(pack.packageName)
                    }

                    val sourceReadable = when {
                        installSource == "com.android.vending" -> "Google Play Store"
                        installSource != null -> installSource
                        isSystem -> "System Installed"
                        else -> "User Installed / Unknown"
                    }

                    val iconDrawable = appInfo.loadIcon(pm)
                    val bitmap = try {
                        iconDrawable.toBitmap(width = 48, height = 48)
                    } catch (e: Exception) { null }

                    DetailedAppInfo(
                        name = appInfo.loadLabel(pm).toString(),
                        packageName = pack.packageName,
                        versionName = pack.versionName ?: "Unknown",
                        isSystemApp = isSystem,
                        installDate = sdf.format(Date(pack.firstInstallTime)),
                        updateDate = sdf.format(Date(pack.lastUpdateTime)),
                        source = sourceReadable,
                        icon = bitmap
                    )
                } catch (e: Exception) {
                    null
                }
            }.sortedBy { it.name.lowercase(Locale.ROOT) }
        }
        isLoading = false
    }

    var searchQuery by remember { mutableStateOf(prefs.getString("apps_search", "") ?: "") }
    var sortOption by remember { mutableStateOf(prefs.getString("apps_sort", "A-Z") ?: "A-Z") }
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
        "Newest" -> currentApps.sortedByDescending { it.installDate }
        "Oldest" -> currentApps.sortedBy { it.installDate }
        else -> currentApps
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTabIndex, containerColor = androidx.compose.ui.graphics.Color.Transparent) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { 
                    selectedTabIndex = 0 
                    prefs.edit().putInt("apps_tab", 0).apply()
                },
                text = { Text("User Apps (${userApps.size})") }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { 
                    selectedTabIndex = 1 
                    prefs.edit().putInt("apps_tab", 1).apply()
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
                    prefs.edit().putString("apps_search", it).apply()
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
                    listOf("A-Z", "Z-A", "Newest", "Oldest").forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt) },
                            onClick = {
                                sortOption = opt
                                prefs.edit().putString("apps_sort", opt).apply()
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
                items(currentApps) { app ->
                    AppInfoCard(app)
                }
            }
        }
    }
}

@Composable
fun AppInfoCard(app: DetailedAppInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = ThemeState.surfaceAlpha))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon.asImageBitmap(),
                    contentDescription = app.name,
                    modifier = Modifier.size(64.dp)
                )
            } else {
                Box(modifier = Modifier.size(64.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(app.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Version: ${app.versionName}", style = MaterialTheme.typography.bodySmall)
                Text("Source: ${app.source}", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Installed: ${app.installDate}", style = MaterialTheme.typography.bodySmall)
                Text("Updated: ${app.updateDate}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
