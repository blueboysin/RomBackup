package com.example.rombackup.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import com.example.rombackup.theme.ThemeState

val themeColors = listOf(
    "Default", "Red", "Pink", "Purple", "Deep Purple", "Indigo", "Blue", 
    "Light Blue", "Cyan", "Teal", "Green", "Mint", "Lime", "Yellow", 
    "Amber", "Orange", "Deep Orange", "White", "Black", "Gray",
    "Light Gray", "Dark Gray", "Brown", "Brown Light", "Brown Dark",
    "Olive", "Navy", "Maroon", "Gold", "Silver"
)

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rombackup_prefs", Context.MODE_PRIVATE) }
    var selectedUriString by remember { mutableStateOf(prefs.getString("backup_location", null)) }
    
    var selectedColor = ThemeState.themeColor
    var bgDimAlpha = ThemeState.bgDimAlpha
    var surfaceAlpha = ThemeState.surfaceAlpha
    var customBgPath = ThemeState.customBgPath
    
    val coroutineScope = rememberCoroutineScope()

    val openDocumentTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            // Persist permission across reboots
            context.contentResolver.takePersistableUriPermission(
                it,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            prefs.edit().putString("backup_location", it.toString()).apply()
            selectedUriString = it.toString()
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            coroutineScope.launch {
                withContext(Dispatchers.IO) {
                    try {
                        val file = File(context.filesDir, "custom_bg.jpg")
                        context.contentResolver.openInputStream(it)?.use { input ->
                            FileOutputStream(file).use { output ->
                                input.copyTo(output)
                            }
                        }
                        withContext(Dispatchers.Main) {
                            prefs.edit().putString("custom_bg_path", file.absolutePath).apply()
                            ThemeState.customBgPath = file.absolutePath
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = ThemeState.surfaceAlpha))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Default Backup Location",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = selectedUriString ?: "Not set",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedUriString == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { openDocumentTreeLauncher.launch(null) }) {
                    Text(if (selectedUriString == null) "Select Folder" else "Change Folder")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = ThemeState.surfaceAlpha))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Theming",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Text("Custom Background Image", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Button(onClick = { pickImageLauncher.launch("image/*") }) {
                        Text(if (customBgPath == null) "Select Image" else "Change Image")
                    }
                    if (customBgPath != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = {
                            prefs.edit().remove("custom_bg_path").apply()
                            ThemeState.customBgPath = null
                            val f = File(customBgPath!!)
                            if (f.exists()) f.delete()
                        }) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Theme Color", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                
                var expanded by remember { mutableStateOf(false) }
                
                @OptIn(ExperimentalMaterial3Api::class)
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedColor,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        themeColors.forEach { colorName ->
                            DropdownMenuItem(
                                text = { Text(colorName) },
                                onClick = {
                                    ThemeState.themeColor = colorName
                                    prefs.edit().putString("theme_color", colorName).apply()
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Text("Primary Text Color", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                
                var primaryExpanded by remember { mutableStateOf(false) }
                
                @OptIn(ExperimentalMaterial3Api::class)
                ExposedDropdownMenuBox(
                    expanded = primaryExpanded,
                    onExpandedChange = { primaryExpanded = !primaryExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = ThemeState.primaryTextColor,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = primaryExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                    )
                    ExposedDropdownMenu(
                        expanded = primaryExpanded,
                        onDismissRequest = { primaryExpanded = false }
                    ) {
                        themeColors.forEach { colorName ->
                            DropdownMenuItem(
                                text = { Text(colorName) },
                                onClick = {
                                    ThemeState.primaryTextColor = colorName
                                    prefs.edit().putString("primary_text_color", colorName).apply()
                                    primaryExpanded = false
                                }
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Text("Secondary Text Color", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                
                var secondaryExpanded by remember { mutableStateOf(false) }
                
                @OptIn(ExperimentalMaterial3Api::class)
                ExposedDropdownMenuBox(
                    expanded = secondaryExpanded,
                    onExpandedChange = { secondaryExpanded = !secondaryExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = ThemeState.secondaryTextColor,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = secondaryExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                    )
                    ExposedDropdownMenu(
                        expanded = secondaryExpanded,
                        onDismissRequest = { secondaryExpanded = false }
                    ) {
                        themeColors.forEach { colorName ->
                            DropdownMenuItem(
                                text = { Text(colorName) },
                                onClick = {
                                    ThemeState.secondaryTextColor = colorName
                                    prefs.edit().putString("secondary_text_color", colorName).apply()
                                    secondaryExpanded = false
                                }
                            )
                        }
                    }
                }
                
                if (customBgPath != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Background Image Dimming", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = bgDimAlpha,
                        onValueChange = { 
                            ThemeState.bgDimAlpha = it 
                            prefs.edit().putFloat("bg_dim_alpha", it).apply()
                        },
                        valueRange = 0f..1f
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("UI Surface Transparency", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = surfaceAlpha,
                        onValueChange = { 
                            ThemeState.surfaceAlpha = it 
                            prefs.edit().putFloat("surface_alpha", it).apply()
                        },
                        valueRange = 0f..1f
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Text("Note: Restart app to fully apply theme changes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
