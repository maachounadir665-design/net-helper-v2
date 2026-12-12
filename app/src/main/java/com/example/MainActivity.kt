package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SharedPreferencesUserStore
import com.example.ui.InspectorScreen
import com.example.ui.InspectorViewModel
import com.example.ui.theme.NetworkInspectorTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val preferencesStore = SharedPreferencesUserStore(applicationContext)
    val initialPrefs = preferencesStore.load()

    applySystemBarStyle(isDark = initialPrefs.isDarkTheme)

    setContent {
      var isDarkTheme by rememberSaveable { mutableStateOf(initialPrefs.isDarkTheme) }
      val inspectorViewModel: InspectorViewModel = viewModel(
        factory = InspectorViewModel.factory(preferencesStore),
      )

      LaunchedEffect(isDarkTheme) {
        applySystemBarStyle(isDark = isDarkTheme)
      }

      NetworkInspectorTheme(darkTheme = isDarkTheme) {
        InspectorScreen(
          isDarkTheme = isDarkTheme,
          onToggleTheme = {
            val next = !isDarkTheme
            isDarkTheme = next
            preferencesStore.setDarkTheme(next)
          },
          viewModel = inspectorViewModel,
        )
      }
    }
  }

  private fun applySystemBarStyle(isDark: Boolean) {
    val style = if (isDark) {
      SystemBarStyle.dark(Color.TRANSPARENT)
    } else {
      SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    }
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
  }
}
