package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.example.ui.ZynvetaApp
import com.example.ui.theme.ZynvetaTheme
import com.example.util.configureAppCheck

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge and render Compose UI.
        enableEdgeToEdge()
        setContent {
            ZynvetaTheme {
                ZynvetaApp()
            }
        }
    }
}
