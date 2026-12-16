package com.uroki.schedule

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.uroki.schedule.data.ScheduleRepository
import com.uroki.schedule.ui.ScheduleScreen
import com.uroki.schedule.ui.theme.UrokiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = ScheduleRepository(applicationContext)

        setContent {
            val themeMode by repository.themeMode.collectAsState()
            UrokiTheme(themeMode = themeMode) {
                ScheduleScreen(repository = repository)
            }
        }
    }
}
