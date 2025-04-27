package com.jmiranda.td_app.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.jmiranda.td_app.presentation.navigation.TaxiNavGraph
import com.jmiranda.td_app.presentation.ui.theme.TDAPPTheme
import com.jmiranda.td_app.presentation.ui.view.WebSocketScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TDAPPTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    TaxiNavGraph(navController = navController)
                }

//                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
//                    // Contenido de la pantalla
//                    WebSocketScreen(Modifier.padding(innerPadding))
//                }
            }
        }
    }
}