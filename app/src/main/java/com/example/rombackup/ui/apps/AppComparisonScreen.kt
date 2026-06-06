package com.example.rombackup.ui.apps

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppComparisonScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("App Comparison Results") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!AppComparisonState.isDataReady) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("No comparison data available.")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text("New Apps (${AppComparisonState.newApps.size})", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text("These apps are installed now, but were not in the backup.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(AppComparisonState.newApps) { app ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = com.example.rombackup.theme.ThemeState.surfaceAlpha))
                    ) {
                        Text(app, modifier = Modifier.padding(12.dp))
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Missing Apps (${AppComparisonState.missingApps.size})", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                    Text("These apps were in the backup, but are not installed now.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(AppComparisonState.missingApps) { app ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = com.example.rombackup.theme.ThemeState.surfaceAlpha))
                    ) {
                        Text(app, modifier = Modifier.padding(12.dp))
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Updated Apps (${AppComparisonState.updatedApps.size})", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.tertiary)
                    Text("These apps have different versions compared to the backup.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(AppComparisonState.updatedApps) { app ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = com.example.rombackup.theme.ThemeState.surfaceAlpha))
                    ) {
                        Text(app, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}
