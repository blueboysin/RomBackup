package com.example.rombackup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import android.app.Activity
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.rombackup.ui.backup.BackupRestoreScreen
import com.example.rombackup.ui.home.HomeScreen
import com.example.rombackup.ui.settings.SettingsScreen
import com.example.rombackup.ui.apps.AppsScreen
import com.example.rombackup.ui.apps.AutostartScreen
import com.example.rombackup.ui.apps.AppComparisonScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigation() {
  val backStack = rememberNavBackStack(Home)
  val currentKey = backStack.last()
  val context = LocalContext.current
  var lastBackPressTime by remember { mutableLongStateOf(0L) }

  BackHandler(enabled = backStack.size == 1) {
    val currentTime = System.currentTimeMillis()
    if (currentTime - lastBackPressTime < 2000) {
      (context as? Activity)?.finish()
    } else {
      lastBackPressTime = currentTime
      Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
    }
  }

  Scaffold(
    containerColor = Color.Transparent,
    topBar = {
        TopAppBar(
            title = { Text("Rom Backup") },
            actions = {
                IconButton(onClick = { (context as? Activity)?.finish() }) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = "Exit App")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent
            )
        )
    },
    bottomBar = {
      NavigationBar(containerColor = Color.Transparent) {
        NavigationBarItem(
          selected = currentKey == Home,
          onClick = {
            if (currentKey != Home) {
              backStack.clear()
              backStack.add(Home)
            }
          },
          icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
          label = { Text("Home") }
        )
        NavigationBarItem(
          selected = currentKey == Apps,
          onClick = {
            if (currentKey != Apps) {
              backStack.clear()
              backStack.add(Apps)
            }
          },
          icon = { Icon(Icons.Default.List, contentDescription = "Apps") },
          label = { Text("Apps") }
        )
        NavigationBarItem(
          selected = currentKey == Autostart,
          onClick = { backStack.clear(); backStack.add(Autostart) },
          icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Autostart") },
          label = { Text("Autostart") }
        )
        NavigationBarItem(
          selected = currentKey == BackupRestore,
          onClick = {
            if (currentKey != BackupRestore) {
              backStack.clear()
              backStack.add(BackupRestore)
            }
          },
          icon = { Icon(Icons.Default.Restore, contentDescription = "Backup/Restore") },
          label = { Text("Backup") }
        )
        NavigationBarItem(
          selected = currentKey == Settings,
          onClick = {
            if (currentKey != Settings) {
              backStack.clear()
              backStack.add(Settings)
            }
          },
          icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
          label = { Text("Settings") }
        )
      }
    }
  ) { innerPadding ->
    Box(modifier = Modifier.padding(innerPadding).safeDrawingPadding()) {
      NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
          entry<Home> { HomeScreen() }
          entry<Apps> { AppsScreen() }
          entry<BackupRestore> { BackupRestoreScreen(onNavigateToComparison = { backStack.add(AppComparison) }) }
          entry<Settings> { SettingsScreen() }
          entry<Autostart> { AutostartScreen() }
          entry<AppComparison> { AppComparisonScreen(onBack = { backStack.removeLastOrNull() }) }
        }
      )
    }
  }
}
