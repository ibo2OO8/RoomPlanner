package com.ibrohimapk3.roomplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.ibrohimapk3.roomplanner.presentation.navigation.RoomPlannerNavGraph
import com.ibrohimapk3.roomplanner.ui.theme.RoomPlannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as RoomPlannerApplication).container
        setContent {
            RoomPlannerTheme {
                RoomPlannerNavGraph(
                    container = container,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
