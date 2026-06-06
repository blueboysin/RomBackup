package com.example.rombackup

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey
@Serializable data object Home : NavKey
@Serializable data object BackupRestore : NavKey
@Serializable data object Settings : NavKey
@Serializable data object Apps : NavKey
@Serializable data object Autostart : NavKey
@Serializable data object AppComparison : NavKey
