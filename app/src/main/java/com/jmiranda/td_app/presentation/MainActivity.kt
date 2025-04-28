package com.jmiranda.td_app.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jmiranda.td_app.presentation.ui.MainScreen
import com.jmiranda.td_app.presentation.ui.theme.TDAPPTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TDAPPTheme {
                MainScreen()
            }
        }
    }
}