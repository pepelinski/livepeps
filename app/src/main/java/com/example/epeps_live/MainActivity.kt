package com.example.epeps_live

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.epeps_live.habits.ui.HabitsScreen
import com.example.epeps_live.habits.ui.HabitsViewModel
import com.example.epeps_live.ui.theme.Epeps_liveTheme

class MainActivity : ComponentActivity() {
    private val habitsViewModel: HabitsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Epeps_liveTheme {
                // Single function for now. A bottom navigation bar is added when the second one arrives.
                HabitsScreen(habitsViewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        habitsViewModel.refreshToday()
    }
}
