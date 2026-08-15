package com.hookedsms.app.presentation

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.hookedsms.app.presentation.navigation.AppNavHost
import com.hookedsms.app.presentation.theme.HookedSmsTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Extends AppCompatActivity (not plain ComponentActivity) even though the UI is 100% Compose:
 * AppCompat's per-app language support — both applying a locale switch immediately and
 * persisting it across process restarts — is wired through AppCompatDelegate's activity hooks,
 * which only attach to AppCompatActivity. See [com.hookedsms.app.presentation.util.setAppLanguage].
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HookedSmsTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavHost()
                }
            }
        }
    }
}
