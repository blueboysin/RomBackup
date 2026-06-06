package com.example.rombackup.ui.home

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.rombackup.util.RomInfoUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.rombackup.theme.ThemeState

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var romInfo by remember { mutableStateOf<com.example.rombackup.util.RomInfo?>(null) }
    
    LaunchedEffect(Unit) {
        romInfo = RomInfoUtil.getRomInfo(context)
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let {
            romInfo?.let { info ->
                coroutineScope.launch {
                    saveRomInfoToFile(context, uri, info)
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
        Text(
            text = "ROM Details",
            style = MaterialTheme.typography.headlineMedium
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = ThemeState.surfaceAlpha))
        ) {
            if (romInfo != null) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DetailRow("ROM Name", romInfo!!.romName)
                    DetailRow("Android Version", romInfo!!.androidVersion)
                    DetailRow("Security Patch", romInfo!!.securityPatch)
                    DetailRow("Kernel", romInfo!!.kernelVersion)
                    DetailRow("Build Type", romInfo!!.buildType)
                    DetailRow("Developer", romInfo!!.developer)
                    DetailRow("Build Date", romInfo!!.buildDate)
                    DetailRow("Uptime", romInfo!!.uptime)
                    DetailRow("Build Info", romInfo!!.buildInfo)
                    DetailRow("System Apps", romInfo!!.systemAppCount.toString())
                    DetailRow("User Apps", romInfo!!.userAppCount.toString())
                }
            } else {
                Box(modifier = Modifier.padding(16.dp).fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        Button(
            onClick = {
                createDocumentLauncher.launch("rom_info.txt")
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = romInfo != null
        ) {
            Text("Save Details to File")
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

suspend fun saveRomInfoToFile(context: Context, uri: Uri, romInfo: com.example.rombackup.util.RomInfo) {
    withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                val content = """
                    ROM Name: ${romInfo.romName}
                    Android Version: ${romInfo.androidVersion}
                    Security Patch: ${romInfo.securityPatch}
                    Kernel: ${romInfo.kernelVersion}
                    Build Type: ${romInfo.buildType}
                    Developer: ${romInfo.developer}
                    Build Date: ${romInfo.buildDate}
                    Uptime: ${romInfo.uptime}
                    Build Info: ${romInfo.buildInfo}
                """.trimIndent()
                outputStream.write(content.toByteArray())
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Saved successfully", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Failed to save: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
