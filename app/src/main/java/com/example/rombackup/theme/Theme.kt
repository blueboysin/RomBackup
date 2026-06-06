package com.example.rombackup.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import android.content.Context

private val DarkColorScheme = darkColorScheme(primary = Purple80, secondary = PurpleGrey80, tertiary = Pink80)

private val LightColorScheme =
  lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
  )

@Composable
fun RomBackupTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val customColorName = ThemeState.themeColor
  val hasCustomBg = ThemeState.customBgPath != null
  val bgDimAlpha = ThemeState.bgDimAlpha
  val surfaceAlpha = ThemeState.surfaceAlpha
  val primaryTextColorName = ThemeState.primaryTextColor
  val secondaryTextColorName = ThemeState.secondaryTextColor

  var baseColorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  fun getColorFromString(colorName: String, defaultColor: Color): Color = when (colorName) {
      "Green" -> Color.Green
      "Mint" -> Color(0xFF00BFA5)
      "Teal" -> Color(0xFF009688)
      "Cyan" -> Color(0xFF00BCD4)
      "Blue" -> Color.Blue
      "Light Blue" -> Color(0xFF03A9F4)
      "Indigo" -> Color(0xFF3F51B5)
      "Deep Purple" -> Color(0xFF673AB7)
      "Purple" -> Color(0xFF9C27B0)
      "Pink" -> Color(0xFFE91E63)
      "Red" -> Color.Red
      "Orange" -> Color(0xFFFF9800)
      "Deep Orange" -> Color(0xFFFF5722)
      "Amber" -> Color(0xFFFFC107)
      "Yellow" -> Color(0xFFFFEB3B)
      "Lime" -> Color(0xFFCDDC39)
      "White" -> Color.White
      "Black" -> Color.Black
      "Gray" -> Color.Gray
      "Light Gray" -> Color.LightGray
      "Dark Gray" -> Color.DarkGray
      "Brown" -> Color(0xFF795548)
      "Brown Light" -> Color(0xFFA1887F)
      "Brown Dark" -> Color(0xFF3E2723)
      "Olive" -> Color(0xFF808000)
      "Navy" -> Color(0xFF000080)
      "Maroon" -> Color(0xFF800000)
      "Gold" -> Color(0xFFFFD700)
      "Silver" -> Color(0xFFC0C0C0)
      else -> defaultColor
  }
  
  val primaryColor = getColorFromString(customColorName, baseColorScheme.primary)
  val primaryTextColor = getColorFromString(primaryTextColorName, baseColorScheme.onSurface)
  val secondaryTextColor = getColorFromString(secondaryTextColorName, baseColorScheme.onSurfaceVariant)
  
  var colorScheme = baseColorScheme.copy(
      primary = primaryColor,
      onSurface = primaryTextColor,
      onSurfaceVariant = secondaryTextColor
  )
  
  if (hasCustomBg) {
      colorScheme = colorScheme.copy(
          background = Color.Black.copy(alpha = bgDimAlpha),
          surface = colorScheme.surface.copy(alpha = surfaceAlpha),
          surfaceVariant = colorScheme.surfaceVariant.copy(alpha = surfaceAlpha)
      )
  }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
