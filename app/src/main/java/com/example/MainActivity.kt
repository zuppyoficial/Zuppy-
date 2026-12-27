package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.BrandIconStore
import com.example.ui.ZuppyApp
import com.example.ui.theme.ZuppyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before setContent, ViewModels, or any Firebase operations.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val isDarkTheme by BrandIconStore.isDarkTheme.collectAsStateWithLifecycle()
            ZuppyTheme(darkTheme = isDarkTheme) {
                ZuppyApp()
            }
        }
    }
}
