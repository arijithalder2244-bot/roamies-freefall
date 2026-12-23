package com.roamies.freefall

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.roamies.freefall.ui.navigation.RoamiesNavHost
import com.roamies.freefall.ui.theme.RoamiesColors
import com.roamies.freefall.ui.theme.RoamiesFreefallTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoamiesFreefallTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = RoamiesColors.Background
                ) {
                    RoamiesNavHost()
                }
            }
        }
    }
}
