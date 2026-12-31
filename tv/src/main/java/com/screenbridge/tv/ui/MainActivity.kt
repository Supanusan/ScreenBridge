package com.screenbridge.tv.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.screenbridge.shared.ui.theme.ScreenBridgeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScreenBridgeTheme {
                TvReceiverScreen()
            }
        }
    }
}
