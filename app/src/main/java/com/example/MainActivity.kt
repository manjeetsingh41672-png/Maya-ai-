package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.ui.MayaAppNavigation
import com.example.ui.theme.MayaTheme
import com.example.viewmodel.MayaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: MayaViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            MayaTheme(themeMode = prefs.themeMode) {
                MayaAppNavigation(viewModel = viewModel)
            }
        }
    }
}
