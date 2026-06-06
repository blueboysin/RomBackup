package com.example.rombackup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.core.graphics.drawable.toBitmap
import android.graphics.BitmapFactory
import android.content.Context
import java.io.File
import com.example.rombackup.theme.RomBackupTheme
import com.example.rombackup.theme.ThemeState

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()
    ThemeState.load(this)
    setContent {
      val customBgPath = ThemeState.customBgPath
      var bgBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
      
      LaunchedEffect(customBgPath) {
          if (customBgPath != null) {
              val f = File(customBgPath)
              if (f.exists()) {
                  bgBitmap = BitmapFactory.decodeFile(customBgPath)
              } else {
                  bgBitmap = null
              }
          } else {
              bgBitmap = null
          }
      }

      RomBackupTheme { 
          Box(modifier = Modifier.fillMaxSize()) {
              if (bgBitmap != null) {
                  Image(
                      bitmap = bgBitmap!!.asImageBitmap(),
                      contentDescription = "Background",
                      modifier = Modifier.fillMaxSize(),
                      contentScale = ContentScale.Crop
                  )
              }
              Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { 
                  MainNavigation() 
              } 
          }
      }
    }
  }
}
