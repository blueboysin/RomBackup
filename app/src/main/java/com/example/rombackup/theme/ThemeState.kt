package com.example.rombackup.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object ThemeState {
    var themeColor by mutableStateOf("Default")
    var bgDimAlpha by mutableStateOf(0.6f)
    var surfaceAlpha by mutableStateOf(0.75f)
    var primaryTextColor by mutableStateOf("Default")
    var secondaryTextColor by mutableStateOf("Default")
    var customBgPath by mutableStateOf<String?>(null)

    fun load(context: Context) {
        val prefs = context.getSharedPreferences("rombackup_prefs", Context.MODE_PRIVATE)
        themeColor = prefs.getString("theme_color", "Default") ?: "Default"
        bgDimAlpha = prefs.getFloat("bg_dim_alpha", 0.6f)
        surfaceAlpha = prefs.getFloat("surface_alpha", 0.75f)
        primaryTextColor = prefs.getString("primary_text_color", "Default") ?: "Default"
        secondaryTextColor = prefs.getString("secondary_text_color", "Default") ?: "Default"
        customBgPath = prefs.getString("custom_bg_path", null)
    }
}
