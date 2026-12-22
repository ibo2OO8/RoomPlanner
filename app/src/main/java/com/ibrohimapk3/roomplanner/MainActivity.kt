package com.ibrohimapk3.roomplanner

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.ibrohimapk3.roomplanner.presentation.navigation.RoomPlannerNavGraph
import com.ibrohimapk3.roomplanner.ui.theme.RoomPlannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        val container = (application as RoomPlannerApplication).container
        setContent {
            RoomPlannerTheme(darkTheme = false) {
                RoomPlannerNavGraph(
                    container = container,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
